package com.ma3auka.alahorde.event;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.attachment.AlaHordeAttachments;
import com.ma3auka.alahorde.data.HordeWorldData;
import com.ma3auka.alahorde.data.MobProgress;
import com.ma3auka.alahorde.util.HordeConfigCache;
import com.ma3auka.alahorde.util.LevelLabel;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Server-side: every monster mob entering the world gets:
 *   1. A "spawned_level" attachment recording the species' current global level
 *   2. Attribute base values multiplied: HP, ATTACK_DAMAGE, MOVEMENT_SPEED
 *   3. A styled custom name "[Lv.N]" with color tier (PRD §3.1)
 *
 * We listen on {@link EntityJoinLevelEvent} (not the older FinalizeSpawnEvent) for
 * coverage parity with AlaAggro: this fires for every entity entering the world —
 * natural spawns, /summon, breeding, structure spawns, AND chunk-load of existing mobs.
 *
 * The attachment is used as a guard against double-application: if a mob is already
 * stamped (default 0 → fresh; >= 1 → already processed or was spawned before mod was
 * installed), we skip it. This means legacy mobs (chunk-loaded from a save written
 * before the mod existed) get stamped at current level on first sight, which is a
 * minor deviation from PRD-Q4 but only matters once per legacy mob.
 *
 * Bosses (Wither / Ender Dragon / Warden) ARE included per PRD §2.5 — we only modify
 * attributes (no AI changes), so boss phases stay intact.
 */
@EventBusSubscriber(modid = AlaHorde.MODID)
public final class SpawnHandler {
    private SpawnHandler() {}

    /**
     * "Hostile mob" check. PRD §2.5 originally referenced {@code #minecraft:is_monster}
     * but that name is a damage_type tag in vanilla, NOT an entity_type tag — so the
     * old TagKey-based check always returned false and silently skipped every mob.
     *
     * {@link MobCategory#MONSTER} is the canonical vanilla classification of hostile
     * mobs and includes Wither, Ender Dragon, Warden — matching the PRD intent of
     * "all hostile vanilla mobs, including bosses".
     */
    public static boolean isHostileMob(Mob mob) {
        return mob.getType().getCategory() == MobCategory.MONSTER;
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        HordeConfigCache.Snapshot cfg = HordeConfigCache.get();
        if (!cfg.enabled()) return;

        Entity entity = event.getEntity();
        Level level = event.getLevel();
        if (level.isClientSide()) return;
        if (!(entity instanceof Mob mob)) return;

        if (!isHostileMob(mob)) return;

        // Skip if already stamped (chunk-reloaded mob, or already processed).
        // Default attachment value is 0; we always stamp >= 1.
        int existing = mob.getData(AlaHordeAttachments.SPAWNED_LEVEL.get());
        if (existing > 0) return;

        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (id == null) return;

        if (cfg.excludedMobs().contains(id.toString())) return;

        MinecraftServer server = level.getServer();
        if (server == null) return;

        MobProgress p = HordeWorldData.get(server).get(id);
        int currentLevel = (p == null) ? 1 : p.currentLevel();

        AlaHorde.LOGGER.debug("AlaHorde: stamp {} at Lv.{}", id, currentLevel);
        applyLevel(mob, currentLevel, cfg);
    }

    /**
     * Apply level-derived attribute scaling and label to a freshly spawned mob.
     */
    public static void applyLevel(Mob mob, int level, HordeConfigCache.Snapshot cfg) {
        if (level < 1) level = 1;
        int over = level - 1; // Lv.1 = base, Lv.2 = +1*mult, Lv.3 = +2*mult, …

        // 1. Stamp the spawned level for later XP-bonus lookup AND as the dedup guard
        //    in onEntityJoin so we do not re-stamp the same mob on chunk reload.
        mob.setData(AlaHordeAttachments.SPAWNED_LEVEL.get(), level);

        // 2. HP — must also bump current health so the mob spawns with full HP.
        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && over > 0) {
            double base = hp.getBaseValue();
            double scaled = base * (1.0 + over * cfg.hpMultiplierPerLevel());
            hp.setBaseValue(scaled);
            mob.setHealth((float) scaled);
        }

        // 3. Attack damage — some mobs (e.g. ghast) do not have this attribute; skip silently.
        AttributeInstance dmg = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null && over > 0) {
            dmg.setBaseValue(dmg.getBaseValue() * (1.0 + over * cfg.dmgMultiplierPerLevel()));
        }

        // 4. Movement speed.
        AttributeInstance spd = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null && over > 0) {
            spd.setBaseValue(spd.getBaseValue() * (1.0 + over * cfg.speedMultiplierPerLevel()));
        }

        // 5. Visible label "[Lv.N]" colored by tier.
        if (cfg.showLevelLabel()) {
            mob.setCustomName(formatLabel(level));
            mob.setCustomNameVisible(true);
        }
    }

    private static MutableComponent formatLabel(int level) {
        int rgb = LevelLabel.colorForLevel(level);
        Style style = Style.EMPTY
                .withColor(TextColor.fromRgb(rgb))
                .withBold(true);
        return Component.literal("[")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.translatable("alahorde.level.label", level).withStyle(style))
                .append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
    }
}
