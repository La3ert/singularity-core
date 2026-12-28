package com.la3ert.singularitycore.sideconfig;

import java.util.Arrays;

import net.minecraft.nbt.CompoundTag;

/**
 * Compact 28-bit side configuration for Item and Energy channels plus Auto-Input/Auto-Output flags.
 *
 * Bit layout:
 * - bits  0..11: itemModes[0..5] (2 bits per RelativeSide)
 * - bits 12..23: energyModes[0..5] (2 bits per RelativeSide)
 * - bit 24: itemAutoInput
 * - bit 25: itemAutoOutput
 * - bit 26: energyAutoInput
 * - bit 27: energyAutoOutput
 */
public class MachineSideConfig {
    private static final int SIDE_COUNT = 6;
    private static final int ENERGY_OFFSET = 12;
    private static final int BIT_ITEM_AUTO_IN = 1 << 24;
    private static final int BIT_ITEM_AUTO_OUT = 1 << 25;
    private static final int BIT_ENERGY_AUTO_IN = 1 << 26;
    private static final int BIT_ENERGY_AUTO_OUT = 1 << 27;

    private final SideMode[] itemModes = new SideMode[SIDE_COUNT];
    private final SideMode[] energyModes = new SideMode[SIDE_COUNT];
    private boolean itemAutoInput;
    private boolean itemAutoOutput;
    private boolean energyAutoInput;
    private boolean energyAutoOutput;

    public MachineSideConfig() {
        Arrays.fill(itemModes, SideMode.NONE);
        Arrays.fill(energyModes, SideMode.NONE);
    }

    public static MachineSideConfig matterGeneratorDefault() {
        MachineSideConfig config = new MachineSideConfig();
        config.setMode(SideChannel.ITEM, RelativeSide.LEFT, SideMode.INPUT);
        config.setMode(SideChannel.ITEM, RelativeSide.BACK, SideMode.OUTPUT);
        for (RelativeSide side : RelativeSide.values()) {
            config.setMode(SideChannel.ENERGY, side, SideMode.INPUT);
        }
        config.itemAutoInput = false;
        config.itemAutoOutput = false;
        config.energyAutoInput = false;
        config.energyAutoOutput = false;
        return config;
    }

    public static MachineSideConfig solarPanelDefault() {
        MachineSideConfig config = new MachineSideConfig();
        for (RelativeSide side : RelativeSide.values()) {
            config.setMode(SideChannel.ENERGY, side, side == RelativeSide.TOP ? SideMode.NONE : SideMode.OUTPUT);
        }
        config.energyAutoInput = false;
        config.energyAutoOutput = true;
        return config;
    }

    public static MachineSideConfig solarAggregatorDefault() {
        MachineSideConfig config = new MachineSideConfig();
        for (RelativeSide side : RelativeSide.values()) {
            config.setMode(SideChannel.ENERGY, side, side == RelativeSide.TOP ? SideMode.NONE : SideMode.OUTPUT);
        }
        config.energyAutoInput = false;
        config.energyAutoOutput = true;
        return config;
    }

    public static MachineSideConfig processingMachineDefault() {
        MachineSideConfig config = new MachineSideConfig();
        config.setMode(SideChannel.ITEM, RelativeSide.LEFT, SideMode.INPUT);
        config.setMode(SideChannel.ITEM, RelativeSide.TOP, SideMode.INPUT);
        config.setMode(SideChannel.ITEM, RelativeSide.RIGHT, SideMode.OUTPUT);
        for (RelativeSide side : RelativeSide.values()) {
            config.setMode(SideChannel.ENERGY, side, SideMode.INPUT);
        }
        config.itemAutoInput = false;
        config.itemAutoOutput = false;
        config.energyAutoInput = false;
        config.energyAutoOutput = false;
        return config;
    }

    public static MachineSideConfig galvanicCellDefault() {
        MachineSideConfig config = new MachineSideConfig();
        config.setMode(SideChannel.ITEM, RelativeSide.LEFT, SideMode.INPUT);
        config.setMode(SideChannel.ITEM, RelativeSide.TOP, SideMode.INPUT);
        config.setMode(SideChannel.ITEM, RelativeSide.RIGHT, SideMode.OUTPUT);
        for (RelativeSide side : RelativeSide.values()) {
            config.setMode(SideChannel.ENERGY, side, side == RelativeSide.FRONT ? SideMode.NONE : SideMode.OUTPUT);
        }
        config.itemAutoInput = false;
        config.itemAutoOutput = false;
        config.energyAutoInput = false;
        config.energyAutoOutput = true;
        return config;
    }

    public static MachineSideConfig fromPacked(int packed) {
        MachineSideConfig config = new MachineSideConfig();
        config.unpack(packed);
        return config;
    }

    public int pack() {
        int packed = 0;
        for (int i = 0; i < SIDE_COUNT; i++) {
            packed |= (itemModes[i].getId() & 0x3) << (i * 2);
            packed |= (energyModes[i].getId() & 0x3) << (ENERGY_OFFSET + i * 2);
        }
        if (itemAutoInput) {
            packed |= BIT_ITEM_AUTO_IN;
        }
        if (itemAutoOutput) {
            packed |= BIT_ITEM_AUTO_OUT;
        }
        if (energyAutoInput) {
            packed |= BIT_ENERGY_AUTO_IN;
        }
        if (energyAutoOutput) {
            packed |= BIT_ENERGY_AUTO_OUT;
        }
        return packed;
    }

    public void unpack(int packed) {
        for (int i = 0; i < SIDE_COUNT; i++) {
            itemModes[i] = SideMode.byId((packed >>> (i * 2)) & 0x3);
            energyModes[i] = SideMode.byId((packed >>> (ENERGY_OFFSET + i * 2)) & 0x3);
        }
        itemAutoInput = (packed & BIT_ITEM_AUTO_IN) != 0;
        itemAutoOutput = (packed & BIT_ITEM_AUTO_OUT) != 0;
        energyAutoInput = (packed & BIT_ENERGY_AUTO_IN) != 0;
        energyAutoOutput = (packed & BIT_ENERGY_AUTO_OUT) != 0;
    }

    public MachineSideConfig copy() {
        return fromPacked(pack());
    }

    public void copyFrom(MachineSideConfig other) {
        unpack(other.pack());
    }

    public void copyFromSanitized(MachineSideConfig source, ISideConfigurable target) {
        for (SideChannel channel : SideChannel.values()) {
            for (RelativeSide side : RelativeSide.values()) {
                SideMode desired = source.getMode(channel, side);
                setMode(channel, side, target.isModeAllowed(channel, desired) ? desired : SideMode.NONE);
            }
            setAutoInput(channel, target.supportsAutoInput(channel) && source.isAutoInput(channel));
            setAutoOutput(channel, target.supportsAutoOutput(channel) && source.isAutoOutput(channel));
        }
    }

    public SideMode getMode(SideChannel channel, RelativeSide side) {
        return (channel == SideChannel.ITEM ? itemModes : energyModes)[side.ordinal()];
    }

    public void setMode(SideChannel channel, RelativeSide side, SideMode mode) {
        (channel == SideChannel.ITEM ? itemModes : energyModes)[side.ordinal()] = mode != null ? mode : SideMode.NONE;
    }

    public boolean isAutoInput(SideChannel channel) {
        return channel == SideChannel.ITEM ? itemAutoInput : energyAutoInput;
    }

    public void setAutoInput(SideChannel channel, boolean enabled) {
        if (channel == SideChannel.ITEM) {
            itemAutoInput = enabled;
        } else {
            energyAutoInput = enabled;
        }
    }

    public boolean isAutoOutput(SideChannel channel) {
        return channel == SideChannel.ITEM ? itemAutoOutput : energyAutoOutput;
    }

    public void setAutoOutput(SideChannel channel, boolean enabled) {
        if (channel == SideChannel.ITEM) {
            itemAutoOutput = enabled;
        } else {
            energyAutoOutput = enabled;
        }
    }

    public SideMode getItemMode(RelativeSide side) {
        return itemModes[side.ordinal()];
    }

    public SideMode getEnergyMode(RelativeSide side) {
        return energyModes[side.ordinal()];
    }

    public boolean isItemAutoInput() {
        return itemAutoInput;
    }

    public boolean isItemAutoOutput() {
        return itemAutoOutput;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Packed", pack());
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag.contains("Packed")) {
            unpack(tag.getInt("Packed"));
        }
    }
}
