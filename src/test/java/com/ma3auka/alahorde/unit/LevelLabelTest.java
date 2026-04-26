package com.ma3auka.alahorde.unit;

import com.ma3auka.alahorde.util.LevelLabel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Why this matters:
 *   Color tiers are a visible PRD requirement (§3.1) — "Lv.6–10 yellow", etc.
 *   A regression that made every level the same color would be a player-facing
 *   downgrade and silently slip through compilation. Pinning thresholds catches
 *   any accidental "<= 6" → "< 6" or "<= 10" → "< 10" edit.
 */
class LevelLabelTest {

    @ParameterizedTest(name = "Lv.{0} → 0x{1}")
    @CsvSource({
            "1,  AAAAAA",
            "2,  FFFFFF",
            "5,  FFFFFF",
            "6,  FFFF55",
            "10, FFFF55",
            "11, FFAA00",
            "15, FFAA00",
            "16, FF5555",
            "20, FF5555",
            "100,FF5555"  // beyond cap still red
    })
    void colorForLevel_matchesPrdTiers(int level, String expectedHex) {
        int expected = Integer.parseInt(expectedHex, 16);
        assertEquals(expected, LevelLabel.colorForLevel(level),
                "level " + level + " should be 0x" + expectedHex);
    }

    @Test
    void colorForLevel_zeroOrNegativeFallsToLv1Color() {
        // Defensive: a stale or zero attachment should still render readably,
        // not as 0x000000 (invisible black).
        assertEquals(LevelLabel.COLOR_LV1, LevelLabel.colorForLevel(0));
        assertEquals(LevelLabel.COLOR_LV1, LevelLabel.colorForLevel(-1));
    }

    @Test
    void format_isStableAcrossLevels() {
        assertEquals("Lv.1", LevelLabel.format(1));
        assertEquals("Lv.20", LevelLabel.format(20));
        assertEquals("Lv.999", LevelLabel.format(999));
    }
}
