package com.la3ert.singularitycore.machine;

import java.util.Comparator;
import java.util.List;

import com.la3ert.singularitycore.machine.recipe.AlloySmeltingInput;
import com.la3ert.singularitycore.machine.recipe.SingularityAlloyingRecipe;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModMenus;
import com.la3ert.singularitycore.registry.ModRecipes;
import com.la3ert.singularitycore.upgrade.MachineUpgradeStats;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SingularityAlloySmelterBlockEntity extends AbstractProcessingMachineBlockEntity {
    public SingularityAlloySmelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SINGULARITY_ALLOY_SMELTER.get(), pos, state);
    }

    @Override
    protected boolean canAcceptInput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (level == null) {
            return true;
        }
        for (RecipeHolder<SingularityAlloyingRecipe> holder :
                level.getRecipeManager().getAllRecipesFor(ModRecipes.SINGULARITY_ALLOYING.get())) {
            for (var sized : holder.value().ingredients()) {
                if (sized.ingredient().test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Nullable
    @Override
    protected ActiveBatch findActiveBatch(Level level, MachineUpgradeStats stats) {
        List<ItemStack> items = snapshotInputs();
        AlloySmeltingInput input = new AlloySmeltingInput(items);
        if (input.isEmpty()) {
            return null;
        }

        List<RecipeHolder<SingularityAlloyingRecipe>> recipes = level.getRecipeManager()
                .getRecipesFor(ModRecipes.SINGULARITY_ALLOYING.get(), input, level);
        if (recipes.isEmpty()) {
            return null;
        }

        RecipeHolder<SingularityAlloyingRecipe> best = recipes.stream()
                .max(Comparator.comparingInt(h -> h.value().ingredients().size()))
                .orElse(null);
        if (best == null) {
            return null;
        }

        SingularityAlloyingRecipe recipe = best.value();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty()) {
            return null;
        }

        int ops = recipe.countMaxOperations(items, stats.parallelCount());
        if (ops <= 0) {
            return null;
        }

        int baseTicks = Math.max(1, recipe.time());
        long baseEnergy = Math.max(1L, recipe.energy());
        return new ActiveBatch(result.copy(), ops, baseTicks, baseEnergy, recipe);
    }

    @Override
    protected boolean consumeBatch(ActiveBatch batch, int operations) {
        if (!(batch.recipeHandle() instanceof SingularityAlloyingRecipe recipe)) {
            return false;
        }
        return recipe.consumeOperations(inputHandler, INPUT_SLOTS, operations) > 0;
    }

    @Override
    protected String getMachineTranslationKey() {
        return "block.singularitycore.singularity_alloy_smelter";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ProcessingMachineMenu(ModMenus.SINGULARITY_ALLOY_SMELTER.get(), containerId, playerInventory, this, getDataAccess());
    }
}
