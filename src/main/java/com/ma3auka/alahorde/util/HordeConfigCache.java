package com.ma3auka.alahorde.util;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.ma3auka.alahorde.config.AlaHordeConfig;

/**
 * Volatile snapshot of server config values, refreshed on config load/reload.
 * Hot-path event handlers read from here instead of touching ModConfigSpec on every tick.
 *
 * Pattern lifted from AlaAggro's AggroConfigCache — same reasoning: ModConfigSpec.get() is
 * not free, and the spawn/death/xp events fire dozens of times per second on a populated server.
 */
public final class HordeConfigCache {
    private static volatile Snapshot CURRENT = Snapshot.defaults();

    private HordeConfigCache() {}

    public static Snapshot get() {
        return CURRENT;
    }

    public static void rebuild() {
        if (!AlaHordeConfig.SPEC.isLoaded()) {
            CURRENT = Snapshot.defaults();
            return;
        }
        CURRENT = new Snapshot(
                AlaHordeConfig.ENABLED.get(),
                AlaHordeConfig.KILLS_PER_LEVEL.get(),
                AlaHordeConfig.MAX_LEVEL.get(),
                toStringSet(AlaHordeConfig.EXCLUDED_MOBS.get()),
                AlaHordeConfig.HP_MULTIPLIER_PER_LEVEL.get(),
                AlaHordeConfig.DMG_MULTIPLIER_PER_LEVEL.get(),
                AlaHordeConfig.SPEED_MULTIPLIER_PER_LEVEL.get(),
                AlaHordeConfig.XP_MULTIPLIER_PER_LEVEL.get(),
                AlaHordeConfig.SHOW_LEVEL_LABEL.get(),
                AlaHordeConfig.SHOW_LEVEL_UP_MESSAGE.get(),
                AlaHordeConfig.LEVEL_UP_MESSAGE_RADIUS.get()
        );
    }

    private static Set<String> toStringSet(List<? extends String> list) {
        Set<String> out = new HashSet<>(list.size());
        for (Object o : list) out.add(String.valueOf(o));
        return out;
    }

    /**
     * Immutable snapshot of all config values. Defaults() must match the values in
     * {@link AlaHordeConfig} — pinned by HordeSnapshotDefaultsTest so a config drift
     * does not silently change runtime behavior before the spec is loaded.
     */
    public record Snapshot(
            boolean enabled,
            int killsPerLevel,
            int maxLevel,
            Set<String> excludedMobs,
            double hpMultiplierPerLevel,
            double dmgMultiplierPerLevel,
            double speedMultiplierPerLevel,
            double xpMultiplierPerLevel,
            boolean showLevelLabel,
            boolean showLevelUpMessage,
            int levelUpMessageRadius
    ) {
        public static Snapshot defaults() {
            return new Snapshot(
                    true,
                    25, 20, Set.of(),
                    0.10, 0.08, 0.05, 0.10,
                    true, true, -1
            );
        }
    }
}
