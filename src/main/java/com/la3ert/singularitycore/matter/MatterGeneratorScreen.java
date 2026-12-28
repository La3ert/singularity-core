package com.la3ert.singularitycore.matter;

import java.util.ArrayList;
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
import net.minecraft.world.item.ItemStack;

public class MatterGeneratorScreen extends AbstractContainerScreen<MatterGeneratorMenu> implements ISideConfigScreen {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "textures/gui/matter_generator.png");

    private static final int BAR_X = 54;
    private static final int BAR_Y = 50;
    private static final int BAR_W = 50;
    private static final int BAR_H = 12;
    private static final int CATALYST_SLOT_X = 31;
    private static final int CATALYST_SLOT_Y = 48;

    private final SideConfigDrawer sideConfigDrawer;

    public MatterGeneratorScreen(MatterGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 194;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 102;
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
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        long progress = menu.getProgressEnergy();
        long required = menu.getRequiredEnergy();
        boolean catalystActive = menu.isCatalystActive();
        if (required > 0L && progress > 0L) {
            double ratio = Math.min(1.0, (double) progress / (double) required);
            int filled = (int) Math.round(ratio * BAR_W);
            if (filled > 0) {
                guiGraphics.blit(TEXTURE, x + BAR_X, y + BAR_Y, 176, catalystActive ? 14 : 0, filled, BAR_H);
            }
        }

        // Ghost catalyst hint when a sample is inserted and catalyst slot is empty.
        MatterTier sampleTier = menu.getSampleMatterTier();
        if (sampleTier != null && menu.getCatalystStack().isEmpty()) {
            guiGraphics.renderFakeItem(new ItemStack(sampleTier.getCatalystItem()),
                    x + CATALYST_SLOT_X, y + CATALYST_SLOT_Y);
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0F, 0.0F, 200.0F);
            guiGraphics.fill(x + CATALYST_SLOT_X, y + CATALYST_SLOT_Y,
                    x + CATALYST_SLOT_X + 16, y + CATALYST_SLOT_Y + 16, 0x991E293B);
            guiGraphics.pose().popPose();
        }

        sideConfigDrawer.render(guiGraphics, this.font, x + this.imageWidth, y + 6, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        MatterGeneratorTier genTier = menu.getGeneratorTier();

        // Top dark header display: title only
        String shortTitle = this.title.getString();
        guiGraphics.drawString(this.font, shortTitle, 11, 11, genTier.getColor(), false);

        // Middle-left dark readout: progress or status warning
        int status = menu.getStatus();
        long progress = menu.getProgressEnergy();
        long required = menu.getRequiredEnergy();
        boolean catalystActive = menu.isCatalystActive();
        if (status == MatterGeneratorBlockEntity.STATUS_NO_SAMPLE) {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.singularitycore.status.no_sample"),
                    11, 32, 0x94A3B8, false);
        } else if (status == MatterGeneratorBlockEntity.STATUS_TIER_TOO_HIGH) {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.singularitycore.status.tier_too_high", genTier.getMaxSampleTier()),
                    11, 32, 0xF87171, false);
        } else if (status == MatterGeneratorBlockEntity.STATUS_OUTPUT_FULL) {
            guiGraphics.drawString(this.font,
                    Component.translatable("gui.singularitycore.status.output_full"),
                    11, 32, 0xFBBF24, false);
        } else {
            double pct = required > 0L ? Math.min(100.0, (double) progress * 100.0 / (double) required) : 0.0;
            String progLine = String.format("%.1f%%  %s", pct, EnergyFormat.formatFe(required));
            guiGraphics.drawString(this.font, progLine, 11, 32, catalystActive ? 0x34D399 : 0xE2E8F0, false);
        }

        // Lower-left dark readout: live FE/t input and live speed / ETA
        long fePerTick = menu.getFePerTick();
        String rateLine = EnergyFormat.formatRate(fePerTick);
        String speedLine;
        if (fePerTick > 0L && required > 0L) {
            double fePerSec = (double) fePerTick * 20.0;
            double itemsPerSec = fePerSec / (double) required;
            if (itemsPerSec >= 1.0) {
                speedLine = EnergyFormat.formatThroughputPerSec(itemsPerSec);
            } else {
                speedLine = EnergyFormat.formatDurationSeconds((double) required / fePerSec);
            }
        } else {
            speedLine = "—";
        }
        guiGraphics.drawString(this.font, rateLine, 11, 72, fePerTick > 0L ? 0x38BDF8 : 0x64748B, false);
        guiGraphics.drawString(this.font, speedLine, 11, 84, fePerTick > 0L ? 0x34D399 : 0x64748B, false);
        if (catalystActive) {
            String badge = "-" + MatterTier.getCatalystDiscountPercent() + "%";
            int badgeX = 104 - this.font.width(badge);
            if (11 + this.font.width(speedLine) + 4 <= badgeX) {
                guiGraphics.drawString(this.font, badge, badgeX, 84, 0xFBBF24, false);
            }
        }

        // Player inventory label
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x334155, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
        sideConfigDrawer.renderTooltip(guiGraphics, this.font, this.leftPos + this.imageWidth, this.topPos + 6, mouseX, mouseY);

        MatterTier sampleTier = menu.getSampleMatterTier();
        int discountPct = MatterTier.getCatalystDiscountPercent();

        if (isHovering(CATALYST_SLOT_X, CATALYST_SLOT_Y, 16, 16, mouseX, mouseY) && menu.getCatalystStack().isEmpty()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.singularitycore.slot.catalyst").withStyle(ChatFormatting.GOLD));
            if (sampleTier != null) {
                lines.add(Component.translatable("gui.singularitycore.slot.catalyst_accepts",
                        sampleTier.getCatalystItem().getDescription()).withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("gui.singularitycore.slot.catalyst_rule")
                        .withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("gui.singularitycore.slot.catalyst_discount", discountPct)
                    .withStyle(ChatFormatting.GREEN));
            guiGraphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        } else if (isHovering(BAR_X - 1, BAR_Y - 1, BAR_W + 2, BAR_H + 2, mouseX, mouseY)) {
            long progress = menu.getProgressEnergy();
            long required = menu.getRequiredEnergy();
            long fePerTick = menu.getFePerTick();
            long maxCap = menu.getGeneratorTier().getMaxFePerTick();
            String capStr = maxCap == Long.MAX_VALUE
                    ? Component.translatable("tooltip.singularitycore.unlimited").getString()
                    : EnergyFormat.formatRate(maxCap);
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(EnergyFormat.formatExactFe(progress) + " / " + EnergyFormat.formatExactFe(required))
                    .withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("gui.singularitycore.tooltip.input", EnergyFormat.formatRate(fePerTick))
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.singularitycore.tooltip.cap", capStr)
                    .withStyle(ChatFormatting.DARK_GRAY));
            if (menu.isCatalystActive() && sampleTier != null) {
                lines.add(Component.translatable("gui.singularitycore.tooltip.catalyst_active",
                        discountPct, EnergyFormat.formatFe(sampleTier.getEnergyCost()))
                        .withStyle(ChatFormatting.GREEN));
            } else if (sampleTier != null) {
                lines.add(Component.translatable("gui.singularitycore.tooltip.catalyst_hint",
                        sampleTier.getCatalystItem().getDescription(), discountPct)
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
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
