package com.la3ert.singularitycore.compat.jei;

import java.util.Arrays;
import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.machine.recipe.AlloySmeltingRecipe;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.util.EnergyFormat;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

public class AlloySmeltingJeiCategory implements IRecipeCategory<AlloySmeltingRecipe> {
    public static final RecipeType<AlloySmeltingRecipe> RECIPE_TYPE =
            RecipeType.create(SingularityCore.MOD_ID, "alloy_smelting", AlloySmeltingRecipe.class);

    private final IDrawable icon;

    public AlloySmeltingJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(ModItems.ALLOY_SMELTER_ITEM.get());
    }

    @Override
    public RecipeType<AlloySmeltingRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.singularitycore.alloy_smelter");
    }

    @Override
    public int getWidth() {
        return 108;
    }

    @Override
    public int getHeight() {
        return 48;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AlloySmeltingRecipe recipe, IFocusGroup focuses) {
        List<SizedIngredient> ingredients = recipe.ingredients();
        for (int i = 0; i < 4; i++) {
            int col = i % 2;
            int row = i / 2;
            var slot = builder.addInputSlot(col * 18 + 1, row * 18 + 1).setStandardSlotBackground();
            if (i < ingredients.size()) {
                SizedIngredient sized = ingredients.get(i);
                List<ItemStack> stacks = Arrays.stream(sized.getItems())
                        .map(s -> s.copyWithCount(sized.count()))
                        .toList();
                slot.addItemStacks(stacks);
            }
        }
        builder.addOutputSlot(75, 10).setOutputSlotBackground().addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, AlloySmeltingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(Math.max(10, recipe.time())).setPosition(43, 10);
    }

    @Override
    public void draw(AlloySmeltingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        String info = EnergyFormat.formatFe(recipe.energy()) + "  •  " + recipe.time() + " t";
        guiGraphics.drawString(Minecraft.getInstance().font, info, 1, 39, 0x38BDF8, false);
    }
}
