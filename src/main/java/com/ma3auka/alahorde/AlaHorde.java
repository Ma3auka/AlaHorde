package com.ma3auka.alahorde;

import com.ma3auka.alahorde.attachment.AlaHordeAttachments;
import com.ma3auka.alahorde.config.AlaHordeConfig;
import com.ma3auka.alahorde.event.ConfigCacheHandler;
import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(AlaHorde.MODID)
public class AlaHorde {
    public static final String MODID = "alahorde";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AlaHorde(IEventBus modEventBus, ModContainer modContainer) {
        // 1. Server-side configuration. Loaded only when a server is starting (singleplayer
        //    counts as a server). Hot-path code reads from HordeConfigCache, never from SPEC.
        modContainer.registerConfig(ModConfig.Type.SERVER, AlaHordeConfig.SPEC);

        // 2. AttachmentTypes — must be registered on the mod event bus for NeoForge to
        //    pick up the DeferredRegister.
        AlaHordeAttachments.ATTACHMENTS.register(modEventBus);

        // 3. Config cache lifecycle: rebuild on load, reload, and server start.
        //    ModConfigEvent fires on the mod bus; ServerStartingEvent on the game bus.
        modEventBus.addListener(ConfigCacheHandler::onConfigLoaded);
        modEventBus.addListener(ConfigCacheHandler::onConfigReloaded);
        NeoForge.EVENT_BUS.addListener(ConfigCacheHandler::onServerStarting);

        // 4. Game-bus event handlers (SpawnHandler, KillTracker, XpHandler, AlaHordeCommand)
        //    are auto-registered via @EventBusSubscriber(modid = AlaHorde.MODID).

        LOGGER.info("AlaHorde initialized");
    }
}
