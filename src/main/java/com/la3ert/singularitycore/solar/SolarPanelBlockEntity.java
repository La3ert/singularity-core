package com.la3ert.singularitycore.solar;

import java.util.List;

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
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

public class SolarPanelBlockEntity extends BlockEntity implements MenuProvider, ISideConfigurable {
    public static final int DATA_COUNT = 18;
    private static final List<SideMode> ALLOWED_ENERGY_MODES = List.of(SideMode.NONE, SideMode.OUTPUT);
    private static final List<SideMode> ALLOWED_ITEM_MODES = List.of(SideMode.NONE);

    private final SolarPanelTier tier;
    private final MachineSideConfig sideConfig = MachineSideConfig.solarPanelDefault();
    private final LongEnergySourceStorage energyStorage;

    private boolean skyChecked;
    private boolean clearSky;
    private long lastFePerTick;
    private int dimCategoryId;
    private int skyStatusId = SolarEnvironment.SkyStatus.SKY_BLOCKED.ordinal();
    private int effectiveMultX100;
    private int dimMultX100;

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
                case 14 -> effectiveMultX100;
                case 15 -> dimMultX100;
                case 16 -> sideConfig.pack() & 0xFFFF;
                case 17 -> (sideConfig.pack() >>> 16) & 0xFFFF;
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

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL.get(), pos, state);
        if (state.getBlock() instanceof SolarPanelBlock spb) {
            this.tier = spb.getTier();
        } else {
            this.tier = SolarPanelTier.T1;
        }
        this.energyStorage = new LongEnergySourceStorage(this.tier::getBufferCapacity, this::setChanged);
    }

    public SolarPanelTier getTier() {
        return tier;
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolarPanelBlockEntity be) {
        if (!be.skyChecked || Math.floorMod(level.getGameTime() + pos.asLong(), 20L) == 0L) {
            be.clearSky = SolarEnvironment.hasClearSky(level, pos);
            be.skyChecked = true;
        }

        SolarEnvironment.PanelEval eval = SolarEnvironment.evaluatePanel(level, pos, be.tier, be.clearSky);
        be.dimCategoryId = eval.dim().ordinal();
        be.skyStatusId = eval.status().ordinal();
        be.dimMultX100 = clampU16(Math.round(eval.dimMult() * 100.0));
        be.effectiveMultX100 = clampU16(Math.round(eval.dimMult() * eval.envMult() * 100.0));
        be.lastFePerTick = eval.fePerTick();

        if (eval.fePerTick() > 0L) {
            be.energyStorage.addEnergy(eval.fePerTick());
        }

        if (be.sideConfig.isAutoOutput(SideChannel.ENERGY) && be.energyStorage.getLongEnergyStored() > 0L) {
            be.pushEnergy(level, pos);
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

    @Override
    public MachineSideConfig getSideConfig() {
        return sideConfig;
    }

    @Override
    public Direction getFrontFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(SolarPanelBlock.FACING) ? state.getValue(SolarPanelBlock.FACING) : Direction.NORTH;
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
        return channel == SideChannel.ENERGY ? ALLOWED_ENERGY_MODES : ALLOWED_ITEM_MODES;
    }

    @Override
    public boolean supportsAutoInput(SideChannel channel) {
        return false;
    }

    @Override
    public boolean supportsAutoOutput(SideChannel channel) {
        return channel == SideChannel.ENERGY;
    }

    @Override
    public MachineSideConfig createDefaultSideConfig() {
        return MachineSideConfig.solarPanelDefault();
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
        tag.putLong("Energy", energyStorage.getLongEnergyStored());
        tag.put("SideConfig", sideConfig.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Energy")) {
            energyStorage.setLongEnergyStored(tag.getLong("Energy"));
        }
        if (tag.contains("SideConfig")) {
            sideConfig.load(tag.getCompound("SideConfig"));
        } else {
            sideConfig.copyFrom(MachineSideConfig.solarPanelDefault());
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
        return new SolarPanelMenu(containerId, playerInventory, this, dataAccess);
    }

    private static int extractShort(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }

    private static int clampU16(long value) {
        return (int) Math.max(0L, Math.min(65535L, value));
    }
}
