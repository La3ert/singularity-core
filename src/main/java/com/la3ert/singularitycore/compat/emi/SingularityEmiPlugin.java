package com.la3ert.singularitycore.compat.emi;

import com.la3ert.singularitycore.sideconfig.ISideConfigScreen;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.renderer.Rect2i;

@EmiEntrypoint
public class SingularityEmiPlugin implements EmiPlugin {
    public SingularityEmiPlugin() {}

    @Override
    public void register(EmiRegistry registry) {
        registry.addGenericExclusionArea((screen, consumer) -> {
            if (screen instanceof ISideConfigScreen sideScreen) {
                for (Rect2i rect : sideScreen.getSideConfigExtraAreas()) {
                    consumer.accept(new Bounds(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight()));
                }
            }
        });
    }
}
