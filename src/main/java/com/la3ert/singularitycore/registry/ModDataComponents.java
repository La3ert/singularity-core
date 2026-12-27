package com.la3ert.singularitycore.registry;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.sideconfig.SideConfigCardData;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SingularityCore.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SideConfigCardData>> SIDE_CONFIG_CARD =
            DATA_COMPONENTS.registerComponentType("side_config_card", builder -> builder
                    .persistent(SideConfigCardData.CODEC)
                    .networkSynchronized(SideConfigCardData.STREAM_CODEC));

    private ModDataComponents() {}
}
