package com.la3ert.singularitycore.galvanic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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

public class GalvanicCellScreen extends AbstractContainerScreen<GalvanicCellMenu> implements ISideConfigScreen {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/galvanic_cell.png");

    private static final int WATER_X = 10;
    private static final int WATER_Y = 30;
    private static final int BAR_W = 12;
    private static final int BAR_H = 69;

    private static final int FE_X = 154;
    private static final int FE_Y = 30;

    private static final int ANODE_BAR_X = 52;
    private static final int ANODE_BAR_Y = 91;
    private static final int ELEC_BAR_X = 52;
    private static final int ELEC_BAR_Y = 98;
    private static final int MICRO_W = 64;
    private static final int MICRO_H = 4;

    private final SideConfigDrawer sideConfigDrawer;

    public GalvanicCellScreen(GalvanicCellMenu menu, Inventory playerInventory, Component title) {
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
                ch -> true
        );
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Vertical Water Tank bar (fills upward from u=188, v=0)
        int waterMb = menu.getWaterMb();
        int waterCap = menu.getWaterCapacityMb();
        if (waterMb > 0 && waterCap > 0) {
            int filled = (int) Math.round(Math.min(1.0, (double) waterMb / (double) waterCap) * BAR_H);
            if (filled > 0) {
                int dy = BAR_H - filled;
                guiGraphics.blit(TEXTURE, x + WATER_X, y + WATER_Y + dy, 188, dy, BAR_W, filled);
            }
        }

        // Vertical FE Buffer bar (fills upward from u=176, v=0)
        long stored = menu.getStoredEnergy();
        long cap = menu.getEnergyCapacity();
        if (stored > 0L && cap > 0L) {
            int filled = (int) Math.round(Math.min(1.0, (double) stored / (double) cap) * BAR_H);
            if (filled > 0) {
                int dy = BAR_H - filled;
                guiGraphics.blit(TEXTURE, x + FE_X, y + FE_Y + dy, 176, dy, BAR_W, filled);
            }
        }

        // Anode dissolution charge bar (amber, u=176, v=72)
        int anodePermille = menu.getAnodePermille();
        if (anodePermille > 0) {
            int filled = (int) Math.round((anodePermille / 1000.0) * MICRO_W);
            if (filled > 0) {
                guiGraphics.blit(TEXTURE, x + ANODE_BAR_X, y + ANODE_BAR_Y, 176, 72, filled, MICRO_H);
            }
        }

        // Electrolyte ionic charge bar (emerald-cyan, u=176, v=78)
        int elecPermille = menu.getElectrolytePermille();
        if (elecPermille > 0) {
            int filled = (int) Math.round((elecPermille / 1000.0) * MICRO_W);
            if (filled > 0) {
                guiGraphics.blit(TEXTURE, x + ELEC_BAR_X, y + ELEC_BAR_Y, 176, 78, filled, MICRO_H);
            }
        }

        sideConfigDrawer.render(guiGraphics, this.font, x + this.imageWidth, y + 6, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Header title
        guiGraphics.drawString(this.font, this.title, 11, 11, 0xF59E0B, false);

        int status = menu.getStatus();
        double voltageV = menu.getVoltageMv() / 1000.0;
        double currentA = menu.getCurrentMa() / 1000.0;
        double resistanceOhm = menu.getResistanceMOhm() / 1000.0;
        long fePerTick = menu.getFePerTick();

        // Telemetry Line 1 (y=31): Live Voltage & Current OR clear status message
        if (status == GalvanicCellBlockEntity.STATUS_ACTIVE) {
            String vi = String.format(Locale.ROOT, "%.2f V  •  %.2f A", voltageV, currentA);
            guiGraphics.drawString(this.font, vi, 31, 31, 0xE2E8F0, false);
        } else {
            Component statusComp = switch (status) {
                case GalvanicCellBlockEntity.STATUS_SAME_METAL ->
                        Component.translatable("gui.singularitycore.galvanic.status.same_metal");
                case GalvanicCellBlockEntity.STATUS_NO_ELECTROLYTE ->
                        Component.translatable("gui.singularitycore.galvanic.status.no_electrolyte");
                case GalvanicCellBlockEntity.STATUS_NO_WATER ->
                        Component.translatable("gui.singularitycore.galvanic.status.no_water");
                case GalvanicCellBlockEntity.STATUS_OUTPUT_FULL ->
                        Component.translatable("gui.singularitycore.status.output_full");
                case GalvanicCellBlockEntity.STATUS_BUFFER_FULL ->
                        Component.translatable("gui.singularitycore.galvanic.status.buffer_full");
                case GalvanicCellBlockEntity.STATUS_NO_CATHODE ->
                        Component.translatable("gui.singularitycore.galvanic.status.no_cathode");
                default ->
                        Component.translatable("gui.singularitycore.galvanic.status.idle");
            };
            int color = switch (status) {
                case GalvanicCellBlockEntity.STATUS_NO_WATER -> 0x60A5FA;
                case GalvanicCellBlockEntity.STATUS_SAME_METAL,
                     GalvanicCellBlockEntity.STATUS_NO_CATHODE -> 0xF87171;
                case GalvanicCellBlockEntity.STATUS_OUTPUT_FULL,
                     GalvanicCellBlockEntity.STATUS_NO_ELECTROLYTE -> 0xFBBF24;
                case GalvanicCellBlockEntity.STATUS_BUFFER_FULL -> 0x34D399;
                default -> 0x94A3B8;
            };
            guiGraphics.drawString(this.font, statusComp, 31, 31, color, false);
        }

        // Telemetry Line 2 (y=40): FE/t on left + R_int (Ohms) on right
        String feStr = (fePerTick > 0L ? "+" : "") + EnergyFormat.formatRate(fePerTick);
        guiGraphics.drawString(this.font, feStr, 31, 40, fePerTick > 0L ? 0x34D399 : 0x64748B, false);
        if (resistanceOhm > 0.0) {
            String rStr = String.format(Locale.ROOT, "%.1f Ω", resistanceOhm);
            int rx = 145 - this.font.width(rStr);
            if (31 + this.font.width(feStr) + 4 <= rx) {
                guiGraphics.drawString(this.font, rStr, rx, 40, 0xFBBF24, false);
            }
        }

        // Telemetry Line 3 (y=49): Live redox pair & potential difference
        GalvanicMetal anode = menu.getAnodeMetal();
        GalvanicMetal cathode = menu.getCathodeMetal();
        if (anode != null && cathode != null) {
            String pair = anode.getSymbol() + " (−) → " + cathode.getSymbol() + " (+)";
            guiGraphics.drawString(this.font, pair, 31, 49, 0x38BDF8, false);
            if (status != GalvanicCellBlockEntity.STATUS_ACTIVE && voltageV > 0.0) {
                String vStr = String.format(Locale.ROOT, "%.2fV", voltageV);
                int vx = 145 - this.font.width(vStr);
                if (31 + this.font.width(pair) + 4 <= vx) {
                    guiGraphics.drawString(this.font, vStr, vx, 49, 0x94A3B8, false);
                }
            }
        } else {
            guiGraphics.drawString(this.font, "E = E°(+) − E°(−)", 31, 49, 0x475569, false);
        }

        // Polarity indicators right above Electrode A (x=52) and Electrode B (x=100)
        int anodeSide = menu.getAnodeSlotSide();
        if (anodeSide == 1) {
            guiGraphics.drawString(this.font, "−", 58, 60, 0xF87171, false);
            guiGraphics.drawString(this.font, "+", 106, 60, 0x38BDF8, false);
        } else if (anodeSide == 2) {
            guiGraphics.drawString(this.font, "+", 58, 60, 0x38BDF8, false);
            guiGraphics.drawString(this.font, "−", 106, 60, 0xF87171, false);
        }

        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x334155, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
        sideConfigDrawer.renderTooltip(guiGraphics, this.font, this.leftPos + this.imageWidth, this.topPos + 6, mouseX, mouseY);

        // Water tank tooltip
        if (isHovering(WATER_X - 1, WATER_Y - 1, BAR_W + 2, BAR_H + 2, mouseX, mouseY)) {
            List<Component> lines = List.of(
                    Component.translatable("gui.singularitycore.galvanic.water_tank",
                                    menu.getWaterMb(), menu.getWaterCapacityMb())
                            .withStyle(ChatFormatting.BLUE),
                    Component.translatable("gui.singularitycore.galvanic.water_hint")
                            .withStyle(ChatFormatting.GRAY)
            );
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // FE buffer tooltip
        if (isHovering(FE_X - 1, FE_Y - 1, BAR_W + 2, BAR_H + 2, mouseX, mouseY)) {
            List<Component> lines = List.of(
                    Component.literal(EnergyFormat.formatExactFe(menu.getStoredEnergy()) + " / "
                                    + EnergyFormat.formatExactFe(menu.getEnergyCapacity()))
                            .withStyle(ChatFormatting.AQUA),
                    Component.translatable("gui.singularitycore.solar.output", EnergyFormat.formatRate(menu.getFePerTick()))
                            .withStyle(ChatFormatting.GREEN)
            );
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Anode charge micro-bar tooltip
        if (isHovering(ANODE_BAR_X - 1, ANODE_BAR_Y - 1, MICRO_W + 2, MICRO_H + 2, mouseX, mouseY)) {
            String pct = String.format(Locale.ROOT, "%.1f%%", menu.getAnodePermille() / 10.0);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.singularitycore.galvanic.anode_bar", pct)
                    .withStyle(ChatFormatting.GOLD));
            GalvanicMetal anode = menu.getAnodeMetal();
            if (anode != null) {
                lines.add(Component.literal(String.format(Locale.ROOT, "%s (E° = %+.2f V, z=%d)",
                                anode.getSymbol(), anode.getStandardPotentialV(), anode.getValence()))
                        .withStyle(ChatFormatting.GRAY));
            }
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Electrolyte charge micro-bar tooltip
        if (isHovering(ELEC_BAR_X - 1, ELEC_BAR_Y - 1, MICRO_W + 2, MICRO_H + 2, mouseX, mouseY)) {
            String pct = String.format(Locale.ROOT, "%.1f%%", menu.getElectrolytePermille() / 10.0);
            List<Component> lines = List.of(
                    Component.translatable("gui.singularitycore.galvanic.electrolyte_bar", pct)
                            .withStyle(ChatFormatting.GREEN),
                    Component.translatable("gui.singularitycore.galvanic.resistance",
                                    String.format(Locale.ROOT, "%.2f", menu.getResistanceMOhm() / 1000.0))
                            .withStyle(ChatFormatting.GRAY)
            );
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Empty slot tooltips
        if (!menu.getSlot(GalvanicCellMenu.BUCKET_SLOT).hasItem()
                && isHovering(28, 76, 16, 16, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font,
                    List.of(Component.translatable("gui.singularitycore.galvanic.slot.bucket").withStyle(ChatFormatting.BLUE)),
                    mouseX, mouseY);
        } else if (!menu.getSlot(GalvanicCellMenu.ELECTRODE_A_SLOT).hasItem()
                && isHovering(52, 70, 16, 16, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font,
                    List.of(
                            Component.translatable("gui.singularitycore.galvanic.slot.electrode").withStyle(ChatFormatting.GOLD),
                            Component.translatable("gui.singularitycore.galvanic.slot.electrode_hint").withStyle(ChatFormatting.GRAY)
                    ),
                    mouseX, mouseY);
        } else if (!menu.getSlot(GalvanicCellMenu.ELECTRODE_B_SLOT).hasItem()
                && isHovering(100, 70, 16, 16, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font,
                    List.of(
                            Component.translatable("gui.singularitycore.galvanic.slot.electrode").withStyle(ChatFormatting.GOLD),
                            Component.translatable("gui.singularitycore.galvanic.slot.electrode_hint").withStyle(ChatFormatting.GRAY)
                    ),
                    mouseX, mouseY);
        } else if (!menu.getSlot(GalvanicCellMenu.ELECTROLYTE_SLOT).hasItem()
                && isHovering(76, 70, 16, 16, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font,
                    List.of(
                            Component.translatable("gui.singularitycore.galvanic.slot.electrolyte").withStyle(ChatFormatting.GREEN),
                            Component.translatable("gui.singularitycore.galvanic.slot.electrolyte_dry").withStyle(ChatFormatting.GRAY),
                            Component.translatable("gui.singularitycore.galvanic.slot.electrolyte_wet").withStyle(ChatFormatting.AQUA)
                    ),
                    mouseX, mouseY);
        } else if (!menu.getSlot(GalvanicCellMenu.OXIDE_OUT_SLOT).hasItem()
                && isHovering(128, 76, 16, 16, mouseX, mouseY)) {
            guiGraphics.renderComponentTooltip(this.font,
                    List.of(
                            Component.translatable("gui.singularitycore.galvanic.slot.oxide").withStyle(ChatFormatting.YELLOW),
                            Component.translatable("tooltip.singularitycore.oxide_reduce_hint").withStyle(ChatFormatting.GRAY)
                    ),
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
