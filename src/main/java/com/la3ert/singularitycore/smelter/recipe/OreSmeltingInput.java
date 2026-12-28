package com.la3ert.singularitycore.smelter.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

public record OreSmeltingInput(ItemStack ore) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        if (index == 0) {
            return ore;
        }
        throw new IndexOutOfBoundsException("Index " + index + " out of range for OreSmeltingInput");
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return ore.isEmpty();
    }
}
