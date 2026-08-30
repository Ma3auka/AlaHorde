package com.ma3auka.alahorde.core;

import net.minecraft.world.entity.Entity;

/**
 * The level a mob was spawned at, stored on the entity itself.
 *
 * <p>This is the one piece of state both loaders keep, and the one place they cannot share an
 * implementation: NeoForge has {@code AttachmentType} on its own registry, Fabric has the Data
 * Attachment API. Both give the same three guarantees the mod actually depends on, which is why a
 * two-method interface is enough to hide the difference:
 *
 * <ul>
 *   <li><b>Persistent</b> — survives chunk unload and world reload, so a mob keeps the level it
 *       spawned at rather than silently resetting.</li>
 *   <li><b>Defaulted to 0</b> — a mob that predates the mod reads as 0 instead of throwing, and
 *       0 is what marks it as "not ours".</li>
 *   <li><b>Synced to the client</b> — the label-occlusion code runs client-side and has to tell
 *       our mobs apart from any other named entity without parsing the display name.</li>
 * </ul>
 *
 * <p>Deliberately not the mob's custom name: the label is cosmetic and can be switched off, while
 * this value decides experience rewards and stops a mob being levelled twice.
 */
public interface LevelStamp {

    /** The level this entity was spawned at, or {@code 0} when it was never stamped. */
    int get(Entity entity);

    /** Records the level this entity spawned at. */
    void set(Entity entity, int level);

    // ------------------------------------------------------------------ holder

    private static LevelStamp missing() {
        throw new IllegalStateException(
                "LevelStamp was read before the loader bound one. Every entry point must call "
                        + "AlaHorde.init(...) before any event handler can run.");
    }

    /** Installed once by the loader during mod construction. */
    final class Holder {
        private static volatile LevelStamp instance;

        private Holder() {}

        static void bind(LevelStamp stamp) {
            instance = stamp;
        }

        static LevelStamp get() {
            LevelStamp stamp = instance;
            return stamp == null ? missing() : stamp;
        }
    }

    /** Called by the loader's entry point. */
    static void bind(LevelStamp stamp) {
        Holder.bind(stamp);
    }

    /** The bound implementation. Throws a clear error rather than a null pointer if unbound. */
    static LevelStamp current() {
        return Holder.get();
    }
}
