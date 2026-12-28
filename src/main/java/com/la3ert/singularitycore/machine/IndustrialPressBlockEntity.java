package com.la3ert.singularitycore.machine;

import java.util.Optional;

import com.la3ert.singularitycore.machine.recipe.PressingInput;
import com.la3ert.singularitycore.machine.recipe.PressingRecipe;
import com.la3ert.singularitycore.registry.ModBlockEntities;
import com.la3ert.singularitycore.registry.ModRecipes;
import com.la3ert.singularitycore.upgrade.MachineUpgradeStats;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class IndustrialPressBlockEntity extends AbstractProcessingMachineBlockEntity {
    private final ItemStackHandler templateHandler = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isValidTemplate(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            resetProgress();
        }
    };

    public IndustrialPressBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INDUSTRIAL_PRESS.get(), pos, state, 1, 1);
    }

    public ItemStackHandler getTemplateHandler() {
        return templateHandler;
    }

    public boolean isValidTemplate(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof PressDieItem) {
            return true;
        }
        if (level == null) {
            return false;
        }
        for (RecipeHolder<PressingRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.PRESSING.get())) {
            if (holder.value().template().test(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean canAcceptInput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (level == null) {
            return true;
        }
        ItemStack activeDie = templateHandler.getStackInSlot(0);
        for (RecipeHolder<PressingRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.PRESSING.get())) {
            PressingRecipe recipe = holder.value();
            if (!activeDie.isEmpty()) {
                if (recipe.template().test(activeDie) && recipe.input().ingredient().test(stack)) {
                    return true;
                }
            } else if (recipe.input().ingredient().test(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected int getIdleStatus() {
        return templateHandler.getStackInSlot(0).isEmpty() ? STATUS_NO_TEMPLATE : STATUS_IDLE;
    }

    @Nullable
    @Override
    protected ActiveBatch findActiveBatch(Level level, MachineUpgradeStats stats) {
        ItemStack template = templateHandler.getStackInSlot(0);
        ItemStack material = inputHandler.getStackInSlot(0);
        if (template.isEmpty() || material.isEmpty()) {
            return null;
        }

        Optional<RecipeHolder<PressingRecipe>> holderOpt =
                level.getRecipeManager().getRecipeFor(ModRecipes.PRESSING.get(), new PressingInput(template, material), level);
        if (holderOpt.isEmpty()) {
            return null;
        }

        PressingRecipe recipe = holderOpt.get().value();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty()) {
            return null;
        }

        int ops = recipe.countMaxOperations(template, material, stats.parallelCount());
        if (ops <= 0) {
            return null;
        }

        int baseTicks = Math.max(1, recipe.time());
        long baseEnergy = Math.max(1L, recipe.energy());
        return new ActiveBatch(result.copy(), ops, baseTicks, baseEnergy, recipe);
    }

    @Override
    protected boolean consumeBatch(ActiveBatch batch, int operations) {
        if (!(batch.recipeHandle() instanceof PressingRecipe recipe)) {
            return false;
        }
        int totalNeeded = operations * Math.max(1, recipe.input().count());
        return inputHandler.shrinkInternal(0, totalNeeded) >= totalNeeded;
    }

    @Override
    public void dropContents(Level level, BlockPos pos) {
        super.dropContents(level, pos);
        ItemStack die = templateHandler.getStackInSlot(0);
        if (!die.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), die);
            templateHandler.setStackInSlot(0, ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Template", templateHandler.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Template")) {
            templateHandler.deserializeNBT(registries, tag.getCompound("Template"));
        }
    }

    @Override
    protected String getMachineTranslationKey() {
        return "block.singularitycore.industrial_press";
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new IndustrialPressMenu(containerId, playerInventory, this, getDataAccess());
    }
}
