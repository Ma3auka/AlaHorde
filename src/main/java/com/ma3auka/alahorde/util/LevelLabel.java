package com.ma3auka.alahorde.util;

/**
 * Pure color-mapping for the level label shown above mobs (PRD §3.1).
 * Returns ARGB-style hex codes; the caller wraps them in net.minecraft.network.chat.Style.
 *
 * Color tiers (PRD §3.1):
 *   Lv.1            → gray  (0xAAAAAA)
 *   Lv.2  – Lv.5    → white (0xFFFFFF)
 *   Lv.6  – Lv.10   → yellow(0xFFFF55)
 *   Lv.11 – Lv.15   → gold  (0xFFAA00)
 *   Lv.16+          → red   (0xFF5555)
 *
 * Kept MC-free so JUnit can validate the thresholds without booting Minecraft.
 */
public final class LevelLabel {
    public static final int COLOR_LV1     = 0xAAAAAA;
    public static final int COLOR_LV2_5   = 0xFFFFFF;
    public static final int COLOR_LV6_10  = 0xFFFF55;
    public static final int COLOR_LV11_15 = 0xFFAA00;
    public static final int COLOR_LV16P   = 0xFF5555;

    private LevelLabel() {}

    /**
     * @param level current mob level (>= 1)
     * @return RGB color int (0xRRGGBB)
     */
    public static int colorForLevel(int level) {
        if (level <= 1)  return COLOR_LV1;
        if (level <= 5)  return COLOR_LV2_5;
        if (level <= 10) return COLOR_LV6_10;
        if (level <= 15) return COLOR_LV11_15;
        return COLOR_LV16P;
    }

    /**
     * Plain text format used in the label and command output.
     * The translation is applied separately via Component.translatable("alahorde.level.label", level).
     */
    public static String format(int level) {
        return "Lv." + level;
    }
}
