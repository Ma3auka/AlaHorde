package com.ma3auka.alahorde.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-species kill counter and current level. Held inside {@link HordeWorldData}.
 *
 * Mutable shell — incremented in place by {@link com.ma3auka.alahorde.event.KillTracker}.
 * Codec-serialized via {@link #CODEC} for SavedData persistence.
 */
public final class MobProgress {
    public static final Codec<MobProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("kills", 0).forGetter(MobProgress::killCount),
            Codec.INT.optionalFieldOf("level", 1).forGetter(MobProgress::currentLevel)
    ).apply(i, MobProgress::new));

    private int killCount;
    private int currentLevel;

    public MobProgress() {
        this(0, 1);
    }

    public MobProgress(int killCount, int currentLevel) {
        this.killCount = killCount;
        this.currentLevel = currentLevel;
    }

    public int killCount()    { return killCount; }
    public int currentLevel() { return currentLevel; }

    public void setKillCount(int v)    { this.killCount = v; }
    public void setCurrentLevel(int v) { this.currentLevel = v; }
}
