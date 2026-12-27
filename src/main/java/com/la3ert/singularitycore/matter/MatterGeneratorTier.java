package com.la3ert.singularitycore.matter;

import java.util.Locale;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

import com.la3ert.singularitycore.Config;

public enum MatterGeneratorTier implements StringRepresentable {
    BASIC("basic", "matter_generator_basic", 1, 2, 100_000L, 0x38BDF8),
    ADVANCED("advanced", "matter_generator_advanced", 2, 4, 5_000_000L, 0x34D399),
    DRACONIC("draconic", "matter_generator_draconic", 3, 6, 100_000_000L, 0xC084FC),
    QUANTUM("quantum", "matter_generator_quantum", 4, 8, Long.MAX_VALUE, 0xFBBF24);

    public static final Codec<MatterGeneratorTier> CODEC = StringRepresentable.fromEnum(MatterGeneratorTier::values);

    private final String id;
    private final String blockId;
    private final int tierLevel;
    private final int maxSampleTier;
    private final long defaultMaxFePerTick;
    private final int color;

    MatterGeneratorTier(String id, String blockId, int tierLevel, int maxSampleTier, long defaultMaxFePerTick, int color) {
        this.id = id;
        this.blockId = blockId;
        this.tierLevel = tierLevel;
        this.maxSampleTier = maxSampleTier;
        this.defaultMaxFePerTick = defaultMaxFePerTick;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getBlockId() {
        return blockId;
    }

    public int getTierLevel() {
        return tierLevel;
    }

    public int getMaxSampleTier() {
        return maxSampleTier;
    }

    public long getDefaultMaxFePerTick() {
        return defaultMaxFePerTick;
    }

    public long getMaxFePerTick() {
        return switch (this) {
            case BASIC -> Config.GEN_MAX_FE_BASIC.getAsLong();
            case ADVANCED -> Config.GEN_MAX_FE_ADVANCED.getAsLong();
            case DRACONIC -> Config.GEN_MAX_FE_DRACONIC.getAsLong();
            case QUANTUM -> Long.MAX_VALUE;
        };
    }

    public int getColor() {
        return color;
    }

    public boolean supports(MatterTier matterTier) {
        return matterTier != null && matterTier.getTier() <= maxSampleTier;
    }

    @Override
    public String getSerializedName() {
        return id.toLowerCase(Locale.ROOT);
    }
}
