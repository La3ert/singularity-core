package com.la3ert.singularitycore.matter;

import com.la3ert.singularitycore.energy.LongEnergyStorage;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class MatterGeneratorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int STATUS_NO_SAMPLE = 0;
    public static final int STATUS_TIER_TOO_HIGH = 1;
    public static final int STATUS_OUTPUT_FULL = 2;
    public static final int STATUS_WAITING_ENERGY = 3;
    public static final int STATUS_ACTIVE = 4;

    public static final int DATA_COUNT = 14;
    public static final int OUTPUT_SLOTS = 9;
    private static final int MAX_OUTPUT_PER_TICK = OUTPUT_SLOTS * 64;

    private final MatterGeneratorTier tier;

    private long progressEnergy = 0L;
    private long lastFePerTick = 0L;
    private int lastSampleTier = 0;
    private int status = STATUS_NO_SAMPLE;

    private final ItemStackHandler sampleHandler = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof MatterSampleItem;
        }

        @Override
        protected void onContentsChanged(int slot) {
            MatterTier current = getSampleTier();
            int currentTier = current != null ? current.getTier() : 0;
            if (currentTier != lastSampleTier) {
                progressEnergy = 0L;
                lastSampleTier = currentTier;
            }
            setChanged();
        }
    };

    private final ItemStackHandler outputHandler = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    // External automation can only extract produced matter (cannot steal the sample or insert junk).
    private final IItemHandler automationOutputHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return outputHandler.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return outputHandler.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return outputHandler.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return outputHandler.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private final LongEnergyStorage energyStorage = new LongEnergyStorage(
            this::getMaxFePerTick,
            this::canAcceptEnergy,
            this::getBridgeStoredEnergy,
            this::getBridgeMaxEnergy,
            accepted -> {
                progressEnergy = LongEnergyStorage.addSaturating(progressEnergy, accepted);
                setChanged();
            }
    );

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= 0 && index <= 3) {
                return extractShort(progressEnergy, index);
            }
            if (index >= 4 && index <= 7) {
                return extractShort(getRequiredEnergy(), index - 4);
            }
            if (index >= 8 && index <= 11) {
                return extractShort(lastFePerTick, index - 8);
            }
            if (index == 12) {
                MatterTier sample = getSampleTier();
                return sample != null ? sample.getTier() : 0;
            }
            if (index == 13) {
                return status;
            }
            return 0;
        }

        @Override
        public void set(int index, int value) {
            // Synced server -> client through MatterGeneratorMenu data slots.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public MatterGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MATTER_GENERATOR.get(), pos, state);
        if (state.getBlock() instanceof MatterGeneratorBlock mgb) {
            this.tier = mgb.getTier();
        } else {
            this.tier = MatterGeneratorTier.BASIC;
        }
    }

    public MatterGeneratorTier getTier() {
        return tier;
    }

    public long getMaxFePerTick() {
        return tier.getMaxFePerTick();
    }

    public ItemStackHandler getSampleHandler() {
        return sampleHandler;
    }

    public ItemStackHandler getOutputHandler() {
        return outputHandler;
    }

    public IItemHandler getAutomationOutputHandler() {
        return automationOutputHandler;
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ContainerData getDataAccess() {
        return dataAccess;
    }

    @Nullable
    public MatterTier getSampleTier() {
        ItemStack stack = sampleHandler.getStackInSlot(0);
        if (stack.getItem() instanceof MatterSampleItem sample) {
            return sample.getTier();
        }
        return null;
    }

    public long getRequiredEnergy() {
        MatterTier sample = getSampleTier();
        return sample != null ? sample.getEnergyCost() : 0L;
    }

    private long getBridgeMaxEnergy() {
        long maxPerTick = getMaxFePerTick();
        if (maxPerTick == Long.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return Math.max(getRequiredEnergy(), maxPerTick);
    }

    private long getBridgeStoredEnergy() {
        if (!canAcceptEnergy()) {
            return 0L;
        }
        long max = Math.min(Integer.MAX_VALUE, getBridgeMaxEnergy());
        return Math.min(Math.max(0L, max - 1L), Math.max(0L, progressEnergy));
    }

    private boolean canAcceptEnergy() {
        MatterTier sample = getSampleTier();
        if (sample == null || !tier.supports(sample)) {
            return false;
        }
        return hasOutputSpaceFor(sample);
    }

    private boolean hasOutputSpaceFor(MatterTier matterTier) {
        Item item = ModItems.MATTER.get(matterTier).get();
        ItemStack probe = new ItemStack(item, 1);
        for (int i = 0; i < outputHandler.getSlots(); i++) {
            ItemStack existing = outputHandler.getStackInSlot(i);
            if (existing.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(existing, probe) && existing.getCount() < existing.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAnyOutput() {
        for (int i = 0; i < outputHandler.getSlots(); i++) {
            if (!outputHandler.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MatterGeneratorBlockEntity be) {
        long received = be.energyStorage.consumeReceivedThisTick();
        be.lastFePerTick = received;

        // Auto-push first so a fast ME Interface / chest frees slots before synthesis.
        if (be.hasAnyOutput()) {
            be.pushOutputs(level, pos);
        }

        MatterTier sample = be.getSampleTier();
        boolean produced = false;
        int newStatus;

        if (sample == null) {
            newStatus = STATUS_NO_SAMPLE;
        } else if (!be.tier.supports(sample)) {
            newStatus = STATUS_TIER_TOO_HIGH;
        } else {
            long cost = sample.getEnergyCost();
            if (cost > 0L && be.progressEnergy >= cost) {
                int inserted = be.tryProduce(sample, cost);
                if (inserted > 0) {
                    produced = true;
                    // Push newly produced items immediately for zero-latency throughput.
                    be.pushOutputs(level, pos);
                }
            }

            if (!be.hasOutputSpaceFor(sample)) {
                newStatus = STATUS_OUTPUT_FULL;
            } else if (received > 0L || produced) {
                newStatus = STATUS_ACTIVE;
            } else {
                newStatus = STATUS_WAITING_ENERGY;
            }
        }

        be.status = newStatus;
        boolean shouldBeActive = newStatus == STATUS_ACTIVE;
        if (state.getValue(MatterGeneratorBlock.ACTIVE) != shouldBeActive) {
            level.setBlock(pos, state.setValue(MatterGeneratorBlock.ACTIVE, shouldBeActive), Block.UPDATE_CLIENTS);
        }
    }

    private int tryProduce(MatterTier matterTier, long cost) {
        long affordable = progressEnergy / cost;
        int toProduce = (int) Math.min(affordable, MAX_OUTPUT_PER_TICK);
        if (toProduce <= 0) {
            return 0;
        }
        Item item = ModItems.MATTER.get(matterTier).get();
        int remaining = toProduce;
        int totalInserted = 0;

        while (remaining > 0) {
            int chunk = Math.min(remaining, 64);
            ItemStack toInsert = new ItemStack(item, chunk);
            ItemStack leftover = insertIntoOutput(toInsert);
            int inserted = chunk - leftover.getCount();
            if (inserted <= 0) {
                break;
            }
            totalInserted += inserted;
            remaining -= inserted;
        }

        if (totalInserted > 0) {
            progressEnergy -= (long) totalInserted * cost;
            if (progressEnergy < 0L) {
                progressEnergy = 0L;
            }
            setChanged();
        }
        return totalInserted;
    }

    // Internal insertion bypassing outputHandler.isItemValid() (which blocks external inserts).
    private ItemStack insertIntoOutput(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack.copy();

        // First fill existing matching stacks.
        for (int i = 0; i < outputHandler.getSlots() && !remaining.isEmpty(); i++) {
            ItemStack existing = outputHandler.getStackInSlot(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                int space = existing.getMaxStackSize() - existing.getCount();
                if (space > 0) {
                    int move = Math.min(space, remaining.getCount());
                    existing.grow(move);
                    outputHandler.setStackInSlot(i, existing);
                    remaining.shrink(move);
                }
            }
        }

        // Then fill empty slots.
        for (int i = 0; i < outputHandler.getSlots() && !remaining.isEmpty(); i++) {
            ItemStack existing = outputHandler.getStackInSlot(i);
            if (existing.isEmpty()) {
                int move = Math.min(remaining.getMaxStackSize(), remaining.getCount());
                outputHandler.setStackInSlot(i, remaining.copyWithCount(move));
                remaining.shrink(move);
            }
        }

        return remaining;
    }

    private void pushOutputs(Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            if (level.getBlockEntity(neighborPos) instanceof MatterGeneratorBlockEntity) {
                continue;
            }
            IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, dir.getOpposite());
            if (target == null) {
                continue;
            }
            boolean movedAny = false;
            for (int slot = 0; slot < outputHandler.getSlots(); slot++) {
                ItemStack stack = outputHandler.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack leftover = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
                if (leftover.getCount() != stack.getCount()) {
                    outputHandler.setStackInSlot(slot, leftover);
                    movedAny = true;
                }
            }
            if (movedAny && !hasAnyOutput()) {
                return;
            }
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        ItemStack sample = sampleHandler.getStackInSlot(0);
        if (!sample.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), sample);
        }
        for (int i = 0; i < outputHandler.getSlots(); i++) {
            ItemStack stack = outputHandler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Sample", sampleHandler.serializeNBT(registries));
        tag.put("Output", outputHandler.serializeNBT(registries));
        tag.putLong("ProgressEnergy", progressEnergy);
        tag.putInt("LastSampleTier", lastSampleTier);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Sample")) {
            sampleHandler.deserializeNBT(registries, tag.getCompound("Sample"));
        }
        if (tag.contains("Output")) {
            outputHandler.deserializeNBT(registries, tag.getCompound("Output"));
        }
        progressEnergy = Math.max(0L, tag.getLong("ProgressEnergy"));
        lastSampleTier = tag.getInt("LastSampleTier");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.singularitycore." + tier.getBlockId());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MatterGeneratorMenu(containerId, playerInventory, this, dataAccess);
    }

    private static int extractShort(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }
}
