package com.la3ert.singularitycore.compat.emi;

import java.util.ArrayList;
import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe.ResolvedOre;
import com.la3ert.singularitycore.util.EnergyFormat;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

public class MiningEmiRecipe implements EmiRecipe {
    private static final EmiIngredient DRILL_HEADS_TAG = EmiIngredient.of(
            Ingredient.of(ItemTags.create(ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "drill_heads")))
    );

    private final EmiRecipeCategory category;
    private final RecipeHolder<MiningRecipe> holder;
    private final List<EmiIngredient> catalysts;
    private final List<EmiStack> outputs;

    public MiningEmiRecipe(EmiRecipeCategory category, RecipeHolder<MiningRecipe> holder, List<ResolvedOre> resolved) {
        this.category = category;
        this.holder = holder;
        MiningRecipe recipe = holder.value();
        this.catalysts = List.of(EmiIngredient.of(recipe.probe()), DRILL_HEADS_TAG);
        this.outputs = new ArrayList<>(resolved.size());
        for (ResolvedOre ore : resolved) {
            this.outputs.add(EmiStack.of(ore.stack()).setChance((float) ore.probability()));
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    @Override
    public @Nullable ResourceLocation getId() {
        return holder.id();
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return catalysts;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return List.of();
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 134;
    }

    @Override
    public int getDisplayHeight() {
        return 54;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        MiningRecipe recipe = holder.value();
        widgets.addSlot(catalysts.get(0), 2, 5).catalyst(true);
        widgets.addSlot(catalysts.get(1), 2, 24).catalyst(true);

        int durationMs = Math.max(250, recipe.time() * 50);
        widgets.addFillingArrow(25, 14, durationMs);

        for (int i = 0; i < 8; i++) {
            int col = i % 4;
            int row = i / 4;
            EmiStack stack = i < outputs.size() ? outputs.get(i) : EmiStack.EMPTY;
            var slot = widgets.addSlot(stack, 56 + col * 18, 4 + row * 18);
            if (i < outputs.size()) {
                slot.recipeContext(this);
            }
        }

        String info = EnergyFormat.formatFe(recipe.energy()) + "  •  " + recipe.time() + " t";
        widgets.addText(Component.literal(info), 2, 45, 0xFBBF24, false);
    }

    @Override
    public @Nullable RecipeHolder<?> getBackingRecipe() {
        return holder;
    }
}
