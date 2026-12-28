package com.la3ert.singularitycore.smelter.recipe;

import java.util.Optional;

import com.la3ert.singularitycore.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Data-driven Ore Smelter recipe with optional rare byproduct.
 * Output uses ResourceLocation so recipes load safely even when optional mods are absent.
 */
public record OreSmeltingRecipe(
        Ingredient input,
        OutputEntry output,
        Optional<ByproductEntry> byproduct,
        int energy,
        int time
) implements Recipe<OreSmeltingInput> {

    public record OutputEntry(ResourceLocation itemId, int count) {
        public static final Codec<OutputEntry> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        ResourceLocation.CODEC.fieldOf("item").forGetter(OutputEntry::itemId),
                        Codec.INT.optionalFieldOf("count", 1).forGetter(OutputEntry::count)
                ).apply(instance, OutputEntry::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, OutputEntry> STREAM_CODEC =
                StreamCodec.composite(
                        ResourceLocation.STREAM_CODEC,
                        OutputEntry::itemId,
                        ByteBufCodecs.VAR_INT,
                        OutputEntry::count,
                        OutputEntry::new
                );
    }

    public record ByproductEntry(ResourceLocation itemId, double chance) {
        public static final Codec<ByproductEntry> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        ResourceLocation.CODEC.fieldOf("item").forGetter(ByproductEntry::itemId),
                        Codec.DOUBLE.optionalFieldOf("chance", 0.1).forGetter(ByproductEntry::chance)
                ).apply(instance, ByproductEntry::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, ByproductEntry> STREAM_CODEC =
                StreamCodec.composite(
                        ResourceLocation.STREAM_CODEC,
                        ByproductEntry::itemId,
                        ByteBufCodecs.DOUBLE,
                        ByproductEntry::chance,
                        ByproductEntry::new
                );
    }

    public ItemStack resolveOutput() {
        Optional<Item> opt = BuiltInRegistries.ITEM.getOptional(output.itemId());
        if (opt.isEmpty() || opt.get() == Items.AIR || output.count() <= 0) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(opt.get(), output.count());
    }

    public ItemStack resolveByproduct() {
        if (byproduct.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ByproductEntry bp = byproduct.get();
        if (bp.chance() <= 0.0) {
            return ItemStack.EMPTY;
        }
        Optional<Item> opt = BuiltInRegistries.ITEM.getOptional(bp.itemId());
        if (opt.isEmpty() || opt.get() == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(opt.get(), 1);
    }

    public double getByproductChance() {
        return byproduct.map(b -> Math.max(0.0, Math.min(1.0, b.chance()))).orElse(0.0);
    }

    /**
     * Exact uniform sum for operations <= 32, fast O(1) Gaussian approximation for large batches
     * strictly clamped to [operations * minPerOre, operations * maxPerOre].
     */
    public static int rollFortuneTotal(RandomSource random, int operations, int minPerOre, int maxPerOre) {
        if (operations <= 0) {
            return 0;
        }
        int lo = Math.max(1, minPerOre);
        int hi = Math.max(lo, maxPerOre);
        if (lo == hi) {
            return (int) Math.min(Integer.MAX_VALUE, (long) operations * lo);
        }

        if (operations <= 32) {
            long total = 0L;
            int span = hi - lo + 1;
            for (int i = 0; i < operations; i++) {
                total += lo + random.nextInt(span);
            }
            return (int) Math.min(Integer.MAX_VALUE, total);
        }

        double mean = operations * ((lo + hi) * 0.5);
        double span = hi - lo + 1;
        double variance = operations * ((span * span - 1.0) / 12.0);
        double sampled = mean + random.nextGaussian() * Math.sqrt(variance);
        long result = Math.round(sampled);
        long minTotal = (long) operations * lo;
        long maxTotal = (long) operations * hi;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(minTotal, Math.min(maxTotal, result)));
    }

    /**
     * Exact Bernoulli trials for operations <= 32, fast O(1) normal approximation for large batches.
     */
    public static int rollByproductCount(RandomSource random, int operations, double chance) {
        if (operations <= 0 || chance <= 0.0) {
            return 0;
        }
        if (chance >= 1.0) {
            return operations;
        }
        if (operations <= 32) {
            int count = 0;
            for (int i = 0; i < operations; i++) {
                if (random.nextDouble() < chance) {
                    count++;
                }
            }
            return count;
        }
        double mean = operations * chance;
        double std = Math.sqrt(operations * chance * (1.0 - chance));
        long result = Math.round(mean + random.nextGaussian() * std);
        return (int) Math.max(0L, Math.min(operations, result));
    }

    @Override
    public boolean matches(OreSmeltingInput in, Level level) {
        if (in.ore().isEmpty()) {
            return false;
        }
        return input.test(in.ore());
    }

    @Override
    public ItemStack assemble(OreSmeltingInput in, HolderLookup.Provider registries) {
        return resolveOutput();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return resolveOutput();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(input);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ORE_SMELTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ORE_SMELTING.get();
    }

    public static class Serializer implements RecipeSerializer<OreSmeltingRecipe> {
        public static final MapCodec<OreSmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("input")
                                .forGetter(OreSmeltingRecipe::input),
                        OutputEntry.CODEC.fieldOf("output")
                                .forGetter(OreSmeltingRecipe::output),
                        ByproductEntry.CODEC.optionalFieldOf("byproduct")
                                .forGetter(OreSmeltingRecipe::byproduct),
                        Codec.INT.optionalFieldOf("energy", 6000)
                                .forGetter(OreSmeltingRecipe::energy),
                        Codec.INT.optionalFieldOf("time", 80)
                                .forGetter(OreSmeltingRecipe::time)
                ).apply(instance, OreSmeltingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, OreSmeltingRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        Ingredient.CONTENTS_STREAM_CODEC,
                        OreSmeltingRecipe::input,
                        OutputEntry.STREAM_CODEC,
                        OreSmeltingRecipe::output,
                        ByteBufCodecs.optional(ByproductEntry.STREAM_CODEC),
                        OreSmeltingRecipe::byproduct,
                        ByteBufCodecs.VAR_INT,
                        OreSmeltingRecipe::energy,
                        ByteBufCodecs.VAR_INT,
                        OreSmeltingRecipe::time,
                        OreSmeltingRecipe::new
                );

        @Override
        public MapCodec<OreSmeltingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, OreSmeltingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
