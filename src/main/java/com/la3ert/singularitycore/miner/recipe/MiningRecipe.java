package com.la3ert.singularitycore.miner.recipe;

import java.util.ArrayList;
import java.util.List;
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
 * Data-driven Virtual Miner pool tied to an Ore Probe.
 * Missing mod items are skipped automatically so pools stay standalone-safe.
 */
public record MiningRecipe(
        Ingredient probe,
        List<WeightedOreEntry> outputs,
        int energy,
        int time
) implements Recipe<MiningInput> {

    public record WeightedOreEntry(ResourceLocation itemId, int count, int weight) {
        public static final Codec<WeightedOreEntry> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        ResourceLocation.CODEC.fieldOf("item").forGetter(WeightedOreEntry::itemId),
                        Codec.INT.optionalFieldOf("count", 1).forGetter(WeightedOreEntry::count),
                        Codec.INT.optionalFieldOf("weight", 10).forGetter(WeightedOreEntry::weight)
                ).apply(instance, WeightedOreEntry::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, WeightedOreEntry> STREAM_CODEC =
                StreamCodec.composite(
                        ResourceLocation.STREAM_CODEC,
                        WeightedOreEntry::itemId,
                        ByteBufCodecs.VAR_INT,
                        WeightedOreEntry::count,
                        ByteBufCodecs.VAR_INT,
                        WeightedOreEntry::weight,
                        WeightedOreEntry::new
                );
    }

    public record ResolvedOre(ItemStack stack, int weight, double probability) {}

    public record OreDrop(ItemStack prototype, int totalCount) {}

    public List<ResolvedOre> resolveOutputs() {
        List<WeightedOreEntry> present = new ArrayList<>();
        List<ItemStack> stacks = new ArrayList<>();
        int totalWeight = 0;

        for (WeightedOreEntry entry : outputs) {
            if (entry.weight() <= 0 || entry.count() <= 0) {
                continue;
            }
            Optional<Item> opt = BuiltInRegistries.ITEM.getOptional(entry.itemId());
            if (opt.isEmpty() || opt.get() == Items.AIR) {
                continue;
            }
            ItemStack stack = new ItemStack(opt.get(), entry.count());
            if (stack.isEmpty()) {
                continue;
            }
            present.add(entry);
            stacks.add(stack);
            totalWeight += entry.weight();
        }

        if (totalWeight <= 0) {
            return List.of();
        }

        List<ResolvedOre> resolved = new ArrayList<>(present.size());
        for (int i = 0; i < present.size(); i++) {
            int w = present.get(i).weight();
            resolved.add(new ResolvedOre(stacks.get(i), w, (double) w / (double) totalWeight));
        }
        return resolved;
    }

    /**
     * Upper bound on how many operations can land on a specific resolved ore in a single batch.
     * Matches rollOutputs() guarantees so Virtual Miner never voids drops on a full output grid.
     */
    public static int maxPossibleOpsForOre(int operations, double probability) {
        if (operations <= 0) {
            return 0;
        }
        if (operations <= 16) {
            return operations;
        }
        return (int) Math.ceil(operations * probability);
    }

    /**
     * Rolls ore drops for a batch of operations using a fast O(K) proportional+stochastic split
     * when operations > 16 (sampling remainder without replacement).
     */
    public List<OreDrop> rollOutputs(RandomSource random, int operations, int yieldMultiplier) {
        List<ResolvedOre> resolved = resolveOutputs();
        if (resolved.isEmpty() || operations <= 0 || yieldMultiplier <= 0) {
            return List.of();
        }

        int n = resolved.size();
        int[] rolledOps = new int[n];
        int totalWeight = 0;
        for (ResolvedOre ore : resolved) {
            totalWeight += ore.weight();
        }

        if (operations <= 16) {
            for (int op = 0; op < operations; op++) {
                int r = random.nextInt(totalWeight);
                int acc = 0;
                for (int i = 0; i < n; i++) {
                    acc += resolved.get(i).weight();
                    if (r < acc) {
                        rolledOps[i]++;
                        break;
                    }
                }
            }
        } else {
            double[] frac = new double[n];
            int assigned = 0;
            for (int i = 0; i < n; i++) {
                double exact = operations * resolved.get(i).probability();
                int whole = (int) Math.floor(exact);
                rolledOps[i] = whole;
                frac[i] = exact - whole;
                assigned += whole;
            }
            int remainder = operations - assigned;
            if (remainder > 0) {
                boolean[] used = new boolean[n];
                for (int rIdx = 0; rIdx < remainder; rIdx++) {
                    double fracSum = 0.0;
                    for (int i = 0; i < n; i++) {
                        if (!used[i]) {
                            fracSum += frac[i];
                        }
                    }
                    int chosen = -1;
                    if (fracSum > 1e-9) {
                        double pick = random.nextDouble() * fracSum;
                        double acc = 0.0;
                        for (int i = 0; i < n; i++) {
                            if (used[i]) {
                                continue;
                            }
                            acc += frac[i];
                            if (pick <= acc) {
                                chosen = i;
                                break;
                            }
                        }
                    } else {
                        int remWeight = 0;
                        for (int i = 0; i < n; i++) {
                            if (!used[i]) {
                                remWeight += resolved.get(i).weight();
                            }
                        }
                        if (remWeight > 0) {
                            int pick = random.nextInt(remWeight);
                            int acc = 0;
                            for (int i = 0; i < n; i++) {
                                if (used[i]) {
                                    continue;
                                }
                                acc += resolved.get(i).weight();
                                if (pick < acc) {
                                    chosen = i;
                                    break;
                                }
                            }
                        }
                    }
                    if (chosen < 0) {
                        for (int i = 0; i < n; i++) {
                            if (!used[i]) {
                                chosen = i;
                                break;
                            }
                        }
                    }
                    if (chosen >= 0) {
                        rolledOps[chosen]++;
                        used[chosen] = true;
                    }
                }
            }
        }

        List<OreDrop> drops = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (rolledOps[i] > 0) {
                ResolvedOre ore = resolved.get(i);
                long totalCount = (long) rolledOps[i] * ore.stack().getCount() * yieldMultiplier;
                if (totalCount > 0L) {
                    drops.add(new OreDrop(ore.stack().copyWithCount(1), (int) Math.min(Integer.MAX_VALUE, totalCount)));
                }
            }
        }
        return drops;
    }

    @Override
    public boolean matches(MiningInput input, Level level) {
        if (input.probe().isEmpty()) {
            return false;
        }
        return probe.test(input.probe());
    }

    @Override
    public ItemStack assemble(MiningInput input, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        List<ResolvedOre> resolved = resolveOutputs();
        return resolved.isEmpty() ? ItemStack.EMPTY : resolved.get(0).stack();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(probe);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.MINING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.MINING.get();
    }

    public static class Serializer implements RecipeSerializer<MiningRecipe> {
        public static final MapCodec<MiningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("probe")
                                .forGetter(MiningRecipe::probe),
                        WeightedOreEntry.CODEC.listOf(1, 32).fieldOf("outputs")
                                .forGetter(MiningRecipe::outputs),
                        Codec.INT.optionalFieldOf("energy", 8000)
                                .forGetter(MiningRecipe::energy),
                        Codec.INT.optionalFieldOf("time", 80)
                                .forGetter(MiningRecipe::time)
                ).apply(instance, MiningRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, MiningRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        Ingredient.CONTENTS_STREAM_CODEC,
                        MiningRecipe::probe,
                        WeightedOreEntry.STREAM_CODEC.apply(ByteBufCodecs.list(32)),
                        MiningRecipe::outputs,
                        ByteBufCodecs.VAR_INT,
                        MiningRecipe::energy,
                        ByteBufCodecs.VAR_INT,
                        MiningRecipe::time,
                        MiningRecipe::new
                );

        @Override
        public MapCodec<MiningRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MiningRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
