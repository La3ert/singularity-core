package com.la3ert.singularitycore.sideconfig;

import java.util.Locale;

/**
 * Per-face I/O mode encoded in 2 bits (0..3).
 */
public enum SideMode {
    NONE(0, 0x1E293B, 0x475569),
    INPUT(1, 0x0284C7, 0x38BDF8),
    OUTPUT(2, 0xD97706, 0xFBBF24),
    INPUT_OUTPUT(3, 0x7C3AED, 0xC084FC);

    private static final int ENERGY_INPUT_FILL = 0x059669;
    private static final int ENERGY_INPUT_BORDER = 0x34D399;

    private static final SideMode[] VALUES = values();

    private final int id;
    private final int fillColor;
    private final int borderColor;

    SideMode(int id, int fillColor, int borderColor) {
        this.id = id;
        this.fillColor = fillColor;
        this.borderColor = borderColor;
    }

    public int getId() {
        return id;
    }

    public static SideMode byId(int id) {
        return VALUES[id & 0x3];
    }

    public boolean allowsInput() {
        return this == INPUT || this == INPUT_OUTPUT;
    }

    public boolean allowsOutput() {
        return this == OUTPUT || this == INPUT_OUTPUT;
    }

    public int getFillColor() {
        return fillColor;
    }

    public int getBorderColor() {
        return borderColor;
    }

    public int getFillColor(SideChannel channel) {
        if (channel == SideChannel.ENERGY && this == INPUT) {
            return ENERGY_INPUT_FILL;
        }
        return fillColor;
    }

    public int getBorderColor(SideChannel channel) {
        if (channel == SideChannel.ENERGY && this == INPUT) {
            return ENERGY_INPUT_BORDER;
        }
        return borderColor;
    }

    public String getTranslationKey() {
        return "sidemode.singularitycore." + name().toLowerCase(Locale.ROOT);
    }
}
