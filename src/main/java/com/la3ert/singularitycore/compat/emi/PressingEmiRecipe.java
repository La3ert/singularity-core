package com.la3ert.singularitycore.compat.emi;

import java.util.List;

import com.la3ert.singularitycore.machine.recipe.PressingRecipe;
import com.la3ert.singularitycore.util.EnergyFormat;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

public class PressingEmiRecipe implements EmiRecipe {
    private final EmiRecipeCategory category;
    private final RecipeHolder<PressingRecipe> holder;
    private final List<EmiIngredient> catalysts;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public PressingEmiRecipe(EmiRecipeCategory category, RecipeHolder<PressingRecipe> holder) {
        this.category = category;
        this.holder = holder;
        PressingRecipe recipe = holder.value();
        this.catalysts = List.of(EmiIngredient.of(recipe.template()));
        this.inputs = List.of(EmiIngredient.of(recipe.input().ingredient(), recipe.input().count()));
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
        return 118;
    }

    @Override
    public int getDisplayHeight() {
        return 40;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        PressingRecipe recipe = holder.value();
        widgets.addSlot(catalysts.get(0), 0, 4).catalyst(true);
        widgets.addSlot(inputs.get(0), 22, 4);

        int durationMs = Math.max(250, recipe.time() * 50);
        widgets.addFillingArrow(46, 4, durationMs);

        widgets.addSlot(outputs.get(0), 78, 4).recipeContext(this);

        String info = EnergyFormat.formatFe(recipe.energy()) + "  •  " + recipe.time() + " t";
        widgets.addText(Component.literal(info), 0, 28, 0x38BDF8, false);
    }

    @Override
    public @Nullable RecipeHolder<?> getBackingRecipe() {
        return holder;
    }
}
