package com.la3ert.singularitycore.registry;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.matter.MatterGeneratorBlockEntity;
import com.la3ert.singularitycore.matter.MatterGeneratorTier;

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

    private ModBlockEntities() {}
}
