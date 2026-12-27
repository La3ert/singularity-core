package com.la3ert.singularitycore.solar;

import com.la3ert.singularitycore.registry.ModMenus;
import com.la3ert.singularitycore.sideconfig.MachineSideConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.SlotItemHandler;

public class SolarAggregatorMenu extends AbstractContainerMenu {
    private static final int PANEL_START = 0;
    private static final int PANEL_END = SolarAggregatorBlockEntity.PANEL_SLOTS;
    private static final int PLAYER_INV_START = PANEL_END;
    private static final int PLAYER_HOTBAR_START = PLAYER_INV_START + 27;
    private static final int PLAYER_INV_END = PLAYER_HOTBAR_START + 9;

    private final SolarAggregatorBlockEntity blockEntity;
    private final ContainerData data;

    public SolarAggregatorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, buf.readBlockPos()),
                new SimpleContainerData(SolarAggregatorBlockEntity.DATA_COUNT));
    }

    public SolarAggregatorMenu(
            int containerId,
            Inventory playerInventory,
            SolarAggregatorBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.SOLAR_AGGREGATOR.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = data;

        // 2x9 solar panel slots
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 9; col++) {
                int index = row * 9 + col;
                this.addSlot(new SlotItemHandler(blockEntity.getPanelHandler(), index, 8 + col * 18, 86 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return SolarAggregatorBlockEntity.isSolarPanel(stack);
                    }
                });
            }
        }

        // Player inventory (9x3)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 139 + row * 18));
            }
        }

        // Hotbar (9x1)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 197));
        }

        this.addDataSlots(data);
    }

    private static SolarAggregatorBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof SolarAggregatorBlockEntity agg) {
            return agg;
        }
        throw new IllegalStateException("Expected SolarAggregatorBlockEntity at " + pos);
    }

    public long getStoredEnergy() {
        return readLong(0);
    }

    public long getCapacity() {
        return readLong(4);
    }

    public long getFePerTick() {
        return readLong(8);
    }

    public SolarEnvironment.DimCategory getDimCategory() {
        return SolarEnvironment.DimCategory.byId(data.get(12));
    }

    public SolarEnvironment.SkyStatus getSkyStatus() {
        return SolarEnvironment.SkyStatus.byId(data.get(13));
    }

    public int getTotalPanels() {
        return data.get(14) & 0xFFFF;
    }

    public int getEfficiencyPct() {
        return data.get(15);
    }

    public boolean isAtmospherePenaltyApplied() {
        return data.get(16) != 0;
    }

    public BlockPos getBlockPos() {
        return blockEntity.getBlockPos();
    }

    public Direction getFrontFacing() {
        return blockEntity.getFrontFacing();
    }

    public MachineSideConfig getSideConfig() {
        int packed = (data.get(17) & 0xFFFF) | ((data.get(18) & 0xFFFF) << 16);
        return MachineSideConfig.fromPacked(packed);
    }

    private long readLong(int baseSlot) {
        long result = 0L;
        for (int i = 0; i < 4; i++) {
            long part = (long) (data.get(baseSlot + i) & 0xFFFF);
            result |= (part << (i * 16));
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || blockEntity.isRemoved()) {
            return false;
        }
        return player.distanceToSqr(Vec3.atCenterOf(blockEntity.getBlockPos())) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();

            if (index >= PANEL_START && index < PANEL_END) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (SolarAggregatorBlockEntity.isSolarPanel(stack)) {
                if (!this.moveItemStackTo(stack, PANEL_START, PANEL_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= PLAYER_INV_START && index < PLAYER_HOTBAR_START) {
                if (!this.moveItemStackTo(stack, PLAYER_HOTBAR_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= PLAYER_HOTBAR_START && index < PLAYER_INV_END) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_HOTBAR_START, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return copy;
    }
}
