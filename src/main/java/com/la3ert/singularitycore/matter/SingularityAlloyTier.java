package com.la3ert.singularitycore.matter;

public enum SingularityAlloyTier {
    T1(1, "t1", 0x94A3B8),
    T2(2, "t2", 0x38BDF8),
    T3(3, "t3", 0xA855F7),
    T4(4, "t4", 0xFBBF24);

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
