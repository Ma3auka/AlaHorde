package com.ma3auka.alahorde.fabric;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.command.AlaHordeCommand;
import com.ma3auka.alahorde.core.HordeConfig;
import com.ma3auka.alahorde.horde.HordeRules;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Fabric entry point — the mirror image of the NeoForge one.
 *
 * <p>Fabric API covers the spawn and death hooks, so those are ordinary callbacks here. The two it
 * does not cover — the experience a mob drops, and whether a name plate is drawn — live in
 * {@code fabric/mixin} and call the same shared rules.
 */
public final class AlaHordeFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();
        AlaHorde.init(
                new FabricConfigBackend(loader.getConfigDir().resolve(AlaHorde.MODID + ".json")),
                new FabricLevelStamp(),
                readVersion(loader));

        ServerEntityEvents.ENTITY_LOAD.register((entity, level) ->
                HordeRules.onEntityJoin(entity, level));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) ->
                HordeRules.onDeath(entity, source.getEntity()));

        ServerLifecycleEvents.SERVER_STARTING.register(server -> HordeConfig.reload());

        // Datapack reload is Fabric's moment to re-read the config file, matching NeoForge's config
        // reload event, so editing the file and running /reload takes effect on both loaders.
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) ->
                HordeConfig.reload());

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                AlaHordeCommand.register(dispatcher));
    }

    private static String readVersion(FabricLoader loader) {
        return loader.getModContainer(AlaHorde.MODID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("?");
    }
}
