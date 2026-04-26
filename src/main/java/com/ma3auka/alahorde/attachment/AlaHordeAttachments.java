package com.ma3auka.alahorde.attachment;

import java.util.function.Supplier;

import com.ma3auka.alahorde.AlaHorde;
import com.mojang.serialization.Codec;

import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-entity persistent data: the global level a mob was spawned at.
 *
 * Why an attachment instead of {@code entity.getPersistentData()}:
 *   - Type-safe (Integer, not "fish a string out of CompoundTag and hope")
 *   - Namespaced — no key collision with other mods
 *   - Codec-serialized → survives chunk save/load and world reload automatically
 *   - Default value built in (0) → never NPE on legacy mobs spawned before the mod was added
 *
 * Read in KillTracker (to award XP based on the level the mob was at when spawned, not
 * the global level at time of death — which may have ticked up between spawn and kill).
 */
public final class AlaHordeAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AlaHorde.MODID);

    public static final Supplier<AttachmentType<Integer>> SPAWNED_LEVEL =
            ATTACHMENTS.register("spawned_level",
                    () -> AttachmentType.builder(() -> 0)
                            .serialize(Codec.INT.fieldOf("v"))
                            // Sync to client so the client-side line-of-sight handler
                            // can identify "our" mobs (level > 0) without parsing customName.
                            .sync(ByteBufCodecs.VAR_INT)
                            .build());

    private AlaHordeAttachments() {}
}
