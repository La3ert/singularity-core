package com.la3ert.singularitycore.machine;

import com.la3ert.singularitycore.sideconfig.MachineSideConfig;
import com.la3ert.singularitycore.upgrade.IUpgradeModule;
import com.la3ert.singularitycore.upgrade.UpgradeInventory;
import com.la3ert.singularitycore.upgrade.UpgradeType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.SlotItemHandler;

public class ProcessingMachineMenu extends AbstractContainerMenu {
    public static final int SPEED_SLOT = 0;
    public static final int PARALLEL_SLOT = 1;
    private static final int UPGRADE_END = 2;
    private static final int INPUT_START = 2;
    private static final int INPUT_END = 6;
    private static final int OUTPUT_START = 6;
    private static final int OUTPUT_END = 10;
    private static final int PLAYER_INV_START = 10;
    private static final int PLAYER_HOTBAR_START = 37;
    private static final int PLAYER_INV_END = 46;

    private final AbstractProcessingMachineBlockEntity blockEntity;
    private final ContainerData data;

    public ProcessingMachineMenu(
            MenuType<ProcessingMachineMenu> menuType,
            int containerId,
            Inventory playerInventory,
            RegistryFriendlyByteBuf buf
    ) {
        this(menuType, containerId, playerInventory, getBlockEntity(playerInventory, buf.readBlockPos()),
                new SimpleContainerData(AbstractProcessingMachineBlockEntity.DATA_COUNT));
    }

    public ProcessingMachineMenu(
            MenuType<ProcessingMachineMenu> menuType,
            int containerId,
            Inventory playerInventory,
            AbstractProcessingMachineBlockEntity blockEntity,
            ContainerData data
    ) {
        super(menuType, containerId);
        this.blockEntity = blockEntity;
        this.data = data;

        // Slots 0..1: Upgrade modules (Speed, Parallelism)
        this.addSlot(new SlotItemHandler(blockEntity.getUpgradeInventory(), UpgradeInventory.SLOT_SPEED, 29, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return blockEntity.getUpgradeInventory().isItemValid(UpgradeInventory.SLOT_SPEED, stack);
            }
        });
        this.addSlot(new SlotItemHandler(blockEntity.getUpgradeInventory(), UpgradeInventory.SLOT_PARALLEL, 29, 52) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return blockEntity.getUpgradeInventory().isItemValid(UpgradeInventory.SLOT_PARALLEL, stack);
            }
        });

        // Slots 2..5: 2x2 Input grid
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                int index = row * 2 + col;
                this.addSlot(new SlotItemHandler(blockEntity.getInputHandler(), index, 56 + col * 18, 34 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return blockEntity.canAcceptInput(stack);
                    }
                });
            }
        }

        // Slots 6..9: 2x2 Output grid (extract-only)
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                int index = row * 2 + col;
                this.addSlot(new SlotItemHandler(blockEntity.getOutputHandler(), index, 126 + col * 18, 34 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }

        // Player inventory (9x3)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 123 + row * 18));
            }
        }

        // Hotbar (9x1)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 181));
        }

        this.addDataSlots(data);
    }

    private static AbstractProcessingMachineBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof AbstractProcessingMachineBlockEntity machine) {
            return machine;
        }
        throw new IllegalStateException("Expected AbstractProcessingMachineBlockEntity at " + pos);
    }

    public boolean isAlloySmelter() {
        return blockEntity instanceof AlloySmelterBlockEntity;
    }

    public long getStoredEnergy() {
        return readLong(0);
    }

    public long getCapacity() {
        return readLong(4);
    }

    public long getProgressEnergy() {
        return readLong(8);
    }

    public long getBatchEnergy() {
        return readLong(12);
    }

    public long getFePerTick() {
        return readLong(16);
    }

    public int getStatus() {
        return data.get(20);
    }

    public int getActiveParallel() {
        return data.get(21) & 0xFFFF;
    }

    public int getActiveTicks() {
        return data.get(22) & 0xFFFF;
    }

    public int getSpeedTier() {
        return data.get(23);
    }

    public int getParallelTier() {
        return data.get(24);
    }

    public int getProgressPermille() {
        return data.get(27);
    }

    public BlockPos getBlockPos() {
        return blockEntity.getBlockPos();
    }

    public Direction getFrontFacing() {
        return blockEntity.getFrontFacing();
    }

    public MachineSideConfig getSideConfig() {
        int packed = (data.get(25) & 0xFFFF) | ((data.get(26) & 0xFFFF) << 16);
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

            if (index >= OUTPUT_START && index < OUTPUT_END) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, copy);
            } else if (index >= UPGRADE_END && index < INPUT_END || index < UPGRADE_END) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.getItem() instanceof IUpgradeModule module) {
                int target = module.getUpgradeType() == UpgradeType.SPEED ? SPEED_SLOT : PARALLEL_SLOT;
                if (!this.moveItemStackTo(stack, target, target + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (blockEntity.canAcceptInput(stack)) {
                if (!this.moveItemStackTo(stack, INPUT_START, INPUT_END, false)) {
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
