package com.ma3auka.alahorde.neoforge;

import java.util.function.Supplier;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.core.LevelStamp;
import com.mojang.serialization.Codec;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-entity level storage on NeoForge, backed by an attachment type.
 *
 * <p>Chosen over {@code entity.getPersistentData()} because it is type-safe, namespaced against
 * other mods, serialized by a codec so it survives chunk save and world reload on its own, and has
 * a built-in default so a mob that predates the mod reads as 0 rather than throwing.
 *
 * <p>The {@code .sync(...)} line is what lets the client tell our mobs apart: without it the label
 * occlusion code would have to guess from the display name, which breaks the moment a player uses
 * a name tag.
 */
public final class NeoForgeLevelStamp implements LevelStamp {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AlaHorde.MODID);

    public static final Supplier<AttachmentType<Integer>> SPAWNED_LEVEL =
            ATTACHMENTS.register("spawned_level",
                    () -> AttachmentType.builder(() -> 0)
                            .serialize(Codec.INT.fieldOf("v"))
                            .sync(ByteBufCodecs.VAR_INT)
                            .build());

    @Override
    public int get(Entity entity) {
        return entity.getData(SPAWNED_LEVEL.get());
    }

    @Override
    public void set(Entity entity, int level) {
        entity.setData(SPAWNED_LEVEL.get(), level);
    }
}
