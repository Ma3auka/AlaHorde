package com.ma3auka.alahorde.util;

/**
 * Pure math for the kill-counter → level mapping. No MC imports — kept in its own file
 * so JUnit can load it without crashing on missing net.minecraft.* classes (see
 * _docs/14_TESTING_STRATEGY.md §4).
 *
 * Level scheme (PRD §2.2):
 *   kills 0..(killsPerLevel-1)        → Lv.1
 *   kills killsPerLevel..(2*kpl-1)    → Lv.2
 *   …
 *   kills >= killsPerLevel*(maxLv-1)  → Lv.maxLv (capped, kills keep counting)
 */
public final class LevelMath {
    private LevelMath() {}

    /**
     * Compute the current level for a given kill count.
     *
     * @param kills          total kills of this mob species (>= 0)
     * @param killsPerLevel  threshold for one level up (>= 1)
     * @param maxLevel       cap; level never exceeds this (>= 1)
     * @return level in [1, maxLevel]
     */
    public static int levelForKills(int kills, int killsPerLevel, int maxLevel) {
        if (kills < 0) kills = 0;
        if (killsPerLevel < 1) killsPerLevel = 1;
        if (maxLevel < 1) maxLevel = 1;
        int level = 1 + (kills / killsPerLevel);
        return Math.min(level, maxLevel);
    }

    /**
     * Did this kill cause a level-up? True iff the kill count just crossed a
     * killsPerLevel boundary AND we have not yet reached the cap.
     *
     * @param killsBefore    kill count before incrementing (>= 0)
     * @param killsAfter     kill count after incrementing (== killsBefore + 1 on a normal increment)
     * @param killsPerLevel  threshold (>= 1)
     * @param maxLevel       cap (>= 1)
     * @return true iff levelForKills(after) > levelForKills(before)
     */
    public static boolean isLevelUp(int killsBefore, int killsAfter, int killsPerLevel, int maxLevel) {
        return levelForKills(killsAfter, killsPerLevel, maxLevel)
                > levelForKills(killsBefore, killsPerLevel, maxLevel);
    }

    /**
     * How many kills until the next level-up. Returns 0 when already at maxLevel.
     */
    public static int killsToNextLevel(int kills, int killsPerLevel, int maxLevel) {
        int currentLevel = levelForKills(kills, killsPerLevel, maxLevel);
        if (currentLevel >= maxLevel) return 0;
        int nextThreshold = currentLevel * killsPerLevel; // level N starts at kills (N-1)*kpl, ends at N*kpl - 1
        return nextThreshold - kills;
    }
}
