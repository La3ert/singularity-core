package com.la3ert.singularitycore;

import com.la3ert.singularitycore.galvanic.GalvanicCellScreen;
import com.la3ert.singularitycore.machine.IndustrialPressScreen;
import com.la3ert.singularitycore.machine.ProcessingMachineScreen;
import com.la3ert.singularitycore.matter.MatterGeneratorScreen;
import com.la3ert.singularitycore.miner.VirtualMinerScreen;
import com.la3ert.singularitycore.smelter.OreSmelterScreen;
import com.la3ert.singularitycore.registry.ModDataComponents;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.registry.ModMenus;
import com.la3ert.singularitycore.solar.SolarAggregatorScreen;
import com.la3ert.singularitycore.solar.SolarPanelScreen;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = SingularityCore.MOD_ID, dist = Dist.CLIENT)
public class SingularityCoreClient {
    public SingularityCoreClient(ModContainer container, IEventBus modEventBus) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(SingularityCoreClient::onClientSetup);
        modEventBus.addListener(SingularityCoreClient::registerScreens);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ModItems.CONFIGURATION_CARD.get(),
                ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "configured"),
                (stack, level, entity, seed) -> stack.has(ModDataComponents.SIDE_CONFIG_CARD.get()) ? 1.0F : 0.0F
        ));
        SingularityCore.LOGGER.info("Singularity Core client setup complete");
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.MATTER_GENERATOR.get(), MatterGeneratorScreen::new);
        event.register(ModMenus.SOLAR_PANEL.get(), SolarPanelScreen::new);
        event.register(ModMenus.SOLAR_AGGREGATOR.get(), SolarAggregatorScreen::new);
        event.register(ModMenus.ELECTRIC_FURNACE.get(), ProcessingMachineScreen::new);
        event.register(ModMenus.ALLOY_SMELTER.get(), ProcessingMachineScreen::new);
        event.register(ModMenus.SINGULARITY_SYNTHESIZER.get(), ProcessingMachineScreen::new);
        event.register(ModMenus.SINGULARITY_ALLOY_SMELTER.get(), ProcessingMachineScreen::new);
        event.register(ModMenus.INDUSTRIAL_PRESS.get(), IndustrialPressScreen::new);
        event.register(ModMenus.VIRTUAL_MINER.get(), VirtualMinerScreen::new);
        event.register(ModMenus.ORE_SMELTER.get(), OreSmelterScreen::new);
        event.register(ModMenus.GALVANIC_CELL.get(), GalvanicCellScreen::new);
    }
}
