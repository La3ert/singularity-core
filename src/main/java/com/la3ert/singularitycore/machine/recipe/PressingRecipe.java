package com.la3ert.singularitycore.machine.recipe;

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

/**
 * Industrial Press recipe using a non-consumed template/die ("template") and a consumed material ("input").
 * Field names are intentionally chosen so Almost Unified's GenericRecipeUnifier unifies "input" and "result"
 * while leaving "template" untouched.
 */
public record PressingRecipe(
        Ingredient template,
        SizedIngredient input,
        ItemStack result,
        int energy,
        int time
) implements Recipe<PressingInput> {

    @Override
    public boolean matches(PressingInput in, Level level) {
        if (in.template().isEmpty() || in.material().isEmpty()) {
            return false;
        }
        return template.test(in.template()) && input.test(in.material());
    }

    public int countMaxOperations(ItemStack templateStack, ItemStack materialStack, int maxOps) {
        if (maxOps <= 0 || templateStack.isEmpty() || materialStack.isEmpty()) {
            return 0;
        }
        if (!template.test(templateStack) || !input.ingredient().test(materialStack)) {
            return 0;
        }
        int perOp = Math.max(1, input.count());
        return Math.min(maxOps, materialStack.getCount() / perOp);
    }

    @Override
    public ItemStack assemble(PressingInput in, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(input.ingredient());
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.PRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.PRESSING.get();
    }

    public static class Serializer implements RecipeSerializer<PressingRecipe> {
        public static final MapCodec<PressingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("template")
                                .forGetter(PressingRecipe::template),
                        SizedIngredient.FLAT_CODEC.fieldOf("input")
                                .forGetter(PressingRecipe::input),
                        ItemStack.STRICT_CODEC.fieldOf("result")
                                .forGetter(PressingRecipe::result),
                        Codec.INT.optionalFieldOf("energy", 4000)
                                .forGetter(PressingRecipe::energy),
                        Codec.INT.optionalFieldOf("time", 80)
                                .forGetter(PressingRecipe::time)
                ).apply(instance, PressingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, PressingRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        Ingredient.CONTENTS_STREAM_CODEC,
                        PressingRecipe::template,
                        SizedIngredient.STREAM_CODEC,
                        PressingRecipe::input,
                        ItemStack.STREAM_CODEC,
                        PressingRecipe::result,
                        ByteBufCodecs.VAR_INT,
                        PressingRecipe::energy,
                        ByteBufCodecs.VAR_INT,
                        PressingRecipe::time,
                        PressingRecipe::new
                );

        @Override
        public MapCodec<PressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
