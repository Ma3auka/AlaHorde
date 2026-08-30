package com.ma3auka.alahorde.neoforge;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.horde.HordeRules;
import com.ma3auka.alahorde.util.LabelOcclusion;

import net.minecraft.client.Minecraft;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only NeoForge entry point: the Settings button in the mod list, and the rule that hides a
 * level label behind a wall.
 *
 * <p>Without the explicit {@link IConfigScreenFactory} registration the Settings button stays greyed
 * out even though the config spec is registered correctly — NeoForge requires the extension point.
 */
@Mod(value = AlaHorde.MODID, dist = Dist.CLIENT)
public final class AlaHordeNeoForgeClient {

    public AlaHordeNeoForgeClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    /** Hides the label when the camera has no clear line of sight — see {@link LabelOcclusion}. */
    @EventBusSubscriber(modid = AlaHorde.MODID, value = Dist.CLIENT)
    public static final class Occlusion {

        private Occlusion() {}

        @SubscribeEvent
        public static void onCanRenderNameTag(RenderNameTagEvent.CanRender event) {
            Entity entity = event.getEntity();
            // Only gate our own mobs; a villager wearing a name tag is vanilla's business.
            if (!HordeRules.isLevelled(entity)) return;

            if (LabelOcclusion.isOccluded(entity, Minecraft.getInstance().gameRenderer.mainCamera().position())) {
                event.setCanRender(TriState.FALSE);
            }
        }
    }
}
