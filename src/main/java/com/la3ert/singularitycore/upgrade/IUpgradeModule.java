package com.la3ert.singularitycore.upgrade;

public interface IUpgradeModule {
    UpgradeType getUpgradeType();

    UpgradeTier getTier();
}
