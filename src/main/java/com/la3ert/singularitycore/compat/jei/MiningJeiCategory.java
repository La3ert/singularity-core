package com.la3ert.singularitycore.compat.jei;

import java.util.List;
import java.util.Locale;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe.ResolvedOre;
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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.crafting.Ingredient;

public class MiningJeiCategory implements IRecipeCategory<MiningRecipe> {
    public static final RecipeType<MiningRecipe> RECIPE_TYPE =
            RecipeType.create(SingularityCore.MOD_ID, "mining", MiningRecipe.class);

    private static final Ingredient DRILL_HEADS_INGREDIENT =
            Ingredient.of(ItemTags.create(ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "drill_heads")));

    private final IDrawable icon;

    public MiningJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(ModItems.VIRTUAL_MINER_ITEM.get());
    }

    @Override
    public RecipeType<MiningRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.singularitycore.virtual_miner");
    }

    @Override
    public int getWidth() {
        return 134;
    }

    @Override
    public int getHeight() {
        return 54;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MiningRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, 3, 6)
                .setStandardSlotBackground()
                .addIngredients(recipe.probe());

        builder.addSlot(RecipeIngredientRole.CATALYST, 3, 25)
                .setStandardSlotBackground()
                .addIngredients(DRILL_HEADS_INGREDIENT);

        List<ResolvedOre> resolved = recipe.resolveOutputs();
        for (int i = 0; i < 8; i++) {
            int col = i % 4;
            int row = i / 4;
            var slot = builder.addOutputSlot(56 + col * 18, 5 + row * 18).setStandardSlotBackground();
            if (i < resolved.size()) {
                ResolvedOre ore = resolved.get(i);
                String pct = String.format(Locale.ROOT, "%.1f%%", ore.probability() * 100.0);
                slot.addItemStack(ore.stack())
                        .addRichTooltipCallback((view, tooltip) -> {
                            tooltip.add(Component.translatable("jei.singularitycore.mining.chance", pct)
                                    .withStyle(ChatFormatting.GOLD));
                            tooltip.add(Component.translatable("jei.singularitycore.mining.yield_range")
                                    .withStyle(ChatFormatting.GRAY));
                        });
            }
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MiningRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(Math.max(10, recipe.time())).setPosition(26, 15);
    }

    @Override
    public void draw(MiningRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        String info = EnergyFormat.formatFe(recipe.energy()) + "  •  " + recipe.time() + " t";
        guiGraphics.drawString(Minecraft.getInstance().font, info, 2, 45, 0xFBBF24, false);
    }
}
