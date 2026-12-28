package com.la3ert.singularitycore.miner;

import java.util.List;
import java.util.Optional;

import com.la3ert.singularitycore.energy.LongEnergyBuffer;
import com.la3ert.singularitycore.inventory.BigItemHandler;
import com.la3ert.singularitycore.miner.recipe.MiningInput;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe.OreDrop;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe.ResolvedOre;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModRecipes;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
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

/**
 * Single-tier Virtual Miner driven by a reusable Ore Probe (hidden from pipes) and
 * consumable tiered Drill Heads T1-T8 (auto-feedable via ME Interface / SideConfig).
 */
public class VirtualMinerBlockEntity extends BlockEntity
        implements MenuProvider, ISideConfigurable, IUpgradeableMachine {

    public static final int OUTPUT_SLOTS = 9;
    public static final int DATA_COUNT = 40;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_NO_ENERGY = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_PROBE = 4;
    public static final int STATUS_NO_DRILL = 5;

    private static final long MIN_BUFFER_CAPACITY = 2_000_000L;
    private static final int MAX_PUSH_STACKS_PER_TICK = 64;
    private static final List<SideMode> ALLOWED_ITEM_MODES =
            List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.INPUT_OUTPUT);
    private static final List<SideMode> ALLOWED_ENERGY_MODES =
            List.of(SideMode.NONE, SideMode.INPUT);

    private final MachineSideConfig sideConfig = MachineSideConfig.processingMachineDefault();
    private final UpgradeInventory upgradeInventory = new UpgradeInventory(this::onUpgradesChanged);

    // Probe slot is intentionally NOT exposed to automation so AE2 never extracts the probe.
    private final ItemStackHandler probeHandler = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isValidProbe(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            resetProgress();
        }
    };

    // Drill slot accepts fresh Drill Heads from INPUT / INPUT_OUTPUT sides and Auto-In.
    private final ItemStackHandler drillHandler = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isValidDrill(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            resetProgress();
        }
    };

    private final BigItemHandler outputHandler = new BigItemHandler(
            OUTPUT_SLOTS,
            () -> getUpgradeStats().parallelCount(),
            (slot, stack) -> false,
            this::setChanged
    );

    private final IItemHandler automationInputHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return drillHandler.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return drillHandler.insertItem(0, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return drillHandler.isItemValid(0, stack);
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

    // Combined view ideal for a single ME Interface attached to an INPUT_OUTPUT face.
    private final IItemHandler combinedAutomationHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1 + OUTPUT_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? drillHandler.getStackInSlot(0) : outputHandler.getStackInSlot(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? drillHandler.insertItem(0, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : outputHandler.extractItem(slot - 1, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? 1 : outputHandler.getSlotLimit(slot - 1);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && drillHandler.isItemValid(0, stack);
        }
    };

    private final LongEnergyBuffer energyBuffer = new LongEnergyBuffer(this::computeDynamicCapacity, this::setChanged);

    private long progressEnergy;
    private long currentBatchEnergy;
    private long lastFePerTick;
    private int currentParallel = 1;
    private int currentTicks;
    private int status = STATUS_NO_PROBE;
    private int lastUpgradeSignature = -1;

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
            ItemStack drill = drillHandler.getStackInSlot(0);
            DrillTier drillTier = drill.getItem() instanceof DrillHeadItem d ? d.getTier() : null;
            int durPermille = 0;
            if (drillTier != null) {
                int max = Math.max(1, drill.getMaxDamage());
                int rem = Math.max(0, max - drill.getDamageValue());
                durPermille = (int) Math.min(1000L, Math.round((double) rem * 1000.0 / (double) max));
            }
            return switch (index) {
                case 20 -> status;
                case 21 -> clampU16(status == STATUS_ACTIVE ? currentParallel : stats.parallelCount());
                case 22 -> clampU16(currentTicks);
                case 23 -> stats.speedTier();
                case 24 -> stats.parallelTier();
                case 25 -> sideConfig.pack() & 0xFFFF;
                case 26 -> (sideConfig.pack() >>> 16) & 0xFFFF;
                case 27 -> currentBatchEnergy > 0L
                        ? (int) Math.min(1000L, Math.max(0L, Math.round((double) progressEnergy * 1000.0 / (double) currentBatchEnergy)))
                        : 0;
                case 28 -> drillTier != null ? drillTier.getTier() : 0;
                case 29 -> drillTier != null ? drillTier.getYield() : 0;
                case 30 -> durPermille;
                case 31, 32, 33, 34, 35, 36, 37, 38, 39 -> clampU16(outputHandler.getCount(index - 31));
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

    public VirtualMinerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VIRTUAL_MINER.get(), pos, state);
    }

    public ItemStackHandler getProbeHandler() {
        return probeHandler;
    }

    public ItemStackHandler getDrillHandler() {
        return drillHandler;
    }

    public BigItemHandler getOutputHandler() {
        return outputHandler;
    }

    @Override
    public UpgradeInventory getUpgradeInventory() {
        return upgradeInventory;
    }

    public ContainerData getDataAccess() {
        return dataAccess;
    }

    public boolean isValidProbe(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof OreProbeItem) {
            return true;
        }
        if (level == null) {
            return false;
        }
        for (RecipeHolder<MiningRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.MINING.get())) {
            if (holder.value().probe().test(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean isValidDrill(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof DrillHeadItem;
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

    private void resetProgress() {
        progressEnergy = 0L;
        setChanged();
    }

    private void onUpgradesChanged() {
        MachineUpgradeStats stats = getUpgradeStats();
        int sig = (stats.speedTier() << 8) | stats.parallelTier();
        if (sig != lastUpgradeSignature) {
            lastUpgradeSignature = sig;
            progressEnergy = 0L;
        }
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VirtualMinerBlockEntity be) {
        // Auto-pull fresh drill head when empty.
        if (be.sideConfig.isItemAutoInput()
                && be.drillHandler.getStackInSlot(0).isEmpty()
                && Math.floorMod(level.getGameTime() + pos.asLong(), 2L) == 0L) {
            be.pullDrillHead(level, pos);
        }

        // Auto-push mined ores to OUTPUT / INPUT_OUTPUT faces (e.g. ME Interface).
        if (be.sideConfig.isItemAutoOutput() && !be.outputHandler.isEmpty()) {
            be.pushOutputs(level, pos);
        }

        be.lastFePerTick = 0L;
        MachineUpgradeStats stats = be.getUpgradeStats();

        ItemStack probe = be.probeHandler.getStackInSlot(0);
        if (probe.isEmpty()) {
            be.setIdleState(level, pos, state, STATUS_NO_PROBE, stats.parallelCount());
            return;
        }

        ItemStack drill = be.drillHandler.getStackInSlot(0);
        if (drill.isEmpty() || !(drill.getItem() instanceof DrillHeadItem drillItem)) {
            be.setIdleState(level, pos, state, STATUS_NO_DRILL, stats.parallelCount());
            return;
        }

        Optional<RecipeHolder<MiningRecipe>> holderOpt =
                level.getRecipeManager().getRecipeFor(ModRecipes.MINING.get(), new MiningInput(probe), level);
        if (holderOpt.isEmpty()) {
            be.setIdleState(level, pos, state, STATUS_IDLE, stats.parallelCount());
            return;
        }

        MiningRecipe recipe = holderOpt.get().value();
        List<ResolvedOre> resolved = recipe.resolveOutputs();
        if (resolved.isEmpty()) {
            be.setIdleState(level, pos, state, STATUS_IDLE, stats.parallelCount());
            return;
        }

        int maxDamage = Math.max(1, drill.getMaxDamage());
        int remDurability = maxDamage - drill.getDamageValue();
        if (remDurability <= 0) {
            be.drillHandler.setStackInSlot(0, ItemStack.EMPTY);
            if (be.sideConfig.isItemAutoInput()) {
                be.pullDrillHead(level, pos);
            }
            be.setIdleState(level, pos, state,
                    be.drillHandler.getStackInSlot(0).isEmpty() ? STATUS_NO_DRILL : STATUS_IDLE,
                    stats.parallelCount());
            return;
        }

        int yield = drillItem.getTier().getYield();
        int targetOps = Math.min(stats.parallelCount(), remDurability);
        int safeOps = be.computeSafeOps(resolved, targetOps, yield);
        if (safeOps <= 0) {
            be.currentParallel = targetOps;
            be.currentTicks = stats.computeTicks(recipe.time());
            be.currentBatchEnergy = stats.computeBatchEnergy(recipe.energy(), targetOps);
            be.status = STATUS_OUTPUT_FULL;
            be.updateActiveState(level, pos, state, false);
            return;
        }

        int ticks = stats.computeTicks(recipe.time());
        long batchEnergy = stats.computeBatchEnergy(recipe.energy(), safeOps);
        if (be.progressEnergy > batchEnergy) {
            be.progressEnergy = batchEnergy;
        }
        be.currentParallel = safeOps;
        be.currentTicks = ticks;
        be.currentBatchEnergy = batchEnergy;

        long remaining = Math.max(0L, batchEnergy - be.progressEnergy);
        long targetPerTick = stats.computeFePerTick(batchEnergy, ticks);
        long toDrain = Math.min(remaining, targetPerTick);

        boolean worked = false;
        if (toDrain > 0L) {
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
            List<OreDrop> drops = recipe.rollOutputs(level.random, safeOps, yield);
            for (OreDrop drop : drops) {
                be.outputHandler.insertStackedInternal(drop.prototype(), drop.totalCount());
            }

            int nextDamage = drill.getDamageValue() + safeOps;
            if (nextDamage >= maxDamage) {
                be.drillHandler.setStackInSlot(0, ItemStack.EMPTY);
                if (be.sideConfig.isItemAutoInput()) {
                    be.pullDrillHead(level, pos);
                }
            } else {
                ItemStack damaged = drill.copy();
                damaged.setDamageValue(nextDamage);
                be.drillHandler.setStackInSlot(0, damaged);
            }

            be.progressEnergy = 0L;
            worked = true;
            if (be.sideConfig.isItemAutoOutput()) {
                be.pushOutputs(level, pos);
            }
            be.setChanged();
        }

        be.status = worked ? STATUS_ACTIVE : STATUS_NO_ENERGY;
        be.updateActiveState(level, pos, state, worked);
    }

    private void setIdleState(Level level, BlockPos pos, BlockState state, int idleStatus, int parallel) {
        progressEnergy = 0L;
        currentBatchEnergy = 0L;
        currentParallel = parallel;
        currentTicks = 0;
        status = idleStatus;
        updateActiveState(level, pos, state, false);
    }

    /**
     * Zero-void check: returns the largest batch size in [0..targetOps] guaranteed to fit
     * every possible ore roll without overflowing or double-counting empty output slots.
     */
    private int computeSafeOps(List<ResolvedOre> resolved, int targetOps, int yield) {
        if (targetOps <= 0 || yield <= 0) {
            return 0;
        }
        int emptySlots = 0;
        for (int s = 0; s < OUTPUT_SLOTS; s++) {
            if (outputHandler.getCount(s) <= 0) {
                emptySlots++;
            }
        }

        int n = resolved.size();
        int[] existingFree = new int[n];
        boolean[] hasSlot = new boolean[n];
        int unslotted = 0;

        for (int i = 0; i < n; i++) {
            ItemStack proto = resolved.get(i).stack();
            int limit = outputHandler.getCapacityFor(proto);
            int free = 0;
            boolean found = false;
            for (int s = 0; s < OUTPUT_SLOTS; s++) {
                ItemStack tmpl = outputHandler.getTemplate(s);
                if (!tmpl.isEmpty() && ItemStack.isSameItemSameComponents(tmpl, proto)) {
                    found = true;
                    free += Math.max(0, limit - outputHandler.getCount(s));
                }
            }
            hasSlot[i] = found;
            existingFree[i] = free;
            if (!found) {
                unslotted++;
            }
        }

        if (emptySlots >= unslotted) {
            int low = 0;
            int high = targetOps;
            while (low < high) {
                int mid = (low + high + 1) >>> 1;
                if (canBatchFit(resolved, hasSlot, existingFree, mid, yield)) {
                    low = mid;
                } else {
                    high = mid - 1;
                }
            }
            if (low > 0) {
                return low;
            }
        }

        // Single-operation fallback (e.g. T8 drill x128 with no Parallelism module, or nearly full grid).
        for (int i = 0; i < n; i++) {
            ItemStack proto = resolved.get(i).stack();
            long needed = (long) proto.getCount() * yield;
            long avail = existingFree[i] + (long) emptySlots * outputHandler.getCapacityFor(proto);
            if (needed > avail) {
                return 0;
            }
        }
        return 1;
    }

    private boolean canBatchFit(
            List<ResolvedOre> resolved,
            boolean[] hasSlot,
            int[] existingFree,
            int ops,
            int yield
    ) {
        for (int i = 0; i < resolved.size(); i++) {
            ResolvedOre ore = resolved.get(i);
            long maxOps = MiningRecipe.maxPossibleOpsForOre(ops, ore.probability());
            long needed = maxOps * ore.stack().getCount() * yield;
            long dedicated = hasSlot[i] ? existingFree[i] : outputHandler.getCapacityFor(ore.stack());
            if (needed > dedicated) {
                return false;
            }
        }
        return true;
    }

    private void pullDrillHead(Level level, BlockPos pos) {
        if (!drillHandler.getStackInSlot(0).isEmpty()) {
            return;
        }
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
                if (!isValidDrill(candidate)) {
                    continue;
                }
                ItemStack sim = source.extractItem(slot, 1, true);
                if (sim.isEmpty() || !isValidDrill(sim)) {
                    continue;
                }
                ItemStack extracted = source.extractItem(slot, 1, false);
                if (!extracted.isEmpty()) {
                    drillHandler.setStackInSlot(0, extracted.copyWithCount(1));
                    return;
                }
            }
        }
    }

    private void pushOutputs(Level level, BlockPos pos) {
        Direction facing = getFrontFacing();
        int pushedStacks = 0;
        for (RelativeSide rel : RelativeSide.values()) {
            if (!sideConfig.getItemMode(rel).allowsOutput()) {
                continue;
            }
            Direction dir = rel.toWorldDirection(facing);
            IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(dir), dir.getOpposite());
            if (target == null) {
                continue;
            }
            for (int slot = 0; slot < OUTPUT_SLOTS && pushedStacks < MAX_PUSH_STACKS_PER_TICK; slot++) {
                while (outputHandler.getCount(slot) > 0 && pushedStacks < MAX_PUSH_STACKS_PER_TICK) {
                    ItemStack chunk = outputHandler.extractItem(slot, 64, true);
                    if (chunk.isEmpty()) {
                        break;
                    }
                    ItemStack leftover = ItemHandlerHelper.insertItemStacked(target, chunk.copy(), false);
                    int moved = chunk.getCount() - leftover.getCount();
                    if (moved <= 0) {
                        break;
                    }
                    outputHandler.shrinkInternal(slot, moved);
                    pushedStacks++;
                }
            }
            if (outputHandler.isEmpty() || pushedStacks >= MAX_PUSH_STACKS_PER_TICK) {
                return;
            }
        }
    }

    private void updateActiveState(Level level, BlockPos pos, BlockState state, boolean active) {
        if (state.hasProperty(VirtualMinerBlock.ACTIVE) && state.getValue(VirtualMinerBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(VirtualMinerBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        ItemStack probe = probeHandler.getStackInSlot(0);
        if (!probe.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), probe);
            probeHandler.setStackInSlot(0, ItemStack.EMPTY);
        }
        ItemStack drill = drillHandler.getStackInSlot(0);
        if (!drill.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), drill);
            drillHandler.setStackInSlot(0, ItemStack.EMPTY);
        }
        outputHandler.dropAll(level, pos);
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
        return state.hasProperty(VirtualMinerBlock.FACING)
                ? state.getValue(VirtualMinerBlock.FACING)
                : Direction.NORTH;
    }

    @Override
    public Component getConfigurableName() {
        return getDisplayName();
    }

    @Override
    public String getConfigurableTranslationKey() {
        return "block.singularitycore.virtual_miner";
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
        tag.put("Probe", probeHandler.serializeNBT(registries));
        tag.put("Drill", drillHandler.serializeNBT(registries));
        tag.put("Outputs", outputHandler.save(registries));
        tag.put("Upgrades", upgradeInventory.serializeNBT(registries));
        tag.putLong("Energy", energyBuffer.getLongEnergyStored());
        tag.putLong("ProgressEnergy", progressEnergy);
        tag.putLong("BatchEnergy", currentBatchEnergy);
        tag.put("SideConfig", sideConfig.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Upgrades")) {
            upgradeInventory.deserializeNBT(registries, tag.getCompound("Upgrades"));
        }
        if (tag.contains("Probe")) {
            probeHandler.deserializeNBT(registries, tag.getCompound("Probe"));
        }
        if (tag.contains("Drill")) {
            drillHandler.deserializeNBT(registries, tag.getCompound("Drill"));
        }
        if (tag.contains("Outputs")) {
            outputHandler.load(registries, tag.getCompound("Outputs"));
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
        return Component.translatable("block.singularitycore.virtual_miner");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new VirtualMinerMenu(containerId, playerInventory, this, getDataAccess());
    }

    private static int extractShort(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }

    private static int clampU16(int value) {
        return Math.max(0, Math.min(65535, value));
    }
}
