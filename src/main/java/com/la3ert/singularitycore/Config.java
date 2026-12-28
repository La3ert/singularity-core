package com.la3ert.singularitycore;

import com.la3ert.singularitycore.matter.MatterTier;
import com.la3ert.singularitycore.miner.DrillTier;
import com.la3ert.singularitycore.smelter.FortuneCatalystTier;
import com.la3ert.singularitycore.solar.SolarPanelTier;
import com.la3ert.singularitycore.upgrade.UpgradeTier;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue SOLAR_AGGREGATOR_EARTH_EFFICIENCY = BUILDER
            .comment("Efficiency multiplier for the Solar Aggregator in atmospheric dimensions (0.9 = 90% / -10% penalty).")
            .defineInRange("solarAggregatorEarthEfficiency", 0.9, 0.0, 1.0);

    public static final ModConfigSpec.LongValue GEN_MAX_FE_BASIC;
    public static final ModConfigSpec.LongValue GEN_MAX_FE_ADVANCED;
    public static final ModConfigSpec.LongValue GEN_MAX_FE_DRACONIC;
    public static final ModConfigSpec.DoubleValue MATTER_CATALYST_ENERGY_MULTIPLIER;

    public static final ModConfigSpec.LongValue MATTER_COST_T1;
    public static final ModConfigSpec.LongValue MATTER_COST_T2;
    public static final ModConfigSpec.LongValue MATTER_COST_T3;
    public static final ModConfigSpec.LongValue MATTER_COST_T4;
    public static final ModConfigSpec.LongValue MATTER_COST_T5;
    public static final ModConfigSpec.LongValue MATTER_COST_T6;
    public static final ModConfigSpec.LongValue MATTER_COST_T7;
    public static final ModConfigSpec.LongValue MATTER_COST_T8;

    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T1;
    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T2;
    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T3;
    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T4;
    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T5;
    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T6;
    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T7;
    public static final ModConfigSpec.LongValue SOLAR_BASE_FE_T8;
    public static final ModConfigSpec.DoubleValue SOLAR_RAIN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SOLAR_THUNDER_MULTIPLIER;

    public static final ModConfigSpec.LongValue ELECTRIC_FURNACE_BASE_ENERGY;
    public static final ModConfigSpec.IntValue ELECTRIC_FURNACE_BASE_TICKS;
    public static final ModConfigSpec.BooleanValue CONFIGURE_ALMOST_UNIFIED_PRIORITIES;
    public static final ModConfigSpec.DoubleValue GALVANIC_POWER_SCALE;
    public static final ModConfigSpec.DoubleValue GALVANIC_FARADAY_CHARGE_BASE;
    public static final ModConfigSpec.LongValue GALVANIC_ENERGY_CAPACITY;
    public static final ModConfigSpec.IntValue GALVANIC_WATER_CAPACITY_MB;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T1;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T2;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T3;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T4;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T5;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T6;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T7;
    public static final ModConfigSpec.DoubleValue SPEED_ENERGY_MULT_T8;

    public static final ModConfigSpec.IntValue DRILL_YIELD_T1;
    public static final ModConfigSpec.IntValue DRILL_YIELD_T2;
    public static final ModConfigSpec.IntValue DRILL_YIELD_T3;
    public static final ModConfigSpec.IntValue DRILL_YIELD_T4;
    public static final ModConfigSpec.IntValue DRILL_YIELD_T5;
    public static final ModConfigSpec.IntValue DRILL_YIELD_T6;
    public static final ModConfigSpec.IntValue DRILL_YIELD_T7;
    public static final ModConfigSpec.IntValue DRILL_YIELD_T8;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T1;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T2;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T3;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T4;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T5;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T6;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T7;
    public static final ModConfigSpec.IntValue DRILL_DURABILITY_T8;

    public static final ModConfigSpec.IntValue ORE_SMELTER_BASE_MIN;
    public static final ModConfigSpec.IntValue ORE_SMELTER_BASE_MAX;
    public static final ModConfigSpec.DoubleValue ORE_SMELTER_HEAT_ENERGY_MULT;
    public static final ModConfigSpec.DoubleValue ORE_SMELTER_HEAT_SPEED_MULT;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T1;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T2;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T3;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T4;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T5;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T6;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T7;
    public static final ModConfigSpec.IntValue CATALYST_MIN_T8;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T1;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T2;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T3;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T4;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T5;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T6;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T7;
    public static final ModConfigSpec.IntValue CATALYST_MAX_T8;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T1;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T2;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T3;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T4;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T5;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T6;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T7;
    public static final ModConfigSpec.DoubleValue CATALYST_ENERGY_MULT_T8;

    static {
        BUILDER.push("matter_generators");
        GEN_MAX_FE_BASIC = BUILDER
                .comment("Maximum FE/t accepted by Basic Matter Generator (T1-T2 samples).")
                .defineInRange("basicMaxFePerTick", 100_000L, 1L, Long.MAX_VALUE);
        GEN_MAX_FE_ADVANCED = BUILDER
                .comment("Maximum FE/t accepted by Advanced Matter Generator (T1-T4 samples).")
                .defineInRange("advancedMaxFePerTick", 5_000_000L, 1L, Long.MAX_VALUE);
        GEN_MAX_FE_DRACONIC = BUILDER
                .comment("Maximum FE/t accepted by Draconic Matter Generator (T1-T6 samples).")
                .defineInRange("draconicMaxFePerTick", 100_000_000L, 1L, Long.MAX_VALUE);
        MATTER_CATALYST_ENERGY_MULTIPLIER = BUILDER
                .comment("Energy cost multiplier when the matching catalyst (Cobblestone for T1, Matter T(n-1) for T2-T8) is present (0.5 = 50% discount).")
                .defineInRange("catalystEnergyMultiplier", 0.5, 0.05, 1.0);
        BUILDER.pop();

        BUILDER.push("matter_costs");
        MATTER_COST_T1 = BUILDER.comment("Energy cost per T1 Matter (FE).")
                .defineInRange("t1Cost", 50_000L, 1L, Long.MAX_VALUE);
        MATTER_COST_T2 = BUILDER.comment("Energy cost per T2 Matter (FE).")
                .defineInRange("t2Cost", 500_000L, 1L, Long.MAX_VALUE);
        MATTER_COST_T3 = BUILDER.comment("Energy cost per T3 Matter (FE).")
                .defineInRange("t3Cost", 5_000_000L, 1L, Long.MAX_VALUE);
        MATTER_COST_T4 = BUILDER.comment("Energy cost per T4 Matter (FE).")
                .defineInRange("t4Cost", 50_000_000L, 1L, Long.MAX_VALUE);
        MATTER_COST_T5 = BUILDER.comment("Energy cost per T5 Matter (FE).")
                .defineInRange("t5Cost", 500_000_000L, 1L, Long.MAX_VALUE);
        MATTER_COST_T6 = BUILDER.comment("Energy cost per T6 Matter (FE).")
                .defineInRange("t6Cost", 5_000_000_000L, 1L, Long.MAX_VALUE);
        MATTER_COST_T7 = BUILDER.comment("Energy cost per T7 Matter (FE).")
                .defineInRange("t7Cost", 50_000_000_000L, 1L, Long.MAX_VALUE);
        MATTER_COST_T8 = BUILDER.comment("Energy cost per T8 Matter (FE).")
                .defineInRange("t8Cost", 500_000_000_000L, 1L, Long.MAX_VALUE);
        BUILDER.pop();

        BUILDER.push("solar_panels");
        SOLAR_BASE_FE_T1 = BUILDER.comment("Base daytime generation for Solar Panel T1 (FE/t).")
                .defineInRange("t1BaseFePerTick", 512L, 1L, Long.MAX_VALUE);
        SOLAR_BASE_FE_T2 = BUILDER.comment("Base daytime generation for Solar Panel T2 (FE/t).")
                .defineInRange("t2BaseFePerTick", 2_048L, 1L, Long.MAX_VALUE);
        SOLAR_BASE_FE_T3 = BUILDER.comment("Base daytime generation for Solar Panel T3 (FE/t).")
                .defineInRange("t3BaseFePerTick", 16_384L, 1L, Long.MAX_VALUE);
        SOLAR_BASE_FE_T4 = BUILDER.comment("Base daytime generation for Solar Panel T4 (FE/t).")
                .defineInRange("t4BaseFePerTick", 65_536L, 1L, Long.MAX_VALUE);
        SOLAR_BASE_FE_T5 = BUILDER.comment("Base daytime generation for Solar Panel T5 (FE/t).")
                .defineInRange("t5BaseFePerTick", 524_288L, 1L, Long.MAX_VALUE);
        SOLAR_BASE_FE_T6 = BUILDER.comment("Base daytime generation for Solar Panel T6 (FE/t).")
                .defineInRange("t6BaseFePerTick", 2_097_152L, 1L, Long.MAX_VALUE);
        SOLAR_BASE_FE_T7 = BUILDER.comment("Base daytime generation for Solar Panel T7 (FE/t).")
                .defineInRange("t7BaseFePerTick", 16_777_216L, 1L, Long.MAX_VALUE);
        SOLAR_BASE_FE_T8 = BUILDER.comment("Base daytime generation for Solar Panel T8 (FE/t).")
                .defineInRange("t8BaseFePerTick", 67_108_864L, 1L, Long.MAX_VALUE);
        SOLAR_RAIN_MULTIPLIER = BUILDER
                .comment("Rain multiplier on atmospheric planets (applied only when Ad Astra is loaded).")
                .defineInRange("rainMultiplier", 0.5, 0.0, 1.0);
        SOLAR_THUNDER_MULTIPLIER = BUILDER
                .comment("Thunderstorm multiplier on atmospheric planets (applied only when Ad Astra is loaded).")
                .defineInRange("thunderMultiplier", 0.25, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("machines");
        ELECTRIC_FURNACE_BASE_ENERGY = BUILDER
                .comment("Total energy per smelting operation in Electric Furnace (FE).")
                .defineInRange("electricFurnaceBaseEnergy", 4_000L, 1L, Long.MAX_VALUE);
        ELECTRIC_FURNACE_BASE_TICKS = BUILDER
                .comment("Base smelting time in Electric Furnace (ticks; 200 = 10s).")
                .defineInRange("electricFurnaceBaseTicks", 200, 1, 72_000);
        BUILDER.pop();

        BUILDER.push("compat");
        CONFIGURE_ALMOST_UNIFIED_PRIORITIES = BUILDER
                .comment("When Almost Unified is loaded and singularitycore is absent from mod_priorities, set priority order minecraft -> singularitycore -> ad_astra -> mekanism.")
                .define("configureAlmostUnifiedPriorities", true);
        BUILDER.pop();

        BUILDER.push("galvanic_cell");
        GALVANIC_POWER_SCALE = BUILDER
                .comment("Multiplier converting electrochemical watts (E^2 / R) into FE/t.")
                .defineInRange("powerScale", 100.0, 1.0, 10_000.0);
        GALVANIC_FARADAY_CHARGE_BASE = BUILDER
                .comment("Base Faraday charge (A*ticks) for 1 Iron ingot; other metals scale by real (z / molarMass).")
                .defineInRange("faradayChargeBase", 1_200.0, 10.0, 1_000_000.0);
        GALVANIC_ENERGY_CAPACITY = BUILDER
                .comment("Internal energy buffer capacity of the Galvanic Cell (FE).")
                .defineInRange("energyCapacity", 200_000L, 1_000L, Long.MAX_VALUE);
        GALVANIC_WATER_CAPACITY_MB = BUILDER
                .comment("Internal water tank capacity of the Galvanic Cell (mB).")
                .defineInRange("waterCapacityMb", 8_000, 1_000, 64_000);
        BUILDER.pop();

        BUILDER.push("speed_upgrades");
        SPEED_ENERGY_MULT_T1 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T1.")
                .defineInRange("t1EnergyMult", 1.20, 0.1, 100.0);
        SPEED_ENERGY_MULT_T2 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T2.")
                .defineInRange("t2EnergyMult", 1.40, 0.1, 100.0);
        SPEED_ENERGY_MULT_T3 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T3.")
                .defineInRange("t3EnergyMult", 1.70, 0.1, 100.0);
        SPEED_ENERGY_MULT_T4 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T4.")
                .defineInRange("t4EnergyMult", 2.10, 0.1, 100.0);
        SPEED_ENERGY_MULT_T5 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T5.")
                .defineInRange("t5EnergyMult", 2.60, 0.1, 100.0);
        SPEED_ENERGY_MULT_T6 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T6.")
                .defineInRange("t6EnergyMult", 3.20, 0.1, 100.0);
        SPEED_ENERGY_MULT_T7 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T7.")
                .defineInRange("t7EnergyMult", 4.00, 0.1, 100.0);
        SPEED_ENERGY_MULT_T8 = BUILDER.comment("Energy cost multiplier per operation for Speed Upgrade T8 (instant 1 tick).")
                .defineInRange("t8EnergyMult", 5.00, 0.1, 100.0);
        BUILDER.pop();

        BUILDER.push("virtual_miner");
        DRILL_YIELD_T1 = BUILDER.comment("Ores yielded per operation with Drill Head T1.")
                .defineInRange("drillYieldT1", 1, 1, 1024);
        DRILL_YIELD_T2 = BUILDER.comment("Ores yielded per operation with Drill Head T2.")
                .defineInRange("drillYieldT2", 2, 1, 1024);
        DRILL_YIELD_T3 = BUILDER.comment("Ores yielded per operation with Drill Head T3.")
                .defineInRange("drillYieldT3", 4, 1, 1024);
        DRILL_YIELD_T4 = BUILDER.comment("Ores yielded per operation with Drill Head T4.")
                .defineInRange("drillYieldT4", 8, 1, 1024);
        DRILL_YIELD_T5 = BUILDER.comment("Ores yielded per operation with Drill Head T5.")
                .defineInRange("drillYieldT5", 16, 1, 1024);
        DRILL_YIELD_T6 = BUILDER.comment("Ores yielded per operation with Drill Head T6.")
                .defineInRange("drillYieldT6", 32, 1, 1024);
        DRILL_YIELD_T7 = BUILDER.comment("Ores yielded per operation with Drill Head T7.")
                .defineInRange("drillYieldT7", 64, 1, 1024);
        DRILL_YIELD_T8 = BUILDER.comment("Ores yielded per operation with Drill Head T8.")
                .defineInRange("drillYieldT8", 128, 1, 1024);
        DRILL_DURABILITY_T1 = BUILDER.comment("Max durability (operations) for Drill Head T1.")
                .defineInRange("drillDurabilityT1", 512, 1, 10_000_000);
        DRILL_DURABILITY_T2 = BUILDER.comment("Max durability (operations) for Drill Head T2.")
                .defineInRange("drillDurabilityT2", 1_024, 1, 10_000_000);
        DRILL_DURABILITY_T3 = BUILDER.comment("Max durability (operations) for Drill Head T3.")
                .defineInRange("drillDurabilityT3", 2_048, 1, 10_000_000);
        DRILL_DURABILITY_T4 = BUILDER.comment("Max durability (operations) for Drill Head T4.")
                .defineInRange("drillDurabilityT4", 4_096, 1, 10_000_000);
        DRILL_DURABILITY_T5 = BUILDER.comment("Max durability (operations) for Drill Head T5.")
                .defineInRange("drillDurabilityT5", 16_384, 1, 10_000_000);
        DRILL_DURABILITY_T6 = BUILDER.comment("Max durability (operations) for Drill Head T6.")
                .defineInRange("drillDurabilityT6", 65_536, 1, 10_000_000);
        DRILL_DURABILITY_T7 = BUILDER.comment("Max durability (operations) for Drill Head T7.")
                .defineInRange("drillDurabilityT7", 131_072, 1, 10_000_000);
        DRILL_DURABILITY_T8 = BUILDER.comment("Max durability (operations) for Drill Head T8.")
                .defineInRange("drillDurabilityT8", 262_144, 1, 10_000_000);
        BUILDER.pop();

        BUILDER.push("ore_smelter");
        ORE_SMELTER_BASE_MIN = BUILDER.comment("Minimum random output per ore when no Fortune Catalyst is installed.")
                .defineInRange("baseMinYield", 1, 1, 1024);
        ORE_SMELTER_BASE_MAX = BUILDER.comment("Maximum random output per ore when no Fortune Catalyst is installed.")
                .defineInRange("baseMaxYield", 2, 1, 1024);
        ORE_SMELTER_HEAT_ENERGY_MULT = BUILDER.comment("Energy multiplier on Venus/Mercury when Ad Astra is loaded (0.7 = -30% FE).")
                .defineInRange("heatEnergyMult", 0.7, 0.1, 10.0);
        ORE_SMELTER_HEAT_SPEED_MULT = BUILDER.comment("Speed multiplier on Venus/Mercury when Ad Astra is loaded.")
                .defineInRange("heatSpeedMult", 1.5, 0.1, 10.0);

        CATALYST_MIN_T1 = BUILDER.defineInRange("catalystMinT1", 1, 1, 4096);
        CATALYST_MIN_T2 = BUILDER.defineInRange("catalystMinT2", 2, 1, 4096);
        CATALYST_MIN_T3 = BUILDER.defineInRange("catalystMinT3", 4, 1, 4096);
        CATALYST_MIN_T4 = BUILDER.defineInRange("catalystMinT4", 8, 1, 4096);
        CATALYST_MIN_T5 = BUILDER.defineInRange("catalystMinT5", 16, 1, 4096);
        CATALYST_MIN_T6 = BUILDER.defineInRange("catalystMinT6", 32, 1, 4096);
        CATALYST_MIN_T7 = BUILDER.defineInRange("catalystMinT7", 64, 1, 4096);
        CATALYST_MIN_T8 = BUILDER.defineInRange("catalystMinT8", 128, 1, 4096);

        CATALYST_MAX_T1 = BUILDER.defineInRange("catalystMaxT1", 4, 1, 4096);
        CATALYST_MAX_T2 = BUILDER.defineInRange("catalystMaxT2", 8, 1, 4096);
        CATALYST_MAX_T3 = BUILDER.defineInRange("catalystMaxT3", 16, 1, 4096);
        CATALYST_MAX_T4 = BUILDER.defineInRange("catalystMaxT4", 32, 1, 4096);
        CATALYST_MAX_T5 = BUILDER.defineInRange("catalystMaxT5", 64, 1, 4096);
        CATALYST_MAX_T6 = BUILDER.defineInRange("catalystMaxT6", 128, 1, 4096);
        CATALYST_MAX_T7 = BUILDER.defineInRange("catalystMaxT7", 256, 1, 4096);
        CATALYST_MAX_T8 = BUILDER.defineInRange("catalystMaxT8", 512, 1, 4096);

        CATALYST_ENERGY_MULT_T1 = BUILDER.defineInRange("catalystEnergyMultT1", 1.5, 0.1, 100.0);
        CATALYST_ENERGY_MULT_T2 = BUILDER.defineInRange("catalystEnergyMultT2", 2.0, 0.1, 100.0);
        CATALYST_ENERGY_MULT_T3 = BUILDER.defineInRange("catalystEnergyMultT3", 3.0, 0.1, 100.0);
        CATALYST_ENERGY_MULT_T4 = BUILDER.defineInRange("catalystEnergyMultT4", 4.0, 0.1, 100.0);
        CATALYST_ENERGY_MULT_T5 = BUILDER.defineInRange("catalystEnergyMultT5", 5.5, 0.1, 100.0);
        CATALYST_ENERGY_MULT_T6 = BUILDER.defineInRange("catalystEnergyMultT6", 7.0, 0.1, 100.0);
        CATALYST_ENERGY_MULT_T7 = BUILDER.defineInRange("catalystEnergyMultT7", 8.5, 0.1, 100.0);
        CATALYST_ENERGY_MULT_T8 = BUILDER.defineInRange("catalystEnergyMultT8", 10.0, 0.1, 100.0);
        BUILDER.pop();
    }

    static final ModConfigSpec SPEC = BUILDER.build();

    public static long getMatterCost(MatterTier tier) {
        return switch (tier) {
            case T1 -> MATTER_COST_T1.getAsLong();
            case T2 -> MATTER_COST_T2.getAsLong();
            case T3 -> MATTER_COST_T3.getAsLong();
            case T4 -> MATTER_COST_T4.getAsLong();
            case T5 -> MATTER_COST_T5.getAsLong();
            case T6 -> MATTER_COST_T6.getAsLong();
            case T7 -> MATTER_COST_T7.getAsLong();
            case T8 -> MATTER_COST_T8.getAsLong();
        };
    }

    public static long getSolarBaseFe(SolarPanelTier tier) {
        return switch (tier) {
            case T1 -> SOLAR_BASE_FE_T1.getAsLong();
            case T2 -> SOLAR_BASE_FE_T2.getAsLong();
            case T3 -> SOLAR_BASE_FE_T3.getAsLong();
            case T4 -> SOLAR_BASE_FE_T4.getAsLong();
            case T5 -> SOLAR_BASE_FE_T5.getAsLong();
            case T6 -> SOLAR_BASE_FE_T6.getAsLong();
            case T7 -> SOLAR_BASE_FE_T7.getAsLong();
            case T8 -> SOLAR_BASE_FE_T8.getAsLong();
        };
    }

    public static double getSpeedUpgradeEnergyMult(UpgradeTier tier) {
        return switch (tier) {
            case T1 -> SPEED_ENERGY_MULT_T1.getAsDouble();
            case T2 -> SPEED_ENERGY_MULT_T2.getAsDouble();
            case T3 -> SPEED_ENERGY_MULT_T3.getAsDouble();
            case T4 -> SPEED_ENERGY_MULT_T4.getAsDouble();
            case T5 -> SPEED_ENERGY_MULT_T5.getAsDouble();
            case T6 -> SPEED_ENERGY_MULT_T6.getAsDouble();
            case T7 -> SPEED_ENERGY_MULT_T7.getAsDouble();
            case T8 -> SPEED_ENERGY_MULT_T8.getAsDouble();
        };
    }

    public static int getDrillYield(DrillTier tier) {
        return switch (tier) {
            case T1 -> DRILL_YIELD_T1.getAsInt();
            case T2 -> DRILL_YIELD_T2.getAsInt();
            case T3 -> DRILL_YIELD_T3.getAsInt();
            case T4 -> DRILL_YIELD_T4.getAsInt();
            case T5 -> DRILL_YIELD_T5.getAsInt();
            case T6 -> DRILL_YIELD_T6.getAsInt();
            case T7 -> DRILL_YIELD_T7.getAsInt();
            case T8 -> DRILL_YIELD_T8.getAsInt();
        };
    }

    public static int getDrillDurability(DrillTier tier) {
        return switch (tier) {
            case T1 -> DRILL_DURABILITY_T1.getAsInt();
            case T2 -> DRILL_DURABILITY_T2.getAsInt();
            case T3 -> DRILL_DURABILITY_T3.getAsInt();
            case T4 -> DRILL_DURABILITY_T4.getAsInt();
            case T5 -> DRILL_DURABILITY_T5.getAsInt();
            case T6 -> DRILL_DURABILITY_T6.getAsInt();
            case T7 -> DRILL_DURABILITY_T7.getAsInt();
            case T8 -> DRILL_DURABILITY_T8.getAsInt();
        };
    }

    public static int getCatalystMin(FortuneCatalystTier tier) {
        return switch (tier) {
            case T1 -> CATALYST_MIN_T1.getAsInt();
            case T2 -> CATALYST_MIN_T2.getAsInt();
            case T3 -> CATALYST_MIN_T3.getAsInt();
            case T4 -> CATALYST_MIN_T4.getAsInt();
            case T5 -> CATALYST_MIN_T5.getAsInt();
            case T6 -> CATALYST_MIN_T6.getAsInt();
            case T7 -> CATALYST_MIN_T7.getAsInt();
            case T8 -> CATALYST_MIN_T8.getAsInt();
        };
    }

    public static int getCatalystMax(FortuneCatalystTier tier) {
        int min = getCatalystMin(tier);
        int raw = switch (tier) {
            case T1 -> CATALYST_MAX_T1.getAsInt();
            case T2 -> CATALYST_MAX_T2.getAsInt();
            case T3 -> CATALYST_MAX_T3.getAsInt();
            case T4 -> CATALYST_MAX_T4.getAsInt();
            case T5 -> CATALYST_MAX_T5.getAsInt();
            case T6 -> CATALYST_MAX_T6.getAsInt();
            case T7 -> CATALYST_MAX_T7.getAsInt();
            case T8 -> CATALYST_MAX_T8.getAsInt();
        };
        return Math.max(min, raw);
    }

    public static double getCatalystEnergyMult(FortuneCatalystTier tier) {
        return switch (tier) {
            case T1 -> CATALYST_ENERGY_MULT_T1.getAsDouble();
            case T2 -> CATALYST_ENERGY_MULT_T2.getAsDouble();
            case T3 -> CATALYST_ENERGY_MULT_T3.getAsDouble();
            case T4 -> CATALYST_ENERGY_MULT_T4.getAsDouble();
            case T5 -> CATALYST_ENERGY_MULT_T5.getAsDouble();
            case T6 -> CATALYST_ENERGY_MULT_T6.getAsDouble();
            case T7 -> CATALYST_ENERGY_MULT_T7.getAsDouble();
            case T8 -> CATALYST_ENERGY_MULT_T8.getAsDouble();
        };
    }
}
