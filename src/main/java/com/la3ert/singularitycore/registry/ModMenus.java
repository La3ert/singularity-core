package com.la3ert.singularitycore.registry;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.galvanic.GalvanicCellMenu;
import com.la3ert.singularitycore.machine.IndustrialPressMenu;
import com.la3ert.singularitycore.machine.ProcessingMachineMenu;
import com.la3ert.singularitycore.matter.MatterGeneratorMenu;
import com.la3ert.singularitycore.miner.VirtualMinerMenu;
import com.la3ert.singularitycore.smelter.OreSmelterMenu;
import com.la3ert.singularitycore.solar.SolarAggregatorMenu;
import com.la3ert.singularitycore.solar.SolarPanelMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SingularityCore.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<MatterGeneratorMenu>> MATTER_GENERATOR =
            MENUS.register("matter_generator", () -> IMenuTypeExtension.create(MatterGeneratorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<SolarPanelMenu>> SOLAR_PANEL =
            MENUS.register("solar_panel", () -> IMenuTypeExtension.create(SolarPanelMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<SolarAggregatorMenu>> SOLAR_AGGREGATOR =
            MENUS.register("solar_aggregator", () -> IMenuTypeExtension.create(SolarAggregatorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<ProcessingMachineMenu>> ELECTRIC_FURNACE =
            MENUS.register("electric_furnace", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new ProcessingMachineMenu(ModMenus.ELECTRIC_FURNACE.get(), id, inv, buf)));
    public static final DeferredHolder<MenuType<?>, MenuType<ProcessingMachineMenu>> ALLOY_SMELTER =
            MENUS.register("alloy_smelter", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new ProcessingMachineMenu(ModMenus.ALLOY_SMELTER.get(), id, inv, buf)));
    public static final DeferredHolder<MenuType<?>, MenuType<ProcessingMachineMenu>> SINGULARITY_SYNTHESIZER =
            MENUS.register("singularity_synthesizer", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new ProcessingMachineMenu(ModMenus.SINGULARITY_SYNTHESIZER.get(), id, inv, buf)));
    public static final DeferredHolder<MenuType<?>, MenuType<ProcessingMachineMenu>> SINGULARITY_ALLOY_SMELTER =
            MENUS.register("singularity_alloy_smelter", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new ProcessingMachineMenu(ModMenus.SINGULARITY_ALLOY_SMELTER.get(), id, inv, buf)));
    public static final DeferredHolder<MenuType<?>, MenuType<IndustrialPressMenu>> INDUSTRIAL_PRESS =
            MENUS.register("industrial_press", () -> IMenuTypeExtension.create(IndustrialPressMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<VirtualMinerMenu>> VIRTUAL_MINER =
            MENUS.register("virtual_miner", () -> IMenuTypeExtension.create(VirtualMinerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<OreSmelterMenu>> ORE_SMELTER =
            MENUS.register("ore_smelter", () -> IMenuTypeExtension.create(OreSmelterMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<GalvanicCellMenu>> GALVANIC_CELL =
            MENUS.register("galvanic_cell", () -> IMenuTypeExtension.create(GalvanicCellMenu::new));

    private ModMenus() {}
}
