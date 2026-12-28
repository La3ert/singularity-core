package com.la3ert.singularitycore.upgrade;

import com.la3ert.singularitycore.Config;
import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

/**
 * Eight upgrade module tiers (T1-T8), matching the Matter tier color progression.
 * Parallelism scales from 2 (T1) to 256 (T8).
 * Speed scales from x2 (T1) to x128 (T7), with T8 forcing instant 1-tick recipes.
 */
public enum UpgradeTier implements StringRepresentable {
    T1("t1", 1, 0xCBD5E1, 2, 2, false),
    T2("t2", 2, 0xF59E0B, 4, 4, false),
    T3("t3", 3, 0x38BDF8, 8, 8, false),
    T4("t4", 4, 0x34D399, 16, 16, false),
    T5("t5", 5, 0xA855F7, 32, 32, false),
    T6("t6", 6, 0xEC4899, 64, 64, false),
    T7("t7", 7, 0xEF4444, 128, 128, false),
    T8("t8", 8, 0xFBBF24, 256, Integer.MAX_VALUE, true);

    public static final Codec<UpgradeTier> CODEC = StringRepresentable.fromEnum(UpgradeTier::values);

    private static final UpgradeTier[] VALUES = values();

    private final String suffix;
    private final int tier;
    private final int color;
    private final int parallelCount;
    private final int speedMultiplier;
    private final boolean instantOneTick;

    UpgradeTier(
            String suffix,
            int tier,
            int color,
            int parallelCount,
            int speedMultiplier,
            boolean instantOneTick
    ) {
        this.suffix = suffix;
        this.tier = tier;
        this.color = color;
        this.parallelCount = parallelCount;
        this.speedMultiplier = speedMultiplier;
        this.instantOneTick = instantOneTick;
    }

    @Override
    public String getSerializedName() {
        return suffix;
    }

    public String getSuffix() {
        return suffix;
    }

    public int getTier() {
        return tier;
    }

    public int getColor() {
        return color;
    }

    public int getParallelCount() {
        return parallelCount;
    }

    public int getSpeedMultiplier() {
        return speedMultiplier;
    }

    public boolean isInstantOneTick() {
        return instantOneTick;
    }

    public double getSpeedEnergyMultiplier() {
        return Config.getSpeedUpgradeEnergyMult(this);
    }

    public String getItemId(UpgradeType type) {
        return type.getIdPrefix() + "_" + suffix;
    }

    public static UpgradeTier byTier(int tier) {
        if (tier < 1 || tier > VALUES.length) {
            return T1;
        }
        return VALUES[tier - 1];
    }
}
