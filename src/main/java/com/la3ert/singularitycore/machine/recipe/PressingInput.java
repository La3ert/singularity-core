package com.la3ert.singularitycore.machine.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

public record PressingInput(ItemStack template, ItemStack material) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return switch (index) {
            case 0 -> template;
            case 1 -> material;
            default -> throw new IndexOutOfBoundsException("Index " + index + " out of range for PressingInput");
        };
    }

    @Override
    public int size() {
        return 2;
    }

    @Override
    public boolean isEmpty() {
        return material.isEmpty();
    }
}
