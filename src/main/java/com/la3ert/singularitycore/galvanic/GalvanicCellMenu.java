package com.la3ert.singularitycore.galvanic;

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
import org.jetbrains.annotations.Nullable;

public class GalvanicCellMenu extends AbstractContainerMenu {
    public static final int BUCKET_SLOT = 0;
    public static final int ELECTRODE_A_SLOT = 1;
    public static final int ELECTRODE_B_SLOT = 2;
    public static final int ELECTROLYTE_SLOT = 3;
    public static final int OXIDE_OUT_SLOT = 4;
    private static final int PLAYER_INV_START = 5;
    private static final int HOTBAR_START = 32;
    private static final int PLAYER_INV_END = 41;

    private final GalvanicCellBlockEntity blockEntity;
    private final ContainerData data;

    public GalvanicCellMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, buf.readBlockPos()),
                new SimpleContainerData(GalvanicCellBlockEntity.DATA_COUNT));
    }

    public GalvanicCellMenu(
            int containerId,
            Inventory playerInventory,
            GalvanicCellBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.GALVANIC_CELL.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = data;

        // Slot 0: Water bucket / container fill helper
        this.addSlot(new SlotItemHandler(blockEntity.getBucketHandler(), 0, 28, 76) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GalvanicCellBlockEntity.isWaterContainer(stack);
            }
        });

        // Slot 1: Electrode A
        this.addSlot(new SlotItemHandler(blockEntity.getElectrodeAHandler(), 0, 52, 70) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GalvanicMetal.isElectrode(stack);
            }
        });

        // Slot 2: Electrode B
        this.addSlot(new SlotItemHandler(blockEntity.getElectrodeBHandler(), 0, 100, 70) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GalvanicMetal.isElectrode(stack);
            }
        });

        // Slot 3: Electrolyte (centered between Electrode A and Electrode B)
        this.addSlot(new SlotItemHandler(blockEntity.getElectrolyteHandler(), 0, 76, 70) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GalvanicElectrolyte.isElectrolyte(stack);
            }
        });

        // Slot 4: Oxide output (extract-only)
        this.addSlot(new SlotItemHandler(blockEntity.getOxideOutputHandler(), 0, 128, 76) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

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

    private static GalvanicCellBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof GalvanicCellBlockEntity cell) {
            return cell;
        }
        throw new IllegalStateException("Expected GalvanicCellBlockEntity at " + pos);
    }

    public long getStoredEnergy() {
        return readLong(0);
    }

    public long getEnergyCapacity() {
        return readLong(4);
    }

    public int getWaterMb() {
        return data.get(8) & 0xFFFF;
    }

    public int getWaterCapacityMb() {
        return Math.max(1, data.get(9) & 0xFFFF);
    }

    public long getFePerTick() {
        return ((long) (data.get(10) & 0xFFFF)) | (((long) (data.get(11) & 0xFFFF)) << 16);
    }

    public int getVoltageMv() {
        return data.get(12) & 0xFFFF;
    }

    public int getCurrentMa() {
        return data.get(13) & 0xFFFF;
    }

    public int getResistanceMOhm() {
        return data.get(14) & 0xFFFF;
    }

    public int getAnodePermille() {
        return data.get(15) & 0xFFFF;
    }

    public int getElectrolytePermille() {
        return data.get(16) & 0xFFFF;
    }

    public int getStatus() {
        return data.get(17);
    }

    /**
     * 0 = none, 1 = Electrode A is anode (B is cathode), 2 = Electrode B is anode (A is cathode).
     */
    public int getAnodeSlotSide() {
        return data.get(18);
    }

    @Nullable
    public GalvanicMetal getAnodeMetal() {
        return GalvanicMetal.bySyncId(data.get(19));
    }

    @Nullable
    public GalvanicMetal getCathodeMetal() {
        return GalvanicMetal.bySyncId(data.get(20));
    }

    public BlockPos getBlockPos() {
        return blockEntity.getBlockPos();
    }

    public Direction getFrontFacing() {
        return blockEntity.getFrontFacing();
    }

    public MachineSideConfig getSideConfig() {
        int packed = (data.get(21) & 0xFFFF) | ((data.get(22) & 0xFFFF) << 16);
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

            if (index == OXIDE_OUT_SLOT) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, copy);
            } else if (index < PLAYER_INV_START) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                boolean moved = false;
                if (GalvanicCellBlockEntity.isWaterContainer(stack)) {
                    moved = this.moveItemStackTo(stack, BUCKET_SLOT, BUCKET_SLOT + 1, false);
                } else if (GalvanicElectrolyte.isElectrolyte(stack)) {
                    moved = this.moveItemStackTo(stack, ELECTROLYTE_SLOT, ELECTROLYTE_SLOT + 1, false);
                } else if (GalvanicMetal.isElectrode(stack)) {
                    // Prefer matching existing stack, then empty slot that doesn't duplicate the other metal.
                    if (blockEntity.canAutoInsertElectrode(0, stack)
                            && this.moveItemStackTo(stack, ELECTRODE_A_SLOT, ELECTRODE_A_SLOT + 1, false)) {
                        moved = true;
                    } else if (blockEntity.canAutoInsertElectrode(1, stack)
                            && this.moveItemStackTo(stack, ELECTRODE_B_SLOT, ELECTRODE_B_SLOT + 1, false)) {
                        moved = true;
                    }
                }
                if (!moved) {
                    if (index < HOTBAR_START) {
                        if (!this.moveItemStackTo(stack, HOTBAR_START, PLAYER_INV_END, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(stack, PLAYER_INV_START, HOTBAR_START, false)) {
                        return ItemStack.EMPTY;
                    }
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
