package com.la3ert.singularitycore.smelter;

import com.la3ert.singularitycore.Config;

public enum FortuneCatalystTier {
    T1(1, "fortune_catalyst_t1", 1, 4, 1.5, 0x9DA8B4),
    T2(2, "fortune_catalyst_t2", 2, 8, 2.0, 0xE89A3C),
    T3(3, "fortune_catalyst_t3", 4, 16, 3.0, 0x38BDF8),
    T4(4, "fortune_catalyst_t4", 8, 32, 4.0, 0x34D399),
    T5(5, "fortune_catalyst_t5", 16, 64, 5.5, 0xA855F7),
    T6(6, "fortune_catalyst_t6", 32, 128, 7.0, 0xEC4899),
    T7(7, "fortune_catalyst_t7", 64, 256, 8.5, 0xDC2626),
    T8(8, "fortune_catalyst_t8", 128, 512, 10.0, 0xFBBF24);

    private final int tier;
    private final String itemId;
    private final int defaultMin;
    private final int defaultMax;
    private final double defaultEnergyMult;
    private final int color;

    FortuneCatalystTier(
            int tier,
            String itemId,
            int defaultMin,
            int defaultMax,
            double defaultEnergyMult,
            int color
    ) {
        this.tier = tier;
        this.itemId = itemId;
        this.defaultMin = defaultMin;
        this.defaultMax = defaultMax;
        this.defaultEnergyMult = defaultEnergyMult;
        this.color = color;
    }

    public int getTier() {
        return tier;
    }

    public String getItemId() {
        return itemId;
    }

    public int getDefaultMin() {
        return defaultMin;
    }

    public int getDefaultMax() {
        return defaultMax;
    }

    public double getDefaultEnergyMult() {
        return defaultEnergyMult;
    }

    public int getColor() {
        return color;
    }

    public int getMinYield() {
        return Config.getCatalystMin(this);
    }

    public int getMaxYield() {
        return Config.getCatalystMax(this);
    }

    public double getEnergyMult() {
        return Config.getCatalystEnergyMult(this);
    }
}
