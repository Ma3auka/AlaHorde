package com.ma3auka.alahorde.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.ma3auka.alahorde.horde.HordeRules;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Fabric's stand-in for NeoForge's {@code LivingExperienceDropEvent}.
 *
 * <p>Fabric API has no event for the experience a mob drops, so the multiplier is applied by
 * rewriting the return value of the vanilla method that computes it. NeoForge fires its event
 * around the same value, which is what keeps the two loaders paying out the same amount.
 *
 * <p>Injected at RETURN rather than HEAD on purpose: the mod scales whatever the game decided to
 * award, including any other mod's adjustment, instead of replacing that decision.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityExperienceMixin {

    @Inject(method = "getExperienceReward", at = @At("RETURN"), cancellable = true)
    private void alahorde$scaleExperience(ServerLevel level, Entity killer,
                                          CallbackInfoReturnable<Integer> cir) {
        int original = cir.getReturnValue();
        int scaled = HordeRules.experienceFor((LivingEntity) (Object) this, original);
        if (scaled != original) {
            cir.setReturnValue(scaled);
        }
    }
}
