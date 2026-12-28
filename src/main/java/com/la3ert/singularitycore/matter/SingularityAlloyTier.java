package com.la3ert.singularitycore.matter;

public enum SingularityAlloyTier {
    T1(1, "t1", 0xCBD5E1),
    T2(2, "t2", 0xE89A3C),
    T3(3, "t3", 0x38BDF8),
    T4(4, "t4", 0x34D399),
    T5(5, "t5", 0xA855F7),
    T6(6, "t6", 0xEC4899),
    T7(7, "t7", 0xDC2626),
    T8(8, "t8", 0xFBBF24);

    private final int tier;
    private final String id;
    private final int color;

    SingularityAlloyTier(int tier, String id, int color) {
        this.tier = tier;
        this.id = id;
        this.color = color;
    }

    public int getTier() {
        return tier;
    }

    public String getId() {
        return id;
    }

    public String getItemId() {
        return "singularity_alloy_" + id;
    }

    public int getColor() {
        return color;
    }
}
