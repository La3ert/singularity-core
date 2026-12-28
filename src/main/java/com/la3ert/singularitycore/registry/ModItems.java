package com.la3ert.singularitycore.registry;

import java.util.EnumMap;
import java.util.Map;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.galvanic.MetalOxideItem;
import com.la3ert.singularitycore.machine.PressDieItem;
import com.la3ert.singularitycore.matter.MatterGeneratorTier;
import com.la3ert.singularitycore.matter.MatterAlloyItem;
import com.la3ert.singularitycore.matter.MatterItem;
import com.la3ert.singularitycore.matter.MatterSampleItem;
import com.la3ert.singularitycore.matter.MatterSingularityItem;
import com.la3ert.singularitycore.matter.MatterTier;
import com.la3ert.singularitycore.matter.SingularityAlloyItem;
import com.la3ert.singularitycore.matter.SingularityAlloyTier;
import com.la3ert.singularitycore.miner.DrillHeadItem;
import com.la3ert.singularitycore.miner.DrillTier;
import com.la3ert.singularitycore.miner.MinerProbeType;
import com.la3ert.singularitycore.miner.OreProbeItem;
import com.la3ert.singularitycore.smelter.FortuneCatalystItem;
import com.la3ert.singularitycore.smelter.FortuneCatalystTier;
import com.la3ert.singularitycore.sideconfig.ConfigurationCardItem;
import com.la3ert.singularitycore.solar.SolarPanelTier;
import com.la3ert.singularitycore.upgrade.UpgradeItem;
import com.la3ert.singularitycore.upgrade.UpgradeTier;
import com.la3ert.singularitycore.upgrade.UpgradeType;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SingularityCore.MOD_ID);

    public static final Map<MatterTier, DeferredItem<MatterItem>> MATTER = new EnumMap<>(MatterTier.class);
    public static final Map<MatterTier, DeferredItem<MatterSampleItem>> MATTER_SAMPLES = new EnumMap<>(MatterTier.class);
    public static final Map<MatterTier, DeferredItem<MatterSingularityItem>> MATTER_SINGULARITIES =
            new EnumMap<>(MatterTier.class);
    public static final Map<MatterTier, DeferredItem<MatterAlloyItem>> MATTER_ALLOYS =
            new EnumMap<>(MatterTier.class);
    public static final Map<SingularityAlloyTier, DeferredItem<SingularityAlloyItem>> SINGULARITY_ALLOYS =
            new EnumMap<>(SingularityAlloyTier.class);
    public static final Map<MatterGeneratorTier, DeferredItem<BlockItem>> MATTER_GENERATOR_ITEMS =
            new EnumMap<>(MatterGeneratorTier.class);
    public static final Map<SolarPanelTier, DeferredItem<BlockItem>> SOLAR_PANEL_ITEMS =
            new EnumMap<>(SolarPanelTier.class);
    public static final DeferredItem<BlockItem> SOLAR_AGGREGATOR_ITEM =
            ITEMS.registerSimpleBlockItem("solar_aggregator", ModBlocks.SOLAR_AGGREGATOR);
    public static final DeferredItem<BlockItem> ELECTRIC_FURNACE_ITEM =
            ITEMS.registerSimpleBlockItem("electric_furnace", ModBlocks.ELECTRIC_FURNACE);
    public static final DeferredItem<BlockItem> ALLOY_SMELTER_ITEM =
            ITEMS.registerSimpleBlockItem("alloy_smelter", ModBlocks.ALLOY_SMELTER);
    public static final DeferredItem<BlockItem> SINGULARITY_SYNTHESIZER_ITEM =
            ITEMS.registerSimpleBlockItem("singularity_synthesizer", ModBlocks.SINGULARITY_SYNTHESIZER);
    public static final DeferredItem<BlockItem> SINGULARITY_ALLOY_SMELTER_ITEM =
            ITEMS.registerSimpleBlockItem("singularity_alloy_smelter", ModBlocks.SINGULARITY_ALLOY_SMELTER);
    public static final DeferredItem<BlockItem> INDUSTRIAL_PRESS_ITEM =
            ITEMS.registerSimpleBlockItem("industrial_press", ModBlocks.INDUSTRIAL_PRESS);
    public static final DeferredItem<BlockItem> VIRTUAL_MINER_ITEM =
            ITEMS.registerSimpleBlockItem("virtual_miner", ModBlocks.VIRTUAL_MINER);
    public static final DeferredItem<BlockItem> ORE_SMELTER_ITEM =
            ITEMS.registerSimpleBlockItem("ore_smelter", ModBlocks.ORE_SMELTER);
    public static final Map<MinerProbeType, DeferredItem<OreProbeItem>> ORE_PROBES =
            new EnumMap<>(MinerProbeType.class);
    public static final Map<DrillTier, DeferredItem<DrillHeadItem>> DRILL_HEADS =
            new EnumMap<>(DrillTier.class);
    public static final Map<FortuneCatalystTier, DeferredItem<FortuneCatalystItem>> FORTUNE_CATALYSTS =
            new EnumMap<>(FortuneCatalystTier.class);
    public static final DeferredItem<PressDieItem> PLATE_DIE =
            ITEMS.register("plate_die", () -> new PressDieItem(new Item.Properties()));
    public static final DeferredItem<PressDieItem> GEAR_DIE =
            ITEMS.register("gear_die", () -> new PressDieItem(new Item.Properties()));
    public static final DeferredItem<Item> IRON_PLATE =
            ITEMS.registerSimpleItem("iron_plate");
    public static final DeferredItem<Item> COPPER_PLATE =
            ITEMS.registerSimpleItem("copper_plate");
    public static final DeferredItem<Item> GOLD_PLATE =
            ITEMS.registerSimpleItem("gold_plate");
    public static final DeferredItem<Item> STEEL_PLATE =
            ITEMS.registerSimpleItem("steel_plate");
    public static final DeferredItem<Item> IRON_GEAR =
            ITEMS.registerSimpleItem("iron_gear");
    public static final DeferredItem<Item> COPPER_GEAR =
            ITEMS.registerSimpleItem("copper_gear");
    public static final DeferredItem<Item> GOLD_GEAR =
            ITEMS.registerSimpleItem("gold_gear");
    public static final DeferredItem<Item> STEEL_GEAR =
            ITEMS.registerSimpleItem("steel_gear");
    public static final DeferredItem<BlockItem> GALVANIC_CELL_ITEM =
            ITEMS.registerSimpleBlockItem("galvanic_cell", ModBlocks.GALVANIC_CELL);
    public static final DeferredItem<MetalOxideItem> IRON_OXIDE =
            ITEMS.register("iron_oxide", () -> new MetalOxideItem("Fe₂O₃", 0xEA580C, new Item.Properties()));
    public static final DeferredItem<MetalOxideItem> COPPER_OXIDE =
            ITEMS.register("copper_oxide", () -> new MetalOxideItem("CuO", 0x14B8A6, new Item.Properties()));
    public static final DeferredItem<MetalOxideItem> TIN_OXIDE =
            ITEMS.register("tin_oxide", () -> new MetalOxideItem("SnO₂", 0xCBD5E1, new Item.Properties()));
    public static final DeferredItem<MetalOxideItem> LEAD_OXIDE =
            ITEMS.register("lead_oxide", () -> new MetalOxideItem("PbO", 0xEAB308, new Item.Properties()));
    public static final DeferredItem<MetalOxideItem> OSMIUM_OXIDE =
            ITEMS.register("osmium_oxide", () -> new MetalOxideItem("OsO₂", 0x7DD3FC, new Item.Properties()));
    public static final Map<UpgradeTier, DeferredItem<UpgradeItem>> SPEED_UPGRADES = new EnumMap<>(UpgradeTier.class);
    public static final Map<UpgradeTier, DeferredItem<UpgradeItem>> PARALLEL_UPGRADES = new EnumMap<>(UpgradeTier.class);
    public static final DeferredItem<ConfigurationCardItem> CONFIGURATION_CARD =
            ITEMS.register("configuration_card", () -> new ConfigurationCardItem(new Item.Properties().stacksTo(1)));

    static {
        for (MatterTier tier : MatterTier.values()) {
            MATTER.put(tier, ITEMS.register(tier.getMatterId(), () -> new MatterItem(tier, new Item.Properties())));
            MATTER_SAMPLES.put(tier, ITEMS.register(tier.getSampleId(), () -> new MatterSampleItem(tier, new Item.Properties())));
            MATTER_SINGULARITIES.put(tier, ITEMS.register(
                    "matter_singularity_" + tier.getId(),
                    () -> new MatterSingularityItem(tier, new Item.Properties())
            ));
            MATTER_ALLOYS.put(tier, ITEMS.register(
                    "matter_alloy_" + tier.getId(),
                    () -> new MatterAlloyItem(tier, new Item.Properties())
            ));
        }
        for (SingularityAlloyTier tier : SingularityAlloyTier.values()) {
            SINGULARITY_ALLOYS.put(tier, ITEMS.register(
                    tier.getItemId(),
                    () -> new SingularityAlloyItem(tier, new Item.Properties())
            ));
        }
        for (MatterGeneratorTier tier : MatterGeneratorTier.values()) {
            MATTER_GENERATOR_ITEMS.put(
                    tier,
                    ITEMS.registerSimpleBlockItem(tier.getBlockId(), ModBlocks.MATTER_GENERATORS.get(tier))
            );
        }
        for (SolarPanelTier tier : SolarPanelTier.values()) {
            SOLAR_PANEL_ITEMS.put(
                    tier,
                    ITEMS.registerSimpleBlockItem(tier.getBlockId(), ModBlocks.SOLAR_PANELS.get(tier))
            );
        }
        for (UpgradeTier tier : UpgradeTier.values()) {
            SPEED_UPGRADES.put(tier, ITEMS.register(
                    tier.getItemId(UpgradeType.SPEED),
                    () -> new UpgradeItem(UpgradeType.SPEED, tier, new Item.Properties())
            ));
            PARALLEL_UPGRADES.put(tier, ITEMS.register(
                    tier.getItemId(UpgradeType.PARALLEL),
                    () -> new UpgradeItem(UpgradeType.PARALLEL, tier, new Item.Properties())
            ));
        }
        for (MinerProbeType probe : MinerProbeType.values()) {
            ORE_PROBES.put(probe, ITEMS.register(
                    probe.getItemId(),
                    () -> new OreProbeItem(probe, new Item.Properties())
            ));
        }
        for (DrillTier tier : DrillTier.values()) {
            DRILL_HEADS.put(tier, ITEMS.register(
                    tier.getItemId(),
                    () -> new DrillHeadItem(tier, new Item.Properties())
            ));
        }
        for (FortuneCatalystTier tier : FortuneCatalystTier.values()) {
            FORTUNE_CATALYSTS.put(tier, ITEMS.register(
                    tier.getItemId(),
                    () -> new FortuneCatalystItem(tier, new Item.Properties())
            ));
        }
    }

    private ModItems() {}
}
