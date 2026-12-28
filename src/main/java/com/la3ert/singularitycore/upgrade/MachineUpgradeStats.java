package com.la3ert.singularitycore.upgrade;

import com.la3ert.singularitycore.energy.LongEnergyStorage;
import org.jetbrains.annotations.Nullable;

public record MachineUpgradeStats(
        int speedTier,
        int parallelTier,
        int parallelCount,
        int speedMultiplier,
        boolean instantOneTick,
        double energyCostMultiplier
) {
    public static final MachineUpgradeStats BASE =
            new MachineUpgradeStats(0, 0, 1, 1, false, 1.0);

    public static MachineUpgradeStats fromTiers(@Nullable UpgradeTier speed, @Nullable UpgradeTier parallel) {
        int sTier = speed != null ? speed.getTier() : 0;
        int pTier = parallel != null ? parallel.getTier() : 0;
        int pCount = parallel != null ? parallel.getParallelCount() : 1;
        int sMult = speed != null ? speed.getSpeedMultiplier() : 1;
        boolean instant = speed != null && speed.isInstantOneTick();
        double eMult = speed != null ? speed.getSpeedEnergyMultiplier() : 1.0;
        return new MachineUpgradeStats(sTier, pTier, pCount, sMult, instant, eMult);
    }

    public int computeTicks(int baseTicks) {
        if (baseTicks <= 1 || instantOneTick) {
            return 1;
        }
        return Math.max(1, (int) Math.ceil((double) baseTicks / (double) speedMultiplier));
    }

    public long computeBatchEnergy(long singleBaseEnergy, int operations) {
        if (operations <= 0 || singleBaseEnergy <= 0L) {
            return 0L;
        }
        double scaled = singleBaseEnergy * energyCostMultiplier;
        long singleAdjusted = scaled >= Long.MAX_VALUE ? Long.MAX_VALUE : Math.max(1L, Math.round(scaled));
        if (singleAdjusted > Long.MAX_VALUE / operations) {
            return Long.MAX_VALUE;
        }
        return singleAdjusted * operations;
    }

    public long computeFePerTick(long batchEnergy, int ticks) {
        if (batchEnergy <= 0L) {
            return 0L;
        }
        int safeTicks = Math.max(1, ticks);
        return Math.max(1L, LongEnergyStorage.addSaturating(batchEnergy, safeTicks - 1L) / safeTicks);
    }
}
