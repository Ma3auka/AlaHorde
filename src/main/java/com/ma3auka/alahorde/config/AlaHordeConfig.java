package com.ma3auka.alahorde.config;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-side configuration for AlaHorde. Mirrors PRD §4.
 * All hot-path event handlers read through {@link com.ma3auka.alahorde.util.HordeConfigCache},
 * not directly from these spec values.
 */
public final class AlaHordeConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    // [general]
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue KILLS_PER_LEVEL;
    public static final ModConfigSpec.IntValue MAX_LEVEL;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_MOBS;

    // [scaling]
    public static final ModConfigSpec.DoubleValue HP_MULTIPLIER_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue DMG_MULTIPLIER_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue SPEED_MULTIPLIER_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue XP_MULTIPLIER_PER_LEVEL;

    // [visuals]
    public static final ModConfigSpec.BooleanValue SHOW_LEVEL_LABEL;
    public static final ModConfigSpec.BooleanValue SHOW_LEVEL_UP_MESSAGE;
    public static final ModConfigSpec.IntValue LEVEL_UP_MESSAGE_RADIUS;

    static {
        B.push("general");
        ENABLED = B.comment(
                "Master switch — when false, the mod is fully inert (no level scaling, no kill counting,",
                "no labels, no XP boost, no level-up announcements). Lets you A/B test against vanilla",
                "without removing the jar from the mods folder. Editable from the main menu Mods screen."
        ).define("enabled", true);
        KILLS_PER_LEVEL = B.comment("Number of kills required to advance a mob species to the next level (per type)")
                .defineInRange("killsPerLevel", 25, 1, 1_000_000);
        MAX_LEVEL = B.comment("Maximum reachable level. After this, stats stop growing but kills are still counted")
                .defineInRange("maxLevel", 20, 1, 1000);
        EXCLUDED_MOBS = B.comment("Entity ids excluded from the leveling system, e.g. [\"minecraft:bat\", \"minecraft:enderman\"]")
                .defineListAllowEmpty("excludedMobs", List.of(),
                        () -> "minecraft:bat", AlaHordeConfig::isString);
        B.pop();

        B.push("scaling");
        HP_MULTIPLIER_PER_LEVEL = B.comment("Per-level HP multiplier (0.10 = +10% per level over base)")
                .defineInRange("hpMultiplierPerLevel", 0.10, 0.0, 10.0);
        DMG_MULTIPLIER_PER_LEVEL = B.comment("Per-level attack damage multiplier")
                .defineInRange("dmgMultiplierPerLevel", 0.08, 0.0, 10.0);
        SPEED_MULTIPLIER_PER_LEVEL = B.comment("Per-level movement speed multiplier")
                .defineInRange("speedMultiplierPerLevel", 0.05, 0.0, 5.0);
        XP_MULTIPLIER_PER_LEVEL = B.comment("Per-level bonus XP drop multiplier")
                .defineInRange("xpMultiplierPerLevel", 0.10, 0.0, 10.0);
        B.pop();

        B.push("visuals");
        SHOW_LEVEL_LABEL = B.comment("Display the level label above each spawned mob")
                .define("showLevelLabel", true);
        SHOW_LEVEL_UP_MESSAGE = B.comment("Broadcast a chat message when a mob species levels up")
                .define("showLevelUpMessage", true);
        LEVEL_UP_MESSAGE_RADIUS = B.comment("Radius (blocks) for the level-up announcement. -1 = all players on the server")
                .defineInRange("levelUpMessageRadius", -1, -1, 10000);
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    private AlaHordeConfig() {}

    private static boolean isString(Object o) {
        return o instanceof String;
    }
}
