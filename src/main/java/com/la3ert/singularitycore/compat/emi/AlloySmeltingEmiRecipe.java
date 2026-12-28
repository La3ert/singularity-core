package com.la3ert.singularitycore.compat.emi;

import java.util.ArrayList;
import java.util.List;

import com.la3ert.singularitycore.machine.recipe.AlloySmeltingRecipe;
import com.la3ert.singularitycore.util.EnergyFormat;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

public class AlloySmeltingEmiRecipe implements EmiRecipe {
    private final EmiRecipeCategory category;
    private final RecipeHolder<AlloySmeltingRecipe> holder;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public AlloySmeltingEmiRecipe(EmiRecipeCategory category, RecipeHolder<AlloySmeltingRecipe> holder) {
        this.category = category;
        this.holder = holder;
        AlloySmeltingRecipe recipe = holder.value();
        this.inputs = new ArrayList<>(recipe.ingredients().size());
        for (SizedIngredient sized : recipe.ingredients()) {
            this.inputs.add(EmiIngredient.of(sized.ingredient(), sized.count()));
        }
        this.outputs = List.of(EmiStack.of(recipe.result()));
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
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 108;
    }

    @Override
    public int getDisplayHeight() {
        return 46;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // 2x2 input slots
        for (int i = 0; i < 4; i++) {
            int col = i % 2;
            int row = i / 2;
            EmiIngredient ing = i < inputs.size() ? inputs.get(i) : EmiStack.EMPTY;
            widgets.addSlot(ing, col * 18, row * 18);
        }

        // Animated arrow
        AlloySmeltingRecipe recipe = holder.value();
        int durationMs = Math.max(250, recipe.time() * 50);
        widgets.addFillingArrow(42, 9, durationMs);

        // Output slot
        widgets.addSlot(outputs.get(0), 74, 9).recipeContext(this);

        // Compact FE + duration readout
        String info = EnergyFormat.formatFe(recipe.energy()) + "  •  " + recipe.time() + " t";
        widgets.addText(Component.literal(info), 0, 38, 0x38BDF8, false);
    }

    @Override
    public @Nullable RecipeHolder<?> getBackingRecipe() {
        return holder;
    }
}
