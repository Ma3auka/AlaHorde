package com.ma3auka.alahorde.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Decides whether a mob's level label should be hidden because a wall is in the way.
 *
 * <p>Why this exists at all: vanilla draws a name plate through terrain. A label the mod puts on
 * every hostile mob would therefore hand the player a free X-ray — floating text marking exactly
 * where the mobs are behind the stone. Hiding an occluded label removes that, and does it in shared
 * code so both loaders behave the same.
 *
 * <p>The raycast uses {@code COLLIDER} rather than {@code VISUAL}, so glass and leaves do not hide
 * a label: those are things a player can see through, and a label vanishing behind a glass pane
 * would read as a bug rather than as a rule.
 */
public final class LabelOcclusion {

    private LabelOcclusion() {}

    /**
     * @param entity   the mob whose label is being considered
     * @param cameraAt where the camera currently is
     * @return true when a solid block sits between the camera and the mob's head
     */
    public static boolean isOccluded(Entity entity, Vec3 cameraAt) {
        // Aim at the head: that is where the label is drawn, and a mob standing behind a
        // waist-high wall should still show its label.
        Vec3 target = entity.getEyePosition();
        BlockHitResult hit = entity.level().clip(new ClipContext(
                cameraAt, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        return hit.getType() == HitResult.Type.BLOCK;
    }
}
