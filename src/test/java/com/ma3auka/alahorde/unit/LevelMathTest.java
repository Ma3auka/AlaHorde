package com.ma3auka.alahorde.unit;

import com.ma3auka.alahorde.util.LevelMath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Why this matters:
 *   The kill-counter → level mapping is the load-bearing math behind every gameplay
 *   decision in this mod. A silent off-by-one (e.g. boundary at exactly killsPerLevel
 *   landing on the wrong tier) would mean players hit Lv.2 a kill earlier or later
 *   than the README promises — invisible in playtesting but a real CurseForge complaint.
 *   Boundary values, the cap, and zero-input safety are all pinned here.
 */
class LevelMathTest {

    @ParameterizedTest(name = "{0} kills @ kpl={1} max={2} → Lv.{3}")
    @CsvSource({
            // kills, killsPerLevel, maxLevel, expectedLevel
            "0,    25, 20,  1",   // fresh world
            "1,    25, 20,  1",   // 1 kill, still Lv.1
            "24,   25, 20,  1",   // last kill before threshold
            "25,   25, 20,  2",   // exactly at threshold → tick up
            "49,   25, 20,  2",
            "50,   25, 20,  3",
            "474,  25, 20, 19",   // one kill before max
            "475,  25, 20, 20",   // exactly at max
            "999,  25, 20, 20",   // capped
            "9999, 25, 20, 20",   // capped hard
            "100,  10, 20, 11",
            "0,     1,  5,  1",   // pathological kpl=1 still safe
            "5,     1,  5,  5",   // and caps correctly
    })
    void levelForKills_boundaries(int kills, int kpl, int max, int expected) {
        assertEquals(expected, LevelMath.levelForKills(kills, kpl, max));
    }

    @Test
    void negativeKillsClampedToZero() {
        assertEquals(1, LevelMath.levelForKills(-5, 25, 20));
    }

    @Test
    void zeroOrNegativeKillsPerLevelClampedToOne() {
        // No divide-by-zero; treat as "every kill is a level"
        assertEquals(11, LevelMath.levelForKills(10, 0, 20));
        assertEquals(11, LevelMath.levelForKills(10, -1, 20));
    }

    @Test
    void zeroOrNegativeMaxLevelClampedToOne() {
        assertEquals(1, LevelMath.levelForKills(1000, 25, 0));
        assertEquals(1, LevelMath.levelForKills(1000, 25, -5));
    }

    @ParameterizedTest(name = "kills {0}→{1} @ kpl={2} max={3} → levelUp={4}")
    @CsvSource({
            // before, after, kpl, max, expected
            "24, 25, 25, 20, true",   // boundary crossed
            "25, 26, 25, 20, false",  // mid-level
            "49, 50, 25, 20, true",   // boundary crossed
            "474, 475, 25, 20, true", // last possible level-up to MAX
            "475, 476, 25, 20, false",// already at MAX, no further level-ups
            "999, 1000, 25, 20, false",// well past MAX
    })
    void isLevelUp_boundaries(int before, int after, int kpl, int max, boolean expected) {
        assertEquals(expected, LevelMath.isLevelUp(before, after, kpl, max));
    }

    @Test
    void isLevelUp_doesNotFireWhenStaticInLevel() {
        for (int k = 26; k < 49; k++) {
            assertFalse(LevelMath.isLevelUp(k, k + 1, 25, 20),
                    "should not level up between kills " + k + " and " + (k + 1));
        }
    }

    @Test
    void isLevelUp_firesExactlyOncePerThreshold() {
        int kpl = 25, max = 20;
        int total = 0;
        int levelUps = 0;
        for (int kill = 1; kill <= 1000; kill++) {
            int before = total;
            total = kill;
            if (LevelMath.isLevelUp(before, total, kpl, max)) levelUps++;
        }
        assertEquals(19, levelUps,
                "max=20 means we expect 19 level-ups (Lv.1→Lv.20), regardless of how many extra kills happen at MAX");
    }

    @Test
    void killsToNextLevel_mathChecks() {
        assertEquals(25, LevelMath.killsToNextLevel(0, 25, 20));   // need 25 to leave Lv.1
        assertEquals(1,  LevelMath.killsToNextLevel(24, 25, 20));  // 1 more for Lv.2
        assertEquals(25, LevelMath.killsToNextLevel(25, 25, 20));  // just hit Lv.2; 25 more to Lv.3
        assertEquals(0,  LevelMath.killsToNextLevel(475, 25, 20)); // at MAX → 0
        assertEquals(0,  LevelMath.killsToNextLevel(9999, 25, 20));// well past MAX → 0
    }
}
