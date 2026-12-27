package com.la3ert.singularitycore.registry;

import java.util.EnumMap;
import java.util.Map;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.matter.MatterGeneratorBlock;
import com.la3ert.singularitycore.matter.MatterGeneratorTier;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SingularityCore.MOD_ID);

    public static final Map<MatterGeneratorTier, DeferredBlock<MatterGeneratorBlock>> MATTER_GENERATORS =
            new EnumMap<>(MatterGeneratorTier.class);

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
    }

    private ModBlocks() {}
}
