package com.ma3auka.alahorde;

import org.slf4j.Logger;

import com.ma3auka.alahorde.core.HordeConfig;
import com.ma3auka.alahorde.core.LevelStamp;
import com.mojang.logging.LogUtils;

/**
 * Shared entry point. Each loader supplies the two things it alone can provide — config storage and
 * per-entity level storage — and everything past this line is common code.
 */
public final class AlaHorde {

    public static final String MODID = "alahorde";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static volatile String version = "?";

    private AlaHorde() {}

    /**
     * @param backend    loader-specific config storage
     * @param stamp      loader-specific per-entity level storage
     * @param modVersion version string as the loader reports it, for the startup line
     */
    public static void init(HordeConfig.Backend backend, LevelStamp stamp, String modVersion) {
        version = modVersion;
        LevelStamp.bind(stamp);
        HordeConfig.bind(backend);
        LOGGER.info("Ala Horde {} initialised", modVersion);
    }

    public static String version() {
        return version;
    }
}
