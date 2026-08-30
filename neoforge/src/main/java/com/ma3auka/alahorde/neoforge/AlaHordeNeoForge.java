package com.ma3auka.alahorde.neoforge;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.command.AlaHordeCommand;
import com.ma3auka.alahorde.core.HordeConfig;
import com.ma3auka.alahorde.horde.HordeRules;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * NeoForge entry point. It supplies the two loader-specific pieces — config storage and the
 * attachment that holds each mob's level — and translates NeoForge's events into calls on
 * {@link HordeRules}. The behaviour itself lives in common/.
 *
 * <p>NeoForge has a first-class event for every hook this mod needs, so nothing here uses a mixin.
 * Fabric has no event for experience drops or for name-plate visibility and reaches the same shared
 * methods through mixins instead.
 */
@Mod(AlaHorde.MODID)
public final class AlaHordeNeoForge {

    public AlaHordeNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, NeoForgeConfigBackend.SPEC);
        // The attachment must be registered on the mod bus before anything reads it.
        NeoForgeLevelStamp.ATTACHMENTS.register(modEventBus);
        AlaHorde.init(new NeoForgeConfigBackend(), new NeoForgeLevelStamp(), readVersion());

        modEventBus.addListener((ModConfigEvent.Loading event) -> HordeConfig.reload());
        modEventBus.addListener((ModConfigEvent.Reloading event) -> HordeConfig.reload());

        IEventBus gameBus = NeoForge.EVENT_BUS;
        gameBus.addListener((EntityJoinLevelEvent event) ->
                HordeRules.onEntityJoin(event.getEntity(), event.getLevel()));
        gameBus.addListener((LivingDeathEvent event) ->
                HordeRules.onDeath(event.getEntity(), event.getSource().getEntity()));
        gameBus.addListener(AlaHordeNeoForge::onExperienceDrop);
        gameBus.addListener((ServerStartingEvent event) -> HordeConfig.reload());
        gameBus.addListener((RegisterCommandsEvent event) ->
                AlaHordeCommand.register(event.getDispatcher()));
    }

    private static void onExperienceDrop(LivingExperienceDropEvent event) {
        int scaled = HordeRules.experienceFor(event.getEntity(), event.getDroppedExperience());
        if (scaled != event.getDroppedExperience()) {
            event.setDroppedExperience(scaled);
        }
    }

    private static String readVersion() {
        return ModList.get().getModContainerById(AlaHorde.MODID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("?");
    }
}
