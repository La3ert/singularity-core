package com.la3ert.singularitycore.registry;

import java.util.EnumMap;
import java.util.Map;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.matter.MatterGeneratorTier;
import com.la3ert.singularitycore.matter.MatterItem;
import com.la3ert.singularitycore.matter.MatterSampleItem;
import com.la3ert.singularitycore.matter.MatterTier;
import com.la3ert.singularitycore.sideconfig.ConfigurationCardItem;
import com.la3ert.singularitycore.solar.SolarPanelTier;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SingularityCore.MOD_ID);

    public static final Map<MatterTier, DeferredItem<MatterItem>> MATTER = new EnumMap<>(MatterTier.class);
    public static final Map<MatterTier, DeferredItem<MatterSampleItem>> MATTER_SAMPLES = new EnumMap<>(MatterTier.class);
    public static final Map<MatterGeneratorTier, DeferredItem<BlockItem>> MATTER_GENERATOR_ITEMS =
            new EnumMap<>(MatterGeneratorTier.class);
    public static final Map<SolarPanelTier, DeferredItem<BlockItem>> SOLAR_PANEL_ITEMS =
            new EnumMap<>(SolarPanelTier.class);
    public static final DeferredItem<BlockItem> SOLAR_AGGREGATOR_ITEM =
            ITEMS.registerSimpleBlockItem("solar_aggregator", ModBlocks.SOLAR_AGGREGATOR);
    public static final DeferredItem<ConfigurationCardItem> CONFIGURATION_CARD =
            ITEMS.register("configuration_card", () -> new ConfigurationCardItem(new Item.Properties().stacksTo(1)));

    static {
        for (MatterTier tier : MatterTier.values()) {
            MATTER.put(tier, ITEMS.register(tier.getMatterId(), () -> new MatterItem(tier, new Item.Properties())));
            MATTER_SAMPLES.put(tier, ITEMS.register(tier.getSampleId(), () -> new MatterSampleItem(tier, new Item.Properties())));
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
    }

    private ModItems() {}
}
