package com.la3ert.singularitycore.machine;

import java.util.Optional;

import com.la3ert.singularitycore.Config;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModMenus;
import com.la3ert.singularitycore.upgrade.MachineUpgradeStats;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ElectricFurnaceBlockEntity extends AbstractProcessingMachineBlockEntity {
    public ElectricFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_FURNACE.get(), pos, state);
    }

    @Override
    protected boolean canAcceptInput(ItemStack stack) {
        if (stack.isEmpty() || level == null) {
            return !stack.isEmpty();
        }
        return level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level)
                .isPresent();
    }

    @Nullable
    @Override
    protected ActiveBatch findActiveBatch(Level level, MachineUpgradeStats stats) {
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            ItemStack candidate = inputHandler.getStackInSlot(slot);
            if (candidate.isEmpty()) {
                continue;
            }
            Optional<RecipeHolder<SmeltingRecipe>> holderOpt =
                    level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(candidate), level);
            if (holderOpt.isEmpty()) {
                continue;
            }
            SmeltingRecipe recipe = holderOpt.get().value();
            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (result.isEmpty()) {
                continue;
            }

            // Count matching items across all 4 input slots so T8 parallelism (x256) batches seamlessly.
            int matchingCount = 0;
            for (int i = 0; i < INPUT_SLOTS; i++) {
                ItemStack s = inputHandler.getStackInSlot(i);
                if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, candidate)) {
                    matchingCount += s.getCount();
                }
            }
            int ops = Math.min(matchingCount, stats.parallelCount());
            if (ops <= 0) {
                continue;
            }
            int baseTicks = recipe.getCookingTime() > 0
                    ? recipe.getCookingTime()
                    : Config.ELECTRIC_FURNACE_BASE_TICKS.getAsInt();
            long baseEnergy = Config.ELECTRIC_FURNACE_BASE_ENERGY.getAsLong();
            return new ActiveBatch(result.copy(), ops, baseTicks, baseEnergy, candidate.copy());
        }
        return null;
    }

    @Override
    protected boolean consumeBatch(ActiveBatch batch, int operations) {
        if (!(batch.recipeHandle() instanceof ItemStack matchItem)) {
            return false;
        }
        int remaining = operations;
        for (int i = 0; i < INPUT_SLOTS && remaining > 0; i++) {
            ItemStack stack = inputHandler.getStackInSlot(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, matchItem)) {
                int take = Math.min(stack.getCount(), remaining);
                inputHandler.extractItem(i, take, false);
                remaining -= take;
            }
        }
        return remaining < operations;
    }

    @Override
    protected String getMachineTranslationKey() {
        return "block.singularitycore.electric_furnace";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ProcessingMachineMenu(ModMenus.ELECTRIC_FURNACE.get(), containerId, playerInventory, this, getDataAccess());
    }
}
