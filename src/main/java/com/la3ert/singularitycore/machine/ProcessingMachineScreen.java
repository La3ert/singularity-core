package com.la3ert.singularitycore.machine;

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

public class ProcessingMachineScreen extends AbstractContainerScreen<ProcessingMachineMenu> implements ISideConfigScreen {
    private static final ResourceLocation TEXTURE_FURNACE =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/electric_furnace.png");
    private static final ResourceLocation TEXTURE_ALLOY =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/alloy_smelter.png");

    private static final int FE_BAR_X = 10;
    private static final int FE_BAR_Y = 30;
    private static final int FE_BAR_W = 12;
    private static final int FE_BAR_H = 69;

    private static final int PROG_X = 97;
    private static final int PROG_Y = 46;
    private static final int PROG_W = 24;
    private static final int PROG_H = 12;

    private static final int SPEED_SLOT_X = 29;
    private static final int SPEED_SLOT_Y = 34;
    private static final int PARALLEL_SLOT_X = 29;
    private static final int PARALLEL_SLOT_Y = 52;

    private final SideConfigDrawer sideConfigDrawer;
    private final ResourceLocation texture;
    private final int titleColor;

    public ProcessingMachineScreen(ProcessingMachineMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 112;
        this.texture = menu.isAlloySmelter() ? TEXTURE_ALLOY : TEXTURE_FURNACE;
        this.titleColor = menu.isAlloySmelter() ? 0xC084FC : 0xF59E0B;
        this.sideConfigDrawer = new SideConfigDrawer(
                menu::getBlockPos,
                menu::getFrontFacing,
                menu::getSideConfig,
                ch -> ch == SideChannel.ITEM,
                ch -> ch == SideChannel.ITEM
        );
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(texture, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Vertical 64-bit FE energy bar (fills upward)
        long stored = menu.getStoredEnergy();
        long cap = menu.getCapacity();
        if (cap > 0L && stored > 0L) {
            double ratio = Math.min(1.0, (double) stored / (double) cap);
            int filled = (int) Math.round(ratio * FE_BAR_H);
            if (filled > 0) {
                int dy = FE_BAR_H - filled;
                guiGraphics.blit(texture, x + FE_BAR_X, y + FE_BAR_Y + dy, 176, dy, FE_BAR_W, filled);
            }
        }

        // Horizontal progress bar (fills right)
        int permille = menu.getProgressPermille();
        if (permille > 0) {
            int filled = (int) Math.round((permille / 1000.0) * PROG_W);
            if (filled > 0) {
                guiGraphics.blit(texture, x + PROG_X, y + PROG_Y, 188, 0, filled, PROG_H);
            }
        }

        sideConfigDrawer.render(guiGraphics, this.font, x + this.imageWidth, y + 6, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 11, 11, titleColor, false);

        int status = menu.getStatus();
        long fePerTick = menu.getFePerTick();

        // Line 1 of telemetry panel (y=79): live FE/t or status warning
        if (status == AbstractProcessingMachineBlockEntity.STATUS_NO_ENERGY) {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.singularitycore.status.no_energy"),
                    32, 79, 0xF87171, false);
        } else if (status == AbstractProcessingMachineBlockEntity.STATUS_OUTPUT_FULL) {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.singularitycore.status.output_full"),
                    32, 79, 0xFBBF24, false);
        } else if (status == AbstractProcessingMachineBlockEntity.STATUS_ACTIVE) {
            guiGraphics.drawString(this.font,
                    EnergyFormat.formatRate(fePerTick),
                    32, 79, 0x38BDF8, false);
        } else {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.singularitycore.status.idle"),
                    32, 79, 0x64748B, false);
        }

        // Line 2 of telemetry panel (y=91): parallelism & speed / recipe duration
        int parallel = Math.max(1, menu.getActiveParallel());
        int ticks = menu.getActiveTicks();
        String infoLine;
        if (ticks > 0) {
            infoLine = "×" + parallel + "   " + ticks + " t";
        } else if (menu.getSpeedTier() == 8) {
            infoLine = "×" + parallel + "   1 t";
        } else {
            infoLine = "×" + parallel;
        }
        guiGraphics.drawString(this.font, infoLine, 32, 91,
                status == AbstractProcessingMachineBlockEntity.STATUS_ACTIVE ? 0x34D399 : 0x94A3B8, false);

        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x334155, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
        sideConfigDrawer.renderTooltip(guiGraphics, this.font, this.leftPos + this.imageWidth, this.topPos + 6, mouseX, mouseY);

        // Energy bar tooltip
        if (isHovering(FE_BAR_X - 1, FE_BAR_Y - 1, FE_BAR_W + 2, FE_BAR_H + 2, mouseX, mouseY)) {
            List<Component> lines = List.of(
                    Component.literal(EnergyFormat.formatExactFe(menu.getStoredEnergy()) + " / "
                                    + EnergyFormat.formatExactFe(menu.getCapacity()))
                            .withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.singularitycore.tooltip.usage", EnergyFormat.formatRate(menu.getFePerTick()))
                            .withStyle(ChatFormatting.GRAY)
            );
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Progress bar tooltip
        if (isHovering(PROG_X - 1, PROG_Y - 1, PROG_W + 2, PROG_H + 2, mouseX, mouseY)) {
            double pct = menu.getProgressPermille() / 10.0;
            List<Component> lines = List.of(
                    Component.literal(String.format("%.1f%%", pct)).withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.singularitycore.tooltip.batch",
                                    EnergyFormat.formatExactFe(menu.getBatchEnergy()),
                                    menu.getActiveParallel(),
                                    menu.getActiveTicks())
                            .withStyle(ChatFormatting.GRAY)
            );
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Empty upgrade slot hints
        if (!menu.getSlot(ProcessingMachineMenu.SPEED_SLOT).hasItem()
                && isHovering(SPEED_SLOT_X, SPEED_SLOT_Y, 16, 16, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font,
                    List.of(Component.translatable("gui.singularitycore.slot.speed_upgrade").withStyle(ChatFormatting.AQUA)),
                    mouseX, mouseY);
            return;
        }
        if (!menu.getSlot(ProcessingMachineMenu.PARALLEL_SLOT).hasItem()
                && isHovering(PARALLEL_SLOT_X, PARALLEL_SLOT_Y, 16, 16, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font,
                    List.of(Component.translatable("gui.singularitycore.slot.parallel_upgrade").withStyle(ChatFormatting.GREEN)),
                    mouseX, mouseY);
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
