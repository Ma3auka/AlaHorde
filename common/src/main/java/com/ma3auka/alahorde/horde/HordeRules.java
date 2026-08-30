package com.ma3auka.alahorde.horde;

import java.util.List;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.core.HordeConfig;
import com.ma3auka.alahorde.core.HordeSettings;
import com.ma3auka.alahorde.core.LevelStamp;
import com.ma3auka.alahorde.data.HordeWorldData;
import com.ma3auka.alahorde.data.MobProgress;
import com.ma3auka.alahorde.util.LevelLabel;
import com.ma3auka.alahorde.util.LevelMath;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Everything Ala Horde does, and the only copy of it.
 *
 * <p>Both loaders call in here: NeoForge through its events, Fabric through Fabric API callbacks
 * and — where Fabric has no event at all — through mixins. The decisions are identical either way,
 * which is what makes the two jars the same mod rather than two similar ones.
 */
public final class HordeRules {

    private HordeRules() {}

    /**
     * "Hostile mob" check.
     *
     * <p>The PRD originally referenced {@code #minecraft:is_monster}, but in vanilla that name is a
     * damage_type tag, not an entity_type one — so the original tag-based check always returned
     * false and silently skipped every mob. {@link MobCategory#MONSTER} is the real classification
     * and includes the Wither, Ender Dragon and Warden, which matches the intent.
     */
    public static boolean isHostileMob(Mob mob) {
        return mob.getType().getCategory() == MobCategory.MONSTER;
    }

    /**
     * A mob entered the world: stamp it with its species' current level and scale its attributes.
     *
     * <p>Called for every entity joining the level — natural spawns, {@code /summon}, breeding,
     * structures, and chunk loads of mobs that already existed. The stamp doubles as the guard
     * against doing this twice: a mob already carrying a level is left alone.
     */
    public static void onEntityJoin(Entity entity, Level level) {
        HordeSettings settings = HordeConfig.get();
        if (!settings.enabled()) return;
        if (level.isClientSide()) return;
        if (!(entity instanceof Mob mob)) return;
        if (!isHostileMob(mob)) return;

        // Default stamp is 0; anything we touch is stamped >= 1.
        if (LevelStamp.current().get(mob) > 0) return;

        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (id == null) return;
        if (settings.excludedMobs().contains(id.toString())) return;

        MinecraftServer server = level.getServer();
        if (server == null) return;

        MobProgress progress = HordeWorldData.get(server).get(id);
        int currentLevel = progress == null ? 1 : progress.currentLevel();

        AlaHorde.LOGGER.debug("Ala Horde: stamp {} at Lv.{}", id, currentLevel);
        applyLevel(mob, currentLevel, settings);
    }

    /** Applies the level-derived attribute scaling and the label to a freshly spawned mob. */
    public static void applyLevel(Mob mob, int level, HordeSettings settings) {
        if (level < 1) level = 1;
        int over = level - 1;   // Lv.1 is the vanilla baseline

        LevelStamp.current().set(mob, level);

        // Health also raises current health, so the mob arrives at full strength rather than
        // spawning already wounded.
        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && over > 0) {
            double scaled = hp.getBaseValue() * (1.0 + over * settings.hpMultiplier());
            hp.setBaseValue(scaled);
            mob.setHealth((float) scaled);
        }

        // Some mobs have no attack-damage attribute at all (a ghast, for one) — skip silently.
        AttributeInstance dmg = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null && over > 0) {
            dmg.setBaseValue(dmg.getBaseValue() * (1.0 + over * settings.dmgMultiplier()));
        }

        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && over > 0) {
            speed.setBaseValue(speed.getBaseValue() * (1.0 + over * settings.speedMultiplier()));
        }

        if (settings.showLevelLabel()) {
            mob.setCustomName(formatLabel(level));
            mob.setCustomNameVisible(true);
        }
    }

    /**
     * A mob died: count the kill and, if the species crossed a threshold, announce the new level.
     *
     * <p>Only direct player kills count. An arrow fired by a skeleton, fall damage or a cactus does
     * not advance the counter — the counter measures what the players have done.
     *
     * @param killer whatever dealt the killing blow; anything but a player is ignored
     */
    public static void onDeath(LivingEntity dead, Entity killer) {
        HordeSettings settings = HordeConfig.get();
        if (!settings.enabled()) return;
        if (!(dead.level() instanceof ServerLevel level)) return;
        if (!(dead instanceof Mob mob) || !isHostileMob(mob)) return;
        if (!(killer instanceof Player)) return;

        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        if (id == null) return;
        if (settings.excludedMobs().contains(id.toString())) return;

        MinecraftServer server = level.getServer();
        if (server == null) return;

        HordeWorldData data = HordeWorldData.get(server);
        MobProgress progress = data.getOrCreate(id);

        int before = progress.killCount();
        int after = before + 1;
        progress.setKillCount(after);

        boolean leveledUp = LevelMath.isLevelUp(before, after, settings.killsPerLevel(), settings.maxLevel());
        AlaHorde.LOGGER.debug("Ala Horde: {} killed, {} -> {} (level-up={})", id, before, after, leveledUp);

        if (leveledUp) {
            int newLevel = LevelMath.levelForKills(after, settings.killsPerLevel(), settings.maxLevel());
            progress.setCurrentLevel(newLevel);
            announceLevelUp(level, dead, id, newLevel, settings);
        }
        data.setDirty();
    }

    /**
     * Scales the experience a mob drops by the level it was <em>spawned</em> at.
     *
     * <p>Deliberately the spawn level, not the species' current one: the species may have levelled
     * up between this mob spawning and dying, and that should not retroactively make an ordinary
     * mob more rewarding.
     *
     * @return the experience to drop, unchanged when the mod does not apply
     */
    public static int experienceFor(LivingEntity dead, int original) {
        HordeSettings settings = HordeConfig.get();
        if (!settings.enabled()) return original;

        int spawnedLevel = LevelStamp.current().get(dead);
        if (spawnedLevel <= 1) return original;

        double multiplier = 1.0 + (spawnedLevel - 1) * settings.xpMultiplier();
        return (int) Math.round(original * multiplier);
    }

    /** True when this entity carries one of our level stamps — the filter the client rendering uses. */
    public static boolean isLevelled(Entity entity) {
        return LevelStamp.current().get(entity) > 0;
    }

    private static void announceLevelUp(ServerLevel level, LivingEntity dead, Identifier mobId,
                                        int newLevel, HordeSettings settings) {
        for (int i = 0; i < 12; i++) {
            level.sendParticles(ParticleTypes.FLAME,
                    dead.getX(), dead.getY() + dead.getBbHeight() * 0.5, dead.getZ(),
                    1, 0.4, 0.4, 0.4, 0.05);
        }
        for (int i = 0; i < 8; i++) {
            level.sendParticles(ParticleTypes.SMOKE,
                    dead.getX(), dead.getY() + dead.getBbHeight() * 0.7, dead.getZ(),
                    1, 0.3, 0.3, 0.3, 0.02);
        }

        if (!settings.showLevelUpMessage()) return;

        Component message = Component.translatable("alahorde.levelup.message",
                Component.translatable(dead.getType().getDescriptionId()), newLevel);

        int radius = settings.levelUpMessageRadius();
        List<ServerPlayer> recipients = radius < 0
                ? level.getServer().getPlayerList().getPlayers()
                : level.getPlayers(p -> p.distanceToSqr(dead.getX(), dead.getY(), dead.getZ())
                        <= (double) radius * radius);
        for (ServerPlayer player : recipients) {
            player.sendSystemMessage(message);
        }

        AlaHorde.LOGGER.info("Ala Horde: {} reached Lv.{}", mobId, newLevel);
    }

    private static MutableComponent formatLabel(int level) {
        Style style = Style.EMPTY
                .withColor(TextColor.fromRgb(LevelLabel.colorForLevel(level)))
                .withBold(true);
        return Component.literal("[")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.translatable("alahorde.level.label", level).withStyle(style))
                .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
    }
}
