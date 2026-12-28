package com.la3ert.singularitycore.energy;

import java.util.function.LongSupplier;

import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Receive-only 64-bit internal energy buffer for processing machines.
 * Accepts multiple insertions per tick (each up to Integer.MAX_VALUE) without int overflow.
 */
public class LongEnergyBuffer implements IEnergyStorage {
    private final LongSupplier capacitySupplier;
    private final Runnable onChanged;
    private long energy;

    public LongEnergyBuffer(LongSupplier capacitySupplier, Runnable onChanged) {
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

    public boolean consume(long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (energy < amount) {
            return false;
        }
        energy -= amount;
        onChanged.run();
        return true;
    }

    public long drainUpTo(long maxAmount) {
        if (maxAmount <= 0L || energy <= 0L) {
            return 0L;
        }
        long taken = Math.min(maxAmount, energy);
        energy -= taken;
        onChanged.run();
        return taken;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0) {
            return 0;
        }
        long capacity = getLongCapacity();
        long free = Math.max(0L, capacity - energy);
        if (free <= 0L) {
            return 0;
        }
        int accepted = (int) Math.min(maxReceive, free);
        if (!simulate && accepted > 0) {
            energy = LongEnergyStorage.addSaturating(energy, accepted);
            onChanged.run();
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return 0;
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
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
