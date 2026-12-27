package com.la3ert.singularitycore.solar;

import java.util.List;

import com.la3ert.singularitycore.energy.LongEnergySourceStorage;
import com.la3ert.singularitycore.energy.LongEnergyStorage;
import com.la3ert.singularitycore.registry.ModBlockEntities;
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
import net.minecraft.world.item.BlockItem;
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

public class SolarAggregatorBlockEntity extends BlockEntity implements MenuProvider, ISideConfigurable {
    public static final int PANEL_SLOTS = 18;
    public static final int DATA_COUNT = 19;

    private static final List<SideMode> ALLOWED_ITEM_MODES =
            List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.INPUT_OUTPUT);
    private static final List<SideMode> ALLOWED_ENERGY_MODES =
            List.of(SideMode.NONE, SideMode.OUTPUT);

    private final MachineSideConfig sideConfig = MachineSideConfig.solarAggregatorDefault();

    private final ItemStackHandler panelHandler = new ItemStackHandler(PANEL_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isSolarPanel(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler inputItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return panelHandler.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return panelHandler.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return panelHandler.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return panelHandler.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isSolarPanel(stack);
        }
    };

    private final IItemHandler outputItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return panelHandler.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return panelHandler.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return panelHandler.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return panelHandler.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private final LongEnergySourceStorage energyStorage;

    private boolean skyChecked;
    private boolean clearSky;
    private long lastFePerTick;
    private int dimCategoryId;
    private int skyStatusId = SolarEnvironment.SkyStatus.SKY_BLOCKED.ordinal();
    private int totalPanelCount;
    private int efficiencyPct = 100;
    private int atmospherePenaltyFlag;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= 0 && index <= 3) {
                return extractShort(energyStorage.getLongEnergyStored(), index);
            }
            if (index >= 4 && index <= 7) {
                return extractShort(energyStorage.getLongCapacity(), index - 4);
            }
            if (index >= 8 && index <= 11) {
                return extractShort(lastFePerTick, index - 8);
            }
            return switch (index) {
                case 12 -> dimCategoryId;
                case 13 -> skyStatusId;
                case 14 -> clampU16(totalPanelCount);
                case 15 -> efficiencyPct;
                case 16 -> atmospherePenaltyFlag;
                case 17 -> sideConfig.pack() & 0xFFFF;
                case 18 -> (sideConfig.pack() >>> 16) & 0xFFFF;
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

    public SolarAggregatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_AGGREGATOR.get(), pos, state);
        this.energyStorage = new LongEnergySourceStorage(this::computeDynamicCapacity, this::setChanged);
    }

    public ItemStackHandler getPanelHandler() {
        return panelHandler;
    }

    public ContainerData getDataAccess() {
        return dataAccess;
    }

    @Nullable
    public IItemHandler getItemHandlerForSide(@Nullable Direction side) {
        if (side == null) {
            return panelHandler;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return switch (sideConfig.getItemMode(rel)) {
            case NONE -> null;
            case INPUT -> inputItemHandler;
            case OUTPUT -> outputItemHandler;
            case INPUT_OUTPUT -> panelHandler;
        };
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForSide(@Nullable Direction side) {
        if (side == null) {
            return energyStorage;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return sideConfig.getEnergyMode(rel).allowsOutput() ? energyStorage : null;
    }

    private long computeDynamicCapacity() {
        long nominal = 0L;
        for (int i = 0; i < panelHandler.getSlots(); i++) {
            ItemStack stack = panelHandler.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem bi
                    && bi.getBlock() instanceof SolarPanelBlock panel) {
                long slotCap = SolarEnvironment.mulSaturating(panel.getTier().getBufferCapacity(), stack.getCount());
                nominal = LongEnergyStorage.addSaturating(nominal, slotCap);
            }
        }
        long rateCap = SolarEnvironment.mulSaturating(lastFePerTick, 200L);
        return Math.max(1_000_000L, Math.max(rateCap, nominal));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolarAggregatorBlockEntity be) {
        if (be.sideConfig.isItemAutoInput() && Math.floorMod(level.getGameTime() + pos.asLong(), 5L) == 0L) {
            be.pullPanels(level, pos);
        }
        if (be.sideConfig.isItemAutoOutput()) {
            be.pushPanels(level, pos);
        }

        if (!be.skyChecked || Math.floorMod(level.getGameTime() + pos.asLong(), 20L) == 0L) {
            be.clearSky = SolarEnvironment.hasClearSky(level, pos);
            be.skyChecked = true;
        }

        SolarEnvironment.AggregatorEval eval = SolarEnvironment.evaluateAggregator(level, pos, be.panelHandler, be.clearSky);
        be.dimCategoryId = eval.dim().ordinal();
        be.skyStatusId = eval.status().ordinal();
        be.totalPanelCount = eval.totalPanels();
        be.efficiencyPct = (int) Math.round(eval.aggregatorMult() * 100.0);
        be.atmospherePenaltyFlag = eval.atmospherePenaltyApplied() ? 1 : 0;
        be.lastFePerTick = eval.totalFePerTick();

        if (eval.totalFePerTick() > 0L) {
            be.energyStorage.addEnergy(eval.totalFePerTick());
        }

        if (be.sideConfig.isAutoOutput(SideChannel.ENERGY) && be.energyStorage.getLongEnergyStored() > 0L) {
            be.pushEnergy(level, pos);
        }

        boolean shouldBeActive = eval.totalFePerTick() > 0L;
        if (state.getValue(SolarAggregatorBlock.ACTIVE) != shouldBeActive) {
            level.setBlock(pos, state.setValue(SolarAggregatorBlock.ACTIVE, shouldBeActive), Block.UPDATE_CLIENTS);
        }
    }

    private void pullPanels(Level level, BlockPos pos) {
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
                if (candidate.isEmpty() || !isSolarPanel(candidate)) {
                    continue;
                }
                ItemStack simulated = source.extractItem(slot, candidate.getCount(), true);
                if (simulated.isEmpty()) {
                    continue;
                }
                ItemStack leftover = ItemHandlerHelper.insertItemStacked(panelHandler, simulated, true);
                int canMove = simulated.getCount() - leftover.getCount();
                if (canMove > 0) {
                    ItemStack extracted = source.extractItem(slot, canMove, false);
                    if (!extracted.isEmpty()) {
                        ItemHandlerHelper.insertItemStacked(panelHandler, extracted, false);
                        return;
                    }
                }
            }
        }
    }

    private void pushPanels(Level level, BlockPos pos) {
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
            for (int slot = 0; slot < panelHandler.getSlots(); slot++) {
                ItemStack stack = panelHandler.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack leftover = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
                if (leftover.getCount() != stack.getCount()) {
                    panelHandler.setStackInSlot(slot, leftover);
                }
            }
        }
    }

    private void pushEnergy(Level level, BlockPos pos) {
        Direction facing = getFrontFacing();
        for (RelativeSide rel : RelativeSide.values()) {
            if (!sideConfig.getEnergyMode(rel).allowsOutput()) {
                continue;
            }
            Direction dir = rel.toWorldDirection(facing);
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(dir), dir.getOpposite());
            if (target != null) {
                energyStorage.pushTo(target);
                if (energyStorage.getLongEnergyStored() <= 0L) {
                    return;
                }
            }
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < panelHandler.getSlots(); i++) {
            ItemStack stack = panelHandler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
    }

    public static boolean isSolarPanel(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof SolarPanelBlock;
    }

    @Override
    public MachineSideConfig getSideConfig() {
        return sideConfig;
    }

    @Override
    public Direction getFrontFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(SolarAggregatorBlock.FACING) ? state.getValue(SolarAggregatorBlock.FACING) : Direction.NORTH;
    }

    @Override
    public Component getConfigurableName() {
        return getDisplayName();
    }

    @Override
    public String getConfigurableTranslationKey() {
        return "block.singularitycore.solar_aggregator";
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
        return true;
    }

    @Override
    public MachineSideConfig createDefaultSideConfig() {
        return MachineSideConfig.solarAggregatorDefault();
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
        tag.put("Panels", panelHandler.serializeNBT(registries));
        tag.putLong("Energy", energyStorage.getLongEnergyStored());
        tag.put("SideConfig", sideConfig.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Panels")) {
            panelHandler.deserializeNBT(registries, tag.getCompound("Panels"));
        }
        if (tag.contains("Energy")) {
            energyStorage.setLongEnergyStored(tag.getLong("Energy"));
        }
        if (tag.contains("SideConfig")) {
            sideConfig.load(tag.getCompound("SideConfig"));
        } else {
            sideConfig.copyFrom(MachineSideConfig.solarAggregatorDefault());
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
        return Component.translatable("block.singularitycore.solar_aggregator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SolarAggregatorMenu(containerId, playerInventory, this, dataAccess);
    }

    private static int extractShort(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }

    private static int clampU16(int value) {
        return Math.max(0, Math.min(65535, value));
    }
}
