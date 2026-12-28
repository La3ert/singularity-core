package com.la3ert.singularitycore.miner;

import com.la3ert.singularitycore.inventory.BigItemHandler;
import com.la3ert.singularitycore.inventory.BigItemSlot;
import com.la3ert.singularitycore.registry.ModMenus;
import com.la3ert.singularitycore.sideconfig.MachineSideConfig;
import com.la3ert.singularitycore.upgrade.IUpgradeModule;
import com.la3ert.singularitycore.upgrade.UpgradeDrawer;
import com.la3ert.singularitycore.upgrade.UpgradeInventory;
import com.la3ert.singularitycore.upgrade.UpgradeTier;
import com.la3ert.singularitycore.upgrade.UpgradeType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.SlotItemHandler;

public class VirtualMinerMenu extends AbstractContainerMenu {
    public static final int SPEED_SLOT = 0;
    public static final int PARALLEL_SLOT = 1;
    public static final int PROBE_SLOT = 2;
    public static final int DRILL_SLOT = 3;
    private static final int OUTPUT_START = 4;
    private static final int PLAYER_INV_START = 13;
    private static final int PLAYER_HOTBAR_START = 40;
    private static final int PLAYER_INV_END = 49;

    public static final int UPGRADE_DRAWER_X = 176;
    public static final int UPGRADE_DRAWER_Y = 30;

    private final VirtualMinerBlockEntity blockEntity;
    private final ContainerData data;
    private final boolean clientSide;
    private boolean upgradesOpen = false;

    public VirtualMinerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, buf.readBlockPos()),
                new SimpleContainerData(VirtualMinerBlockEntity.DATA_COUNT));
    }

    public VirtualMinerMenu(
            int containerId,
            Inventory playerInventory,
            VirtualMinerBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.VIRTUAL_MINER.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = data;
        this.clientSide = playerInventory.player.level().isClientSide();

        // Slots 0..1: Upgrade modules inside collapsible UpgradeDrawer
        this.addSlot(new SlotItemHandler(
                blockEntity.getUpgradeInventory(),
                UpgradeInventory.SLOT_SPEED,
                UPGRADE_DRAWER_X + UpgradeDrawer.SPEED_SLOT_REL_X,
                UPGRADE_DRAWER_Y + UpgradeDrawer.SPEED_SLOT_REL_Y
        ) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return blockEntity.getUpgradeInventory().isItemValid(UpgradeInventory.SLOT_SPEED, stack);
            }

            @Override
            public boolean isActive() {
                return upgradesOpen;
            }
        });
        this.addSlot(new SlotItemHandler(
                blockEntity.getUpgradeInventory(),
                UpgradeInventory.SLOT_PARALLEL,
                UPGRADE_DRAWER_X + UpgradeDrawer.PARALLEL_SLOT_REL_X,
                UPGRADE_DRAWER_Y + UpgradeDrawer.PARALLEL_SLOT_REL_Y
        ) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return blockEntity.getUpgradeInventory().isItemValid(UpgradeInventory.SLOT_PARALLEL, stack);
            }

            @Override
            public boolean isActive() {
                return upgradesOpen;
            }
        });

        // Slot 2: Non-consumed Ore Probe slot (protected from automation)
        this.addSlot(new SlotItemHandler(blockEntity.getProbeHandler(), 0, 35, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return blockEntity.isValidProbe(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slot 3: Consumable Drill Head slot (T1-T8, auto-feedable)
        this.addSlot(new SlotItemHandler(blockEntity.getDrillHandler(), 0, 35, 58) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return blockEntity.isValidDrill(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Slots 4..12: 3x3 deep Output grid (110, 29)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int index = row * 3 + col;
                int dataIdx = 31 + index;
                this.addSlot(new BigItemSlot(
                        blockEntity.getOutputHandler(),
                        index,
                        110 + col * 18,
                        29 + row * 18,
                        true,
                        stack -> false,
                        () -> clientSide,
                        () -> data.get(dataIdx) & 0xFFFF,
                        val -> data.set(dataIdx, Math.max(0, Math.min(65535, val))),
                        this::getParallelCapacityMultiplier
                ));
            }
        }

        // Player inventory (9x3)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 133 + row * 18));
            }
        }

        // Hotbar (9x1)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 191));
        }

        this.addDataSlots(data);
    }

    private static VirtualMinerBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof VirtualMinerBlockEntity miner) {
            return miner;
        }
        throw new IllegalStateException("Expected VirtualMinerBlockEntity at " + pos);
    }

    public boolean isUpgradesOpen() {
        return upgradesOpen;
    }

    public void setUpgradesOpen(boolean open) {
        this.upgradesOpen = open;
    }

    public ItemStack getProbeStack() {
        return this.slots.get(PROBE_SLOT).getItem();
    }

    public ItemStack getDrillStack() {
        return this.slots.get(DRILL_SLOT).getItem();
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

    public int getParallelCapacityMultiplier() {
        int pTier = getParallelTier();
        return pTier > 0 ? UpgradeTier.byTier(pTier).getParallelCount() : 1;
    }

    public int getSlotCapacityDefault() {
        return (int) Math.min(BigItemHandler.HARD_MAX_COUNT, 64L * getParallelCapacityMultiplier());
    }

    public int getProgressPermille() {
        return data.get(27);
    }

    public int getDrillTier() {
        return data.get(28);
    }

    public int getDrillYield() {
        return data.get(29);
    }

    public int getDrillDurabilityPermille() {
        return data.get(30);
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
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < this.slots.size() && this.slots.get(slotId) instanceof BigItemSlot bigSlot) {
            handleBigSlotClick(bigSlot, button, clickType, player);
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    private void handleBigSlotClick(BigItemSlot bigSlot, int button, ClickType clickType, Player player) {
        switch (clickType) {
            case PICKUP -> {
                ItemStack carried = getCarried();
                if (!bigSlot.hasItem()) {
                    return;
                }
                if (carried.isEmpty()) {
                    int maxPick = Math.min(bigSlot.getActualCount(), Math.max(1, bigSlot.getTemplate().getMaxStackSize()));
                    int pick = button == 0 ? maxPick : Math.max(1, (maxPick + 1) / 2);
                    setCarried(bigSlot.extractAmount(pick));
                } else if (ItemStack.isSameItemSameComponents(carried, bigSlot.getTemplate())
                        && carried.getCount() < carried.getMaxStackSize()) {
                    int space = carried.getMaxStackSize() - carried.getCount();
                    ItemStack taken = bigSlot.extractAmount(space);
                    if (!taken.isEmpty()) {
                        ItemStack updated = carried.copy();
                        updated.grow(taken.getCount());
                        setCarried(updated);
                    }
                }
            }
            case QUICK_MOVE -> {
                if (!bigSlot.hasItem()) {
                    return;
                }
                int maxMove = Math.min(bigSlot.getActualCount(), Math.max(1, bigSlot.getTemplate().getMaxStackSize()));
                ItemStack extracted = bigSlot.extractAmount(maxMove);
                if (extracted.isEmpty()) {
                    return;
                }
                ItemStack backup = extracted.copy();
                this.moveItemStackTo(extracted, PLAYER_INV_START, PLAYER_INV_END, true);
                if (!extracted.isEmpty()) {
                    if (!clientSide) {
                        bigSlot.getHandler().insertInternal(bigSlot.getHandlerSlot(), extracted, extracted.getCount(), false);
                    } else {
                        int dataIdx = 31 + bigSlot.getHandlerSlot();
                        int cur = bigSlot.getActualCount();
                        if (!bigSlot.hasItem()) {
                            bigSlot.set(extracted.copyWithCount(1));
                            data.set(dataIdx, extracted.getCount());
                        } else {
                            data.set(dataIdx, cur + extracted.getCount());
                        }
                    }
                }
                if (extracted.getCount() != backup.getCount()) {
                    bigSlot.onQuickCraft(extracted, backup);
                }
            }
            case THROW -> {
                if (!bigSlot.hasItem()) {
                    return;
                }
                int dropAmt = button == 0 ? 1 : Math.min(bigSlot.getActualCount(), Math.max(1, bigSlot.getTemplate().getMaxStackSize()));
                ItemStack dropped = bigSlot.extractAmount(dropAmt);
                if (!dropped.isEmpty()) {
                    player.drop(dropped, true);
                }
            }
            case SWAP -> {
                if (button < 0 || button >= 9) {
                    return;
                }
                ItemStack hotbar = player.getInventory().getItem(button);
                if (hotbar.isEmpty() && bigSlot.hasItem()) {
                    player.getInventory().setItem(button, bigSlot.extractAmount(64));
                }
            }
            case CLONE -> {
                if (player.hasInfiniteMaterials() && getCarried().isEmpty() && bigSlot.hasItem()) {
                    ItemStack tmpl = bigSlot.getTemplate();
                    setCarried(tmpl.copyWithCount(tmpl.getMaxStackSize()));
                }
            }
            case QUICK_CRAFT, PICKUP_ALL -> {
                // Intentionally ignored for deep slots.
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();

            if (slot instanceof BigItemSlot bigSlot) {
                handleBigSlotClick(bigSlot, 0, ClickType.QUICK_MOVE, player);
                return ItemStack.EMPTY;
            }

            if (index < OUTPUT_START) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.getItem() instanceof IUpgradeModule module) {
                int target = module.getUpgradeType() == UpgradeType.SPEED ? SPEED_SLOT : PARALLEL_SLOT;
                if (!this.moveItemStackTo(stack, target, target + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (blockEntity.isValidProbe(stack)) {
                if (!this.moveItemStackTo(stack, PROBE_SLOT, PROBE_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (blockEntity.isValidDrill(stack)) {
                if (!this.moveItemStackTo(stack, DRILL_SLOT, DRILL_SLOT + 1, false)) {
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
