package com.ma3auka.alahorde.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The single declaration of every config entry: its section, key, type, default and valid range.
 *
 * <p>Both loaders build their storage from this list — the NeoForge backend turns it into a
 * {@code ModConfigSpec} so the existing {@code alahorde-server.toml} and the in-game Settings
 * screen keep working, the Fabric backend reads and writes the same sections and keys as JSON.
 * Adding an option means editing this file and {@link HordeSettings}; there is no third place.
 *
 * <p>Sections and key names are exactly the ones the NeoForge-only versions used, so a player
 * upgrading from 1.0.x keeps their settings instead of silently reverting to the defaults.
 */
public final class ConfigOption {

    public enum Kind { BOOL, INT, DOUBLE, STRING_LIST }

    // ---------------------------------------------------------------- [general]

    public static final ConfigOption ENABLED = bool("general", "enabled", true,
            "Master switch. When false the mod is fully inert: no level scaling, no kill counting, "
                    + "no labels, no XP boost, no announcements");
    public static final ConfigOption KILLS_PER_LEVEL = integer("general", "killsPerLevel", 25, 1, 1_000_000,
            "Kills required to advance one species to its next level");
    public static final ConfigOption MAX_LEVEL = integer("general", "maxLevel", 20, 1, 1000,
            "Highest reachable level. Beyond it stats stop growing, but kills are still counted");
    public static final ConfigOption EXCLUDED_MOBS = stringList("general", "excludedMobs",
            "Entity ids left out of the levelling system entirely",
            "minecraft:bat");

    // ---------------------------------------------------------------- [scaling]

    public static final ConfigOption HP_MULTIPLIER = number("scaling", "hpMultiplierPerLevel", 0.10, 0.0, 10.0,
            "Health gained per level over the base value (0.10 = +10% per level)");
    public static final ConfigOption DMG_MULTIPLIER = number("scaling", "dmgMultiplierPerLevel", 0.08, 0.0, 10.0,
            "Attack damage gained per level over the base value");
    public static final ConfigOption SPEED_MULTIPLIER = number("scaling", "speedMultiplierPerLevel", 0.05, 0.0, 5.0,
            "Movement speed gained per level over the base value");
    public static final ConfigOption XP_MULTIPLIER = number("scaling", "xpMultiplierPerLevel", 0.10, 0.0, 10.0,
            "Experience gained per level over the base drop");

    // ---------------------------------------------------------------- [visuals]

    public static final ConfigOption SHOW_LEVEL_LABEL = bool("visuals", "showLevelLabel", true,
            "Show the level label above each mob");
    public static final ConfigOption SHOW_LEVEL_UP_MESSAGE = bool("visuals", "showLevelUpMessage", true,
            "Announce in chat when a species reaches a new level");
    public static final ConfigOption LEVEL_UP_MESSAGE_RADIUS =
            integer("visuals", "levelUpMessageRadius", -1, -1, 10000,
                    "Radius in blocks for the announcement. -1 = every player on the server");

    /** Every option, in file order. Backends iterate this to build their storage. */
    public static final List<ConfigOption> ALL = List.of(
            ENABLED, KILLS_PER_LEVEL, MAX_LEVEL, EXCLUDED_MOBS,
            HP_MULTIPLIER, DMG_MULTIPLIER, SPEED_MULTIPLIER, XP_MULTIPLIER,
            SHOW_LEVEL_LABEL, SHOW_LEVEL_UP_MESSAGE, LEVEL_UP_MESSAGE_RADIUS);

    /**
     * How a backend hands values back. Implementations return the stored value; clamping to the
     * declared range is done here so a hand-edited file behaves the same on both loaders.
     */
    public interface Source {
        boolean bool(ConfigOption option);

        int integer(ConfigOption option);

        double number(ConfigOption option);

        Set<String> strings(ConfigOption option);
    }

    /** Assembles a settings record from a backend. The one place field order is decided. */
    public static HordeSettings read(Source src) {
        return new HordeSettings(
                src.bool(ENABLED),
                (int) clamp(src.integer(KILLS_PER_LEVEL), KILLS_PER_LEVEL),
                (int) clamp(src.integer(MAX_LEVEL), MAX_LEVEL),
                // Copied rather than passed through: the settings record is handed to every
                // handler, so a caller mutating this set would corrupt the shared snapshot.
                Set.copyOf(src.strings(EXCLUDED_MOBS)),
                clamp(src.number(HP_MULTIPLIER), HP_MULTIPLIER),
                clamp(src.number(DMG_MULTIPLIER), DMG_MULTIPLIER),
                clamp(src.number(SPEED_MULTIPLIER), SPEED_MULTIPLIER),
                clamp(src.number(XP_MULTIPLIER), XP_MULTIPLIER),
                src.bool(SHOW_LEVEL_LABEL),
                src.bool(SHOW_LEVEL_UP_MESSAGE),
                (int) clamp(src.integer(LEVEL_UP_MESSAGE_RADIUS), LEVEL_UP_MESSAGE_RADIUS));
    }

    /** Settings built purely from the declared defaults — used before any file is read. */
    public static HordeSettings defaults() {
        return read(DEFAULTS);
    }

    private static final Source DEFAULTS = new Source() {
        @Override
        public boolean bool(ConfigOption o) {
            return (Boolean) o.defaultValue;
        }

        @Override
        public int integer(ConfigOption o) {
            return (Integer) o.defaultValue;
        }

        @Override
        public double number(ConfigOption o) {
            return (Double) o.defaultValue;
        }

        @Override
        public Set<String> strings(ConfigOption o) {
            return new LinkedHashSet<>(o.defaultList());
        }
    };

    private static double clamp(double value, ConfigOption o) {
        if (value < o.min) return o.min;
        if (value > o.max) return o.max;
        return value;
    }

    // ---------------------------------------------------------------- instance

    public final String section;
    public final String key;
    public final Kind kind;
    public final Object defaultValue;
    public final double min;
    public final double max;
    public final String comment;
    /** Sample entry a list option shows in the generated file, so the format is obvious. */
    public final String listExample;

    private ConfigOption(String section, String key, Kind kind, Object defaultValue,
                         double min, double max, String comment, String listExample) {
        this.section = section;
        this.key = key;
        this.kind = kind;
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.comment = comment;
        this.listExample = listExample;
    }

    /** {@code general.enabled} — the flat path used in log messages and command feedback. */
    public String path() {
        return section + "." + key;
    }

    /** The declared default of a list option, as a fresh mutable copy. */
    @SuppressWarnings("unchecked")
    public List<String> defaultList() {
        return kind == Kind.STRING_LIST
                ? new ArrayList<>((List<String>) defaultValue)
                : new ArrayList<>();
    }

    private static ConfigOption bool(String section, String key, boolean def, String comment) {
        return new ConfigOption(section, key, Kind.BOOL, def, 0, 0, comment, null);
    }

    private static ConfigOption integer(String section, String key, int def, int min, int max, String comment) {
        return new ConfigOption(section, key, Kind.INT, def, min, max, comment, null);
    }

    private static ConfigOption number(String section, String key, double def, double min, double max, String comment) {
        return new ConfigOption(section, key, Kind.DOUBLE, def, min, max, comment, null);
    }

    private static ConfigOption stringList(String section, String key, String comment,
                                           String example, String... defaults) {
        return new ConfigOption(section, key, Kind.STRING_LIST, List.of(defaults), 0, 0, comment, example);
    }
}
