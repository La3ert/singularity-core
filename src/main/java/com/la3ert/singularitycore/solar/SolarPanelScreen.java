package com.la3ert.singularitycore.solar;

import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.sideconfig.ISideConfigScreen;
import com.la3ert.singularitycore.sideconfig.SideChannel;
import com.la3ert.singularitycore.sideconfig.SideConfigDrawer;
import com.la3ert.singularitycore.util.EnergyFormat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SolarPanelScreen extends AbstractContainerScreen<SolarPanelMenu> implements ISideConfigScreen {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/solar_panel.png");

    private static final int BAR_X = 9;
    private static final int BAR_Y = 114;
    private static final int BAR_W = 158;
    private static final int BAR_H = 12;

    private final SideConfigDrawer sideConfigDrawer;

    public SolarPanelScreen(SolarPanelMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 144;
        this.sideConfigDrawer = new SideConfigDrawer(
                menu::getBlockPos,
                menu::getFrontFacing,
                menu::getSideConfig,
                ch -> false,
                ch -> ch == SideChannel.ENERGY,
                List.of(SideChannel.ENERGY)
        );
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        long stored = menu.getStoredEnergy();
        long cap = menu.getCapacity();
        if (cap > 0L && stored > 0L) {
            double ratio = Math.min(1.0, (double) stored / (double) cap);
            int filled = (int) Math.round(ratio * BAR_W);
            if (filled > 0) {
                guiGraphics.blit(TEXTURE, x + BAR_X, y + BAR_Y, 0, 220, filled, BAR_H);
            }
        }

        sideConfigDrawer.render(guiGraphics, this.font, x + this.imageWidth, y + 6, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        SolarPanelTier tier = menu.getTier();
        guiGraphics.drawString(this.font, this.title, 11, 11, tier.getColor(), false);

        long fePerTick = menu.getFePerTick();
        String rateStr = EnergyFormat.formatRate(fePerTick);
        guiGraphics.drawString(this.font, rateStr, 11, 34, fePerTick > 0L ? 0x38BDF8 : 0x64748B, false);

        String multStr = SolarEnvironment.formatMultiplier(menu.getEffectiveMult());
        int multW = this.font.width(multStr);
        int multColor = menu.getEffectiveMult() > 1.0 ? 0x34D399 : (menu.getEffectiveMult() > 0.0 ? 0xFBBF24 : 0xF87171);
        guiGraphics.drawString(this.font, multStr, 164 - multW, 34, multColor, false);

        SolarEnvironment.DimCategory dim = menu.getDimCategory();
        guiGraphics.drawString(this.font, Component.translatable(dim.getTranslationKey()), 11, 49, 0xE2E8F0, false);

        SolarEnvironment.SkyStatus status = menu.getSkyStatus();
        guiGraphics.drawString(this.font, Component.translatable(status.getTranslationKey()), 11, 64, status.getColor(), false);

        Component baseLine = Component.translatable("gui.singularitycore.solar.base",
                EnergyFormat.formatRate(tier.getBaseFePerTick()));
        guiGraphics.drawString(this.font, baseLine, 11, 79, 0x94A3B8, false);

        if (SolarEnvironment.isAdAstraLoaded()) {
            String dimMultStr = SolarEnvironment.formatMultiplier(menu.getDimMult());
            guiGraphics.drawString(this.font, dimMultStr, 164 - this.font.width(dimMultStr), 79, 0x94A3B8, false);
        }

        long stored = menu.getStoredEnergy();
        long cap = menu.getCapacity();
        double pct = cap > 0L ? Math.min(100.0, (double) stored * 100.0 / (double) cap) : 0.0;
        guiGraphics.drawString(this.font, Component.translatable("gui.singularitycore.solar.buffer"), 9, 100, 0x334155, false);
        String pctStr = String.format("%.1f%%", pct);
        guiGraphics.drawString(this.font, pctStr, 166 - this.font.width(pctStr), 100, 0x334155, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
        sideConfigDrawer.renderTooltip(guiGraphics, this.font, this.leftPos + this.imageWidth, this.topPos + 6, mouseX, mouseY);

        if (isHovering(BAR_X - 1, BAR_Y - 1, BAR_W + 2, BAR_H + 2, mouseX, mouseY)) {
            List<Component> lines = List.of(
                    Component.literal(EnergyFormat.formatExactFe(menu.getStoredEnergy()) + " / "
                                    + EnergyFormat.formatExactFe(menu.getCapacity()))
                            .withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.singularitycore.solar.output", EnergyFormat.formatRate(menu.getFePerTick()))
                            .withStyle(ChatFormatting.GRAY)
            );
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (sideConfigDrawer.mouseClicked(this.leftPos + this.imageWidth, this.topPos + 6, mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        if (sideConfigDrawer.isMouseOver(guiLeft + this.imageWidth, guiTop + 6, mouseX, mouseY)) {
            return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton);
    }

    @Override
    public List<Rect2i> getSideConfigExtraAreas() {
        return List.of(sideConfigDrawer.getBounds(this.leftPos + this.imageWidth, this.topPos + 6));
    }
}
