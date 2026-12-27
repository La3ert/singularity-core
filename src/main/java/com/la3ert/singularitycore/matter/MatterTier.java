package com.la3ert.singularitycore.matter;

import com.la3ert.singularitycore.Config;

public enum MatterTier {
    T1(1, "t1", 50_000L, 0xCBD5E1),
    T2(2, "t2", 500_000L, 0xE89A3C),
    T3(3, "t3", 5_000_000L, 0x38BDF8),
    T4(4, "t4", 50_000_000L, 0x34D399),
    T5(5, "t5", 500_000_000L, 0xA855F7),
    T6(6, "t6", 5_000_000_000L, 0xEC4899),
    T7(7, "t7", 50_000_000_000L, 0xDC2626),
    T8(8, "t8", 500_000_000_000L, 0xFBBF24);

    private final int tier;
    private final String id;
    private final long defaultEnergyCost;
    private final int color;

    MatterTier(int tier, String id, long defaultEnergyCost, int color) {
        this.tier = tier;
        this.id = id;
        this.defaultEnergyCost = defaultEnergyCost;
        this.color = color;
    }

    public int getTier() {
        return tier;
    }

    public String getId() {
        return id;
    }

    public String getMatterId() {
        return "matter_" + id;
    }

    public String getSampleId() {
        return "matter_sample_" + id;
    }

    public long getDefaultEnergyCost() {
        return defaultEnergyCost;
    }

    public long getEnergyCost() {
        return Config.getMatterCost(this);
    }

    public int getColor() {
        return color;
    }

    public MatterGeneratorTier getRequiredGeneratorTier() {
        if (tier <= 2) {
            return MatterGeneratorTier.BASIC;
        }
        if (tier <= 4) {
            return MatterGeneratorTier.ADVANCED;
        }
        if (tier <= 6) {
            return MatterGeneratorTier.DRACONIC;
        }
        return MatterGeneratorTier.QUANTUM;
    }

    public static MatterTier byTier(int tier) {
        if (tier < 1 || tier > values().length) {
            return null;
        }
        return values()[tier - 1];
    }
}
