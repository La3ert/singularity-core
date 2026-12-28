package com.la3ert.singularitycore.matter;

import java.util.List;

import com.la3ert.singularitycore.energy.LongEnergyStorage;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.sideconfig.ISideConfigurable;
import com.la3ert.singularitycore.sideconfig.MachineSideConfig;
import com.la3ert.singularitycore.sideconfig.RelativeSide;
import com.la3ert.singularitycore.sideconfig.SideChannel;
import com.la3ert.singularitycore.sideconfig.SideMode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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

public class MatterGeneratorBlockEntity extends BlockEntity implements MenuProvider, ISideConfigurable {
    public static final int STATUS_NO_SAMPLE = 0;
    public static final int STATUS_TIER_TOO_HIGH = 1;
    public static final int STATUS_OUTPUT_FULL = 2;
    public static final int STATUS_WAITING_ENERGY = 3;
    public static final int STATUS_ACTIVE = 4;

    public static final int DATA_COUNT = 17;
    public static final int OUTPUT_SLOTS = 9;
    private static final int MAX_OUTPUT_PER_TICK = OUTPUT_SLOTS * 64;
    private static final List<SideMode> ALLOWED_ITEM_MODES =
            List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.INPUT_OUTPUT);
    private static final List<SideMode> ALLOWED_ENERGY_MODES =
            List.of(SideMode.NONE, SideMode.INPUT);

    private final MatterGeneratorTier tier;
    private final MachineSideConfig sideConfig = MachineSideConfig.matterGeneratorDefault();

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

    private final ItemStackHandler catalystHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isValidCatalystForCurrentSample(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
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

    // External automation on OUTPUT sides can only extract produced matter (cannot steal the sample or insert junk).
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

    // External automation on INPUT sides: slot 0 = insert-only catalyst, slot 1 = insert-only sample.
    private final IItemHandler inputItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? catalystHandler.getStackInSlot(0) : sampleHandler.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0
                    ? catalystHandler.insertItem(0, stack, simulate)
                    : sampleHandler.insertItem(0, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? catalystHandler.getSlotLimit(0) : sampleHandler.getSlotLimit(0);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0
                    ? catalystHandler.isItemValid(0, stack)
                    : sampleHandler.isItemValid(0, stack);
        }
    };

    // External automation on INPUT_OUTPUT sides: slot 0 = catalyst, slot 1 = sample (both insert-only), slots 2..10 = output (extract-only).
    private final IItemHandler combinedItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 2 + outputHandler.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot == 0) {
                return catalystHandler.getStackInSlot(0);
            }
            if (slot == 1) {
                return sampleHandler.getStackInSlot(0);
            }
            return outputHandler.getStackInSlot(slot - 2);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot == 0) {
                return catalystHandler.insertItem(0, stack, simulate);
            }
            if (slot == 1) {
                return sampleHandler.insertItem(0, stack, simulate);
            }
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < 2 ? ItemStack.EMPTY : outputHandler.extractItem(slot - 2, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            if (slot == 0) {
                return catalystHandler.getSlotLimit(0);
            }
            if (slot == 1) {
                return sampleHandler.getSlotLimit(0);
            }
            return outputHandler.getSlotLimit(slot - 2);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 0) {
                return catalystHandler.isItemValid(0, stack);
            }
            if (slot == 1) {
                return sampleHandler.isItemValid(0, stack);
            }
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
            if (index == 14) {
                return sideConfig.pack() & 0xFFFF;
            }
            if (index == 15) {
                return (sideConfig.pack() >>> 16) & 0xFFFF;
            }
            if (index == 16) {
                return hasMatchingCatalyst() ? 1 : 0;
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

    public ItemStackHandler getCatalystHandler() {
        return catalystHandler;
    }

    public ItemStackHandler getOutputHandler() {
        return outputHandler;
    }

    public IItemHandler getAutomationOutputHandler() {
        return automationOutputHandler;
    }

    @Nullable
    public IItemHandler getItemHandlerForSide(@Nullable Direction side) {
        if (side == null) {
            return automationOutputHandler;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return switch (sideConfig.getItemMode(rel)) {
            case NONE -> null;
            case INPUT -> inputItemHandler;
            case OUTPUT -> automationOutputHandler;
            case INPUT_OUTPUT -> combinedItemHandler;
        };
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForSide(@Nullable Direction side) {
        if (side == null) {
            return energyStorage;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return sideConfig.getEnergyMode(rel).allowsInput() ? energyStorage : null;
    }

    @Override
    public MachineSideConfig getSideConfig() {
        return sideConfig;
    }

    @Override
    public Direction getFrontFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(MatterGeneratorBlock.FACING)
                ? state.getValue(MatterGeneratorBlock.FACING)
                : Direction.NORTH;
    }

    @Override
    public Component getConfigurableName() {
        return getDisplayName();
    }

    @Override
    public String getConfigurableTranslationKey() {
        return "block.singularitycore." + tier.getBlockId();
    }

    @Override
    public List<SideMode> getAllowedModes(SideChannel channel) {
        return channel == SideChannel.ITEM ? ALLOWED_ITEM_MODES : ALLOWED_ENERGY_MODES;
    }

    @Override
    public boolean supportsAutoInput(SideChannel channel) {
        return channel == SideChannel.ITEM;
    }

    @Override
    public boolean supportsAutoOutput(SideChannel channel) {
        return channel == SideChannel.ITEM;
    }

    @Override
    public MachineSideConfig createDefaultSideConfig() {
        return MachineSideConfig.matterGeneratorDefault();
    }

    @Override
    public void onSideConfigChanged() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.invalidateCapabilities(worldPosition);
            level.updateNeighborsAt(worldPosition, state.getBlock());
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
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

    public boolean isValidCatalystForCurrentSample(ItemStack stack) {
        MatterTier sample = getSampleTier();
        return sample != null ? sample.isCatalyst(stack) : MatterTier.isAnyCatalyst(stack);
    }

    public boolean hasMatchingCatalyst() {
        MatterTier sample = getSampleTier();
        return sample != null && sample.isCatalyst(catalystHandler.getStackInSlot(0));
    }

    public long getRequiredEnergy() {
        MatterTier sample = getSampleTier();
        if (sample == null) {
            return 0L;
        }
        return hasMatchingCatalyst() ? sample.getBoostedEnergyCost() : sample.getEnergyCost();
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

        // Auto-pull sample and catalyst from configured INPUT / INPUT_OUTPUT sides.
        if (be.sideConfig.isItemAutoInput() && (level.getGameTime() % 2L == 0L)) {
            boolean needSample = be.sampleHandler.getStackInSlot(0).isEmpty();
            ItemStack cat = be.catalystHandler.getStackInSlot(0);
            boolean needCatalyst = cat.getCount() < be.catalystHandler.getSlotLimit(0);
            if (needSample || needCatalyst) {
                be.pullInputs(level, pos);
            }
        }

        // Auto-push first so a fast ME Interface / chest frees slots before synthesis.
        if (be.sideConfig.isItemAutoOutput() && be.hasAnyOutput()) {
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
            long cost = be.getRequiredEnergy();
            if (cost > 0L && be.progressEnergy >= cost) {
                int inserted = be.tryProduce(sample);
                if (inserted > 0) {
                    produced = true;
                    // Push newly produced items immediately for zero-latency throughput.
                    if (be.sideConfig.isItemAutoOutput()) {
                        be.pushOutputs(level, pos);
                    }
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

    private int tryProduce(MatterTier matterTier) {
        long baseCost = matterTier.getEnergyCost();
        long boostedCost = matterTier.getBoostedEnergyCost();
        int totalInserted = 0;
        boolean outputFull = false;

        // Phase 1: boosted synthesis while matching catalyst and boosted energy are available.
        while (hasMatchingCatalyst()
                && boostedCost > 0L
                && progressEnergy >= boostedCost
                && totalInserted < MAX_OUTPUT_PER_TICK) {
            ItemStack catalyst = catalystHandler.getStackInSlot(0);
            int catalystAvail = catalyst.getCount();
            long affordable = progressEnergy / boostedCost;
            int want = (int) Math.min(Math.min(affordable, catalystAvail), MAX_OUTPUT_PER_TICK - totalInserted);
            if (want <= 0) {
                break;
            }
            int insertedBoosted = insertProduced(matterTier, want);
            if (insertedBoosted > 0) {
                ItemStack updatedCatalyst = catalyst.copy();
                updatedCatalyst.shrink(insertedBoosted);
                catalystHandler.setStackInSlot(0, updatedCatalyst);
                progressEnergy = Math.max(0L, progressEnergy - (long) insertedBoosted * boostedCost);
                totalInserted += insertedBoosted;
            }
            if (insertedBoosted < want) {
                outputFull = true;
                break;
            }
        }

        // Phase 2: fallback unboosted synthesis when no matching catalyst remains.
        if (!outputFull
                && !hasMatchingCatalyst()
                && baseCost > 0L
                && progressEnergy >= baseCost
                && totalInserted < MAX_OUTPUT_PER_TICK) {
            long affordable = progressEnergy / baseCost;
            int want = (int) Math.min(affordable, MAX_OUTPUT_PER_TICK - totalInserted);
            if (want > 0) {
                int insertedNormal = insertProduced(matterTier, want);
                if (insertedNormal > 0) {
                    progressEnergy = Math.max(0L, progressEnergy - (long) insertedNormal * baseCost);
                    totalInserted += insertedNormal;
                }
            }
        }

        if (totalInserted > 0) {
            setChanged();
        }
        return totalInserted;
    }

    private int insertProduced(MatterTier matterTier, int toProduce) {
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

    private void pullInputs(Level level, BlockPos pos) {
        Direction facing = getFrontFacing();
        for (RelativeSide rel : RelativeSide.values()) {
            if (!sideConfig.getItemMode(rel).allowsInput()) {
                continue;
            }
            Direction dir = rel.toWorldDirection(facing);
            IItemHandler source = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(dir), dir.getOpposite());
            if (source == null) {
                continue;
            }
            // Pull sample first if empty so catalyst matching uses the newly inserted sample tier.
            if (sampleHandler.getStackInSlot(0).isEmpty()) {
                for (int slot = 0; slot < source.getSlots(); slot++) {
                    ItemStack candidate = source.getStackInSlot(slot);
                    if (candidate.isEmpty() || !sampleHandler.isItemValid(0, candidate)) {
                        continue;
                    }
                    ItemStack simulated = source.extractItem(slot, 1, true);
                    if (simulated.isEmpty()) {
                        continue;
                    }
                    if (sampleHandler.insertItem(0, simulated, true).isEmpty()) {
                        ItemStack extracted = source.extractItem(slot, 1, false);
                        if (!extracted.isEmpty()) {
                            sampleHandler.insertItem(0, extracted, false);
                            break;
                        }
                    }
                }
            }
            // Pull matching catalyst up to available slot space.
            ItemStack currentCat = catalystHandler.getStackInSlot(0);
            int room = catalystHandler.getSlotLimit(0) - currentCat.getCount();
            if (room > 0) {
                for (int slot = 0; slot < source.getSlots() && room > 0; slot++) {
                    ItemStack candidate = source.getStackInSlot(slot);
                    if (candidate.isEmpty() || !catalystHandler.isItemValid(0, candidate)) {
                        continue;
                    }
                    ItemStack simulated = source.extractItem(slot, room, true);
                    if (simulated.isEmpty()) {
                        continue;
                    }
                    ItemStack simLeftover = catalystHandler.insertItem(0, simulated, true);
                    int fit = simulated.getCount() - simLeftover.getCount();
                    if (fit > 0) {
                        ItemStack extracted = source.extractItem(slot, fit, false);
                        if (!extracted.isEmpty()) {
                            ItemStack actualLeftover = catalystHandler.insertItem(0, extracted, false);
                            room -= (extracted.getCount() - actualLeftover.getCount());
                        }
                    }
                }
            }
        }
    }

    private void pushOutputs(Level level, BlockPos pos) {
        Direction facing = getFrontFacing();
        for (RelativeSide rel : RelativeSide.values()) {
            if (!sideConfig.getItemMode(rel).allowsOutput()) {
                continue;
            }
            Direction dir = rel.toWorldDirection(facing);
            IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(dir), dir.getOpposite());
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
        ItemStack catalyst = catalystHandler.getStackInSlot(0);
        if (!catalyst.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), catalyst);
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
        tag.put("Catalyst", catalystHandler.serializeNBT(registries));
        tag.put("Output", outputHandler.serializeNBT(registries));
        tag.putLong("ProgressEnergy", progressEnergy);
        tag.putInt("LastSampleTier", lastSampleTier);
        tag.put("SideConfig", sideConfig.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Sample")) {
            sampleHandler.deserializeNBT(registries, tag.getCompound("Sample"));
        }
        if (tag.contains("Catalyst")) {
            catalystHandler.deserializeNBT(registries, tag.getCompound("Catalyst"));
        }
        if (tag.contains("Output")) {
            outputHandler.deserializeNBT(registries, tag.getCompound("Output"));
        }
        if (tag.contains("ProgressEnergy")) {
            progressEnergy = Math.max(0L, tag.getLong("ProgressEnergy"));
        }
        if (tag.contains("LastSampleTier")) {
            lastSampleTier = tag.getInt("LastSampleTier");
        }
        if (tag.contains("SideConfig")) {
            sideConfig.load(tag.getCompound("SideConfig"));
        } else {
            sideConfig.copyFrom(MachineSideConfig.matterGeneratorDefault());
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("SideConfig", sideConfig.save());
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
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
