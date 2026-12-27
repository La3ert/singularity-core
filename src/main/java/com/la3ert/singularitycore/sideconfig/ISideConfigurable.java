package com.la3ert.singularitycore.sideconfig;

import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/**
 * Implemented by machines whose Item/Energy sides and Auto-I/O flags can be configured via GUI or Configuration Card.
 */
public interface ISideConfigurable {
    MachineSideConfig getSideConfig();

    Direction getFrontFacing();

    Component getConfigurableName();

    String getConfigurableTranslationKey();

    List<SideMode> getAllowedModes(SideChannel channel);

    default boolean isModeAllowed(SideChannel channel, SideMode mode) {
        return getAllowedModes(channel).contains(mode);
    }

    boolean supportsAutoInput(SideChannel channel);

    boolean supportsAutoOutput(SideChannel channel);

    MachineSideConfig createDefaultSideConfig();

    void onSideConfigChanged();

    default void cycleSideMode(SideChannel channel, RelativeSide side, boolean reverse) {
        List<SideMode> allowed = getAllowedModes(channel);
        if (allowed.isEmpty()) {
            return;
        }
        MachineSideConfig config = getSideConfig();
        SideMode current = config.getMode(channel, side);
        int idx = allowed.indexOf(current);
        int nextIdx;
        if (idx < 0) {
            nextIdx = 0;
        } else {
            nextIdx = Math.floorMod(idx + (reverse ? -1 : 1), allowed.size());
        }
        config.setMode(channel, side, allowed.get(nextIdx));
        onSideConfigChanged();
    }

    default void clearSideMode(SideChannel channel, RelativeSide side) {
        List<SideMode> allowed = getAllowedModes(channel);
        if (allowed.isEmpty()) {
            return;
        }
        SideMode target = allowed.contains(SideMode.NONE) ? SideMode.NONE : allowed.get(0);
        MachineSideConfig config = getSideConfig();
        if (config.getMode(channel, side) != target) {
            config.setMode(channel, side, target);
            onSideConfigChanged();
        }
    }

    default void toggleAutoInput(SideChannel channel) {
        if (!supportsAutoInput(channel)) {
            return;
        }
        MachineSideConfig config = getSideConfig();
        config.setAutoInput(channel, !config.isAutoInput(channel));
        onSideConfigChanged();
    }

    default void toggleAutoOutput(SideChannel channel) {
        if (!supportsAutoOutput(channel)) {
            return;
        }
        MachineSideConfig config = getSideConfig();
        config.setAutoOutput(channel, !config.isAutoOutput(channel));
        onSideConfigChanged();
    }

    default void resetChannel(SideChannel channel, boolean toDefault) {
        MachineSideConfig config = getSideConfig();
        if (toDefault) {
            MachineSideConfig defaults = createDefaultSideConfig();
            for (RelativeSide side : RelativeSide.values()) {
                SideMode mode = defaults.getMode(channel, side);
                config.setMode(channel, side, isModeAllowed(channel, mode) ? mode : SideMode.NONE);
            }
            config.setAutoInput(channel, supportsAutoInput(channel) && defaults.isAutoInput(channel));
            config.setAutoOutput(channel, supportsAutoOutput(channel) && defaults.isAutoOutput(channel));
        } else {
            for (RelativeSide side : RelativeSide.values()) {
                config.setMode(channel, side, SideMode.NONE);
            }
            config.setAutoInput(channel, false);
            config.setAutoOutput(channel, false);
        }
        onSideConfigChanged();
    }
}
