package com.la3ert.singularitycore.compat.emi;

import java.util.ArrayList;
import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.smelter.recipe.OreSmeltingRecipe;
import com.la3ert.singularitycore.util.EnergyFormat;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

public class OreSmeltingEmiRecipe implements EmiRecipe {
    private static final EmiIngredient CATALYSTS_TAG = EmiIngredient.of(
            Ingredient.of(ItemTags.create(ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "fortune_catalysts")))
    );

    private final EmiRecipeCategory category;
    private final RecipeHolder<OreSmeltingRecipe> holder;
    private final List<EmiIngredient> inputs;
    private final List<EmiIngredient> catalysts;
    private final List<EmiStack> outputs;
    private final boolean hasByproduct;

    public OreSmeltingEmiRecipe(EmiRecipeCategory category, RecipeHolder<OreSmeltingRecipe> holder, ItemStack mainOut, ItemStack bpOut) {
        this.category = category;
        this.holder = holder;
        OreSmeltingRecipe recipe = holder.value();
        this.inputs = List.of(EmiIngredient.of(recipe.input()));
        this.catalysts = List.of(CATALYSTS_TAG);
        List<EmiStack> outs = new ArrayList<>();
        outs.add(EmiStack.of(mainOut));
        this.hasByproduct = !bpOut.isEmpty() && recipe.getByproductChance() > 0.0;
        if (this.hasByproduct) {
            outs.add(EmiStack.of(bpOut).setChance((float) recipe.getByproductChance()));
        }
        this.outputs = outs;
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
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 122;
    }

    @Override
    public int getDisplayHeight() {
        return 52;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        OreSmeltingRecipe recipe = holder.value();
        widgets.addSlot(inputs.get(0), 2, 4);
        widgets.addSlot(catalysts.get(0), 2, 23).catalyst(true);

        int durationMs = Math.max(250, recipe.time() * 50);
        widgets.addFillingArrow(26, 13, durationMs);

        widgets.addSlot(outputs.get(0), 58, 13).recipeContext(this);
        if (hasByproduct) {
            widgets.addSlot(outputs.get(1), 79, 13).recipeContext(this);
        }

        String info = EnergyFormat.formatFe(recipe.energy()) + " • " + recipe.time() + "t • 1–2 → 128–512";
        widgets.addText(Component.literal(info), 2, 43, 0xFB923C, false);
    }

    @Override
    public @Nullable RecipeHolder<?> getBackingRecipe() {
        return holder;
    }
}
