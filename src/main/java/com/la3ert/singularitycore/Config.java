package com.la3ert.singularitycore;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue SOLAR_AGGREGATOR_EARTH_EFFICIENCY = BUILDER
            .comment("Efficiency multiplier for the Solar Aggregator in atmospheric dimensions (0.9 = 90% / -10% penalty).")
            .defineInRange("solarAggregatorEarthEfficiency", 0.9, 0.0, 1.0);

    static final ModConfigSpec SPEC = BUILDER.build();
}
