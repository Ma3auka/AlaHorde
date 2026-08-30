package com.ma3auka.alahorde.fabric;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.core.LevelStamp;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/**
 * Per-entity level storage on Fabric, backed by the Data Attachment API.
 *
 * <p>The direct counterpart of the NeoForge attachment, with the same three properties the mod
 * relies on: a default of 0 for mobs that predate the mod, persistence across chunk and world
 * reloads, and synchronisation to clients so the label-occlusion code can recognise our mobs.
 *
 * <p>{@code syncWith(..., all())} rather than {@code targetOnly()}: the value is read while
 * rendering <em>other</em> entities, so every client that can see the mob needs it, not just the
 * mob itself.
 */
public final class FabricLevelStamp implements LevelStamp {

    public static final AttachmentType<Integer> SPAWNED_LEVEL =
            AttachmentRegistry.<Integer>builder()
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
                    .buildAndRegister(Identifier.fromNamespaceAndPath(AlaHorde.MODID, "spawned_level"));

    @Override
    public int get(Entity entity) {
        Integer value = entity.getAttached(SPAWNED_LEVEL);
        return value == null ? 0 : value;
    }

    @Override
    public void set(Entity entity, int level) {
        entity.setAttached(SPAWNED_LEVEL, level);
    }
}
