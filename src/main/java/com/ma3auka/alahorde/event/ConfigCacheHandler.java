package com.ma3auka.alahorde.event;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.util.HordeConfigCache;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * Refreshes {@link HordeConfigCache} whenever the underlying ModConfigSpec is loaded
 * or reloaded. Pattern lifted from AlaAggro's CacheLifecycleHandler.
 */
public final class ConfigCacheHandler {
    private ConfigCacheHandler() {}

    public static void onConfigLoaded(ModConfigEvent.Loading event) {
        HordeConfigCache.rebuild();
    }

    public static void onConfigReloaded(ModConfigEvent.Reloading event) {
        AlaHorde.LOGGER.info("AlaHorde config reloaded — refreshing cache");
        HordeConfigCache.rebuild();
    }

    public static void onServerStarting(ServerStartingEvent event) {
        HordeConfigCache.rebuild();
    }
}
