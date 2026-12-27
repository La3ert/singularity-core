package com.la3ert.singularitycore.solar;

import java.util.Locale;

import com.la3ert.singularitycore.Config;
import com.la3ert.singularitycore.energy.LongEnergyStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Evaluates solar modifiers across sky visibility, daytime, weather, and Ad Astra planets/orbits.
 * When Ad Astra is not installed, all dimension/weather/aggregator modifiers fall back to 100% (1.0).
 */
public final class SolarEnvironment {
    public static final String AD_ASTRA_MOD_ID = "ad_astra";

    public enum DimCategory {
        OVERWORLD(true, false, true),
        MOON(false, false, true),
        MARS(true, false, true),
        VENUS(true, false, true),
        MERCURY(false, false, true),
        GLACIO(true, false, true),
        EARTH_ORBIT(false, true, true),
        MOON_ORBIT(false, true, true),
        MARS_ORBIT(false, true, true),
        VENUS_ORBIT(false, true, true),
        MERCURY_ORBIT(false, true, true),
        GLACIO_ORBIT(false, true, true),
        OTHER_ORBIT(false, true, true),
        NO_SKY(false, false, false);

        private static final DimCategory[] VALUES = values();

        private final boolean atmospheric;
        private final boolean alwaysDay;
        private final boolean hasSun;

        DimCategory(boolean atmospheric, boolean alwaysDay, boolean hasSun) {
            this.atmospheric = atmospheric;
            this.alwaysDay = alwaysDay;
            this.hasSun = hasSun;
        }

        public boolean isAtmospheric() {
            return atmospheric;
        }

        public boolean isAlwaysDay() {
            return alwaysDay;
        }

        public boolean hasSun() {
            return hasSun;
        }

        public static DimCategory byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }

        public String getTranslationKey() {
            return "dim.singularitycore." + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum SkyStatus {
        ORBITAL_24_7(0x38BDF8),
        CLEAR_DAY(0x34D399),
        RAIN(0x60A5FA),
        THUNDER(0xFBBF24),
        NIGHT(0x94A3B8),
        SKY_BLOCKED(0xF87171),
        NO_SUNLIGHT(0xF87171),
        ATMOSPHERE_BLOCKED(0xFB923C);

        private static final SkyStatus[] VALUES = values();

        private final int color;

        SkyStatus(int color) {
            this.color = color;
        }

        public int getColor() {
            return color;
        }

        public static SkyStatus byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }

        public String getTranslationKey() {
            return "solarstatus.singularitycore." + name().toLowerCase(Locale.ROOT);
        }
    }

    public record PanelEval(
            DimCategory dim,
            SkyStatus status,
            double dimMult,
            double envMult,
            long fePerTick
    ) {}

    public record AggregatorEval(
            DimCategory dim,
            SkyStatus status,
            double aggregatorMult,
            long totalFePerTick,
            int totalPanels,
            int activePanels,
            boolean atmospherePenaltyApplied
    ) {}

    public static boolean isAdAstraLoaded() {
        return ModList.get().isLoaded(AD_ASTRA_MOD_ID);
    }

    public static DimCategory classifyDimension(Level level) {
        ResourceLocation id = level.dimension().location();
        if (isAdAstraLoaded()) {
            String full = id.toString();
            switch (full) {
                case "ad_astra:earth_orbit" -> { return DimCategory.EARTH_ORBIT; }
                case "ad_astra:moon_orbit" -> { return DimCategory.MOON_ORBIT; }
                case "ad_astra:mars_orbit" -> { return DimCategory.MARS_ORBIT; }
                case "ad_astra:venus_orbit" -> { return DimCategory.VENUS_ORBIT; }
                case "ad_astra:mercury_orbit" -> { return DimCategory.MERCURY_ORBIT; }
                case "ad_astra:glacio_orbit" -> { return DimCategory.GLACIO_ORBIT; }
                case "ad_astra:moon" -> { return DimCategory.MOON; }
                case "ad_astra:mars" -> { return DimCategory.MARS; }
                case "ad_astra:venus" -> { return DimCategory.VENUS; }
                case "ad_astra:mercury" -> { return DimCategory.MERCURY; }
                case "ad_astra:glacio" -> { return DimCategory.GLACIO; }
                default -> {}
            }
            if (id.getPath().endsWith("_orbit")) {
                return DimCategory.OTHER_ORBIT;
            }
        }
        if (!level.dimensionType().hasSkyLight()
                || level.dimensionType().hasCeiling()
                || id.equals(Level.NETHER.location())
                || id.equals(Level.END.location())) {
            return DimCategory.NO_SKY;
        }
        return DimCategory.OVERWORLD;
    }

    public static boolean hasClearSky(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return false;
        }
        if (level.canSeeSky(pos.above())) {
            return true;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int maxY = level.getMaxBuildHeight();
        for (int y = pos.getY() + 1; y < maxY; y++) {
            cursor.set(pos.getX(), y, pos.getZ());
            if (level.getBlockState(cursor).getLightBlock(level, cursor) > 0) {
                return false;
            }
        }
        return true;
    }

    public static boolean isDaytime(Level level) {
        long t = Math.floorMod(level.getDayTime(), 24000L);
        return t < 12542L || t >= 23460L;
    }

    public static PanelEval evaluatePanel(Level level, BlockPos pos, SolarPanelTier tier, boolean clearSky) {
        DimCategory dim = classifyDimension(level);
        if (!dim.hasSun()) {
            return new PanelEval(dim, SkyStatus.NO_SUNLIGHT, 0.0, 0.0, 0L);
        }
        if (!clearSky) {
            return new PanelEval(dim, SkyStatus.SKY_BLOCKED, tier.getDimensionMultiplier(dim), 0.0, 0L);
        }

        // Without Ad Astra installed, all dimension/weather modifiers stay at 100%.
        if (!isAdAstraLoaded()) {
            if (!isDaytime(level)) {
                return new PanelEval(dim, SkyStatus.NIGHT, 1.0, 0.0, 0L);
            }
            return new PanelEval(dim, SkyStatus.CLEAR_DAY, 1.0, 1.0, tier.getBaseFePerTick());
        }

        double dimMult = tier.getDimensionMultiplier(dim);
        if (dimMult <= 0.0) {
            return new PanelEval(dim, SkyStatus.ATMOSPHERE_BLOCKED, 0.0, 0.0, 0L);
        }

        SkyStatus status;
        double envMult;
        if (dim.isAlwaysDay()) {
            // Ad Astra orbit dimension_types do not set fixed_time, so bypass daytime/weather checks completely.
            status = SkyStatus.ORBITAL_24_7;
            envMult = 1.0;
        } else {
            if (!isDaytime(level)) {
                return new PanelEval(dim, SkyStatus.NIGHT, dimMult, 0.0, 0L);
            }
            if (dim.isAtmospheric() && level.isThundering()) {
                status = SkyStatus.THUNDER;
                envMult = Config.SOLAR_THUNDER_MULTIPLIER.getAsDouble();
            } else if (dim.isAtmospheric() && level.isRaining()) {
                status = SkyStatus.RAIN;
                envMult = Config.SOLAR_RAIN_MULTIPLIER.getAsDouble();
            } else {
                status = SkyStatus.CLEAR_DAY;
                envMult = 1.0;
            }
        }

        double raw = tier.getBaseFePerTick() * dimMult * envMult;
        long fePerTick = raw >= Long.MAX_VALUE ? Long.MAX_VALUE : Math.max(0L, Math.round(raw));
        return new PanelEval(dim, status, dimMult, envMult, fePerTick);
    }

    public static AggregatorEval evaluateAggregator(Level level, BlockPos pos, ItemStackHandler slots, boolean clearSky) {
        DimCategory dim = classifyDimension(level);
        boolean adAstra = isAdAstraLoaded();
        boolean atmospherePenalty = adAstra && dim.isAtmospheric();
        double aggregatorMult = atmospherePenalty
                ? Config.SOLAR_AGGREGATOR_EARTH_EFFICIENCY.getAsDouble()
                : 1.0;

        int totalPanels = 0;
        int activePanels = 0;
        long rawSum = 0L;
        SkyStatus baseStatus = !dim.hasSun()
                ? SkyStatus.NO_SUNLIGHT
                : !clearSky
                    ? SkyStatus.SKY_BLOCKED
                    : (adAstra && dim.isAlwaysDay())
                        ? SkyStatus.ORBITAL_24_7
                        : !isDaytime(level)
                            ? SkyStatus.NIGHT
                            : (adAstra && dim.isAtmospheric() && level.isThundering())
                                ? SkyStatus.THUNDER
                                : (adAstra && dim.isAtmospheric() && level.isRaining())
                                    ? SkyStatus.RAIN
                                    : SkyStatus.CLEAR_DAY;

        for (int i = 0; i < slots.getSlots(); i++) {
            ItemStack stack = slots.getStackInSlot(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)
                    || !(blockItem.getBlock() instanceof SolarPanelBlock panelBlock)) {
                continue;
            }
            int count = stack.getCount();
            totalPanels += count;
            PanelEval eval = evaluatePanel(level, pos, panelBlock.getTier(), clearSky);
            if (eval.fePerTick() > 0L) {
                activePanels += count;
                long slotOutput = mulSaturating(eval.fePerTick(), count);
                rawSum = LongEnergyStorage.addSaturating(rawSum, slotOutput);
            }
        }

        if (adAstra && totalPanels > 0 && activePanels == 0
                && dim.hasSun() && clearSky && dim.isAtmospheric() && isDaytime(level)) {
            baseStatus = SkyStatus.ATMOSPHERE_BLOCKED;
        }

        double scaled = rawSum * aggregatorMult;
        long totalFe = scaled >= Long.MAX_VALUE ? Long.MAX_VALUE : Math.max(0L, Math.round(scaled));
        return new AggregatorEval(dim, baseStatus, aggregatorMult, totalFe, totalPanels, activePanels, atmospherePenalty);
    }

    public static long mulSaturating(long a, long b) {
        if (a <= 0L || b <= 0L) {
            return 0L;
        }
        if (a > Long.MAX_VALUE / b) {
            return Long.MAX_VALUE;
        }
        return a * b;
    }

    public static String formatMultiplier(double mult) {
        if (mult <= 0.0) {
            return "0%";
        }
        if (mult < 1.0) {
            long pct = Math.round(mult * 100.0);
            return pct + "%";
        }
        if (Math.abs(mult - Math.rint(mult)) < 0.001) {
            return String.format(Locale.ROOT, "×%.0f", mult);
        }
        if (Math.abs(mult * 10.0 - Math.rint(mult * 10.0)) < 0.001) {
            return String.format(Locale.ROOT, "×%.1f", mult);
        }
        return String.format(Locale.ROOT, "×%.2f", mult);
    }

    private SolarEnvironment() {}
}
