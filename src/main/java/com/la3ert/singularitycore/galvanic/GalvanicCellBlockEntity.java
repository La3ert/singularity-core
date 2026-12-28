package com.la3ert.singularitycore.galvanic;

import java.util.List;

import com.la3ert.singularitycore.Config;
import com.la3ert.singularitycore.energy.LongEnergySourceStorage;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class GalvanicCellBlockEntity extends BlockEntity implements MenuProvider, ISideConfigurable {
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_SAME_METAL = 2;
    public static final int STATUS_NO_ELECTROLYTE = 3;
    public static final int STATUS_NO_WATER = 4;
    public static final int STATUS_OUTPUT_FULL = 5;
    public static final int STATUS_BUFFER_FULL = 6;
    public static final int STATUS_NO_CATHODE = 7;

    public static final int DATA_COUNT = 23;

    private static final List<SideMode> ALLOWED_ITEM_MODES =
            List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.INPUT_OUTPUT);
    private static final List<SideMode> ALLOWED_ENERGY_MODES =
            List.of(SideMode.NONE, SideMode.OUTPUT);

    private final MachineSideConfig sideConfig = MachineSideConfig.galvanicCellDefault();
    private final LongEnergySourceStorage energyStorage =
            new LongEnergySourceStorage(() -> Config.GALVANIC_ENERGY_CAPACITY.getAsLong(), this::setChanged);

    private final FluidTank waterTank = new FluidTank(
            Config.GALVANIC_WATER_CAPACITY_MB.getAsInt(),
            stack -> stack.is(Fluids.WATER)
    ) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    // Insert-only water capability exposed to external fluid pipes and FluidUtil interactions.
    private final IFluidHandler waterInputHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return waterTank.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return waterTank.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return waterTank.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return waterTank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    private final ItemStackHandler electrodeAHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return GalvanicMetal.isElectrode(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler electrodeBHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return GalvanicMetal.isElectrode(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler electrolyteHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return GalvanicElectrolyte.isElectrolyte(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler bucketHandler = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isWaterContainer(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler oxideOutputHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    // External INPUT automation: slot 0 = Electrode A, slot 1 = Electrode B, slot 2 = Electrolyte.
    // Prevents pipes from putting identical metals into both empty electrode slots.
    private final IItemHandler inputItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 3;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return switch (slot) {
                case 0 -> electrodeAHandler.getStackInSlot(0);
                case 1 -> electrodeBHandler.getStackInSlot(0);
                default -> electrolyteHandler.getStackInSlot(0);
            };
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            return switch (slot) {
                case 0 -> electrodeAHandler.insertItem(0, stack, simulate);
                case 1 -> electrodeBHandler.insertItem(0, stack, simulate);
                default -> electrolyteHandler.insertItem(0, stack, simulate);
            };
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return switch (slot) {
                case 0 -> electrodeAHandler.getSlotLimit(0);
                case 1 -> electrodeBHandler.getSlotLimit(0);
                default -> electrolyteHandler.getSlotLimit(0);
            };
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case 0 -> canAutoInsertElectrode(0, stack);
                case 1 -> canAutoInsertElectrode(1, stack);
                default -> electrolyteHandler.isItemValid(0, stack);
            };
        }
    };

    // External OUTPUT automation: extract-only metal oxides.
    private final IItemHandler outputItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return oxideOutputHandler.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return oxideOutputHandler.extractItem(0, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return oxideOutputHandler.getSlotLimit(0);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    // Combined INPUT_OUTPUT automation: slots 0..2 insert-only, slot 3 extract-only oxide.
    private final IItemHandler combinedItemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 4;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < 3 ? inputItemHandler.getStackInSlot(slot) : oxideOutputHandler.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < 3 ? inputItemHandler.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 3 ? oxideOutputHandler.extractItem(0, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < 3 ? inputItemHandler.getSlotLimit(slot) : oxideOutputHandler.getSlotLimit(0);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < 3 && inputItemHandler.isItemValid(slot, stack);
        }
    };

    // Active electrochemical reaction state
    @Nullable
    private GalvanicMetal activeAnode = null;
    private int activeAnodeSlot = -1; // 0 = A, 1 = B
    private double anodeChargeRemaining = 0.0;
    private double anodeChargeMax = 0.0;

    private double electrolyteChargeRemaining = 0.0;
    private double electrolyteChargeMax = 0.0;
    private double activeElectrolyteResistance = GalvanicElectrolyte.ORGANIC.getResistanceOhms();

    // Live synced telemetry
    private long lastFePerTick = 0L;
    private int voltageMv = 0;
    private int currentMa = 0;
    private int resistanceMOhm = 0;
    private int status = STATUS_IDLE;
    private int syncedAnodeSlotSide = 0; // 0 = none, 1 = A is anode, 2 = B is anode
    private int syncedAnodeMetalId = 0;
    private int syncedCathodeMetalId = 0;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= 0 && index <= 3) {
                return extractShort(energyStorage.getLongEnergyStored(), index);
            }
            if (index >= 4 && index <= 7) {
                return extractShort(energyStorage.getLongCapacity(), index - 4);
            }
            return switch (index) {
                case 8 -> clampU16(waterTank.getFluidAmount());
                case 9 -> clampU16(waterTank.getCapacity());
                case 10 -> (int) (lastFePerTick & 0xFFFFL);
                case 11 -> (int) ((lastFePerTick >>> 16) & 0xFFFFL);
                case 12 -> clampU16(voltageMv);
                case 13 -> clampU16(currentMa);
                case 14 -> clampU16(resistanceMOhm);
                case 15 -> computePermille(anodeChargeRemaining, anodeChargeMax);
                case 16 -> computePermille(electrolyteChargeRemaining, electrolyteChargeMax);
                case 17 -> status;
                case 18 -> syncedAnodeSlotSide;
                case 19 -> syncedAnodeMetalId;
                case 20 -> syncedCathodeMetalId;
                case 21 -> sideConfig.pack() & 0xFFFF;
                case 22 -> (sideConfig.pack() >>> 16) & 0xFFFF;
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

    public GalvanicCellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GALVANIC_CELL.get(), pos, state);
    }

    public static boolean isWaterContainer(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            return true;
        }
        FluidStack fluid = FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY);
        return !fluid.isEmpty() && fluid.is(Fluids.WATER);
    }

    public boolean canAutoInsertElectrode(int slotIndex, ItemStack stack) {
        GalvanicMetal incoming = GalvanicMetal.fromStack(stack);
        if (incoming == null) {
            return false;
        }
        ItemStackHandler own = slotIndex == 0 ? electrodeAHandler : electrodeBHandler;
        ItemStackHandler other = slotIndex == 0 ? electrodeBHandler : electrodeAHandler;
        ItemStack ownStack = own.getStackInSlot(0);
        if (!ownStack.isEmpty()) {
            return ItemStack.isSameItemSameComponents(ownStack, stack);
        }
        // Empty electrode slot: block inserting the exact same metal already sitting in the other slot.
        GalvanicMetal otherMetal = GalvanicMetal.fromStack(other.getStackInSlot(0));
        if (otherMetal == null && activeAnode != null && activeAnodeSlot == (1 - slotIndex)) {
            otherMetal = activeAnode;
        }
        return otherMetal == null || otherMetal != incoming;
    }

    public ItemStackHandler getElectrodeAHandler() {
        return electrodeAHandler;
    }

    public ItemStackHandler getElectrodeBHandler() {
        return electrodeBHandler;
    }

    public ItemStackHandler getElectrolyteHandler() {
        return electrolyteHandler;
    }

    public ItemStackHandler getBucketHandler() {
        return bucketHandler;
    }

    public ItemStackHandler getOxideOutputHandler() {
        return oxideOutputHandler;
    }

    public ContainerData getDataAccess() {
        return dataAccess;
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForSide(@Nullable Direction side) {
        if (side == null) {
            return energyStorage;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return sideConfig.getEnergyMode(rel).allowsOutput() ? energyStorage : null;
    }

    @Nullable
    public IItemHandler getItemHandlerForSide(@Nullable Direction side) {
        if (side == null) {
            return combinedItemHandler;
        }
        RelativeSide rel = RelativeSide.fromWorldDirection(getFrontFacing(), side);
        return switch (sideConfig.getItemMode(rel)) {
            case NONE -> null;
            case INPUT -> inputItemHandler;
            case OUTPUT -> outputItemHandler;
            case INPUT_OUTPUT -> combinedItemHandler;
        };
    }

    public IFluidHandler getFluidHandlerForSide(@Nullable Direction side) {
        return waterInputHandler;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GalvanicCellBlockEntity be) {
        // 1. Drain water bucket / container placed in GUI bucket slot.
        be.processBucketSlot();

        // 2. Auto-pull inputs if configured.
        if (be.sideConfig.isItemAutoInput() && (level.getGameTime() % 4L == 0L)) {
            be.pullInputs(level, pos);
        }

        // 3. Auto-push oxides & energy before stepping reaction.
        if (be.sideConfig.isItemAutoOutput() && !be.oxideOutputHandler.getStackInSlot(0).isEmpty()) {
            be.pushOutputs(level, pos);
        }
        if (be.sideConfig.isAutoOutput(SideChannel.ENERGY) && be.energyStorage.getLongEnergyStored() > 0L) {
            be.pushEnergy(level, pos);
        }

        // 4. Emit pending oxide if an anode finished dissolving while output was previously blocked.
        if (be.activeAnode != null && be.anodeChargeRemaining <= 0.0001) {
            if (!be.tryEmitOxide(be.activeAnode)) {
                be.updateIdleTelemetry(STATUS_OUTPUT_FULL, be.activeAnode, be.findOppositeCathode(), be.activeAnodeSlot);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            be.activeAnode = null;
            be.activeAnodeSlot = -1;
            be.anodeChargeRemaining = 0.0;
            be.anodeChargeMax = 0.0;
            be.setChanged();
        }

        // 5. Resolve electrochemical pair (Anode = lower E°, Cathode = higher E°).
        GalvanicMetal anode;
        GalvanicMetal cathode;
        int anodeSlot;

        if (be.activeAnode != null && be.activeAnodeSlot >= 0) {
            anode = be.activeAnode;
            anodeSlot = be.activeAnodeSlot;
            cathode = be.findOppositeCathode();
            if (cathode == null) {
                be.updateIdleTelemetry(STATUS_NO_CATHODE, anode, null, anodeSlot);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            if (cathode.getStandardPotentialV() - anode.getStandardPotentialV() <= 0.001) {
                be.updateIdleTelemetry(STATUS_SAME_METAL, anode, cathode, anodeSlot);
                be.syncActiveState(level, pos, state, false);
                return;
            }
        } else {
            GalvanicMetal metalA = GalvanicMetal.fromStack(be.electrodeAHandler.getStackInSlot(0));
            GalvanicMetal metalB = GalvanicMetal.fromStack(be.electrodeBHandler.getStackInSlot(0));
            if (metalA == null || metalB == null) {
                be.updateIdleTelemetry(STATUS_IDLE, metalA, metalB, -1);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            double diff = Math.abs(metalA.getStandardPotentialV() - metalB.getStandardPotentialV());
            if (diff <= 0.001) {
                be.updateIdleTelemetry(STATUS_SAME_METAL, metalA, metalB, -1);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            if (metalA.getStandardPotentialV() < metalB.getStandardPotentialV()) {
                anode = metalA;
                cathode = metalB;
                anodeSlot = 0;
            } else {
                anode = metalB;
                cathode = metalA;
                anodeSlot = 1;
            }
        }

        // 6. Pause without wasting resources if internal FE buffer is full.
        if (be.energyStorage.getLongEnergyStored() >= be.energyStorage.getLongCapacity()) {
            be.updateIdleTelemetry(STATUS_BUFFER_FULL, anode, cathode, anodeSlot);
            be.syncActiveState(level, pos, state, false);
            return;
        }

        // 7. Ensure electrolyte bath has ionic charge (or dissolve next electrolyte item + water).
        if (be.electrolyteChargeRemaining <= 0.0001) {
            ItemStack elecStack = be.electrolyteHandler.getStackInSlot(0);
            GalvanicElectrolyte elec = GalvanicElectrolyte.fromStack(elecStack);
            if (elec == null) {
                be.updateIdleTelemetry(STATUS_NO_ELECTROLYTE, anode, cathode, anodeSlot);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            if (elec.requiresWater() && be.waterTank.getFluidAmount() < elec.getWaterCostMb()) {
                be.updateIdleTelemetry(STATUS_NO_WATER, anode, cathode, anodeSlot);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            // Dissolve 1 electrolyte unit into the cell bath.
            be.electrolyteHandler.extractItem(0, 1, false);
            if (elec.requiresWater()) {
                be.waterTank.drain(elec.getWaterCostMb(), IFluidHandler.FluidAction.EXECUTE);
            }
            be.electrolyteChargeMax = elec.getChargeCapacity();
            be.electrolyteChargeRemaining = elec.getChargeCapacity();
            be.activeElectrolyteResistance = elec.getResistanceOhms();
            be.setChanged();
        }

        // 8. Start dissolving next anode ingot if no active anode is immersed yet.
        if (be.activeAnode == null) {
            if (!be.canInsertOxide(anode.getOxideItem())) {
                be.updateIdleTelemetry(STATUS_OUTPUT_FULL, anode, cathode, anodeSlot);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            ItemStackHandler anodeHandler = anodeSlot == 0 ? be.electrodeAHandler : be.electrodeBHandler;
            ItemStack extracted = anodeHandler.extractItem(0, 1, false);
            if (extracted.isEmpty()) {
                be.updateIdleTelemetry(STATUS_IDLE, null, cathode, -1);
                be.syncActiveState(level, pos, state, false);
                return;
            }
            be.activeAnode = anode;
            be.activeAnodeSlot = anodeSlot;
            be.anodeChargeMax = anode.getFaradayCharge();
            be.anodeChargeRemaining = be.anodeChargeMax;
            be.setChanged();
        }

        // 9. Execute 1 tick of real electrochemistry:
        //    E = E°(cathode) - E°(anode)
        //    I = E / R_int
        //    P = scale * E * I   (integrated over Faraday charge Q -> W = scale * Q * E)
        double voltage = cathode.getStandardPotentialV() - be.activeAnode.getStandardPotentialV();
        double resistance = Math.max(0.05, be.activeElectrolyteResistance);
        double current = voltage / resistance;
        double chargeStep = Math.min(current, Math.min(be.anodeChargeRemaining, be.electrolyteChargeRemaining));
        long feProduced = Math.max(1L, Math.round(Config.GALVANIC_POWER_SCALE.getAsDouble() * voltage * chargeStep));

        be.energyStorage.addEnergy(feProduced);
        be.anodeChargeRemaining = Math.max(0.0, be.anodeChargeRemaining - chargeStep);
        be.electrolyteChargeRemaining = Math.max(0.0, be.electrolyteChargeRemaining - chargeStep);

        be.lastFePerTick = feProduced;
        be.voltageMv = (int) Math.round(voltage * 1000.0);
        be.currentMa = (int) Math.round(current * 1000.0);
        be.resistanceMOhm = (int) Math.round(resistance * 1000.0);
        be.status = STATUS_ACTIVE;
        be.syncedAnodeSlotSide = be.activeAnodeSlot + 1;
        be.syncedAnodeMetalId = be.activeAnode.getSyncId();
        be.syncedCathodeMetalId = cathode.getSyncId();

        // Emit oxide immediately when the anode ingot finishes dissolving.
        if (be.anodeChargeRemaining <= 0.0001 && be.tryEmitOxide(be.activeAnode)) {
            be.activeAnode = null;
            be.activeAnodeSlot = -1;
            be.anodeChargeRemaining = 0.0;
            be.anodeChargeMax = 0.0;
            if (be.sideConfig.isItemAutoOutput()) {
                be.pushOutputs(level, pos);
            }
        }

        // Immediate energy push for smooth low-latency cable flow.
        if (be.sideConfig.isAutoOutput(SideChannel.ENERGY) && be.energyStorage.getLongEnergyStored() > 0L) {
            be.pushEnergy(level, pos);
        }

        be.setChanged();
        be.syncActiveState(level, pos, state, true);
    }

    @Nullable
    private GalvanicMetal findOppositeCathode() {
        if (activeAnodeSlot < 0) {
            return null;
        }
        ItemStackHandler opp = activeAnodeSlot == 0 ? electrodeBHandler : electrodeAHandler;
        return GalvanicMetal.fromStack(opp.getStackInSlot(0));
    }

    private void updateIdleTelemetry(
            int newStatus,
            @Nullable GalvanicMetal anode,
            @Nullable GalvanicMetal cathode,
            int anodeSlot
    ) {
        this.status = newStatus;
        this.lastFePerTick = 0L;
        if (anode != null && cathode != null) {
            double e = Math.max(0.0, cathode.getStandardPotentialV() - anode.getStandardPotentialV());
            this.voltageMv = (int) Math.round(e * 1000.0);
            this.syncedAnodeMetalId = anode.getSyncId();
            this.syncedCathodeMetalId = cathode.getSyncId();
            this.syncedAnodeSlotSide = anodeSlot >= 0 ? anodeSlot + 1 : 0;
        } else {
            this.voltageMv = 0;
            this.syncedAnodeMetalId = anode != null ? anode.getSyncId() : 0;
            this.syncedCathodeMetalId = cathode != null ? cathode.getSyncId() : 0;
            this.syncedAnodeSlotSide = anodeSlot >= 0 ? anodeSlot + 1 : 0;
        }
        double previewR = getDisplayResistanceOhms();
        this.resistanceMOhm = (int) Math.round(previewR * 1000.0);
        this.currentMa = 0;
    }

    private double getDisplayResistanceOhms() {
        if (electrolyteChargeRemaining > 0.0001) {
            return activeElectrolyteResistance;
        }
        GalvanicElectrolyte next = GalvanicElectrolyte.fromStack(electrolyteHandler.getStackInSlot(0));
        return next != null ? next.getResistanceOhms() : 0.0;
    }

    private void syncActiveState(Level level, BlockPos pos, BlockState state, boolean shouldBeActive) {
        if (state.getValue(GalvanicCellBlock.ACTIVE) != shouldBeActive) {
            level.setBlock(pos, state.setValue(GalvanicCellBlock.ACTIVE, shouldBeActive), Block.UPDATE_CLIENTS);
        }
    }

    private void processBucketSlot() {
        ItemStack stack = bucketHandler.getStackInSlot(0);
        if (stack.isEmpty() || waterTank.getSpace() <= 0) {
            return;
        }
        FluidStack contained = FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY);
        if (contained.isEmpty() || !contained.is(Fluids.WATER)) {
            return;
        }
        FluidActionResult result = FluidUtil.tryEmptyContainer(stack, waterTank, waterTank.getSpace(), null, true);
        if (result.isSuccess()) {
            bucketHandler.setStackInSlot(0, result.getResult());
            setChanged();
        }
    }

    private boolean canInsertOxide(@Nullable Item oxideItem) {
        if (oxideItem == null) {
            return true;
        }
        ItemStack existing = oxideOutputHandler.getStackInSlot(0);
        if (existing.isEmpty()) {
            return true;
        }
        return existing.is(oxideItem) && existing.getCount() < existing.getMaxStackSize();
    }

    private boolean tryEmitOxide(GalvanicMetal metal) {
        Item oxideItem = metal.getOxideItem();
        if (oxideItem == null) {
            return true;
        }
        if (!canInsertOxide(oxideItem)) {
            return false;
        }
        ItemStack existing = oxideOutputHandler.getStackInSlot(0);
        if (existing.isEmpty()) {
            oxideOutputHandler.setStackInSlot(0, new ItemStack(oxideItem, 1));
        } else {
            ItemStack copy = existing.copy();
            copy.grow(1);
            oxideOutputHandler.setStackInSlot(0, copy);
        }
        return true;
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
            for (int targetSlot = 0; targetSlot < 3; targetSlot++) {
                ItemStack current = inputItemHandler.getStackInSlot(targetSlot);
                int room = inputItemHandler.getSlotLimit(targetSlot) - current.getCount();
                if (room <= 0) {
                    continue;
                }
                for (int srcSlot = 0; srcSlot < source.getSlots() && room > 0; srcSlot++) {
                    ItemStack candidate = source.getStackInSlot(srcSlot);
                    if (candidate.isEmpty() || !inputItemHandler.isItemValid(targetSlot, candidate)) {
                        continue;
                    }
                    ItemStack sim = source.extractItem(srcSlot, room, true);
                    if (sim.isEmpty()) {
                        continue;
                    }
                    ItemStack leftover = inputItemHandler.insertItem(targetSlot, sim, true);
                    int fit = sim.getCount() - leftover.getCount();
                    if (fit > 0) {
                        ItemStack extracted = source.extractItem(srcSlot, fit, false);
                        if (!extracted.isEmpty()) {
                            ItemStack rem = inputItemHandler.insertItem(targetSlot, extracted, false);
                            room -= (extracted.getCount() - rem.getCount());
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
            ItemStack stack = oxideOutputHandler.getStackInSlot(0);
            if (stack.isEmpty()) {
                return;
            }
            ItemStack leftover = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
            if (leftover.getCount() != stack.getCount()) {
                oxideOutputHandler.setStackInSlot(0, leftover);
                if (leftover.isEmpty()) {
                    return;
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
        for (ItemStackHandler handler : List.of(
                electrodeAHandler, electrodeBHandler, electrolyteHandler, bucketHandler, oxideOutputHandler)) {
            ItemStack stack = handler.getStackInSlot(0);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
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
        return state.hasProperty(GalvanicCellBlock.FACING) ? state.getValue(GalvanicCellBlock.FACING) : Direction.NORTH;
    }

    @Override
    public Component getConfigurableName() {
        return getDisplayName();
    }

    @Override
    public String getConfigurableTranslationKey() {
        return "block.singularitycore.galvanic_cell";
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
        return MachineSideConfig.galvanicCellDefault();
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
        tag.put("ElectrodeA", electrodeAHandler.serializeNBT(registries));
        tag.put("ElectrodeB", electrodeBHandler.serializeNBT(registries));
        tag.put("Electrolyte", electrolyteHandler.serializeNBT(registries));
        tag.put("Bucket", bucketHandler.serializeNBT(registries));
        tag.put("OxideOutput", oxideOutputHandler.serializeNBT(registries));
        tag.putLong("Energy", energyStorage.getLongEnergyStored());
        CompoundTag tankTag = new CompoundTag();
        waterTank.writeToNBT(registries, tankTag);
        tag.put("WaterTank", tankTag);
        tag.putInt("ActiveAnode", activeAnode != null ? activeAnode.getSyncId() : 0);
        tag.putInt("ActiveAnodeSlot", activeAnodeSlot);
        tag.putDouble("AnodeChargeRem", anodeChargeRemaining);
        tag.putDouble("AnodeChargeMax", anodeChargeMax);
        tag.putDouble("ElectrolyteChargeRem", electrolyteChargeRemaining);
        tag.putDouble("ElectrolyteChargeMax", electrolyteChargeMax);
        tag.putDouble("ActiveResistance", activeElectrolyteResistance);
        tag.put("SideConfig", sideConfig.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("ElectrodeA")) {
            electrodeAHandler.deserializeNBT(registries, tag.getCompound("ElectrodeA"));
        }
        if (tag.contains("ElectrodeB")) {
            electrodeBHandler.deserializeNBT(registries, tag.getCompound("ElectrodeB"));
        }
        if (tag.contains("Electrolyte")) {
            electrolyteHandler.deserializeNBT(registries, tag.getCompound("Electrolyte"));
        }
        if (tag.contains("Bucket")) {
            bucketHandler.deserializeNBT(registries, tag.getCompound("Bucket"));
        }
        if (tag.contains("OxideOutput")) {
            oxideOutputHandler.deserializeNBT(registries, tag.getCompound("OxideOutput"));
        }
        if (tag.contains("Energy")) {
            energyStorage.setLongEnergyStored(tag.getLong("Energy"));
        }
        if (tag.contains("WaterTank")) {
            waterTank.readFromNBT(registries, tag.getCompound("WaterTank"));
        }
        activeAnode = GalvanicMetal.bySyncId(tag.getInt("ActiveAnode"));
        activeAnodeSlot = tag.contains("ActiveAnodeSlot") ? tag.getInt("ActiveAnodeSlot") : -1;
        anodeChargeRemaining = Math.max(0.0, tag.getDouble("AnodeChargeRem"));
        anodeChargeMax = Math.max(0.0, tag.getDouble("AnodeChargeMax"));
        electrolyteChargeRemaining = Math.max(0.0, tag.getDouble("ElectrolyteChargeRem"));
        electrolyteChargeMax = Math.max(0.0, tag.getDouble("ElectrolyteChargeMax"));
        if (tag.contains("ActiveResistance")) {
            activeElectrolyteResistance = Math.max(0.05, tag.getDouble("ActiveResistance"));
        }
        if (tag.contains("SideConfig")) {
            sideConfig.load(tag.getCompound("SideConfig"));
        } else {
            sideConfig.copyFrom(MachineSideConfig.galvanicCellDefault());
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
        return Component.translatable("block.singularitycore.galvanic_cell");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new GalvanicCellMenu(containerId, playerInventory, this, dataAccess);
    }

    private static int extractShort(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }

    private static int clampU16(long value) {
        return (int) Math.max(0L, Math.min(65535L, value));
    }

    private static int computePermille(double rem, double max) {
        if (max <= 0.0001 || rem <= 0.0) {
            return 0;
        }
        return (int) Math.max(0L, Math.min(1000L, Math.round((rem / max) * 1000.0)));
    }
}
