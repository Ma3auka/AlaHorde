package com.ma3auka.alahorde.data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ma3auka.alahorde.AlaHorde;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Per-world persistent kill counter, attached to the overworld's data storage so it
 * survives restarts. Single source of truth for "how many of species X have been killed".
 *
 * Persisted via {@link #CODEC} + {@link #TYPE} — codec-based SavedDataType is the
 * NeoForge 26.1 way (the old CompoundTag save/load pair was removed in this version).
 */
public class HordeWorldData extends SavedData {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(AlaHorde.MODID, "progress");

    /**
     * Disk format: a list of (species, kills, level) entries.
     * We do not codec-encode the Map directly because Identifier→MobProgress maps are
     * fiddly with codecs; a list-of-records is round-trip safe and human-readable in NBT.
     */
    private record Entry(Identifier species, int kills, int level) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("species").forGetter(Entry::species),
                Codec.INT.optionalFieldOf("kills", 0).forGetter(Entry::kills),
                Codec.INT.optionalFieldOf("level", 1).forGetter(Entry::level)
        ).apply(i, Entry::new));
    }

    public static final Codec<HordeWorldData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Entry.CODEC.listOf().optionalFieldOf("entries", List.of())
                    .forGetter(HordeWorldData::toEntries)
    ).apply(i, HordeWorldData::fromEntries));

    // MC 26.2 added a fourth argument: the data-fixer type. LEVEL is the right bucket for
    // per-world save data, and the constructor no longer compiles without it.
    public static final SavedDataType<HordeWorldData> TYPE =
            new SavedDataType<>(ID, HordeWorldData::new, CODEC, DataFixTypes.LEVEL);

    private final Map<Identifier, MobProgress> progress = new HashMap<>();

    public HordeWorldData() {}

    private static HordeWorldData fromEntries(List<Entry> entries) {
        HordeWorldData data = new HordeWorldData();
        for (Entry e : entries) {
            data.progress.put(e.species(), new MobProgress(e.kills(), e.level()));
        }
        return data;
    }

    private List<Entry> toEntries() {
        return progress.entrySet().stream()
                .map(e -> new Entry(e.getKey(), e.getValue().killCount(), e.getValue().currentLevel()))
                .toList();
    }

    public Map<Identifier, MobProgress> all() {
        return progress;
    }

    /**
     * Read-only lookup. Returns null if no kills tracked yet for this species.
     * Use this in hot paths (mob spawn) to avoid polluting the SavedData with
     * zero-kill entries for every monster that ever spawns.
     */
    public MobProgress get(Identifier mobType) {
        return progress.get(mobType);
    }

    /**
     * Get-or-create. Marks dirty when creating. Use only when you actually need
     * to mutate the entry (e.g. on kill).
     */
    public MobProgress getOrCreate(Identifier mobType) {
        MobProgress p = progress.get(mobType);
        if (p == null) {
            p = new MobProgress();
            progress.put(mobType, p);
            setDirty();
        }
        return p;
    }

    public void reset(Identifier mobType) {
        if (progress.remove(mobType) != null) setDirty();
    }

    public void resetAll() {
        if (!progress.isEmpty()) {
            progress.clear();
            setDirty();
        }
    }

    public static HordeWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
}
