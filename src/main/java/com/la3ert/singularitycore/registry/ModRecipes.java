package com.la3ert.singularitycore.registry;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.machine.recipe.AlloySmeltingRecipe;
import com.la3ert.singularitycore.machine.recipe.SingularityAlloyingRecipe;
import com.la3ert.singularitycore.machine.recipe.SingularitySynthesisRecipe;
import com.la3ert.singularitycore.machine.recipe.PressingRecipe;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe;
import com.la3ert.singularitycore.smelter.recipe.OreSmeltingRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, SingularityCore.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, SingularityCore.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AlloySmeltingRecipe>> ALLOY_SMELTING =
            RECIPE_TYPES.register("alloy_smelting", () -> RecipeType.simple(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "alloy_smelting")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AlloySmeltingRecipe>> ALLOY_SMELTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("alloy_smelting", AlloySmeltingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SingularitySynthesisRecipe>> SINGULARITY_SYNTHESIS =
            RECIPE_TYPES.register("singularity_synthesis", () -> RecipeType.simple(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "singularity_synthesis")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SingularitySynthesisRecipe>> SINGULARITY_SYNTHESIS_SERIALIZER =
            RECIPE_SERIALIZERS.register("singularity_synthesis", SingularitySynthesisRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SingularityAlloyingRecipe>> SINGULARITY_ALLOYING =
            RECIPE_TYPES.register("singularity_alloying", () -> RecipeType.simple(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "singularity_alloying")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SingularityAlloyingRecipe>> SINGULARITY_ALLOYING_SERIALIZER =
            RECIPE_SERIALIZERS.register("singularity_alloying", SingularityAlloyingRecipe.Serializer::new);
    public static final DeferredHolder<RecipeType<?>, RecipeType<PressingRecipe>> PRESSING =
            RECIPE_TYPES.register("pressing", () -> RecipeType.simple(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "pressing")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PressingRecipe>> PRESSING_SERIALIZER =
            RECIPE_SERIALIZERS.register("pressing", PressingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MiningRecipe>> MINING =
            RECIPE_TYPES.register("mining", () -> RecipeType.simple(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "mining")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MiningRecipe>> MINING_SERIALIZER =
            RECIPE_SERIALIZERS.register("mining", MiningRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<OreSmeltingRecipe>> ORE_SMELTING =
            RECIPE_TYPES.register("ore_smelting", () -> RecipeType.simple(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "ore_smelting")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<OreSmeltingRecipe>> ORE_SMELTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("ore_smelting", OreSmeltingRecipe.Serializer::new);

    private ModRecipes() {}
}
