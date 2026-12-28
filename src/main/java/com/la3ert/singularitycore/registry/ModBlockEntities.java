package com.la3ert.singularitycore.registry;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.galvanic.GalvanicCellBlockEntity;
import com.la3ert.singularitycore.machine.AlloySmelterBlockEntity;
import com.la3ert.singularitycore.machine.ElectricFurnaceBlockEntity;
import com.la3ert.singularitycore.machine.SingularityAlloySmelterBlockEntity;
import com.la3ert.singularitycore.machine.SingularitySynthesizerBlockEntity;
import com.la3ert.singularitycore.machine.IndustrialPressBlockEntity;
import com.la3ert.singularitycore.matter.MatterGeneratorBlockEntity;
import com.la3ert.singularitycore.matter.MatterGeneratorTier;
import com.la3ert.singularitycore.miner.VirtualMinerBlockEntity;
import com.la3ert.singularitycore.smelter.OreSmelterBlockEntity;
import com.la3ert.singularitycore.solar.SolarAggregatorBlockEntity;
import com.la3ert.singularitycore.solar.SolarPanelBlockEntity;
import com.la3ert.singularitycore.solar.SolarPanelTier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SingularityCore.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MatterGeneratorBlockEntity>> MATTER_GENERATOR =
            BLOCK_ENTITIES.register("matter_generator", () -> BlockEntityType.Builder.of(
                    MatterGeneratorBlockEntity::new,
                    ModBlocks.MATTER_GENERATORS.get(MatterGeneratorTier.BASIC).get(),
                    ModBlocks.MATTER_GENERATORS.get(MatterGeneratorTier.ADVANCED).get(),
                    ModBlocks.MATTER_GENERATORS.get(MatterGeneratorTier.DRACONIC).get(),
                    ModBlocks.MATTER_GENERATORS.get(MatterGeneratorTier.QUANTUM).get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarPanelBlockEntity>> SOLAR_PANEL =
            BLOCK_ENTITIES.register("solar_panel", () -> BlockEntityType.Builder.of(
                    SolarPanelBlockEntity::new,
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T1).get(),
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T2).get(),
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T3).get(),
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T4).get(),
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T5).get(),
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T6).get(),
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T7).get(),
                    ModBlocks.SOLAR_PANELS.get(SolarPanelTier.T8).get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarAggregatorBlockEntity>> SOLAR_AGGREGATOR =
            BLOCK_ENTITIES.register("solar_aggregator", () -> BlockEntityType.Builder.of(
                    SolarAggregatorBlockEntity::new,
                    ModBlocks.SOLAR_AGGREGATOR.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricFurnaceBlockEntity>> ELECTRIC_FURNACE =
            BLOCK_ENTITIES.register("electric_furnace", () -> BlockEntityType.Builder.of(
                    ElectricFurnaceBlockEntity::new,
                    ModBlocks.ELECTRIC_FURNACE.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloySmelterBlockEntity>> ALLOY_SMELTER =
            BLOCK_ENTITIES.register("alloy_smelter", () -> BlockEntityType.Builder.of(
                    AlloySmelterBlockEntity::new,
                    ModBlocks.ALLOY_SMELTER.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SingularitySynthesizerBlockEntity>> SINGULARITY_SYNTHESIZER =
            BLOCK_ENTITIES.register("singularity_synthesizer", () -> BlockEntityType.Builder.of(
                    SingularitySynthesizerBlockEntity::new,
                    ModBlocks.SINGULARITY_SYNTHESIZER.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SingularityAlloySmelterBlockEntity>> SINGULARITY_ALLOY_SMELTER =
            BLOCK_ENTITIES.register("singularity_alloy_smelter", () -> BlockEntityType.Builder.of(
                    SingularityAlloySmelterBlockEntity::new,
                    ModBlocks.SINGULARITY_ALLOY_SMELTER.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IndustrialPressBlockEntity>> INDUSTRIAL_PRESS =
            BLOCK_ENTITIES.register("industrial_press", () -> BlockEntityType.Builder.of(
                    IndustrialPressBlockEntity::new,
                    ModBlocks.INDUSTRIAL_PRESS.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VirtualMinerBlockEntity>> VIRTUAL_MINER =
            BLOCK_ENTITIES.register("virtual_miner", () -> BlockEntityType.Builder.of(
                    VirtualMinerBlockEntity::new,
                    ModBlocks.VIRTUAL_MINER.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OreSmelterBlockEntity>> ORE_SMELTER =
            BLOCK_ENTITIES.register("ore_smelter", () -> BlockEntityType.Builder.of(
                    OreSmelterBlockEntity::new,
                    ModBlocks.ORE_SMELTER.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GalvanicCellBlockEntity>> GALVANIC_CELL =
            BLOCK_ENTITIES.register("galvanic_cell", () -> BlockEntityType.Builder.of(
                    GalvanicCellBlockEntity::new,
                    ModBlocks.GALVANIC_CELL.get()
            ).build(null));

    private ModBlockEntities() {}
}
