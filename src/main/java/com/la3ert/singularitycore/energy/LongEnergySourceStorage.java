package com.la3ert.singularitycore.energy;

import java.util.function.LongSupplier;

import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Extract-only 64-bit energy buffer with multi-chunk push support (safe above Integer.MAX_VALUE FE/t).
 */
public class LongEnergySourceStorage implements IEnergyStorage {
    private static final int MAX_PUSH_ITERATIONS = 16;

    private final LongSupplier capacitySupplier;
    private final Runnable onChanged;
    private long energy;

    public LongEnergySourceStorage(LongSupplier capacitySupplier, Runnable onChanged) {
        this.capacitySupplier = capacitySupplier;
        this.onChanged = onChanged;
    }

    public long getLongEnergyStored() {
        return energy;
    }

    public long getLongCapacity() {
        return Math.max(0L, capacitySupplier.getAsLong());
    }

    public void setLongEnergyStored(long value) {
        this.energy = Math.max(0L, value);
    }

    public void addEnergy(long amount) {
        if (amount <= 0L) {
            return;
        }
        long capacity = getLongCapacity();
        if (energy >= capacity) {
            return;
        }
        long next = LongEnergyStorage.addSaturating(energy, amount);
        if (next > capacity) {
            next = capacity;
        }
        if (next != energy) {
            energy = next;
            onChanged.run();
        }
    }

    public long pushTo(IEnergyStorage target) {
        if (target == null || energy <= 0L || !target.canReceive()) {
            return 0L;
        }
        long totalSent = 0L;
        for (int i = 0; i < MAX_PUSH_ITERATIONS && energy > 0L; i++) {
            int chunk = (int) Math.min(Integer.MAX_VALUE, energy);
            int accepted = target.receiveEnergy(chunk, false);
            if (accepted <= 0) {
                break;
            }
            if (accepted > chunk) {
                accepted = chunk;
            }
            energy -= accepted;
            totalSent += accepted;
            if (accepted < chunk) {
                break;
            }
        }
        if (totalSent > 0L) {
            onChanged.run();
        }
        return totalSent;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return 0;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (maxExtract <= 0 || energy <= 0L) {
            return 0;
        }
        int extracted = (int) Math.min(maxExtract, energy);
        if (!simulate) {
            energy -= extracted;
            onChanged.run();
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, energy));
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, getLongCapacity());
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return false;
    }
}
