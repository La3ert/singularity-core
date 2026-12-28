package com.la3ert.singularitycore.matter;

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

public class MatterGeneratorMenu extends AbstractContainerMenu {
    private static final int SAMPLE_SLOT = 0;
    private static final int CATALYST_SLOT = 1;
    private static final int OUTPUT_START = 2;
    private static final int OUTPUT_END = 11;
    private static final int PLAYER_INV_START = 11;
    private static final int HOTBAR_START = 38;
    private static final int PLAYER_INV_END = 47;

    private final MatterGeneratorBlockEntity blockEntity;
    private final MatterGeneratorTier generatorTier;
    private final ContainerData data;

    public MatterGeneratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, buf.readBlockPos()),
                new SimpleContainerData(MatterGeneratorBlockEntity.DATA_COUNT));
    }

    public MatterGeneratorMenu(
            int containerId,
            Inventory playerInventory,
            MatterGeneratorBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.MATTER_GENERATOR.get(), containerId);
        this.blockEntity = blockEntity;
        this.generatorTier = blockEntity.getTier();
        this.data = data;

        // Slot 0: non-consumed Matter Sample
        this.addSlot(new SlotItemHandler(blockEntity.getSampleHandler(), 0, 10, 48) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof MatterSampleItem;
            }
        });

        // Slot 1: optional catalyst (Cobblestone for T1, Matter T(n-1) for T2-T8)
        this.addSlot(new SlotItemHandler(blockEntity.getCatalystHandler(), 0, 31, 48) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return blockEntity.isValidCatalystForCurrentSample(stack);
            }
        });

        // Slots 2..10: 3x3 Output grid (extract-only)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int index = row * 3 + col;
                this.addSlot(new SlotItemHandler(blockEntity.getOutputHandler(), index, 112 + col * 18, 36 + row * 18) {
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
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 113 + row * 18));
            }
        }

        // Hotbar (9x1)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 171));
        }

        this.addDataSlots(data);
    }

    private static MatterGeneratorBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof MatterGeneratorBlockEntity generator) {
            return generator;
        }
        throw new IllegalStateException("Expected MatterGeneratorBlockEntity at " + pos);
    }

    public MatterGeneratorTier getGeneratorTier() {
        return generatorTier;
    }

    public long getProgressEnergy() {
        return readLong(0);
    }

    public long getRequiredEnergy() {
        return readLong(4);
    }

    public long getFePerTick() {
        return readLong(8);
    }

    public int getSampleTier() {
        return data.get(12);
    }

    public int getStatus() {
        return data.get(13);
    }

    public boolean isCatalystActive() {
        return data.get(16) != 0;
    }

    @Nullable
    public MatterTier getSampleMatterTier() {
        return MatterTier.byTier(getSampleTier());
    }

    public ItemStack getCatalystStack() {
        return this.slots.get(CATALYST_SLOT).getItem();
    }

    public BlockPos getBlockPos() {
        return blockEntity.getBlockPos();
    }

    public Direction getFrontFacing() {
        return blockEntity.getFrontFacing();
    }

    public int getPackedSideConfig() {
        return (data.get(14) & 0xFFFF) | ((data.get(15) & 0xFFFF) << 16);
    }

    public MachineSideConfig getSideConfig() {
        return MachineSideConfig.fromPacked(getPackedSideConfig());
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
            } else if (index == SAMPLE_SLOT || index == CATALYST_SLOT) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.getItem() instanceof MatterSampleItem) {
                if (!this.moveItemStackTo(stack, SAMPLE_SLOT, SAMPLE_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (blockEntity.isValidCatalystForCurrentSample(stack)) {
                if (!this.moveItemStackTo(stack, CATALYST_SLOT, CATALYST_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= PLAYER_INV_START && index < HOTBAR_START) {
                if (!this.moveItemStackTo(stack, HOTBAR_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= HOTBAR_START && index < PLAYER_INV_END) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, HOTBAR_START, false)) {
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
