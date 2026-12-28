package com.la3ert.singularitycore.upgrade;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Reusable 2-slot upgrade container:
 * - Slot 0: Speed Upgrade module (max 1)
 * - Slot 1: Parallelism Upgrade module (max 1)
 */
public class UpgradeInventory extends ItemStackHandler {
    public static final int SLOT_SPEED = 0;
    public static final int SLOT_PARALLEL = 1;
    public static final int SLOT_COUNT = 2;

    private final Runnable onChanged;

    public UpgradeInventory(Runnable onChanged) {
        super(SLOT_COUNT);
        this.onChanged = onChanged;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (!(stack.getItem() instanceof IUpgradeModule module)) {
            return false;
        }
        if (slot == SLOT_SPEED) {
            return module.getUpgradeType() == UpgradeType.SPEED;
        }
        if (slot == SLOT_PARALLEL) {
            return module.getUpgradeType() == UpgradeType.PARALLEL;
        }
        return false;
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChanged.run();
    }

    public MachineUpgradeStats computeStats() {
        UpgradeTier speedTier = null;
        UpgradeTier parallelTier = null;

        ItemStack speedStack = getStackInSlot(SLOT_SPEED);
        if (speedStack.getItem() instanceof IUpgradeModule sm && sm.getUpgradeType() == UpgradeType.SPEED) {
            speedTier = sm.getTier();
        }

        ItemStack parallelStack = getStackInSlot(SLOT_PARALLEL);
        if (parallelStack.getItem() instanceof IUpgradeModule pm && pm.getUpgradeType() == UpgradeType.PARALLEL) {
            parallelTier = pm.getTier();
        }

        return MachineUpgradeStats.fromTiers(speedTier, parallelTier);
    }
}
