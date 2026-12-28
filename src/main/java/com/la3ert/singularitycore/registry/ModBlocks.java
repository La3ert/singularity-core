package com.la3ert.singularitycore.registry;

import java.util.EnumMap;
import java.util.Map;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.galvanic.GalvanicCellBlock;
import com.la3ert.singularitycore.machine.AbstractProcessingMachineBlock;
import com.la3ert.singularitycore.machine.AlloySmelterBlock;
import com.la3ert.singularitycore.machine.ElectricFurnaceBlock;
import com.la3ert.singularitycore.machine.SingularityAlloySmelterBlock;
import com.la3ert.singularitycore.machine.SingularitySynthesizerBlock;
import com.la3ert.singularitycore.machine.IndustrialPressBlock;
import com.la3ert.singularitycore.matter.MatterGeneratorBlock;
import com.la3ert.singularitycore.matter.MatterGeneratorTier;
import com.la3ert.singularitycore.miner.VirtualMinerBlock;
import com.la3ert.singularitycore.smelter.OreSmelterBlock;
import com.la3ert.singularitycore.solar.SolarAggregatorBlock;
import com.la3ert.singularitycore.solar.SolarPanelBlock;
import com.la3ert.singularitycore.solar.SolarPanelTier;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SingularityCore.MOD_ID);

    public static final Map<MatterGeneratorTier, DeferredBlock<MatterGeneratorBlock>> MATTER_GENERATORS =
            new EnumMap<>(MatterGeneratorTier.class);
    public static final Map<SolarPanelTier, DeferredBlock<SolarPanelBlock>> SOLAR_PANELS =
            new EnumMap<>(SolarPanelTier.class);
    public static final DeferredBlock<SolarAggregatorBlock> SOLAR_AGGREGATOR = BLOCKS.register(
            "solar_aggregator",
            () -> new SolarAggregatorBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(SolarAggregatorBlock.ACTIVE) ? 8 : 0)
            )
    );
    public static final DeferredBlock<ElectricFurnaceBlock> ELECTRIC_FURNACE = BLOCKS.register(
            "electric_furnace",
            () -> new ElectricFurnaceBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(AbstractProcessingMachineBlock.ACTIVE) ? 8 : 0)
            )
    );
    public static final DeferredBlock<AlloySmelterBlock> ALLOY_SMELTER = BLOCKS.register(
            "alloy_smelter",
            () -> new AlloySmelterBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(AbstractProcessingMachineBlock.ACTIVE) ? 8 : 0)
            )
    );
    public static final DeferredBlock<SingularitySynthesizerBlock> SINGULARITY_SYNTHESIZER = BLOCKS.register(
            "singularity_synthesizer",
            () -> new SingularitySynthesizerBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(4.0f, 8.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(AbstractProcessingMachineBlock.ACTIVE) ? 10 : 0)
            )
    );
    public static final DeferredBlock<SingularityAlloySmelterBlock> SINGULARITY_ALLOY_SMELTER = BLOCKS.register(
            "singularity_alloy_smelter",
            () -> new SingularityAlloySmelterBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(4.0f, 8.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(AbstractProcessingMachineBlock.ACTIVE) ? 10 : 0)
            )
    );
    public static final DeferredBlock<IndustrialPressBlock> INDUSTRIAL_PRESS = BLOCKS.register(
            "industrial_press",
            () -> new IndustrialPressBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(AbstractProcessingMachineBlock.ACTIVE) ? 8 : 0)
            )
    );
    public static final DeferredBlock<VirtualMinerBlock> VIRTUAL_MINER = BLOCKS.register(
            "virtual_miner",
            () -> new VirtualMinerBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(VirtualMinerBlock.ACTIVE) ? 8 : 0)
            )
    );
    public static final DeferredBlock<OreSmelterBlock> ORE_SMELTER = BLOCKS.register(
            "ore_smelter",
            () -> new OreSmelterBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(OreSmelterBlock.ACTIVE) ? 8 : 0)
            )
    );
    public static final DeferredBlock<GalvanicCellBlock> GALVANIC_CELL = BLOCKS.register(
            "galvanic_cell",
            () -> new GalvanicCellBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.0f, 5.0f)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(GalvanicCellBlock.ACTIVE) ? 6 : 0)
            )
    );

    static {
        for (MatterGeneratorTier tier : MatterGeneratorTier.values()) {
            DeferredBlock<MatterGeneratorBlock> block = BLOCKS.register(
                    tier.getBlockId(),
                    () -> new MatterGeneratorBlock(
                            tier,
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.METAL)
                                    .strength(3.5f, 6.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.METAL)
                                    .lightLevel(state -> state.getValue(MatterGeneratorBlock.ACTIVE) ? 8 : 0)
                    )
            );
            MATTER_GENERATORS.put(tier, block);
        }
        for (SolarPanelTier tier : SolarPanelTier.values()) {
            DeferredBlock<SolarPanelBlock> panel = BLOCKS.register(
                    tier.getBlockId(),
                    () -> new SolarPanelBlock(
                            tier,
                            BlockBehaviour.Properties.of()
                                    .mapColor(MapColor.METAL)
                                    .strength(2.5f, 5.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.METAL)
                    )
            );
            SOLAR_PANELS.put(tier, panel);
        }
    }

    private ModBlocks() {}
}
