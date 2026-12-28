package com.la3ert.singularitycore.machine;

import java.util.ArrayList;
import java.util.List;

import com.la3ert.singularitycore.energy.LongEnergyBuffer;
import com.la3ert.singularitycore.sideconfig.ISideConfigurable;
import com.la3ert.singularitycore.sideconfig.MachineSideConfig;
import com.la3ert.singularitycore.sideconfig.RelativeSide;
import com.la3ert.singularitycore.sideconfig.SideChannel;
import com.la3ert.singularitycore.sideconfig.SideMode;
import com.la3ert.singularitycore.upgrade.IUpgradeableMachine;
import com.la3ert.singularitycore.upgrade.MachineUpgradeStats;
import com.la3ert.singularitycore.upgrade.UpgradeInventory;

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
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Shared base for parallel/speed-upgradeable processing machines (Electric Furnace, Alloy Smelter, etc.).
 */
public abstract class AbstractProcessingMachineBlockEntity extends BlockEntity
        implements MenuProvider, ISideConfigurable, IUpgradeableMachine {

    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_SLOTS = 4;
    public static final int DATA_COUNT = 28;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_NO_ENERGY = 2;
    public static final int STATUS_OUTPUT_FULL = 3;

    private static final long MIN_BUFFER_CAPACITY = 1_000_000L;
    private static final List<SideMode> ALLOWED_ITEM_MODES =
            List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.INPUT_OUTPUT);
    private static final List<SideMode> ALLOWED_ENERGY_MODES =
            List.of(SideMode.NONE, SideMode.INPUT);

    protected final MachineSideConfig sideConfig = MachineSideConfig.processingMachineDefault();
    protected final UpgradeInventory upgradeInventory = new UpgradeInventory(this::onUpgradesChanged);

    protected final ItemStackHandler inputHandler = new ItemStackHandler(INPUT_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canAcceptInput(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            onInputsChanged();
            setChanged();
        }
    };

    protected final ItemStackHandler outputHandler = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler automationInputHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return INPUT_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inputHandler.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inputHandler.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inputHandler.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inputHandler.isItemValid(slot, stack);
        }
    };

    private final IItemHandler automationOutputHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return OUTPUT_SLOTS;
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

    private final IItemHandler combinedAutomationHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return INPUT_SLOTS + OUTPUT_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < INPUT_SLOTS
                    ? inputHandler.getStackInSlot(slot)
                    : outputHandler.getStackInSlot(slot - INPUT_SLOTS);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < INPUT_SLOTS ? inputHandler.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < INPUT_SLOTS
                    ? ItemStack.EMPTY
                    : outputHandler.extractItem(slot - INPUT_SLOTS, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < INPUT_SLOTS
                    ? inputHandler.getSlotLimit(slot)
                    : outputHandler.getSlotLimit(slot - INPUT_SLOTS);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < INPUT_SLOTS && inputHandler.isItemValid(slot, stack);
        }
    };

    protected final LongEnergyBuffer energyBuffer = new LongEnergyBuffer(this::computeDynamicCapacity, this::setChanged);

    private long progressEnergy;
    private long currentBatchEnergy;
    private long lastFePerTick;
    private int currentParallel = 1;
    private int currentTicks;
    private int status = STATUS_IDLE;
    private int lastUpgradeSignature = -1;
    private boolean inputDirty = true;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= 0 && index <= 3) {
                return extractShort(energyBuffer.getLongEnergyStored(), index);
            }
            if (index >= 4 && index <= 7) {
                return extractShort(energyBuffer.getLongCapacity(), index - 4);
            }
            if (index >= 8 && index <= 11) {
                return extractShort(progressEnergy, index - 8);
            }
            if (index >= 12 && index <= 15) {
                return extractShort(currentBatchEnergy, index - 12);
            }
            if (index >= 16 && index <= 19) {
                return extractShort(lastFePerTick, index - 16);
            }
            MachineUpgradeStats stats = getUpgradeStats();
            return switch (index) {
                case 20 -> status;
                case 21 -> clampU16(status == STATUS_IDLE ? stats.parallelCount() : currentParallel);
                case 22 -> clampU16(currentTicks);
                case 23 -> stats.speedTier();
                case 24 -> stats.parallelTier();
                case 25 -> sideConfig.pack() & 0xFFFF;
                case 26 -> (sideConfig.pack() >>> 16) & 0xFFFF;
                case 27 -> currentBatchEnergy > 0L
                        ? (int) Math.min(1000L, Math.max(0L, Math.round((double) progressEnergy * 1000.0 / (double) currentBatchEnergy)))
                        : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    protected AbstractProcessingMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected record ActiveBatch(
            ItemStack resultPrototype,
            int operations,
            int baseTicks,
            long singleBaseEnergy,
            Object recipeHandle
    ) {}

    protected abstract boolean canAcceptInput(ItemStack stack);

    @Nullable
    protected abstract ActiveBatch findActiveBatch(Level level, MachineUpgradeStats stats);

    protected abstract boolean consumeBatch(ActiveBatch batch, int operations);

    protected abstract String getMachineTranslationKey();

    public ItemStackHandler getInputHandler() {
        return inputHandler;
    }

    public ItemStackHandler getOutputHandler() {
        return outputHandler;
    }

    @Override
    public UpgradeInventory getUpgradeInventory() {
        return upgradeInventory;
    }

    public ContainerData getDataAccess() {
        return dataAccess;
    }

    @Nullable
    public IItemHandler getItemHandlerForSide(@Nullable Direction side) {
        if (side == null) {
            return combinedAutomationHandler;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return switch (sideConfig.getItemMode(rel)) {
            case NONE -> null;
            case INPUT -> automationInputHandler;
            case OUTPUT -> automationOutputHandler;
            case INPUT_OUTPUT -> combinedAutomationHandler;
        };
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForSide(@Nullable Direction side) {
        if (side == null) {
            return energyBuffer;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return sideConfig.getEnergyMode(rel).allowsInput() ? energyBuffer : null;
    }

    private long computeDynamicCapacity() {
        long batchCap = currentBatchEnergy > Long.MAX_VALUE / 4L ? Long.MAX_VALUE : currentBatchEnergy * 4L;
        return Math.max(MIN_BUFFER_CAPACITY, batchCap);
    }

    private void onInputsChanged() {
        inputDirty = true;
    }

    private void onUpgradesChanged() {
        MachineUpgradeStats stats = getUpgradeStats();
        int sig = (stats.speedTier() << 8) | stats.parallelTier();
        if (sig != lastUpgradeSignature) {
            lastUpgradeSignature = sig;
            // Reset batch progress safely when upgrades change so energy/tick math stays honest.
            progressEnergy = 0L;
            inputDirty = true;
        }
        setChanged();
    }

    public static void serverTick(
            Level level,
            BlockPos pos,
            BlockState state,
            AbstractProcessingMachineBlockEntity be
    ) {
        // Auto-pull valid inputs every 5 ticks when enabled.
        if (be.sideConfig.isItemAutoInput() && Math.floorMod(level.getGameTime() + pos.asLong(), 5L) == 0L) {
            be.pullInputs(level, pos);
        }

        // Auto-push outputs first to free slots for high-parallel batches.
        if (be.sideConfig.isItemAutoOutput() && be.hasAnyOutput()) {
            be.pushOutputs(level, pos);
        }

        MachineUpgradeStats stats = be.getUpgradeStats();
        ActiveBatch batch = be.findActiveBatch(level, stats);
        be.lastFePerTick = 0L;

        if (batch == null) {
            be.progressEnergy = 0L;
            be.currentBatchEnergy = 0L;
            be.currentParallel = stats.parallelCount();
            be.currentTicks = 0;
            be.status = STATUS_IDLE;
            be.inputDirty = false;
            be.updateActiveState(level, pos, state, false);
            return;
        }

        int maxFit = be.countOutputCapacity(batch.resultPrototype(), batch.operations());
        int ops = Math.min(batch.operations(), maxFit);
        if (ops <= 0) {
            be.currentParallel = batch.operations();
            be.currentTicks = stats.computeTicks(batch.baseTicks());
            be.currentBatchEnergy = stats.computeBatchEnergy(batch.singleBaseEnergy(), batch.operations());
            be.status = STATUS_OUTPUT_FULL;
            be.updateActiveState(level, pos, state, false);
            return;
        }

        int ticks = stats.computeTicks(batch.baseTicks());
        long batchEnergy = stats.computeBatchEnergy(batch.singleBaseEnergy(), ops);
        if (be.inputDirty) {
            be.inputDirty = false;
            if (be.currentBatchEnergy != batchEnergy && be.progressEnergy > batchEnergy) {
                be.progressEnergy = batchEnergy;
            }
        }
        be.currentParallel = ops;
        be.currentTicks = ticks;
        be.currentBatchEnergy = batchEnergy;

        long remaining = Math.max(0L, batchEnergy - be.progressEnergy);
        long targetPerTick = stats.computeFePerTick(batchEnergy, ticks);
        long toDrain = Math.min(remaining, targetPerTick);

        boolean worked = false;
        if (toDrain > 0L) {
            // For instant 1-tick recipes, wait until the full tick cost is buffered.
            if (ticks == 1 && be.energyBuffer.getLongEnergyStored() < toDrain) {
                be.status = STATUS_NO_ENERGY;
                be.updateActiveState(level, pos, state, false);
                return;
            }
            long drained = be.energyBuffer.drainUpTo(toDrain);
            if (drained > 0L) {
                be.progressEnergy += drained;
                be.lastFePerTick = drained;
                worked = true;
            } else {
                be.status = STATUS_NO_ENERGY;
                be.updateActiveState(level, pos, state, false);
                return;
            }
        }

        if (be.progressEnergy >= batchEnergy) {
            if (be.consumeBatch(batch, ops)) {
                int totalResult = ops * batch.resultPrototype().getCount();
                be.insertResultIntoOutput(batch.resultPrototype(), totalResult);
                be.progressEnergy = 0L;
                worked = true;
                if (be.sideConfig.isItemAutoOutput()) {
                    be.pushOutputs(level, pos);
                }
            }
            be.setChanged();
        }

        be.status = worked ? STATUS_ACTIVE : STATUS_NO_ENERGY;
        be.updateActiveState(level, pos, state, worked);
    }

    private void updateActiveState(Level level, BlockPos pos, BlockState state, boolean active) {
        if (state.hasProperty(AbstractProcessingMachineBlock.ACTIVE)
                && state.getValue(AbstractProcessingMachineBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(AbstractProcessingMachineBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    protected int countOutputCapacity(ItemStack prototype, int maxOps) {
        int perOp = Math.max(1, prototype.getCount());
        int maxStack = prototype.getMaxStackSize();
        long totalSpace = 0L;
        for (int i = 0; i < outputHandler.getSlots(); i++) {
            ItemStack existing = outputHandler.getStackInSlot(i);
            if (existing.isEmpty()) {
                totalSpace += maxStack;
            } else if (ItemStack.isSameItemSameComponents(existing, prototype)) {
                totalSpace += Math.max(0, maxStack - existing.getCount());
            }
        }
        return (int) Math.min(maxOps, totalSpace / perOp);
    }

    protected void insertResultIntoOutput(ItemStack prototype, int totalCount) {
        int remaining = totalCount;
        int maxStack = prototype.getMaxStackSize();

        for (int i = 0; i < outputHandler.getSlots() && remaining > 0; i++) {
            ItemStack existing = outputHandler.getStackInSlot(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, prototype)) {
                int space = maxStack - existing.getCount();
                if (space > 0) {
                    int move = Math.min(space, remaining);
                    existing.grow(move);
                    outputHandler.setStackInSlot(i, existing);
                    remaining -= move;
                }
            }
        }

        for (int i = 0; i < outputHandler.getSlots() && remaining > 0; i++) {
            ItemStack existing = outputHandler.getStackInSlot(i);
            if (existing.isEmpty()) {
                int move = Math.min(maxStack, remaining);
                outputHandler.setStackInSlot(i, prototype.copyWithCount(move));
                remaining -= move;
            }
        }
    }

    protected List<ItemStack> snapshotInputs() {
        List<ItemStack> list = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; i++) {
            list.add(inputHandler.getStackInSlot(i));
        }
        return list;
    }

    private boolean hasAnyOutput() {
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            if (!outputHandler.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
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
            for (int slot = 0; slot < source.getSlots(); slot++) {
                ItemStack candidate = source.getStackInSlot(slot);
                if (candidate.isEmpty() || !canAcceptInput(candidate)) {
                    continue;
                }
                ItemStack simExtract = source.extractItem(slot, candidate.getCount(), true);
                if (simExtract.isEmpty()) {
                    continue;
                }
                ItemStack leftover = ItemHandlerHelper.insertItemStacked(inputHandler, simExtract, true);
                int canMove = simExtract.getCount() - leftover.getCount();
                if (canMove > 0) {
                    ItemStack extracted = source.extractItem(slot, canMove, false);
                    if (!extracted.isEmpty()) {
                        ItemHandlerHelper.insertItemStacked(inputHandler, extracted, false);
                        return;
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
            for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
                ItemStack stack = outputHandler.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack leftover = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
                if (leftover.getCount() != stack.getCount()) {
                    outputHandler.setStackInSlot(slot, leftover);
                }
            }
            if (!hasAnyOutput()) {
                return;
            }
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack s = inputHandler.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), s);
            }
        }
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            ItemStack s = outputHandler.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), s);
            }
        }
        for (int i = 0; i < UpgradeInventory.SLOT_COUNT; i++) {
            ItemStack s = upgradeInventory.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), s);
            }
        }
    }

    @Override
    public MachineSideConfig getSideConfig() {
        return sideConfig;
    }

    @Override
    public Direction getFrontFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(AbstractProcessingMachineBlock.FACING)
                ? state.getValue(AbstractProcessingMachineBlock.FACING)
                : Direction.NORTH;
    }

    @Override
    public Component getConfigurableName() {
        return getDisplayName();
    }

    @Override
    public String getConfigurableTranslationKey() {
        return getMachineTranslationKey();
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
        return MachineSideConfig.processingMachineDefault();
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inputs", inputHandler.serializeNBT(registries));
        tag.put("Outputs", outputHandler.serializeNBT(registries));
        tag.put("Upgrades", upgradeInventory.serializeNBT(registries));
        tag.putLong("Energy", energyBuffer.getLongEnergyStored());
        tag.putLong("ProgressEnergy", progressEnergy);
        tag.putLong("BatchEnergy", currentBatchEnergy);
        tag.put("SideConfig", sideConfig.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inputs")) {
            inputHandler.deserializeNBT(registries, tag.getCompound("Inputs"));
        }
        if (tag.contains("Outputs")) {
            outputHandler.deserializeNBT(registries, tag.getCompound("Outputs"));
        }
        if (tag.contains("Upgrades")) {
            upgradeInventory.deserializeNBT(registries, tag.getCompound("Upgrades"));
        }
        if (tag.contains("Energy")) {
            energyBuffer.setLongEnergyStored(tag.getLong("Energy"));
        }
        if (tag.contains("ProgressEnergy")) {
            progressEnergy = Math.max(0L, tag.getLong("ProgressEnergy"));
        }
        if (tag.contains("BatchEnergy")) {
            currentBatchEnergy = Math.max(0L, tag.getLong("BatchEnergy"));
        }
        if (tag.contains("SideConfig")) {
            sideConfig.load(tag.getCompound("SideConfig"));
        } else {
            sideConfig.copyFrom(MachineSideConfig.processingMachineDefault());
        }
        MachineUpgradeStats stats = getUpgradeStats();
        lastUpgradeSignature = (stats.speedTier() << 8) | stats.parallelTier();
        inputDirty = true;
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
        return Component.translatable(getMachineTranslationKey());
    }

    private static int extractShort(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }

    private static int clampU16(int value) {
        return Math.max(0, Math.min(65535, value));
    }
}
