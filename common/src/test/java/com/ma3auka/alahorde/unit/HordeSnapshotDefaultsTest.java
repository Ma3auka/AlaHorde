package com.ma3auka.alahorde.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ma3auka.alahorde.core.HordeSettings;

import org.junit.jupiter.api.Test;

/**
 * Why this matters:
 *   The mod runs on {@link HordeSettings#defaults()} before any config file has been read — while
 *   the main menu is up, and during early init on both loaders. If those defaults drift from what
 *   the config declares, behaviour differs between "before first world load" and "after", which is
 *   almost impossible to reproduce on a developer machine because by the time you alt-tab back the
 *   file is always loaded.
 *
 *   Since 1.1.0 there is a second reason, specific to shipping on two loaders: these defaults are
 *   now the ONLY thing both loaders share before their very different config backends take over.
 *   A NeoForge spec value and a Fabric JSON value can each be wrong on their own; a wrong default
 *   is wrong on both at once, silently.
 */
class HordeSnapshotDefaultsTest {

    @Test
    void defaults_matchTheDocumentedConfiguration() {
        HordeSettings d = HordeSettings.defaults();

        // [general]
        assertTrue(d.enabled(), "master toggle defaults ON; off-by-default would break new installs quietly");
        assertEquals(25, d.killsPerLevel());
        assertEquals(20, d.maxLevel());
        assertTrue(d.excludedMobs().isEmpty(), "no mob is excluded out of the box");

        // [scaling]
        assertEquals(0.10, d.hpMultiplier(), 1e-9);
        assertEquals(0.08, d.dmgMultiplier(), 1e-9);
        assertEquals(0.05, d.speedMultiplier(), 1e-9);
        assertEquals(0.10, d.xpMultiplier(), 1e-9);

        // [visuals]
        assertTrue(d.showLevelLabel());
        assertTrue(d.showLevelUpMessage());
        assertEquals(-1, d.levelUpMessageRadius(), "-1 means the announcement reaches the whole server");
    }

    @Test
    void excludedMobs_cannotBeMutatedByACaller() {
        // The settings record is handed to every handler on both loaders. If this set were
        // mutable, one caller adding an entry would silently change the rules for everyone until
        // the next reload — and nothing would point at the culprit.
        HordeSettings d = HordeSettings.defaults();
        assertThrows(UnsupportedOperationException.class, () -> d.excludedMobs().add("minecraft:zombie"));
    }
}
