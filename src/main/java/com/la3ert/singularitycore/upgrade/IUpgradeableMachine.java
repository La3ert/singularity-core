package com.la3ert.singularitycore.upgrade;

public interface IUpgradeableMachine {
    UpgradeInventory getUpgradeInventory();

    default MachineUpgradeStats getUpgradeStats() {
        return getUpgradeInventory().computeStats();
    }
}
