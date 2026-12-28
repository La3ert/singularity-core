package com.la3ert.singularitycore.compat.jei;

import java.util.Locale;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.smelter.recipe.OreSmeltingRecipe;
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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public class OreSmeltingJeiCategory implements IRecipeCategory<OreSmeltingRecipe> {
    public static final RecipeType<OreSmeltingRecipe> RECIPE_TYPE =
            RecipeType.create(SingularityCore.MOD_ID, "ore_smelting", OreSmeltingRecipe.class);

    private static final Ingredient CATALYSTS_INGREDIENT =
            Ingredient.of(ItemTags.create(ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "fortune_catalysts")));

    private final IDrawable icon;

    public OreSmeltingJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(ModItems.ORE_SMELTER_ITEM.get());
    }

    @Override
    public RecipeType<OreSmeltingRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.singularitycore.ore_smelter");
    }

    @Override
    public int getWidth() {
        return 122;
    }

    @Override
    public int getHeight() {
        return 52;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, OreSmeltingRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(3, 5)
                .setStandardSlotBackground()
                .addIngredients(recipe.input());

        builder.addSlot(RecipeIngredientRole.CATALYST, 3, 24)
                .setStandardSlotBackground()
                .addIngredients(CATALYSTS_INGREDIENT);

        ItemStack mainOut = recipe.resolveOutput();
        if (!mainOut.isEmpty()) {
            builder.addOutputSlot(59, 14)
                    .setOutputSlotBackground()
                    .addItemStack(mainOut)
                    .addRichTooltipCallback((view, tooltip) -> {
                        tooltip.add(Component.translatable("jei.singularitycore.smelter.base_range")
                                .withStyle(ChatFormatting.GRAY));
                        tooltip.add(Component.translatable("jei.singularitycore.smelter.catalyst_range")
                                .withStyle(ChatFormatting.GOLD));
                    });
        }

        ItemStack bp = recipe.resolveByproduct();
        double chance = recipe.getByproductChance();
        if (!bp.isEmpty() && chance > 0.0) {
            String pct = String.format(Locale.ROOT, "%.1f%%", chance * 100.0);
            builder.addOutputSlot(81, 14)
                    .setStandardSlotBackground()
                    .addItemStack(bp)
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("jei.singularitycore.smelter.byproduct", pct)
                                    .withStyle(ChatFormatting.AQUA)));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, OreSmeltingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(Math.max(10, recipe.time())).setPosition(27, 14);
    }

    @Override
    public void draw(OreSmeltingRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        String info = EnergyFormat.formatFe(recipe.energy()) + " • " + recipe.time() + "t • 1–2 → 128–512";
        guiGraphics.drawString(Minecraft.getInstance().font, info, 2, 43, 0xFB923C, false);
    }
}
