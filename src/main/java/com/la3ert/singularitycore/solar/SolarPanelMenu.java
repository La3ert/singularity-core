package com.la3ert.singularitycore.solar;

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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public class SolarPanelMenu extends AbstractContainerMenu {
    private final SolarPanelBlockEntity blockEntity;
    private final SolarPanelTier tier;
    private final ContainerData data;

    public SolarPanelMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, buf.readBlockPos()),
                new SimpleContainerData(SolarPanelBlockEntity.DATA_COUNT));
    }

    public SolarPanelMenu(
            int containerId,
            Inventory playerInventory,
            SolarPanelBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.SOLAR_PANEL.get(), containerId);
        this.blockEntity = blockEntity;
        this.tier = blockEntity.getTier();
        this.data = data;
        this.addDataSlots(data);
    }

    private static SolarPanelBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof SolarPanelBlockEntity panel) {
            return panel;
        }
        throw new IllegalStateException("Expected SolarPanelBlockEntity at " + pos);
    }

    public SolarPanelTier getTier() {
        return tier;
    }

    public long getStoredEnergy() {
        return readLong(0);
    }

    public long getCapacity() {
        return readLong(4);
    }

    public long getFePerTick() {
        return readLong(8);
    }

    public SolarEnvironment.DimCategory getDimCategory() {
        return SolarEnvironment.DimCategory.byId(data.get(12));
    }

    public SolarEnvironment.SkyStatus getSkyStatus() {
        return SolarEnvironment.SkyStatus.byId(data.get(13));
    }

    public double getEffectiveMult() {
        return (data.get(14) & 0xFFFF) / 100.0;
    }

    public double getDimMult() {
        return (data.get(15) & 0xFFFF) / 100.0;
    }

    public BlockPos getBlockPos() {
        return blockEntity.getBlockPos();
    }

    public Direction getFrontFacing() {
        return blockEntity.getFrontFacing();
    }

    public MachineSideConfig getSideConfig() {
        int packed = (data.get(16) & 0xFFFF) | ((data.get(17) & 0xFFFF) << 16);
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
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
