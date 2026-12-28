package com.la3ert.singularitycore.compat.jei;

import java.util.Collection;
import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.machine.recipe.AlloySmeltingRecipe;
import com.la3ert.singularitycore.machine.recipe.PressingRecipe;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe;
import com.la3ert.singularitycore.smelter.recipe.OreSmeltingRecipe;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.registry.ModRecipes;
import com.la3ert.singularitycore.sideconfig.ISideConfigScreen;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public class SingularityJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "jei_plugin");

    public SingularityJeiPlugin() {}

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new AlloySmeltingJeiCategory(guiHelper),
                new PressingJeiCategory(guiHelper),
                new MiningJeiCategory(guiHelper),
                new OreSmeltingJeiCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        List<AlloySmeltingRecipe> recipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.ALLOY_SMELTING.get())
                .stream()
                .map(RecipeHolder::value)
                .toList();
        registration.addRecipes(AlloySmeltingJeiCategory.RECIPE_TYPE, recipes);

        List<PressingRecipe> pressingRecipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.PRESSING.get())
                .stream()
                .map(RecipeHolder::value)
                .toList();
        registration.addRecipes(PressingJeiCategory.RECIPE_TYPE, pressingRecipes);

        List<MiningRecipe> miningRecipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.MINING.get())
                .stream()
                .map(RecipeHolder::value)
                .filter(r -> !r.resolveOutputs().isEmpty())
                .toList();
        registration.addRecipes(MiningJeiCategory.RECIPE_TYPE, miningRecipes);

        List<OreSmeltingRecipe> smeltingRecipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.ORE_SMELTING.get())
                .stream()
                .map(RecipeHolder::value)
                .filter(r -> !r.resolveOutput().isEmpty())
                .toList();
        registration.addRecipes(OreSmeltingJeiCategory.RECIPE_TYPE, smeltingRecipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.ELECTRIC_FURNACE_ITEM.get(), RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(ModItems.ALLOY_SMELTER_ITEM.get(), AlloySmeltingJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(ModItems.INDUSTRIAL_PRESS_ITEM.get(), PressingJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(ModItems.VIRTUAL_MINER_ITEM.get(), MiningJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(ModItems.ORE_SMELTER_ITEM.get(), OreSmeltingJeiCategory.RECIPE_TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGlobalGuiHandler(new IGlobalGuiHandler() {
            @Override
            public Collection<Rect2i> getGuiExtraAreas() {
                if (Minecraft.getInstance().screen instanceof ISideConfigScreen sideScreen) {
                    return sideScreen.getSideConfigExtraAreas();
                }
                return List.of();
            }
        });
    }
}
