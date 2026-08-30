package com.ma3auka.alahorde.core;

/**
 * Live settings, shared by every handler and by the {@code /alahorde} command.
 *
 * <p>The loader supplies a {@link Backend} at startup; from then on the mod neither knows nor cares
 * whether the values came from a NeoForge {@code ModConfigSpec} or a Fabric JSON file.
 */
public final class HordeConfig {

    /** Storage, implemented once per loader. */
    public interface Backend {
        /** Reads current values. Called on bind, on reload, and after every {@link #set}. */
        HordeSettings load();

        /** Updates one value in memory. */
        void set(ConfigOption option, Object value);

        /** Flushes in-memory values to disk, so an in-game change survives a restart. */
        void save();
    }

    private static volatile HordeSettings current = HordeSettings.defaults();
    private static volatile Backend backend;

    private HordeConfig() {}

    /** Called once per loader during mod construction. */
    public static void bind(Backend newBackend) {
        backend = newBackend;
        reload();
    }

    public static HordeSettings get() {
        return current;
    }

    /** Re-reads values from the backend. */
    public static void reload() {
        Backend b = backend;
        HordeSettings loaded = b == null ? HordeSettings.defaults() : b.load();
        current = loaded == null ? HordeSettings.defaults() : loaded;
    }

    /**
     * Changes one option, writes it to disk and refreshes the live values — the path used by
     * {@code /alahorde}. Persisting here rather than in the command is what keeps an in-game
     * change from being lost on the next world load.
     */
    public static void set(ConfigOption option, Object value) {
        Backend b = backend;
        if (b == null) return;
        b.set(option, value);
        b.save();
        reload();
    }

    /** Test hook: drop the backend and return to declared defaults. */
    public static void resetForTesting() {
        backend = null;
        current = HordeSettings.defaults();
    }
}
