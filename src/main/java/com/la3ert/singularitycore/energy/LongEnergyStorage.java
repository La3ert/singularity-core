package com.la3ert.singularitycore.energy;

import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Energy sink bridge over a 64-bit internal buffer.
 * Allows multiple insertions per tick (each up to Integer.MAX_VALUE) while respecting an optional long FE/t cap.
 */
public class LongEnergyStorage implements IEnergyStorage {
    private final LongSupplier maxReceivePerTickSupplier;
    private final BooleanSupplier canAcceptSupplier;
    private final LongSupplier storedSupplier;
    private final LongSupplier capacitySupplier;
    private final LongConsumer onEnergyAccepted;
    private long receivedThisTick;

    public LongEnergyStorage(
            LongSupplier maxReceivePerTickSupplier,
            BooleanSupplier canAcceptSupplier,
            LongSupplier storedSupplier,
            LongSupplier capacitySupplier,
            LongConsumer onEnergyAccepted
    ) {
        this.maxReceivePerTickSupplier = maxReceivePerTickSupplier;
        this.canAcceptSupplier = canAcceptSupplier;
        this.storedSupplier = storedSupplier;
        this.capacitySupplier = capacitySupplier;
        this.onEnergyAccepted = onEnergyAccepted;
    }

    public long consumeReceivedThisTick() {
        long val = receivedThisTick;
        receivedThisTick = 0L;
        return val;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0 || !canAcceptSupplier.getAsBoolean()) {
            return 0;
        }
        long maxPerTick = maxReceivePerTickSupplier.getAsLong();
        long remaining;
        if (maxPerTick == Long.MAX_VALUE) {
            remaining = Long.MAX_VALUE;
        } else {
            remaining = Math.max(0L, maxPerTick - receivedThisTick);
        }
        if (remaining <= 0L) {
            return 0;
        }
        int accepted = (int) Math.min(maxReceive, remaining);
        if (!simulate) {
            receivedThisTick = addSaturating(receivedThisTick, accepted);
            onEnergyAccepted.accept(accepted);
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        long stored = Math.max(0L, storedSupplier.getAsLong());
        return (int) Math.min(Integer.MAX_VALUE, stored);
    }

    @Override
    public int getMaxEnergyStored() {
        long cap = Math.max(0L, capacitySupplier.getAsLong());
        return (int) Math.min(Integer.MAX_VALUE, cap);
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return canAcceptSupplier.getAsBoolean();
    }

    public static long addSaturating(long a, long b) {
        if (b > 0 && a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        if (b < 0 && a < Long.MIN_VALUE - b) {
            return Long.MIN_VALUE;
        }
        return a + b;
    }
}
