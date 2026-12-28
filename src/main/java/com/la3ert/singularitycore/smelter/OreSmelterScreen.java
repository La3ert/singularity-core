package com.la3ert.singularitycore.smelter;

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

public class OreSmelterScreen extends AbstractContainerScreen<OreSmelterMenu> implements ISideConfigScreen {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/ore_smelter.png");

    private static final int FE_BAR_X = 10;
    private static final int FE_BAR_Y = 30;
    private static final int FE_BAR_W = 12;
    private static final int FE_BAR_H = 79;

    private static final int ORE_SLOT_X = 35;
    private static final int ORE_SLOT_Y = 34;
    private static final int CATALYST_SLOT_X = 35;
    private static final int CATALYST_SLOT_Y = 58;

    private static final int PROG_X = 62;
    private static final int PROG_Y = 49;
    private static final int PROG_W = 36;
    private static final int PROG_H = 12;

    private final SideConfigDrawer sideConfigDrawer;
    private final UpgradeDrawer upgradeDrawer;

    public OreSmelterScreen(OreSmelterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 214;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 122;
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
                () -> menu.getSlot(OreSmelterMenu.SPEED_SLOT).hasItem(),
                () -> menu.getSlot(OreSmelterMenu.PARALLEL_SLOT).hasItem(),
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
        return this.leftPos + OreSmelterMenu.UPGRADE_DRAWER_X;
    }

    private int getUpgradeY() {
        return sideConfigDrawer.isExpanded()
                ? this.topPos + 140
                : this.topPos + OreSmelterMenu.UPGRADE_DRAWER_Y;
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
            int filled = (int) Math.round(ratio * FE_BAR_H);
            if (filled > 0) {
                int dy = FE_BAR_H - filled;
                guiGraphics.blit(TEXTURE, x + FE_BAR_X, y + FE_BAR_Y + dy, 176, dy, FE_BAR_W, filled);
            }
        }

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
        guiGraphics.drawString(this.font, this.title, 11, 11, 0xFB923C, false);

        int status = menu.getStatus();
        long fePerTick = menu.getFePerTick();

        Component statusText;
        int statusColor;
        switch (status) {
            case OreSmelterBlockEntity.STATUS_NO_ENERGY -> {
                statusText = Component.translatable("gui.singularitycore.status.no_energy");
                statusColor = 0xF87171;
            }
            case OreSmelterBlockEntity.STATUS_OUTPUT_FULL -> {
                statusText = Component.translatable("gui.singularitycore.status.output_full");
                statusColor = 0xFBBF24;
            }
            case OreSmelterBlockEntity.STATUS_ACTIVE -> {
                statusText = Component.literal(EnergyFormat.formatRate(fePerTick));
                statusColor = 0x38BDF8;
            }
            default -> {
                statusText = Component.translatable("gui.singularitycore.status.idle");
                statusColor = 0x64748B;
            }
        }
        guiGraphics.drawString(this.font, statusText, 32, 90, statusColor, false);

        String capBadge = UpgradeDrawer.formatCompact(menu.getSlotCapacityDefault()) + "/sl";
        int capX = 164 - this.font.width(capBadge);
        if (32 + this.font.width(statusText) + 6 <= capX) {
            guiGraphics.drawString(this.font, capBadge, capX, 90,
                    menu.getParallelTier() > 0 ? 0xFBBF24 : 0x64748B, false);
        }

        int catTier = menu.getCatalystTier();
        int minY = menu.getMinYield();
        int maxY = menu.getMaxYield();
        int parallel = Math.max(1, menu.getActiveParallel());
        int ticks = menu.getActiveTicks();

        StringBuilder sb = new StringBuilder();
        sb.append(minY).append('–').append(maxY);
        if (catTier > 0) {
            sb.append(" T").append(catTier);
        }
        sb.append("  ×").append(parallel);
        if (ticks > 0) {
            sb.append("  ").append(ticks).append('t');
        }
        String infoLine = sb.toString();
        guiGraphics.drawString(this.font, infoLine, 32, 102,
                status == OreSmelterBlockEntity.STATUS_ACTIVE ? 0xFDE047 : 0x94A3B8, false);

        if (menu.isHeatBonusActive()) {
            String heatBadge = "HEAT";
            int hx = 164 - this.font.width(heatBadge);
            if (32 + this.font.width(infoLine) + 4 <= hx) {
                guiGraphics.drawString(this.font, heatBadge, hx, 102, 0xFB923C, false);
            }
        }

        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x334155, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
        sideConfigDrawer.renderTooltip(guiGraphics, this.font, getSideConfigX(), getSideConfigY(), mouseX, mouseY);
        upgradeDrawer.renderTooltip(guiGraphics, this.font, getUpgradeX(), getUpgradeY(), mouseX, mouseY);

        if (isHovering(ORE_SLOT_X, ORE_SLOT_Y, 16, 16, mouseX, mouseY) && menu.getInputStack().isEmpty()) {
            guiGraphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.singularitycore.smelter.slot.ore").withStyle(ChatFormatting.GOLD),
                    Component.translatable("gui.singularitycore.smelter.slot.ore_hint").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
            return;
        }

        if (isHovering(CATALYST_SLOT_X, CATALYST_SLOT_Y, 16, 16, mouseX, mouseY) && menu.getCatalystStack().isEmpty()) {
            guiGraphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.singularitycore.smelter.slot.catalyst").withStyle(ChatFormatting.LIGHT_PURPLE),
                    Component.translatable("gui.singularitycore.smelter.slot.catalyst_hint").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
            return;
        }

        if (isHovering(FE_BAR_X - 1, FE_BAR_Y - 1, FE_BAR_W + 2, FE_BAR_H + 2, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(EnergyFormat.formatExactFe(menu.getStoredEnergy()) + " / "
                                    + EnergyFormat.formatExactFe(menu.getCapacity()))
                            .withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.singularitycore.tooltip.usage", EnergyFormat.formatRate(menu.getFePerTick()))
                            .withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
            return;
        }

        if (isHovering(PROG_X - 1, PROG_Y - 1, PROG_W + 2, PROG_H + 2, mouseX, mouseY)) {
            double pct = menu.getProgressPermille() / 10.0;
            guiGraphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(String.format("%.1f%%", pct)).withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.singularitycore.tooltip.batch",
                                    EnergyFormat.formatExactFe(menu.getBatchEnergy()),
                                    menu.getActiveParallel(),
                                    menu.getActiveTicks())
                            .withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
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
