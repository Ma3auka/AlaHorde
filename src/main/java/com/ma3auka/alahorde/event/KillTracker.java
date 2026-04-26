package com.ma3auka.alahorde.event;

import java.util.List;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.data.HordeWorldData;
import com.ma3auka.alahorde.data.MobProgress;
import com.ma3auka.alahorde.util.HordeConfigCache;
import com.ma3auka.alahorde.util.LevelMath;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Server-side: counts kills per species and triggers level-up announcements.
 *
 * Kill credit (PRD-decision Q2): only direct player kills count
 * (event.getSource().getEntity() instanceof Player). Indirect kills (arrows from skeletons,
 * fire damage, fall damage, environmental hazards) do not increment the counter — by design.
 *
 * On level-up (PRD §3.2):
 *   - FLAME + SMOKE particles at the death position
 *   - Translatable chat broadcast to players within configured radius (or server-wide)
 */
@EventBusSubscriber(modid = AlaHorde.MODID)
public final class KillTracker {
    private KillTracker() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        HordeConfigCache.Snapshot cfg = HordeConfigCache.get();
        if (!cfg.enabled()) return;

        LivingEntity dead = event.getEntity();
        Level rawLevel = dead.level();
        if (rawLevel.isClientSide()) return;
        if (!(rawLevel instanceof ServerLevel level)) return;

        // Hostile mob check — see SpawnHandler.isHostileMob javadoc for why we use
        // MobCategory.MONSTER instead of the (non-existent) #minecraft:is_monster
        // entity_type tag. Passive mobs are out of scope per PRD §9.
        if (!(dead instanceof Mob mob) || !SpawnHandler.isHostileMob(mob)) return;

        // Q2: only direct player kills.
        if (!(event.getSource().getEntity() instanceof Player)) return;

        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        if (id == null) return;

        if (cfg.excludedMobs().contains(id.toString())) return;

        MinecraftServer server = level.getServer();
        if (server == null) return;

        HordeWorldData data = HordeWorldData.get(server);
        MobProgress progress = data.getOrCreate(id);

        int killsBefore = progress.killCount();
        int killsAfter = killsBefore + 1;
        progress.setKillCount(killsAfter);

        boolean leveledUp = LevelMath.isLevelUp(killsBefore, killsAfter,
                cfg.killsPerLevel(), cfg.maxLevel());

        AlaHorde.LOGGER.debug("AlaHorde: {} killed, count {} → {} (level-up={})",
                id, killsBefore, killsAfter, leveledUp);

        if (leveledUp) {
            int newLevel = LevelMath.levelForKills(killsAfter, cfg.killsPerLevel(), cfg.maxLevel());
            progress.setCurrentLevel(newLevel);
            announceLevelUp(level, dead, id, newLevel, cfg);
        }

        data.setDirty();
    }

    private static void announceLevelUp(ServerLevel level, LivingEntity dead,
                                        Identifier mobId, int newLevel,
                                        HordeConfigCache.Snapshot cfg) {
        // Particles at the kill site — visible to all clients in render distance.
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

        if (!cfg.showLevelUpMessage()) return;

        Component msg = Component.translatable("alahorde.levelup.message",
                Component.translatable(dead.getType().getDescriptionId()),
                newLevel);

        List<ServerPlayer> recipients;
        int radius = cfg.levelUpMessageRadius();
        if (radius < 0) {
            recipients = level.getServer().getPlayerList().getPlayers();
        } else {
            recipients = level.getPlayers(p ->
                    p.distanceToSqr(dead.getX(), dead.getY(), dead.getZ()) <= (double) radius * radius);
        }
        for (ServerPlayer p : recipients) {
            p.sendSystemMessage(msg);
        }

        AlaHorde.LOGGER.info("AlaHorde: {} reached Lv.{}", mobId, newLevel);
    }
}
