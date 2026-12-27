package com.la3ert.singularitycore.solar;

import com.la3ert.singularitycore.Config;
import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

/**
 * Eight solar panel tiers (placeholder names T1-T8) aligned with Matter tier progression.
 * Dimension modifiers activate only when Ad Astra is loaded.
 */
public enum SolarPanelTier implements StringRepresentable {
    T1("solar_panel_t1", 1, 0xCBD5E1,
            1.00, 1.50, 0.75, 0.50, 2.50, 0.90,
            2.00, 1.50, 2.50, 3.00, 2.00),
    T2("solar_panel_t2", 2, 0xF59E0B,
            1.00, 1.75, 0.75, 0.50, 3.00, 0.90,
            2.50, 2.00, 3.00, 4.00, 2.50),
    T3("solar_panel_t3", 3, 0x38BDF8,
            0.50, 2.00, 0.50, 0.25, 3.25, 0.45,
            2.50, 2.00, 3.50, 4.00, 2.50),
    T4("solar_panel_t4", 4, 0x34D399,
            0.20, 2.00, 0.35, 0.10, 3.50, 0.20,
            3.00, 2.50, 4.00, 5.00, 3.00),
    T5("solar_panel_t5", 5, 0xA855F7,
            0.15, 2.00, 0.25, 0.05, 3.75, 0.15,
            3.00, 2.50, 4.00, 5.00, 3.00),
    T6("solar_panel_t6", 6, 0xEC4899,
            0.10, 2.25, 0.15, 0.05, 4.00, 0.10,
            3.00, 2.50, 4.50, 6.00, 3.50),
    T7("solar_panel_t7", 7, 0xEF4444,
            0.00, 2.50, 0.00, 0.00, 4.50, 0.00,
            3.50, 2.75, 5.00, 7.00, 4.00),
    T8("solar_panel_t8", 8, 0xFBBF24,
            0.00, 2.50, 0.00, 0.00, 5.00, 0.00,
            4.00, 3.00, 6.00, 8.00, 4.50);

    public static final Codec<SolarPanelTier> CODEC = StringRepresentable.fromEnum(SolarPanelTier::values);

    private final String blockId;
    private final int tier;
    private final int color;
    private final double earth;
    private final double moon;
    private final double mars;
    private final double venus;
    private final double mercury;
    private final double glacio;
    private final double earthOrbit;
    private final double marsOrbit;
    private final double venusOrbit;
    private final double mercuryOrbit;
    private final double glacioOrbit;

    SolarPanelTier(
            String blockId,
            int tier,
            int color,
            double earth,
            double moon,
            double mars,
            double venus,
            double mercury,
            double glacio,
            double earthOrbit,
            double marsOrbit,
            double venusOrbit,
            double mercuryOrbit,
            double glacioOrbit
    ) {
        this.blockId = blockId;
        this.tier = tier;
        this.color = color;
        this.earth = earth;
        this.moon = moon;
        this.mars = mars;
        this.venus = venus;
        this.mercury = mercury;
        this.glacio = glacio;
        this.earthOrbit = earthOrbit;
        this.marsOrbit = marsOrbit;
        this.venusOrbit = venusOrbit;
        this.mercuryOrbit = mercuryOrbit;
        this.glacioOrbit = glacioOrbit;
    }

    @Override
    public String getSerializedName() {
        return blockId;
    }

    public String getBlockId() {
        return blockId;
    }

    public int getTier() {
        return tier;
    }

    public int getColor() {
        return color;
    }

    public long getBaseFePerTick() {
        return Config.getSolarBaseFe(this);
    }

    public long getBufferCapacity() {
        long base = getBaseFePerTick();
        if (base > Long.MAX_VALUE / 200L) {
            return Long.MAX_VALUE;
        }
        return Math.max(100_000L, base * 200L);
    }

    public double getRawEarthMultiplier() {
        return earth;
    }

    public double getRawEarthOrbitMultiplier() {
        return earthOrbit;
    }

    public double getRawMercuryOrbitMultiplier() {
        return mercuryOrbit;
    }

    public double getDimensionMultiplier(SolarEnvironment.DimCategory category) {
        if (category == SolarEnvironment.DimCategory.NO_SKY) {
            return 0.0;
        }
        if (!SolarEnvironment.isAdAstraLoaded()) {
            return 1.0;
        }
        return switch (category) {
            case OVERWORLD -> earth;
            case MOON -> moon;
            case MARS -> mars;
            case VENUS -> venus;
            case MERCURY -> mercury;
            case GLACIO -> glacio;
            case EARTH_ORBIT, MOON_ORBIT, OTHER_ORBIT -> earthOrbit;
            case MARS_ORBIT -> marsOrbit;
            case VENUS_ORBIT -> venusOrbit;
            case MERCURY_ORBIT -> mercuryOrbit;
            case GLACIO_ORBIT -> glacioOrbit;
            case NO_SKY -> 0.0;
        };
    }
}
