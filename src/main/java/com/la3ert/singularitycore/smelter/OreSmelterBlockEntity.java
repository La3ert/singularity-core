package com.la3ert.singularitycore.smelter;

import java.util.List;
import java.util.Optional;

import com.la3ert.singularitycore.Config;
import com.la3ert.singularitycore.energy.LongEnergyBuffer;
import com.la3ert.singularitycore.inventory.BigItemHandler;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModRecipes;
import com.la3ert.singularitycore.sideconfig.ISideConfigurable;
import com.la3ert.singularitycore.sideconfig.MachineSideConfig;
import com.la3ert.singularitycore.sideconfig.RelativeSide;
import com.la3ert.singularitycore.sideconfig.SideChannel;
import com.la3ert.singularitycore.sideconfig.SideMode;
import com.la3ert.singularitycore.smelter.recipe.OreSmeltingInput;
import com.la3ert.singularitycore.smelter.recipe.OreSmeltingRecipe;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Single-tier Ore Smelter supporting Speed/Parallelism modules (T1-T8) and optional
 * reusable Fortune Catalysts (T1: 1-4 -> T8: 128-512 random yield; 1-2 without catalyst).
 * Fortune Catalysts have no durability, are not consumed, and are hidden from pipes/automation
 * (matching Virtual Miner Ore Probes). Only ores and outputs are exposed to automation.
 */
public class OreSmelterBlockEntity extends BlockEntity
        implements MenuProvider, ISideConfigurable, IUpgradeableMachine {

    public static final int OUTPUT_SLOTS = 9;
    public static final int DATA_COUNT = 42;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_NO_ENERGY = 2;
    public static final int STATUS_OUTPUT_FULL = 3;

    private static final TagKey<Item> ORES_TAG =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "ores"));
    private static final ResourceLocation AD_ASTRA_VENUS =
            ResourceLocation.fromNamespaceAndPath("ad_astra", "venus");
    private static final ResourceLocation AD_ASTRA_MERCURY =
            ResourceLocation.fromNamespaceAndPath("ad_astra", "mercury");

    private static final long MIN_BUFFER_CAPACITY = 2_000_000L;
    private static final int MAX_PUSH_STACKS_PER_TICK = 64;
    private static final int FALLBACK_ORE_ENERGY = 6_000;
    private static final int FALLBACK_ORE_TICKS = 80;

    private static final List<SideMode> ALLOWED_ITEM_MODES =
            List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.INPUT_OUTPUT);
    private static final List<SideMode> ALLOWED_ENERGY_MODES =
            List.of(SideMode.NONE, SideMode.INPUT);

    private record ResolvedSmelt(
            ItemStack mainOutput,
            ItemStack byproduct,
            double byproductChance,
            int baseEnergy,
            int baseTicks
    ) {}

    private final MachineSideConfig sideConfig = MachineSideConfig.processingMachineDefault();
    private final UpgradeInventory upgradeInventory = new UpgradeInventory(this::onUpgradesChanged);

    private final BigItemHandler inputHandler = new BigItemHandler(
            1,
            () -> getUpgradeStats().parallelCount(),
            (slot, stack) -> canAcceptOre(stack),
            () -> {
                resetProgress();
            }
    );

    private final ItemStackHandler catalystHandler = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isValidCatalyst(stack);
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

    // Slot 0 (ore) only, insert-only for automation. Fortune Catalyst slot is hidden from pipes.
    private final IItemHandler automationInputHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inputHandler.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inputHandler.insertItem(0, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inputHandler.getSlotLimit(0);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inputHandler.isItemValid(0, stack);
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

    // Combined view ideal for a single ME Interface attached to an INPUT_OUTPUT face (catalyst slot hidden).
    private final IItemHandler combinedAutomationHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1 + OUTPUT_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? inputHandler.getStackInSlot(0) : outputHandler.getStackInSlot(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? inputHandler.insertItem(0, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : outputHandler.extractItem(slot - 1, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? inputHandler.getSlotLimit(0) : outputHandler.getSlotLimit(slot - 1);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && inputHandler.isItemValid(0, stack);
        }
    };

    private final LongEnergyBuffer energyBuffer = new LongEnergyBuffer(this::computeDynamicCapacity, this::setChanged);

    private long progressEnergy;
    private long currentBatchEnergy;
    private long lastFePerTick;
    private int currentParallel = 1;
    private int currentTicks;
    private int status = STATUS_IDLE;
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
            ItemStack cat = catalystHandler.getStackInSlot(0);
            FortuneCatalystTier catTier = cat.getItem() instanceof FortuneCatalystItem fc ? fc.getTier() : null;
            int minY = catTier != null ? catTier.getMinYield() : Config.ORE_SMELTER_BASE_MIN.getAsInt();
            int maxY = catTier != null ? Math.max(minY, catTier.getMaxYield())
                    : Math.max(minY, Config.ORE_SMELTER_BASE_MAX.getAsInt());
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
                case 28 -> catTier != null ? catTier.getTier() : 0;
                case 29 -> clampU16(minY);
                case 30 -> clampU16(maxY);
                case 31 -> isHeatBonusActive(level) ? 1 : 0;
                case 32 -> clampU16(inputHandler.getCount(0));
                case 33, 34, 35, 36, 37, 38, 39, 40, 41 -> clampU16(outputHandler.getCount(index - 33));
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

    public OreSmelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ORE_SMELTER.get(), pos, state);
    }

    public BigItemHandler getInputHandler() {
        return inputHandler;
    }

    public ItemStackHandler getCatalystHandler() {
        return catalystHandler;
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

    public boolean isValidCatalyst(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof FortuneCatalystItem;
    }

    public boolean canAcceptOre(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (level == null) {
            return true;
        }
        return findRecipe(level, stack) != null;
    }

    @Nullable
    private static ResolvedSmelt findRecipe(Level level, ItemStack ore) {
        Optional<RecipeHolder<OreSmeltingRecipe>> custom =
                level.getRecipeManager().getRecipeFor(ModRecipes.ORE_SMELTING.get(), new OreSmeltingInput(ore), level);
        if (custom.isPresent()) {
            OreSmeltingRecipe r = custom.get().value();
            ItemStack out = r.resolveOutput();
            if (!out.isEmpty()) {
                return new ResolvedSmelt(
                        out,
                        r.resolveByproduct(),
                        r.getByproductChance(),
                        Math.max(1, r.energy()),
                        Math.max(1, r.time())
                );
            }
        }

        // Automatic fallback for any modded #c:ores block with a vanilla smelting recipe.
        if (ore.is(ORES_TAG)) {
            Optional<RecipeHolder<SmeltingRecipe>> vanilla =
                    level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(ore), level);
            if (vanilla.isPresent()) {
                ItemStack res = vanilla.get().value().getResultItem(level.registryAccess());
                if (!res.isEmpty()) {
                    return new ResolvedSmelt(res.copy(), ItemStack.EMPTY, 0.0, FALLBACK_ORE_ENERGY, FALLBACK_ORE_TICKS);
                }
            }
        }
        return null;
    }

    private static boolean isHeatBonusActive(@Nullable Level level) {
        if (level == null || !ModList.get().isLoaded("ad_astra")) {
            return false;
        }
        ResourceLocation dim = level.dimension().location();
        return AD_ASTRA_VENUS.equals(dim) || AD_ASTRA_MERCURY.equals(dim);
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, OreSmelterBlockEntity be) {
        if (be.sideConfig.isItemAutoInput() && Math.floorMod(level.getGameTime() + pos.asLong(), 2L) == 0L) {
            be.pullInputs(level, pos);
        }

        if (be.sideConfig.isItemAutoOutput() && !be.outputHandler.isEmpty()) {
            be.pushOutputs(level, pos);
        }

        be.lastFePerTick = 0L;
        MachineUpgradeStats stats = be.getUpgradeStats();

        ItemStack ore = be.inputHandler.getStackInSlot(0);
        if (ore.isEmpty()) {
            be.setIdleState(level, pos, state, STATUS_IDLE, stats.parallelCount());
            return;
        }

        ResolvedSmelt recipe = findRecipe(level, ore);
        if (recipe == null) {
            be.setIdleState(level, pos, state, STATUS_IDLE, stats.parallelCount());
            return;
        }

        ItemStack cat = be.catalystHandler.getStackInSlot(0);
        FortuneCatalystTier catTier = cat.getItem() instanceof FortuneCatalystItem fc ? fc.getTier() : null;
        int minYield = catTier != null ? catTier.getMinYield() : Config.ORE_SMELTER_BASE_MIN.getAsInt();
        int maxYield = catTier != null
                ? Math.max(minYield, catTier.getMaxYield())
                : Math.max(minYield, Config.ORE_SMELTER_BASE_MAX.getAsInt());
        double catEnergyMult = catTier != null ? catTier.getEnergyMult() : 1.0;
        int targetOps = Math.min(stats.parallelCount(), be.inputHandler.getCount(0));

        int safeOps = be.computeSafeOps(recipe, targetOps, maxYield);
        boolean heat = isHeatBonusActive(level);
        int baseTicks = heat
                ? Math.max(1, (int) Math.round(recipe.baseTicks() / Config.ORE_SMELTER_HEAT_SPEED_MULT.getAsDouble()))
                : recipe.baseTicks();
        long baseEnergy = Math.max(1L, Math.round(
                recipe.baseEnergy() * catEnergyMult * (heat ? Config.ORE_SMELTER_HEAT_ENERGY_MULT.getAsDouble() : 1.0)
        ));

        if (safeOps <= 0) {
            be.currentParallel = targetOps;
            be.currentTicks = stats.computeTicks(baseTicks);
            be.currentBatchEnergy = stats.computeBatchEnergy(baseEnergy, targetOps);
            be.status = STATUS_OUTPUT_FULL;
            be.updateActiveState(level, pos, state, false);
            return;
        }

        int ticks = stats.computeTicks(baseTicks);
        long batchEnergy = stats.computeBatchEnergy(baseEnergy, safeOps);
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
            int taken = be.inputHandler.shrinkInternal(0, safeOps);
            if (taken > 0) {
                int rolledMain = OreSmeltingRecipe.rollFortuneTotal(level.random, taken, minYield, maxYield);
                long mainTotal = (long) rolledMain * Math.max(1, recipe.mainOutput().getCount());
                be.outputHandler.insertStackedInternal(
                        recipe.mainOutput(),
                        (int) Math.min(Integer.MAX_VALUE, mainTotal)
                );

                if (!recipe.byproduct().isEmpty() && recipe.byproductChance() > 0.0) {
                    int bpCount = OreSmeltingRecipe.rollByproductCount(level.random, taken, recipe.byproductChance());
                    if (bpCount > 0) {
                        be.outputHandler.insertStackedInternal(recipe.byproduct(), bpCount);
                    }
                }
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
     * Exact zero-void output check ensuring both worst-case fortune main output and
     * optional rare byproduct fit across the 3x3 BigItemHandler grid without double-counting empty slots.
     */
    private int computeSafeOps(ResolvedSmelt recipe, int targetOps, int maxYield) {
        if (targetOps <= 0 || maxYield <= 0) {
            return 0;
        }
        int emptySlots = 0;
        for (int s = 0; s < OUTPUT_SLOTS; s++) {
            if (outputHandler.getCount(s) <= 0) {
                emptySlots++;
            }
        }

        ItemStack mainProto = recipe.mainOutput();
        int mainLimit = Math.max(1, outputHandler.getCapacityFor(mainProto));
        int mainExistingFree = countMatchingFree(mainProto, mainLimit);

        boolean hasBp = !recipe.byproduct().isEmpty() && recipe.byproductChance() > 0.0;
        int bpLimit = hasBp ? Math.max(1, outputHandler.getCapacityFor(recipe.byproduct())) : 1;
        int bpExistingFree = hasBp ? countMatchingFree(recipe.byproduct(), bpLimit) : 0;

        int perOpMain = Math.max(1, mainProto.getCount()) * maxYield;
        int low = 0;
        int high = targetOps;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            long mainNeeded = (long) mid * perOpMain;
            int mainOverflow = (int) Math.max(0L, mainNeeded - mainExistingFree);
            int mainSlots = mainOverflow > 0 ? (mainOverflow + mainLimit - 1) / mainLimit : 0;

            int bpSlots = 0;
            if (hasBp) {
                long bpOverflow = Math.max(0L, (long) mid - bpExistingFree);
                bpSlots = bpOverflow > 0L ? (int) ((bpOverflow + bpLimit - 1) / bpLimit) : 0;
            }

            if (mainSlots + bpSlots <= emptySlots) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    private int countMatchingFree(ItemStack proto, int limit) {
        int free = 0;
        for (int s = 0; s < OUTPUT_SLOTS; s++) {
            ItemStack tmpl = outputHandler.getTemplate(s);
            if (!tmpl.isEmpty() && ItemStack.isSameItemSameComponents(tmpl, proto)) {
                free += Math.max(0, limit - outputHandler.getCount(s));
            }
        }
        return free;
    }

    private void pullInputs(Level level, BlockPos pos) {
        Direction facing = getFrontFacing();
        int movedOres = 0;
        for (RelativeSide rel : RelativeSide.values()) {
            if (!sideConfig.getItemMode(rel).allowsInput()) {
                continue;
            }
            Direction dir = rel.toWorldDirection(facing);
            IItemHandler source = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(dir), dir.getOpposite());
            if (source == null) {
                continue;
            }
            for (int slot = 0; slot < source.getSlots() && movedOres < 4; slot++) {
                ItemStack candidate = source.getStackInSlot(slot);
                if (candidate.isEmpty() || !canAcceptOre(candidate)) {
                    continue;
                }
                int req = Math.min(candidate.getCount(), Math.max(1, candidate.getMaxStackSize()));
                ItemStack sim = source.extractItem(slot, req, true);
                if (sim.isEmpty()) {
                    continue;
                }
                ItemStack leftover = ItemHandlerHelper.insertItemStacked(inputHandler, sim, true);
                int canMove = sim.getCount() - leftover.getCount();
                if (canMove > 0) {
                    ItemStack extracted = source.extractItem(slot, canMove, false);
                    if (!extracted.isEmpty()) {
                        inputHandler.insertStackedValidated(extracted, extracted.getCount());
                        movedOres++;
                    }
                }
            }
            if (movedOres >= 4) {
                return;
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
        if (state.hasProperty(OreSmelterBlock.ACTIVE) && state.getValue(OreSmelterBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(OreSmelterBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        inputHandler.dropAll(level, pos);
        ItemStack cat = catalystHandler.getStackInSlot(0);
        if (!cat.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), cat);
            catalystHandler.setStackInSlot(0, ItemStack.EMPTY);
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
        return state.hasProperty(OreSmelterBlock.FACING)
                ? state.getValue(OreSmelterBlock.FACING)
                : Direction.NORTH;
    }

    @Override
    public Component getConfigurableName() {
        return getDisplayName();
    }

    @Override
    public String getConfigurableTranslationKey() {
        return "block.singularitycore.ore_smelter";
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
        tag.put("Input", inputHandler.save(registries));
        tag.put("Catalyst", catalystHandler.serializeNBT(registries));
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
        if (tag.contains("Input")) {
            inputHandler.load(registries, tag.getCompound("Input"));
        }
        if (tag.contains("Catalyst")) {
            catalystHandler.deserializeNBT(registries, tag.getCompound("Catalyst"));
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
        return Component.translatable("block.singularitycore.ore_smelter");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new OreSmelterMenu(containerId, playerInventory, this, getDataAccess());
    }

    private static int extractShort(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }

    private static int clampU16(int value) {
        return Math.max(0, Math.min(65535, value));
    }
}
