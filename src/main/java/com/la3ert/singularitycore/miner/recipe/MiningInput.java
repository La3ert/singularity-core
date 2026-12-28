package com.la3ert.singularitycore.miner.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

public record MiningInput(ItemStack probe) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        if (index == 0) {
            return probe;
        }
        throw new IndexOutOfBoundsException("Index " + index + " out of range for MiningInput");
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return probe.isEmpty();
    }
}
