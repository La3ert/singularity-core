package com.la3ert.singularitycore;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import com.la3ert.singularitycore.compat.AlmostUnifiedCompat;
import com.la3ert.singularitycore.matter.MatterGeneratorTier;
import com.la3ert.singularitycore.matter.MatterTier;
import com.la3ert.singularitycore.matter.SingularityAlloyTier;
import com.la3ert.singularitycore.miner.DrillTier;
import com.la3ert.singularitycore.miner.MinerProbeType;
import com.la3ert.singularitycore.smelter.FortuneCatalystTier;
import com.la3ert.singularitycore.network.ModNetworking;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModBlocks;
import com.la3ert.singularitycore.registry.ModDataComponents;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.registry.ModMenus;
import com.la3ert.singularitycore.registry.ModRecipes;
import com.la3ert.singularitycore.solar.SolarPanelTier;
import com.la3ert.singularitycore.upgrade.UpgradeTier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(SingularityCore.MOD_ID)
public class SingularityCore {
    public static final String MOD_ID = "singularitycore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MOD_ID))
                    .icon(() -> ModItems.MATTER.get(MatterTier.T8).get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.GALVANIC_CELL_ITEM.get());
                        output.accept(ModItems.ELECTRIC_FURNACE_ITEM.get());
                        output.accept(ModItems.ALLOY_SMELTER_ITEM.get());
                        output.accept(ModItems.SINGULARITY_SYNTHESIZER_ITEM.get());
                        output.accept(ModItems.SINGULARITY_ALLOY_SMELTER_ITEM.get());
                        output.accept(ModItems.INDUSTRIAL_PRESS_ITEM.get());
                        output.accept(ModItems.VIRTUAL_MINER_ITEM.get());
                        for (MinerProbeType probe : MinerProbeType.values()) {
                            output.accept(ModItems.ORE_PROBES.get(probe).get());
                        }
                        for (DrillTier tier : DrillTier.values()) {
                            output.accept(ModItems.DRILL_HEADS.get(tier).get());
                        }
                        output.accept(ModItems.ORE_SMELTER_ITEM.get());
                        for (FortuneCatalystTier tier : FortuneCatalystTier.values()) {
                            output.accept(ModItems.FORTUNE_CATALYSTS.get(tier).get());
                        }
                        output.accept(ModItems.PLATE_DIE.get());
                        output.accept(ModItems.GEAR_DIE.get());
                        output.accept(ModItems.IRON_PLATE.get());
                        output.accept(ModItems.COPPER_PLATE.get());
                        output.accept(ModItems.GOLD_PLATE.get());
                        output.accept(ModItems.STEEL_PLATE.get());
                        output.accept(ModItems.IRON_GEAR.get());
                        output.accept(ModItems.COPPER_GEAR.get());
                        output.accept(ModItems.GOLD_GEAR.get());
                        output.accept(ModItems.STEEL_GEAR.get());
                        for (MatterGeneratorTier tier : MatterGeneratorTier.values()) {
                            output.accept(ModItems.MATTER_GENERATOR_ITEMS.get(tier).get());
                        }
                        output.accept(ModItems.SOLAR_AGGREGATOR_ITEM.get());
                        for (SolarPanelTier tier : SolarPanelTier.values()) {
                            output.accept(ModItems.SOLAR_PANEL_ITEMS.get(tier).get());
                        }
                        output.accept(ModItems.CONFIGURATION_CARD.get());
                        for (UpgradeTier tier : UpgradeTier.values()) {
                            output.accept(ModItems.SPEED_UPGRADES.get(tier).get());
                        }
                        for (UpgradeTier tier : UpgradeTier.values()) {
                            output.accept(ModItems.PARALLEL_UPGRADES.get(tier).get());
                        }
                        for (MatterTier tier : MatterTier.values()) {
                            output.accept(ModItems.MATTER_SAMPLES.get(tier).get());
                        }
                        for (MatterTier tier : MatterTier.values()) {
                            output.accept(ModItems.MATTER.get(tier).get());
                        }
                        for (MatterTier tier : MatterTier.values()) {
                            output.accept(ModItems.MATTER_ALLOYS.get(tier).get());
                        }
                        for (MatterTier tier : MatterTier.values()) {
                            output.accept(ModItems.MATTER_SINGULARITIES.get(tier).get());
                        }
                        for (SingularityAlloyTier tier : SingularityAlloyTier.values()) {
                            output.accept(ModItems.SINGULARITY_ALLOYS.get(tier).get());
                        }
                        output.accept(ModItems.IRON_OXIDE.get());
                        output.accept(ModItems.COPPER_OXIDE.get());
                        if (ModList.get().isLoaded("mekanism")) {
                            output.accept(ModItems.TIN_OXIDE.get());
                            output.accept(ModItems.LEAD_OXIDE.get());
                            output.accept(ModItems.OSMIUM_OXIDE.get());
                        }
                    })
                    .build());

    public SingularityCore(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(ModNetworking::registerPayloads);

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        AlmostUnifiedCompat.ensureDefaultPriorities();
        LOGGER.info("Singularity Core initialized (solarAggregatorEarthEfficiency={})",
                Config.SOLAR_AGGREGATOR_EARTH_EFFICIENCY.getAsDouble());
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.MATTER_GENERATOR.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.MATTER_GENERATOR.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SOLAR_PANEL.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SOLAR_AGGREGATOR.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SOLAR_AGGREGATOR.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ELECTRIC_FURNACE.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.ELECTRIC_FURNACE.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ALLOY_SMELTER.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.ALLOY_SMELTER.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SINGULARITY_SYNTHESIZER.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SINGULARITY_SYNTHESIZER.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SINGULARITY_ALLOY_SMELTER.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SINGULARITY_ALLOY_SMELTER.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.INDUSTRIAL_PRESS.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.INDUSTRIAL_PRESS.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.VIRTUAL_MINER.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.VIRTUAL_MINER.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ORE_SMELTER.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.ORE_SMELTER.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.GALVANIC_CELL.get(),
                (be, side) -> be.getEnergyStorageForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.GALVANIC_CELL.get(),
                (be, side) -> be.getItemHandlerForSide(side)
        );
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.GALVANIC_CELL.get(),
                (be, side) -> be.getFluidHandlerForSide(side)
        );
    }
}
