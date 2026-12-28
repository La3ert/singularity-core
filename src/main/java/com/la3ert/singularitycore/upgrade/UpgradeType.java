package com.la3ert.singularitycore.upgrade;

public enum UpgradeType {
    SPEED("speed_upgrade"),
    PARALLEL("parallel_upgrade");

    private final String idPrefix;

    UpgradeType(String idPrefix) {
        this.idPrefix = idPrefix;
    }

    public String getIdPrefix() {
        return idPrefix;
    }
}
