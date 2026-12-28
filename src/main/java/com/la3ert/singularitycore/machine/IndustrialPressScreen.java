package com.la3ert.singularitycore.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.inventory.BigItemSlot;
import com.la3ert.singularitycore.sideconfig.ISideConfigScreen;
import com.la3ert.singularitycore.sideconfig.SideChannel;
import com.la3ert.singularitycore.sideconfig.SideConfigDrawer;
import com.la3ert.singularitycore.upgrade.UpgradeDrawer;
import com.la3ert.singularitycore.util.EnergyFormat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class IndustrialPressScreen extends AbstractContainerScreen<IndustrialPressMenu> implements ISideConfigScreen {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/industrial_press.png");

    private static final int FE_BAR_X = 10;
    private static final int FE_BAR_Y = 30;
    private static final int FE_BAR_W = 12;
    private static final int FE_BAR_H = 69;

    private static final int TEMPLATE_SLOT_X = 44;
    private static final int TEMPLATE_SLOT_Y = 43;

    private static final int PROG_X = 97;
    private static final int PROG_Y = 45;
    private static final int PROG_W = 32;
    private static final int PROG_H = 12;

    private final SideConfigDrawer sideConfigDrawer;
    private final UpgradeDrawer upgradeDrawer;

    public IndustrialPressScreen(IndustrialPressMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 112;
        this.sideConfigDrawer = new SideConfigDrawer(
                menu::getBlockPos,
                menu::getFrontFacing,
                menu::getSideConfig,
                ch -> ch == SideChannel.ITEM,
                ch -> ch == SideChannel.ITEM
        );
        this.upgradeDrawer = new UpgradeDrawer(
                menu::getSpeedTier,
                menu::getParallelTier,
                () -> menu.getSlot(IndustrialPressMenu.SPEED_SLOT).hasItem(),
                () -> menu.getSlot(IndustrialPressMenu.PARALLEL_SLOT).hasItem(),
                menu::setUpgradesOpen
        );
    }

    private int getSideConfigX() {
        return this.leftPos + this.imageWidth;
    }

    private int getSideConfigY() {
        return this.topPos + 6;
    }

    private int getUpgradeX() {
        return this.leftPos + IndustrialPressMenu.UPGRADE_DRAWER_X;
    }

    private int getUpgradeY() {
        return sideConfigDrawer.isExpanded()
                ? this.topPos + 140
                : this.topPos + IndustrialPressMenu.UPGRADE_DRAWER_Y;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Vertical 64-bit FE energy bar (fills upward)
        long stored = menu.getStoredEnergy();
        long cap = menu.getCapacity();
        if (cap > 0L && stored > 0L) {
            double ratio = Math.min(1.0, (double) stored / (double) cap);
            int filled = (int) Math.round(ratio * FE_BAR_H);
            if (filled > 0) {
                int dy = FE_BAR_H - filled;
                guiGraphics.blit(TEXTURE, x + FE_BAR_X, y + FE_BAR_Y + dy, 176, dy, FE_BAR_W, filled);
            }
        }

        // Horizontal progress bar (fills right)
        int permille = menu.getProgressPermille();
        if (permille > 0) {
            int filled = (int) Math.round((permille / 1000.0) * PROG_W);
            if (filled > 0) {
                guiGraphics.blit(TEXTURE, x + PROG_X, y + PROG_Y, 188, 0, filled, PROG_H);
            }
        }

        sideConfigDrawer.render(guiGraphics, this.font, getSideConfigX(), getSideConfigY(), mouseX, mouseY);
        upgradeDrawer.render(guiGraphics, this.font, getUpgradeX(), getUpgradeY(), mouseX, mouseY);
    }

    @Override
    protected void renderSlotContents(GuiGraphics guiGraphics, ItemStack itemstack, Slot slot, @Nullable String countString) {
        if (slot instanceof BigItemSlot bigSlot) {
            super.renderSlotContents(guiGraphics, itemstack, slot, "");
            int count = bigSlot.getActualCount();
            if (count > 1) {
                String label = UpgradeDrawer.formatCompact(count);
                float scale = count >= 100 ? 0.65F : 1.0F;
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(0.0F, 0.0F, 200.0F);
                if (scale < 1.0F) {
                    guiGraphics.pose().scale(scale, scale, 1.0F);
                    int tx = Math.round((slot.x + 17) / scale) - this.font.width(label);
                    int ty = Math.round((slot.y + 17) / scale) - this.font.lineHeight;
                    guiGraphics.drawString(this.font, label, tx, ty, 0xFFFFFF, true);
                } else {
                    guiGraphics.drawString(this.font, label,
                            slot.x + 17 - this.font.width(label), slot.y + 9, 0xFFFFFF, true);
                }
                guiGraphics.pose().popPose();
            }
            return;
        }
        super.renderSlotContents(guiGraphics, itemstack, slot, countString);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (this.hoveredSlot instanceof BigItemSlot bigSlot && bigSlot.hasItem()) {
            int count = bigSlot.getActualCount();
            int cap = bigSlot.getCapacityForCurrent();
            lines.add(Component.translatable("gui.singularitycore.slot.stored_cap",
                            formatWithSpaces(count), formatWithSpaces(cap))
                    .withStyle(ChatFormatting.AQUA));
        }
        return lines;
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 11, 11, 0x7DD3FC, false);

        int status = menu.getStatus();
        long fePerTick = menu.getFePerTick();

        // Line 1 of telemetry panel (y=79): live FE/t or status warning + right-aligned slot cap
        Component statusText;
        int statusColor;
        if (status == AbstractProcessingMachineBlockEntity.STATUS_NO_TEMPLATE) {
            statusText = Component.translatable("gui.singularitycore.status.no_template");
            statusColor = 0xFBBF24;
        } else if (status == AbstractProcessingMachineBlockEntity.STATUS_NO_ENERGY) {
            statusText = Component.translatable("gui.singularitycore.status.no_energy");
            statusColor = 0xF87171;
        } else if (status == AbstractProcessingMachineBlockEntity.STATUS_OUTPUT_FULL) {
            statusText = Component.translatable("gui.singularitycore.status.output_full");
            statusColor = 0xFBBF24;
        } else if (status == AbstractProcessingMachineBlockEntity.STATUS_ACTIVE) {
            statusText = Component.literal(EnergyFormat.formatRate(fePerTick));
            statusColor = 0x38BDF8;
        } else {
            statusText = Component.translatable("gui.singularitycore.status.idle");
            statusColor = 0x64748B;
        }
        guiGraphics.drawString(this.font, statusText, 32, 79, statusColor, false);

        int parallel = Math.max(1, menu.getActiveParallel());
        String capBadge = UpgradeDrawer.formatCompact(menu.getSlotCapacityDefault()) + "/sl";
        int capX = 164 - this.font.width(capBadge);
        if (32 + this.font.width(statusText) + 6 <= capX) {
            guiGraphics.drawString(this.font, capBadge, capX, 79,
                    menu.getParallelTier() > 0 ? 0xFBBF24 : 0x64748B, false);
        }

        // Line 2 of telemetry panel (y=91): parallelism & recipe duration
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
        sideConfigDrawer.renderTooltip(guiGraphics, this.font, getSideConfigX(), getSideConfigY(), mouseX, mouseY);
        upgradeDrawer.renderTooltip(guiGraphics, this.font, getUpgradeX(), getUpgradeY(), mouseX, mouseY);

        if (isHovering(TEMPLATE_SLOT_X, TEMPLATE_SLOT_Y, 16, 16, mouseX, mouseY) && menu.getTemplateStack().isEmpty()) {
            List<Component> lines = List.of(
                    Component.translatable("gui.singularitycore.press.slot.template")
                            .withStyle(ChatFormatting.GOLD),
                    Component.translatable("gui.singularitycore.press.slot.template_hint")
                            .withStyle(ChatFormatting.GRAY)
            );
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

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
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean sideWasOpen = sideConfigDrawer.isExpanded();
        if (sideConfigDrawer.mouseClicked(getSideConfigX(), getSideConfigY(), mouseX, mouseY, button)) {
            if (!sideWasOpen && sideConfigDrawer.isExpanded()) {
                upgradeDrawer.setExpanded(false);
            }
            return true;
        }

        boolean upgWasOpen = upgradeDrawer.isExpanded();
        if (upgradeDrawer.mouseClicked(getUpgradeX(), getUpgradeY(), mouseX, mouseY, button)) {
            if (!upgWasOpen && upgradeDrawer.isExpanded()) {
                sideConfigDrawer.setExpanded(false);
            }
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        if (sideConfigDrawer.isMouseOver(getSideConfigX(), getSideConfigY(), mouseX, mouseY)) {
            return false;
        }
        if (upgradeDrawer.isMouseOver(getUpgradeX(), getUpgradeY(), mouseX, mouseY)) {
            return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton);
    }

    @Override
    public List<Rect2i> getSideConfigExtraAreas() {
        return List.of(
                sideConfigDrawer.getBounds(getSideConfigX(), getSideConfigY()),
                upgradeDrawer.getBounds(getUpgradeX(), getUpgradeY())
        );
    }

    private static String formatWithSpaces(int value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }
}
