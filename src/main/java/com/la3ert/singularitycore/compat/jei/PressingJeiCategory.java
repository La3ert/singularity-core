package com.la3ert.singularitycore.compat.jei;

import java.util.Arrays;
import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.machine.recipe.PressingRecipe;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.util.EnergyFormat;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

public class PressingJeiCategory implements IRecipeCategory<PressingRecipe> {
    public static final RecipeType<PressingRecipe> RECIPE_TYPE =
            RecipeType.create(SingularityCore.MOD_ID, "pressing", PressingRecipe.class);

    private final IDrawable icon;

    public PressingJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(ModItems.INDUSTRIAL_PRESS_ITEM.get());
    }

    @Override
    public RecipeType<PressingRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.singularitycore.industrial_press");
    }

    @Override
    public int getWidth() {
        return 118;
    }

    @Override
    public int getHeight() {
        return 40;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PressingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, 1, 5)
                .setStandardSlotBackground()
                .addIngredients(recipe.template());

        SizedIngredient sized = recipe.input();
        List<ItemStack> stacks = Arrays.stream(sized.getItems())
                .map(s -> s.copyWithCount(sized.count()))
                .toList();
        builder.addInputSlot(23, 5)
                .setStandardSlotBackground()
                .addItemStacks(stacks);

        builder.addOutputSlot(79, 5)
                .setOutputSlotBackground()
                .addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, PressingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(Math.max(10, recipe.time())).setPosition(47, 5);
    }

    @Override
    public void draw(PressingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        String info = EnergyFormat.formatFe(recipe.energy()) + "  •  " + recipe.time() + " t";
        guiGraphics.drawString(Minecraft.getInstance().font, info, 1, 29, 0x38BDF8, false);
    }
}
