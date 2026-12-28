package com.la3ert.singularitycore.miner;

public enum MinerProbeType {
    COMMON("common_probe", 0x94A3B8),
    PRECIOUS("precious_probe", 0x38BDF8),
    NETHER("nether_probe", 0xF97316),
    SPACE("space_probe", 0xA855F7);

    private final String itemId;
    private final int color;

    MinerProbeType(String itemId, int color) {
        this.itemId = itemId;
        this.color = color;
    }

    public String getItemId() {
        return itemId;
    }

    public int getColor() {
        return color;
    }
}
