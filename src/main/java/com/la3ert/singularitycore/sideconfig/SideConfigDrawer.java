package com.la3ert.singularitycore.sideconfig;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.la3ert.singularitycore.network.SideConfigActionPayload;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Reusable AE2-inspired collapsible side-configuration drawer rendered alongside machine GUIs.
 */
public class SideConfigDrawer {
    public static final int TAB_W = 22;
    public static final int TAB_H = 22;
    public static final int DRAWER_W = 88;
    public static final int DRAWER_H = 132;

    private static final int COL_BORDER = 0xFF1E242E;
    private static final int COL_HI = 0xFFE8EEF5;
    private static final int COL_SHADOW = 0xFF687588;
    private static final int COL_BODY = 0xFFC4CEDB;
    private static final int COL_SCREEN = 0xFF0F151F;
    private static final int COL_TAB_OFF = 0xFF26303F;
    private static final int COL_TAB_ON = 0xFF162232;
    private static final int COL_BTN_BG = 0xFF1E293B;
    private static final int COL_BTN_BORDER = 0xFF475569;
    private static final int COL_TEXT_MAIN = 0xFFE2E8F0;
    private static final int COL_TEXT_MUTED = 0xFF94A3B8;

    private static final FaceButton[] FACE_BUTTONS = {
            new FaceButton(RelativeSide.TOP, 1, 0),
            new FaceButton(RelativeSide.LEFT, 0, 1),
            new FaceButton(RelativeSide.FRONT, 1, 1),
            new FaceButton(RelativeSide.RIGHT, 2, 1),
            new FaceButton(RelativeSide.BOTTOM, 1, 2),
            new FaceButton(RelativeSide.BACK, 2, 2),
    };

    private final Supplier<BlockPos> posSupplier;
    private final Supplier<Direction> facingSupplier;
    private final Supplier<MachineSideConfig> configSupplier;
    private final Predicate<SideChannel> supportsAutoInput;
    private final Predicate<SideChannel> supportsAutoOutput;
    private final List<SideChannel> channels;

    private boolean expanded;
    private SideChannel activeChannel;

    public SideConfigDrawer(
            Supplier<BlockPos> posSupplier,
            Supplier<Direction> facingSupplier,
            Supplier<MachineSideConfig> configSupplier,
            Predicate<SideChannel> supportsAutoInput,
            Predicate<SideChannel> supportsAutoOutput
    ) {
        this(posSupplier, facingSupplier, configSupplier, supportsAutoInput, supportsAutoOutput,
                List.of(SideChannel.ITEM, SideChannel.ENERGY));
    }

    public SideConfigDrawer(
            Supplier<BlockPos> posSupplier,
            Supplier<Direction> facingSupplier,
            Supplier<MachineSideConfig> configSupplier,
            Predicate<SideChannel> supportsAutoInput,
            Predicate<SideChannel> supportsAutoOutput,
            List<SideChannel> channels
    ) {
        this.posSupplier = posSupplier;
        this.facingSupplier = facingSupplier;
        this.configSupplier = configSupplier;
        this.supportsAutoInput = supportsAutoInput;
        this.supportsAutoOutput = supportsAutoOutput;
        this.channels = channels.isEmpty() ? List.of(SideChannel.ENERGY) : List.copyOf(channels);
        this.activeChannel = this.channels.get(0);
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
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
        if (hovered) {
            drawOutline(g, x + 3, y + 3, 16, 16, 0xFF38BDF8);
        } else {
            drawOutline(g, x + 3, y + 3, 16, 16, 0xFF334155);
        }
        // Mini 3x3 cross icon representing configurable faces
        g.fill(x + 10, y + 6, x + 12, y + 8, 0xFF38BDF8);   // top
        g.fill(x + 6, y + 10, x + 8, y + 12, 0xFF38BDF8);   // left
        g.fill(x + 10, y + 10, x + 12, y + 12, 0xFFC084FC); // front
        g.fill(x + 14, y + 10, x + 16, y + 12, 0xFFFBBF24); // right
        g.fill(x + 10, y + 14, x + 12, y + 16, 0xFFFBBF24); // bottom
        g.fill(x + 14, y + 14, x + 16, y + 16, 0xFF34D399); // back
    }

    private void renderExpandedPanel(GuiGraphics g, Font font, int x, int y, int mouseX, int mouseY) {
        drawBeveledPanel(g, x, y, DRAWER_W, DRAWER_H);

        // Dark header strip
        g.fill(x + 3, y + 3, x + 85, y + 18, COL_SCREEN);
        g.drawString(font, Component.translatable("gui.singularitycore.side_config.title"),
                x + 6, y + 6, 0x38BDF8, false);

        // Close button [×]
        boolean closeHover = inside(mouseX, mouseY, x + 72, y + 4, 12, 12);
        g.fill(x + 72, y + 4, x + 84, y + 16, closeHover ? 0xFF7F1D1D : 0xFF1E293B);
        drawOutline(g, x + 72, y + 4, 12, 12, closeHover ? 0xFFF87171 : 0xFF475569);
        drawCentered(g, font, "×", x + 78, y + 6, closeHover ? 0xFFFFFFFF : 0xFFCBD5E1);

        // Channel tabs
        if (channels.size() == 1) {
            SideChannel only = channels.get(0);
            drawChannelTab(g, font, x + 5, y + 20, 78, 14,
                    only, only.getTranslationKey(),
                    only == SideChannel.ENERGY ? 0xFF34D399 : 0xFF38BDF8, mouseX, mouseY);
        } else {
            drawChannelTab(g, font, x + 5, y + 20, 48, 14,
                    SideChannel.ITEM, "gui.singularitycore.channel.item", 0xFF38BDF8, mouseX, mouseY);
            drawChannelTab(g, font, x + 55, y + 20, 28, 14,
                    SideChannel.ENERGY, "gui.singularitycore.channel.energy", 0xFF34D399, mouseX, mouseY);
        }

        // 3x3 face matrix
        MachineSideConfig config = configSupplier.get();
        int gx = x + 15;
        int gy = y + 38;
        for (FaceButton fb : FACE_BUTTONS) {
            int bx = gx + fb.col * 20;
            int by = gy + fb.row * 20;
            SideMode mode = config.getMode(activeChannel, fb.side);
            boolean hovered = inside(mouseX, mouseY, bx, by, 18, 18);

            g.fill(bx, by, bx + 18, by + 18, COL_SCREEN);
            g.fill(bx + 1, by + 1, bx + 17, by + 17, argb(mode.getFillColor(activeChannel)));
            drawOutline(g, bx + 1, by + 1, 16, 16, hovered ? 0xFFFFFFFF : argb(mode.getBorderColor(activeChannel)));

            // Corner ticks distinguish the FRONT face
            if (fb.side == RelativeSide.FRONT) {
                int tick = hovered ? 0xFFFFFFFF : 0xFFE2E8F0;
                g.fill(bx + 2, by + 2, bx + 4, by + 3, tick);
                g.fill(bx + 2, by + 3, bx + 3, by + 4, tick);
                g.fill(bx + 14, by + 2, bx + 16, by + 3, tick);
                g.fill(bx + 15, by + 3, bx + 16, by + 4, tick);
                g.fill(bx + 2, by + 15, bx + 4, by + 16, tick);
                g.fill(bx + 2, by + 14, bx + 3, by + 15, tick);
                g.fill(bx + 14, by + 15, bx + 16, by + 16, tick);
                g.fill(bx + 15, by + 14, bx + 16, by + 15, tick);
            }

            Component shortLabel = Component.translatable(fb.side.getShortTranslationKey());
            drawCentered(g, font, shortLabel.getString(), bx + 9, by + 5, 0xFFFFFFFF);
        }

        // Reset/Clear button at grid (0, 2)
        int rx = gx;
        int ry = gy + 40;
        boolean resetHover = inside(mouseX, mouseY, rx, ry, 18, 18);
        g.fill(rx, ry, rx + 18, ry + 18, COL_SCREEN);
        g.fill(rx + 1, ry + 1, rx + 17, ry + 17, resetHover ? 0xFF334155 : COL_BTN_BG);
        drawOutline(g, rx + 1, ry + 1, 16, 16, resetHover ? 0xFFE2E8F0 : COL_BTN_BORDER);
        drawCentered(g, font, "R", rx + 9, ry + 5, resetHover ? 0xFFFFFFFF : COL_TEXT_MUTED);

        // Auto-I/O toggles or passive energy info box
        boolean showAutoIn = supportsAutoInput.test(activeChannel);
        boolean showAutoOut = supportsAutoOutput.test(activeChannel);
        if (showAutoIn || showAutoOut) {
            if (showAutoIn) {
                drawAutoToggle(g, font, x + 6, y + 100, 76, 13,
                        config.isAutoInput(activeChannel), 0xFF38BDF8,
                        "gui.singularitycore.auto_input", mouseX, mouseY);
            }
            if (showAutoOut) {
                drawAutoToggle(g, font, x + 6, y + 115, 76, 13,
                        config.isAutoOutput(activeChannel), 0xFFF59E0B,
                        "gui.singularitycore.auto_output", mouseX, mouseY);
            }
        } else {
            g.fill(x + 6, y + 102, x + 82, y + 126, COL_SCREEN);
            drawOutline(g, x + 6, y + 102, 76, 24, 0xFF1E293B);
            Component passive = Component.translatable("gui.singularitycore.energy_passive");
            drawCentered(g, font, passive.getString(), x + 44, y + 110, 0xFF64748B);
        }
    }

    private void drawChannelTab(
            GuiGraphics g, Font font, int x, int y, int w, int h,
            SideChannel channel, String key, int activeBorder, int mouseX, int mouseY
    ) {
        boolean selected = activeChannel == channel;
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, selected ? COL_TAB_ON : COL_TAB_OFF);
        drawOutline(g, x, y, w, h, selected ? activeBorder : (hovered ? 0xFF94A3B8 : COL_BTN_BORDER));
        String text = Component.translatable(key).getString();
        drawCentered(g, font, text, x + w / 2, y + 3, selected ? activeBorder : COL_TEXT_MUTED);
    }

    private void drawAutoToggle(
            GuiGraphics g, Font font, int x, int y, int w, int h,
            boolean enabled, int ledColor, String key, int mouseX, int mouseY
    ) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, hovered ? 0xFF283548 : COL_SCREEN);
        drawOutline(g, x, y, w, h, hovered ? ledColor : (enabled ? ledColor : COL_BTN_BORDER));
        g.fill(x + 3, y + 4, x + 7, y + 9, enabled ? ledColor : 0xFF334155);
        g.drawString(font, Component.translatable(key), x + 10, y + 3,
                enabled ? COL_TEXT_MAIN : COL_TEXT_MUTED, false);
    }

    public void renderTooltip(GuiGraphics g, Font font, int x, int y, int mouseX, int mouseY) {
        if (!expanded) {
            if (inside(mouseX, mouseY, x, y, TAB_W, TAB_H)) {
                g.renderComponentTooltip(font,
                        List.of(Component.translatable("gui.singularitycore.side_config.tooltip")
                                .withStyle(ChatFormatting.AQUA)),
                        mouseX, mouseY);
            }
            return;
        }

        MachineSideConfig config = configSupplier.get();
        Direction facing = facingSupplier.get();
        int gx = x + 15;
        int gy = y + 38;

        for (FaceButton fb : FACE_BUTTONS) {
            int bx = gx + fb.col * 20;
            int by = gy + fb.row * 20;
            if (inside(mouseX, mouseY, bx, by, 18, 18)) {
                SideMode mode = config.getMode(activeChannel, fb.side);
                Direction worldDir = fb.side.toWorldDirection(facing);
                String dirKey = "direction.singularitycore." + worldDir.getName().toLowerCase(Locale.ROOT);
                List<Component> lines = List.of(
                        Component.translatable(fb.side.getTranslationKey())
                                .append(Component.literal(" ("))
                                .append(Component.translatable(dirKey))
                                .append(Component.literal(")"))
                                .withStyle(ChatFormatting.WHITE),
                        Component.translatable("gui.singularitycore.side_config.mode",
                                        Component.translatable(mode.getTranslationKey())
                                                .withStyle(style -> style.withColor(mode.getBorderColor(activeChannel))))
                                .withStyle(ChatFormatting.GRAY),
                        Component.translatable("gui.singularitycore.side_config.face_hint")
                                .withStyle(ChatFormatting.DARK_GRAY)
                );
                g.renderComponentTooltip(font, lines, mouseX, mouseY);
                return;
            }
        }

        // Reset button tooltip
        if (inside(mouseX, mouseY, gx, gy + 40, 18, 18)) {
            List<Component> lines = List.of(
                    Component.translatable("gui.singularitycore.side_config.reset_title")
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("gui.singularitycore.side_config.reset_clear")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatable("gui.singularitycore.side_config.reset_default")
                            .withStyle(ChatFormatting.DARK_GRAY)
            );
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }

        // Auto-I/O tooltips
        if (supportsAutoInput.test(activeChannel) && inside(mouseX, mouseY, x + 6, y + 100, 76, 13)) {
            boolean on = config.isAutoInput(activeChannel);
            List<Component> lines = List.of(
                    Component.translatable("gui.singularitycore.auto_input.status",
                                    Component.translatable(on ? "gui.singularitycore.on" : "gui.singularitycore.off")
                                            .withStyle(on ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("gui.singularitycore.auto_input.desc")
                            .withStyle(ChatFormatting.GRAY)
            );
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (supportsAutoOutput.test(activeChannel) && inside(mouseX, mouseY, x + 6, y + 115, 76, 13)) {
            boolean on = config.isAutoOutput(activeChannel);
            List<Component> lines = List.of(
                    Component.translatable("gui.singularitycore.auto_output.status",
                                    Component.translatable(on ? "gui.singularitycore.on" : "gui.singularitycore.off")
                                            .withStyle(on ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("gui.singularitycore.auto_output.desc")
                            .withStyle(ChatFormatting.GRAY)
            );
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    public boolean mouseClicked(int x, int y, double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) {
            return false;
        }
        if (!expanded) {
            if (inside(mouseX, mouseY, x, y, TAB_W, TAB_H)) {
                expanded = true;
                playClick();
                return true;
            }
            return false;
        }

        if (!inside(mouseX, mouseY, x, y, DRAWER_W, DRAWER_H)) {
            return false;
        }

        // Close button
        if (inside(mouseX, mouseY, x + 72, y + 4, 12, 12)) {
            expanded = false;
            playClick();
            return true;
        }

        // Channel tabs
        if (channels.size() > 1) {
            if (inside(mouseX, mouseY, x + 5, y + 20, 48, 14)) {
                if (activeChannel != SideChannel.ITEM) {
                    activeChannel = SideChannel.ITEM;
                    playClick();
                }
                return true;
            }
            if (inside(mouseX, mouseY, x + 55, y + 20, 28, 14)) {
                if (activeChannel != SideChannel.ENERGY) {
                    activeChannel = SideChannel.ENERGY;
                    playClick();
                }
                return true;
            }
        }

        BlockPos pos = posSupplier.get();
        int gx = x + 15;
        int gy = y + 38;

        // 3x3 face buttons
        for (FaceButton fb : FACE_BUTTONS) {
            int bx = gx + fb.col * 20;
            int by = gy + fb.row * 20;
            if (inside(mouseX, mouseY, bx, by, 18, 18)) {
                int action;
                if (Screen.hasShiftDown()) {
                    action = SideConfigActionPayload.ACTION_CLEAR_SIDE;
                } else if (button == 1) {
                    action = SideConfigActionPayload.ACTION_CYCLE_BWD;
                } else {
                    action = SideConfigActionPayload.ACTION_CYCLE_FWD;
                }
                sendAction(pos, action, activeChannel, fb.side);
                playClick();
                return true;
            }
        }

        // Reset button
        if (inside(mouseX, mouseY, gx, gy + 40, 18, 18)) {
            int action = (Screen.hasShiftDown() || button == 1)
                    ? SideConfigActionPayload.ACTION_RESET_CHANNEL_DEFAULT
                    : SideConfigActionPayload.ACTION_CLEAR_CHANNEL;
            sendAction(pos, action, activeChannel, RelativeSide.FRONT);
            playClick();
            return true;
        }

        // Auto-I/O toggles
        if (supportsAutoInput.test(activeChannel) && inside(mouseX, mouseY, x + 6, y + 100, 76, 13)) {
            sendAction(pos, SideConfigActionPayload.ACTION_TOGGLE_AUTO_IN, activeChannel, RelativeSide.FRONT);
            playClick();
            return true;
        }
        if (supportsAutoOutput.test(activeChannel) && inside(mouseX, mouseY, x + 6, y + 115, 76, 13)) {
            sendAction(pos, SideConfigActionPayload.ACTION_TOGGLE_AUTO_OUT, activeChannel, RelativeSide.FRONT);
            playClick();
            return true;
        }

        return true;
    }

    private static void sendAction(BlockPos pos, int action, SideChannel channel, RelativeSide side) {
        PacketDistributor.sendToServer(new SideConfigActionPayload(pos, action, channel.getId(), side.ordinal()));
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int argb(int rgb) {
        return 0xFF000000 | rgb;
    }

    private static void drawBeveledPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, COL_BORDER);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, COL_BODY);
        // Top/left bright bevel
        g.fill(x + 1, y + 1, x + w - 2, y + 2, COL_HI);
        g.fill(x + 1, y + 1, x + 2, y + h - 2, COL_HI);
        // Bottom/right shadow bevel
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

    private record FaceButton(RelativeSide side, int col, int row) {}
}
