package com.ma3auka.alahorde.client;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.attachment.AlaHordeAttachments;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * Client-side: hide the "[Lv.N]" label when the camera's line of sight to the mob is
 * blocked by a solid block. Without this, vanilla nameplate rendering would show the
 * label through walls — effectively a free X-Ray cheat that lets players locate mobs
 * behind walls by tracking floating labels.
 *
 * Filter: only mobs whose synced SPAWNED_LEVEL attachment is &gt; 0 (i.e. our mobs).
 * Other named entities (villagers with name tags, tamed pets, other mods' mobs) are
 * left alone — vanilla decides their nametag visibility.
 *
 * Algorithm: cast a ray from the camera position to the mob's eye position. If the
 * ray hits a block before reaching the mob, the mob is occluded → deny render.
 *
 * Performance: this fires once per visible named entity per frame. Raycasts are
 * cheap (handled by the chunk's BlockGetter); no measurable cost up to a few dozen
 * loaded mobs.
 */
@EventBusSubscriber(modid = AlaHorde.MODID, value = Dist.CLIENT)
public final class LevelLabelOcclusionHandler {
    private LevelLabelOcclusionHandler() {}

    @SubscribeEvent
    public static void onCanRenderNameTag(RenderNameTagEvent.CanRender event) {
        Entity entity = event.getEntity();

        // Only gate OUR mobs. Synced attachment > 0 = stamped by AlaHorde.
        int spawnedLevel = entity.getData(AlaHordeAttachments.SPAWNED_LEVEL.get());
        if (spawnedLevel <= 0) return;

        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Level level = entity.level();

        Vec3 from = camera.position();
        // Aim at the mob's head, not its feet — that's where the label is rendered.
        Vec3 to = entity.getEyePosition();

        // ClipContext.Block.VISUAL would also include leaves, glass etc. as occluders.
        // We use COLLIDER (= solid blocks only) so glass / leaves do NOT hide labels —
        // matches vanilla rendering visibility intuition.
        BlockHitResult hit = level.clip(new ClipContext(
                from, to,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                entity));

        if (hit.getType() == HitResult.Type.BLOCK) {
            // The ray hit a block before reaching the mob — occluded, hide label.
            event.setCanRender(TriState.FALSE);
        }
        // else: clear line of sight, leave the result as default (vanilla decides).
    }
}
