package com.ma3auka.alahorde.unit;

import com.ma3auka.alahorde.util.HordeConfigCache;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Why this matters:
 *   The cache returns Snapshot.defaults() before the ModConfigSpec is loaded
 *   (e.g. while the main menu is showing, or during early init). If those
 *   defaults silently drift from the values in AlaHordeConfig, behavior would
 *   diverge between "before first server start" and "after first server start"
 *   — a class of bug almost impossible to repro on a developer's machine because
 *   the spec is always loaded by the time you alt-tab back.
 *
 *   Pin the defaults here so any change to AlaHordeConfig must also update both
 *   the spec defineInRange()/define() defaults AND Snapshot.defaults() in lockstep.
 */
class HordeSnapshotDefaultsTest {

    @Test
    void defaults_matchPrdSection4() {
        HordeConfigCache.Snapshot d = HordeConfigCache.Snapshot.defaults();

        // [general]
        assertTrue(d.enabled(),                   "Master toggle defaults ON; off-by-default would silently break new installs");
        assertEquals(25, d.killsPerLevel(),       "PRD §4: killsPerLevel = 25");
        assertEquals(20, d.maxLevel(),            "PRD §4: maxLevel = 20");
        assertTrue(d.excludedMobs().isEmpty(),    "PRD §4: excludedMobs = []");

        // [scaling]
        assertEquals(0.10, d.hpMultiplierPerLevel(),    1e-9, "PRD §4: hpMultiplierPerLevel = 0.10");
        assertEquals(0.08, d.dmgMultiplierPerLevel(),   1e-9, "PRD §4: dmgMultiplierPerLevel = 0.08");
        assertEquals(0.05, d.speedMultiplierPerLevel(), 1e-9, "PRD §4: speedMultiplierPerLevel = 0.05");
        assertEquals(0.10, d.xpMultiplierPerLevel(),    1e-9, "PRD §4: xpMultiplierPerLevel = 0.10");

        // [visuals]
        assertTrue(d.showLevelLabel(),     "PRD §4: showLevelLabel = true");
        assertTrue(d.showLevelUpMessage(), "PRD §4: showLevelUpMessage = true");
        assertEquals(-1, d.levelUpMessageRadius(), "PRD §4: levelUpMessageRadius = -1 (server-wide)");
    }

    @Test
    void excludedMobs_isUnmodifiableEnoughThatCallersCantBreakIt() {
        // Snapshot.excludedMobs() returns Set.of() in defaults — Set.of() is immutable
        // (UnsupportedOperationException on add). Pin so a future refactor to e.g.
        // `new HashSet<>()` doesn't accidentally hand out a mutable view.
        HordeConfigCache.Snapshot d = HordeConfigCache.Snapshot.defaults();
        try {
            d.excludedMobs().add("minecraft:zombie");
            throw new AssertionError("excludedMobs should be unmodifiable, but add() succeeded");
        } catch (UnsupportedOperationException expected) {
            // good
        }
    }
}
