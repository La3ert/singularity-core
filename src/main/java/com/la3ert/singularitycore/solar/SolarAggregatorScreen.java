package com.la3ert.singularitycore.solar;

import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.sideconfig.ISideConfigScreen;
import com.la3ert.singularitycore.sideconfig.SideConfigDrawer;
import com.la3ert.singularitycore.util.EnergyFormat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SolarAggregatorScreen extends AbstractContainerScreen<SolarAggregatorMenu> implements ISideConfigScreen {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/solar_aggregator.png");

    private static final int BAR_X = 8;
    private static final int BAR_Y = 72;
    private static final int BAR_W = 160;
    private static final int BAR_H = 8;

    private final SideConfigDrawer sideConfigDrawer;

    public SolarAggregatorScreen(SolarAggregatorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 218;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 128;
        this.sideConfigDrawer = new SideConfigDrawer(
                menu::getBlockPos,
                menu::getFrontFacing,
                menu::getSideConfig,
                ch -> ch == com.la3ert.singularitycore.sideconfig.SideChannel.ITEM,
                ch -> true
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
                guiGraphics.blit(TEXTURE, x + BAR_X, y + BAR_Y, 0, 222, filled, BAR_H);
            }
        }

        sideConfigDrawer.render(guiGraphics, this.font, x + this.imageWidth, y + 6, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 11, 11, 0x38BDF8, false);

        long fePerTick = menu.getFePerTick();
        String rateStr = EnergyFormat.formatRate(fePerTick);
        guiGraphics.drawString(this.font, rateStr, 11, 32, fePerTick > 0L ? 0x38BDF8 : 0x64748B, false);

        String countStr = Component.translatable("gui.singularitycore.aggregator.panels", menu.getTotalPanels()).getString();
        guiGraphics.drawString(this.font, countStr, 164 - this.font.width(countStr), 32, 0xE2E8F0, false);

        SolarEnvironment.DimCategory dim = menu.getDimCategory();
        SolarEnvironment.SkyStatus status = menu.getSkyStatus();
        String envLine = Component.translatable(dim.getTranslationKey()).getString()
                + " • " + Component.translatable(status.getTranslationKey()).getString();
        guiGraphics.drawString(this.font, envLine, 11, 44, status.getColor(), false);

        Component matrixLine;
        int matrixColor;
        if (menu.isAtmospherePenaltyApplied()) {
            int loss = 100 - menu.getEfficiencyPct();
            matrixLine = Component.translatable("gui.singularitycore.aggregator.matrix_atm", menu.getEfficiencyPct(), loss);
            matrixColor = 0xFBBF24;
        } else if (SolarEnvironment.isAdAstraLoaded() && !dim.isAtmospheric() && dim.hasSun()) {
            matrixLine = Component.translatable("gui.singularitycore.aggregator.matrix_vacuum", menu.getEfficiencyPct());
            matrixColor = 0x34D399;
        } else {
            matrixLine = Component.translatable("gui.singularitycore.aggregator.matrix_plain", menu.getEfficiencyPct());
            matrixColor = 0x34D399;
        }
        guiGraphics.drawString(this.font, matrixLine, 11, 55, matrixColor, false);

        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x334155, false);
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
