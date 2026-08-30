package com.ma3auka.alahorde.core;

import java.util.Set;

/**
 * An immutable snapshot of the config, rebuilt once per reload.
 *
 * <p>Every handler reads this record instead of asking the loader's config machinery. That matters
 * more here than in most mods: the spawn, death and experience hooks fire dozens of times a second
 * on a populated server, and each one would otherwise pay for a config lookup.
 *
 * @param enabled              master switch; false leaves the game completely untouched
 * @param killsPerLevel        kills needed to advance one species a level
 * @param maxLevel             highest reachable level
 * @param excludedMobs         entity ids left out of the system
 * @param hpMultiplier         health gained per level over base
 * @param dmgMultiplier        attack damage gained per level over base
 * @param speedMultiplier      movement speed gained per level over base
 * @param xpMultiplier         experience gained per level over base
 * @param showLevelLabel       show the level label above mobs
 * @param showLevelUpMessage   announce level-ups in chat
 * @param levelUpMessageRadius announcement radius in blocks; -1 = whole server
 */
public record HordeSettings(
        boolean enabled,
        int killsPerLevel,
        int maxLevel,
        Set<String> excludedMobs,
        double hpMultiplier,
        double dmgMultiplier,
        double speedMultiplier,
        double xpMultiplier,
        boolean showLevelLabel,
        boolean showLevelUpMessage,
        int levelUpMessageRadius) {

    /** The values the mod runs on before any config file has been read. */
    public static HordeSettings defaults() {
        return ConfigOption.defaults();
    }
}
