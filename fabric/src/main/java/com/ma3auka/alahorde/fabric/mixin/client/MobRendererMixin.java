package com.ma3auka.alahorde.fabric.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.ma3auka.alahorde.horde.HordeRules;
import com.ma3auka.alahorde.util.LabelOcclusion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Mob;

/**
 * Fabric's stand-in for NeoForge's {@code RenderNameTagEvent.CanRender}: hides a level label when a
 * wall stands between the camera and the mob.
 *
 * <p>Without it the label would be drawn through terrain, which hands the player a free X-ray —
 * floating text marking every hostile mob behind the stone. That is a gameplay difference, not a
 * cosmetic one, so the Fabric build cannot ship without it.
 *
 * <p>Injected into {@link MobRenderer} rather than {@code EntityRenderer}: {@code MobRenderer}
 * overrides {@code shouldShowName} for exactly the entities this mod labels, and an injection into
 * the base class would be bypassed by that override.
 *
 * <p>Only mobs carrying our level stamp are affected — a villager wearing a name tag stays vanilla's
 * business. The check runs after the vanilla answer, so a label vanilla already decided to hide is
 * left alone rather than being re-evaluated.
 */
@Mixin(MobRenderer.class)
public abstract class MobRendererMixin {

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Mob;D)Z",
            at = @At("RETURN"), cancellable = true)
    private void alahorde$hideOccludedLabel(Mob mob, double distanceSquared,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;          // vanilla is already hiding it
        if (!HordeRules.isLevelled(mob)) return;     // not one of ours

        if (LabelOcclusion.isOccluded(mob, Minecraft.getInstance().gameRenderer.mainCamera().position())) {
            cir.setReturnValue(false);
        }
    }
}
