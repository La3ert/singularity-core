package com.la3ert.singularitycore.machine.recipe;

import java.util.List;

import com.la3ert.singularitycore.inventory.BigItemHandler;
import com.la3ert.singularitycore.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.items.ItemStackHandler;

public record AlloySmeltingRecipe(
        List<SizedIngredient> ingredients,
        ItemStack result,
        int energy,
        int time
) implements Recipe<AlloySmeltingInput> {

    @Override
    public boolean matches(AlloySmeltingInput input, Level level) {
        if (ingredients.isEmpty() || input.isEmpty()) {
            return false;
        }
        int slotCount = input.size();
        // Ensure no unrelated item sits in the input grid (prevents subset recipe misfires).
        for (int s = 0; s < slotCount; s++) {
            ItemStack stack = input.getItem(s);
            if (stack.isEmpty()) {
                continue;
            }
            boolean belongs = false;
            for (SizedIngredient ing : ingredients) {
                if (ing.ingredient().test(stack)) {
                    belongs = true;
                    break;
                }
            }
            if (!belongs) {
                return false;
            }
        }

        int[] avail = new int[slotCount];
        for (int s = 0; s < slotCount; s++) {
            avail[s] = input.getItem(s).getCount();
        }
        return canConsumeAll(input.items(), avail, 0);
    }

    public int countMaxOperations(List<ItemStack> items, int maxOps) {
        if (maxOps <= 0 || ingredients.isEmpty()) {
            return 0;
        }
        int slotCount = items.size();
        // Reject if any unrelated item is present.
        for (int s = 0; s < slotCount; s++) {
            ItemStack stack = items.get(s);
            if (stack.isEmpty()) {
                continue;
            }
            boolean belongs = false;
            for (SizedIngredient ing : ingredients) {
                if (ing.ingredient().test(stack)) {
                    belongs = true;
                    break;
                }
            }
            if (!belongs) {
                return 0;
            }
        }

        int[] avail = new int[slotCount];
        for (int s = 0; s < slotCount; s++) {
            avail[s] = items.get(s).getCount();
        }
        int ops = 0;
        while (ops < maxOps && canConsumeAll(items, avail, 0)) {
            ops++;
        }
        return ops;
    }

    public int consumeOperations(ItemStackHandler handler, int slotCount, int operations) {
        if (operations <= 0) {
            return 0;
        }
        List<ItemStack> items = new java.util.ArrayList<>(slotCount);
        int[] avail = new int[slotCount];
        int[] initial = new int[slotCount];
        for (int s = 0; s < slotCount; s++) {
            ItemStack stack = handler.getStackInSlot(s);
            items.add(stack);
            avail[s] = stack.getCount();
            initial[s] = stack.getCount();
        }
        int consumedOps = 0;
        while (consumedOps < operations && canConsumeAll(items, avail, 0)) {
            consumedOps++;
        }
        if (consumedOps > 0) {
            for (int s = 0; s < slotCount; s++) {
                int diff = initial[s] - avail[s];
                if (diff > 0) {
                    handler.extractItem(s, diff, false);
                }
            }
        }
        return consumedOps;
    }

    public int consumeOperations(BigItemHandler handler, int slotCount, int operations) {
        if (operations <= 0) {
            return 0;
        }
        List<ItemStack> items = new java.util.ArrayList<>(slotCount);
        int[] avail = new int[slotCount];
        int[] initial = new int[slotCount];
        for (int s = 0; s < slotCount; s++) {
            ItemStack stack = handler.getStackInSlot(s);
            items.add(stack);
            avail[s] = stack.getCount();
            initial[s] = stack.getCount();
        }
        int consumedOps = 0;
        while (consumedOps < operations && canConsumeAll(items, avail, 0)) {
            consumedOps++;
        }
        if (consumedOps > 0) {
            for (int s = 0; s < slotCount; s++) {
                int diff = initial[s] - avail[s];
                if (diff > 0) {
                    handler.shrinkInternal(s, diff);
                }
            }
        }
        return consumedOps;
    }

    private boolean canConsumeAll(List<ItemStack> items, int[] avail, int ingIdx) {
        if (ingIdx >= ingredients.size()) {
            return true;
        }
        SizedIngredient sized = ingredients.get(ingIdx);
        return allocateIngredient(items, avail, ingIdx, sized.ingredient(), 0, sized.count());
    }

    private boolean allocateIngredient(
            List<ItemStack> items,
            int[] avail,
            int ingIdx,
            Ingredient ing,
            int startSlot,
            int remaining
    ) {
        if (remaining <= 0) {
            return canConsumeAll(items, avail, ingIdx + 1);
        }
        for (int s = startSlot; s < avail.length; s++) {
            if (avail[s] <= 0 || !ing.test(items.get(s))) {
                continue;
            }
            int maxTake = Math.min(avail[s], remaining);
            // Try largest chunk first for fast greedy success; fall back on overlap.
            for (int take = maxTake; take >= 1; take--) {
                avail[s] -= take;
                if (allocateIngredient(items, avail, ingIdx, ing, s + 1, remaining - take)) {
                    return true;
                }
                avail[s] += take;
            }
        }
        return false;
    }

    @Override
    public ItemStack assemble(AlloySmeltingInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients.size();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (SizedIngredient si : ingredients) {
            list.add(si.ingredient());
        }
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ALLOY_SMELTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ALLOY_SMELTING.get();
    }

    public static class Serializer implements RecipeSerializer<AlloySmeltingRecipe> {
        public static final MapCodec<AlloySmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        SizedIngredient.FLAT_CODEC.listOf(1, 4).fieldOf("ingredients")
                                .forGetter(AlloySmeltingRecipe::ingredients),
                        ItemStack.STRICT_CODEC.fieldOf("result")
                                .forGetter(AlloySmeltingRecipe::result),
                        Codec.INT.optionalFieldOf("energy", 8000)
                                .forGetter(AlloySmeltingRecipe::energy),
                        Codec.INT.optionalFieldOf("time", 100)
                                .forGetter(AlloySmeltingRecipe::time)
                ).apply(instance, AlloySmeltingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, AlloySmeltingRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(4)),
                        AlloySmeltingRecipe::ingredients,
                        ItemStack.STREAM_CODEC,
                        AlloySmeltingRecipe::result,
                        ByteBufCodecs.VAR_INT,
                        AlloySmeltingRecipe::energy,
                        ByteBufCodecs.VAR_INT,
                        AlloySmeltingRecipe::time,
                        AlloySmeltingRecipe::new
                );

        @Override
        public MapCodec<AlloySmeltingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AlloySmeltingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
