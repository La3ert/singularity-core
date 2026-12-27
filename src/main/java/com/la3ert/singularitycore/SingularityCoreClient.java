package com.la3ert.singularitycore;

import com.la3ert.singularitycore.matter.MatterGeneratorScreen;
import com.la3ert.singularitycore.registry.ModMenus;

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
        SingularityCore.LOGGER.info("Singularity Core client setup complete");
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.MATTER_GENERATOR.get(), MatterGeneratorScreen::new);
    }
}
