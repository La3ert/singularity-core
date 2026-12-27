package com.la3ert.singularitycore.sideconfig;

import java.util.Locale;

public enum SideChannel {
    ITEM(0),
    ENERGY(1);

    private static final SideChannel[] VALUES = values();

    private final int id;

    SideChannel(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static SideChannel byId(int id) {
        return VALUES[Math.floorMod(id, VALUES.length)];
    }

    public String getTranslationKey() {
        return "gui.singularitycore.channel." + name().toLowerCase(Locale.ROOT);
    }
}
