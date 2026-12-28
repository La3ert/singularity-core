package com.la3ert.singularitycore.miner;

import com.la3ert.singularitycore.Config;

public enum DrillTier {
    T1(1, "drill_head_t1", 1, 512, 0x9DA8B4),
    T2(2, "drill_head_t2", 2, 1_024, 0xE89A3C),
    T3(3, "drill_head_t3", 4, 2_048, 0x38BDF8),
    T4(4, "drill_head_t4", 8, 4_096, 0x34D399),
    T5(5, "drill_head_t5", 16, 16_384, 0xA855F7),
    T6(6, "drill_head_t6", 32, 65_536, 0xEC4899),
    T7(7, "drill_head_t7", 64, 131_072, 0xDC2626),
    T8(8, "drill_head_t8", 128, 262_144, 0xFBBF24);

    private final int tier;
    private final String itemId;
    private final int defaultYield;
    private final int defaultDurability;
    private final int color;

    DrillTier(int tier, String itemId, int defaultYield, int defaultDurability, int color) {
        this.tier = tier;
        this.itemId = itemId;
        this.defaultYield = defaultYield;
        this.defaultDurability = defaultDurability;
        this.color = color;
    }

    public int getTier() {
        return tier;
    }

    public String getItemId() {
        return itemId;
    }

    public int getDefaultYield() {
        return defaultYield;
    }

    public int getDefaultDurability() {
        return defaultDurability;
    }

    public int getColor() {
        return color;
    }

    public int getYield() {
        return Config.getDrillYield(this);
    }

    public int getDurability() {
        return Config.getDrillDurability(this);
    }

    public static DrillTier byTier(int tier) {
        for (DrillTier t : values()) {
            if (t.tier == tier) {
                return t;
            }
        }
        return T1;
    }
}
