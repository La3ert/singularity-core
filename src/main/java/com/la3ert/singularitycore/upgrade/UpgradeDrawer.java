package com.la3ert.singularitycore.upgrade;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Reusable AE2-inspired collapsible Upgrade Modules drawer rendered alongside IUpgradeableMachine GUIs.
 * Actual Menu Slots sit at fixed offsets (SPEED_SLOT_REL_X/Y, PARALLEL_SLOT_REL_X/Y) relative to drawer origin.
 */
public class UpgradeDrawer {
    public static final int TAB_W = 22;
    public static final int TAB_H = 22;
    public static final int DRAWER_W = 68;
    public static final int DRAWER_H = 74;

    public static final int SPEED_SLOT_REL_X = 8;
    public static final int SPEED_SLOT_REL_Y = 23;
    public static final int PARALLEL_SLOT_REL_X = 32;
    public static final int PARALLEL_SLOT_REL_Y = 23;

    private static final int COL_BORDER = 0xFF1E242E;
    private static final int COL_HI = 0xFFE8EEF5;
    private static final int COL_SHADOW = 0xFF687588;
    private static final int COL_BODY = 0xFFC4CEDB;
    private static final int COL_SCREEN = 0xFF0F151F;

    private final IntSupplier speedTierSupplier;
    private final IntSupplier parallelTierSupplier;
    private final BooleanSupplier hasSpeedItem;
    private final BooleanSupplier hasParallelItem;
    private final Consumer<Boolean> onToggle;

    private boolean expanded;

    public UpgradeDrawer(
            IntSupplier speedTierSupplier,
            IntSupplier parallelTierSupplier,
            BooleanSupplier hasSpeedItem,
            BooleanSupplier hasParallelItem,
            Consumer<Boolean> onToggle
    ) {
        this.speedTierSupplier = speedTierSupplier;
        this.parallelTierSupplier = parallelTierSupplier;
        this.hasSpeedItem = hasSpeedItem;
        this.hasParallelItem = hasParallelItem;
        this.onToggle = onToggle;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        if (this.expanded != expanded) {
            this.expanded = expanded;
            this.onToggle.accept(expanded);
        }
    }

    public boolean isMouseOver(int x, int y, double mouseX, double mouseY) {
        int w = expanded ? DRAWER_W : TAB_W;
        int h = expanded ? DRAWER_H : TAB_H;
        return inside(mouseX, mouseY, x, y, w, h);
    }

    public Rect2i getBounds(int x, int y) {
        return new Rect2i(x, y, expanded ? DRAWER_W : TAB_W, expanded ? DRAWER_H : TAB_H);
    }

    public void render(GuiGraphics g, Font font, int x, int y, int mouseX, int mouseY) {
        if (!expanded) {
            renderCollapsedTab(g, x, y, mouseX, mouseY);
            return;
        }
        renderExpandedPanel(g, font, x, y, mouseX, mouseY);
    }

    private void renderCollapsedTab(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        drawBeveledPanel(g, x, y, TAB_W, TAB_H);
        boolean hovered = inside(mouseX, mouseY, x, y, TAB_W, TAB_H);
        g.fill(x + 4, y + 4, x + 18, y + 18, COL_SCREEN);
        boolean anyInstalled = speedTierSupplier.getAsInt() > 0 || parallelTierSupplier.getAsInt() > 0;
        drawOutline(g, x + 3, y + 3, 16, 16,
                hovered ? 0xFF34D399 : (anyInstalled ? 0xFF0EA5E9 : 0xFF334155));

        int cSpeed = speedTierSupplier.getAsInt() > 0 ? 0xFF38BDF8 : 0xFF64748B;
        g.fill(x + 6, y + 6, x + 7, y + 7, cSpeed);
        g.fill(x + 7, y + 7, x + 8, y + 8, cSpeed);
        g.fill(x + 6, y + 8, x + 7, y + 9, cSpeed);
        g.fill(x + 10, y + 6, x + 11, y + 7, cSpeed);
        g.fill(x + 11, y + 7, x + 12, y + 8, cSpeed);
        g.fill(x + 10, y + 8, x + 11, y + 9, cSpeed);
        g.fill(x + 14, y + 7, x + 16, y + 8, cSpeed);

        int cPar = parallelTierSupplier.getAsInt() > 0 ? 0xFF34D399 : 0xFF64748B;
        g.fill(x + 7, y + 11, x + 9, y + 13, cPar);
        g.fill(x + 11, y + 11, x + 13, y + 13, cPar);
        g.fill(x + 7, y + 14, x + 9, y + 16, cPar);
        g.fill(x + 11, y + 14, x + 13, y + 16, cPar);
    }

    private void renderExpandedPanel(GuiGraphics g, Font font, int x, int y, int mouseX, int mouseY) {
        drawBeveledPanel(g, x, y, DRAWER_W, DRAWER_H);

        // Dark header strip
        g.fill(x + 3, y + 3, x + DRAWER_W - 3, y + 17, COL_SCREEN);
        g.drawString(font, Component.translatable("gui.singularitycore.upgrades.title"),
                x + 6, y + 6, 0x34D399, false);

        // Close button [×]
        int closeX = x + DRAWER_W - 15;
        int closeY = y + 4;
        boolean closeHover = inside(mouseX, mouseY, closeX, closeY, 12, 12);
        g.fill(closeX, closeY, closeX + 12, closeY + 12, closeHover ? 0xFF7F1D1D : 0xFF1E293B);
        drawOutline(g, closeX, closeY, 12, 12, closeHover ? 0xFFF87171 : 0xFF475569);
        drawCentered(g, font, "×", closeX + 6, closeY + 2, closeHover ? 0xFFFFFFFF : 0xFFCBD5E1);

        // Speed slot frame
        int sx = x + SPEED_SLOT_REL_X;
        int sy = y + SPEED_SLOT_REL_Y;
        drawAccentSlot(g, sx, sy, 0xFF213042, 0xFF0C4A6E, 0xFF38BDF8);
        if (!hasSpeedItem.getAsBoolean()) {
            int gc = 0xFF355070;
            for (int[] p : new int[][]{{4, 5}, {5, 6}, {6, 7}, {5, 8}, {4, 9}, {9, 5}, {10, 6}, {11, 7}, {10, 8}, {9, 9}}) {
                g.fill(sx + p[0], sy + p[1], sx + p[0] + 1, sy + p[1] + 1, gc);
            }
        }

        // Parallel slot frame
        int px = x + PARALLEL_SLOT_REL_X;
        int py = y + PARALLEL_SLOT_REL_Y;
        drawAccentSlot(g, px, py, 0xFF1E332B, 0xFF065F46, 0xFF34D399);
        if (!hasParallelItem.getAsBoolean()) {
            int gc = 0xFF2C5949;
            g.fill(px + 4, py + 4, px + 6, py + 6, gc);
            g.fill(px + 10, py + 4, px + 12, py + 6, gc);
            g.fill(px + 4, py + 10, px + 6, py + 12, gc);
            g.fill(px + 10, py + 10, px + 12, py + 12, gc);
        }

        // Compact live bonus box below the two slots
        g.fill(x + 4, y + 44, x + DRAWER_W - 4, y + DRAWER_H - 4, COL_SCREEN);
        drawOutline(g, x + 4, y + 44, DRAWER_W - 8, DRAWER_H - 48, 0xFF1E293B);

        int sTier = speedTierSupplier.getAsInt();
        int pTier = parallelTierSupplier.getAsInt();
        String spdTxt = sTier == 8 ? "1t" : ("×" + (sTier > 0 ? UpgradeTier.byTier(sTier).getSpeedMultiplier() : 1));
        int parVal = pTier > 0 ? UpgradeTier.byTier(pTier).getParallelCount() : 1;
        String parTxt = "×" + parVal;
        int capPerSlot = 64 * parVal;

        g.drawString(font, spdTxt, x + 7, y + 47, sTier > 0 ? 0x38BDF8 : 0x64748B, false);
        int parX = x + DRAWER_W - 7 - font.width(parTxt);
        g.drawString(font, parTxt, parX, y + 47, pTier > 0 ? 0x34D399 : 0x64748B, false);

        String capLine = formatCompact(capPerSlot) + "/sl";
        drawCentered(g, font, capLine, x + DRAWER_W / 2, y + 58, pTier > 0 ? 0xFBBF24 : 0x64748B);
    }

    public void renderTooltip(GuiGraphics g, Font font, int x, int y, int mouseX, int mouseY) {
        if (!expanded) {
            if (inside(mouseX, mouseY, x, y, TAB_W, TAB_H)) {
                int sTier = speedTierSupplier.getAsInt();
                int pTier = parallelTierSupplier.getAsInt();
                int parVal = pTier > 0 ? UpgradeTier.byTier(pTier).getParallelCount() : 1;
                String spdLabel = sTier == 8 ? "1 t" : ("×" + (sTier > 0 ? UpgradeTier.byTier(sTier).getSpeedMultiplier() : 1));
                g.renderComponentTooltip(font,
                        List.of(
                                Component.translatable("gui.singularitycore.upgrades.tooltip")
                                        .withStyle(ChatFormatting.GREEN),
                                Component.translatable("gui.singularitycore.upgrades.summary",
                                                spdLabel, parVal, formatCompact(64 * parVal))
                                        .withStyle(ChatFormatting.GRAY)
                        ),
                        mouseX, mouseY);
            }
            return;
        }

        if (!hasSpeedItem.getAsBoolean() && inside(mouseX, mouseY, x + SPEED_SLOT_REL_X, y + SPEED_SLOT_REL_Y, 16, 16)) {
            g.renderComponentTooltip(font,
                    List.of(Component.translatable("gui.singularitycore.slot.speed_upgrade").withStyle(ChatFormatting.AQUA)),
                    mouseX, mouseY);
            return;
        }
        if (!hasParallelItem.getAsBoolean() && inside(mouseX, mouseY, x + PARALLEL_SLOT_REL_X, y + PARALLEL_SLOT_REL_Y, 16, 16)) {
            g.renderComponentTooltip(font,
                    List.of(
                            Component.translatable("gui.singularitycore.slot.parallel_upgrade").withStyle(ChatFormatting.GREEN),
                            Component.translatable("gui.singularitycore.slot.parallel_cap_hint").withStyle(ChatFormatting.GRAY)
                    ),
                    mouseX, mouseY);
        }
    }

    public boolean mouseClicked(int x, int y, double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) {
            return false;
        }
        if (!expanded) {
            if (inside(mouseX, mouseY, x, y, TAB_W, TAB_H)) {
                setExpanded(true);
                playClick();
                return true;
            }
            return false;
        }

        int closeX = x + DRAWER_W - 15;
        int closeY = y + 4;
        if (inside(mouseX, mouseY, closeX, closeY, 12, 12)) {
            setExpanded(false);
            playClick();
            return true;
        }

        // Let vanilla AbstractContainerScreen handle clicks on the two real inventory slots inside the drawer.
        if (inside(mouseX, mouseY, x + SPEED_SLOT_REL_X - 1, y + SPEED_SLOT_REL_Y - 1, 18, 18)
                || inside(mouseX, mouseY, x + PARALLEL_SLOT_REL_X - 1, y + PARALLEL_SLOT_REL_Y - 1, 18, 18)) {
            return false;
        }

        return inside(mouseX, mouseY, x, y, DRAWER_W, DRAWER_H);
    }

    public static String formatCompact(int count) {
        if (count >= 1_000) {
            return String.format(Locale.ROOT, "%.1fk", count / 1000.0);
        }
        return Integer.toString(count);
    }

    private static void drawAccentSlot(GuiGraphics g, int sx, int sy, int bg, int tl, int br) {
        g.fill(sx - 1, sy - 1, sx + 17, sy + 17, bg);
        g.fill(sx - 1, sy - 1, sx + 17, sy, tl);
        g.fill(sx - 1, sy - 1, sx, sy + 17, tl);
        g.fill(sx - 1, sy + 16, sx + 17, sy + 17, br);
        g.fill(sx + 16, sy - 1, sx + 17, sy + 17, br);
    }

    private static void drawBeveledPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, COL_BORDER);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, COL_BODY);
        g.fill(x + 1, y + 1, x + w - 2, y + 2, COL_HI);
        g.fill(x + 1, y + 1, x + 2, y + h - 2, COL_HI);
        g.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, COL_SHADOW);
        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, COL_SHADOW);
    }

    private static void drawOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static void drawCentered(GuiGraphics g, Font font, String text, int centerX, int y, int color) {
        g.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
