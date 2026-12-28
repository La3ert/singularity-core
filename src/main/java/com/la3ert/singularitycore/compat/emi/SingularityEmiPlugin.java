package com.la3ert.singularitycore.compat.emi;

import java.util.List;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.machine.recipe.AlloySmeltingRecipe;
import com.la3ert.singularitycore.machine.recipe.PressingRecipe;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe;
import com.la3ert.singularitycore.miner.recipe.MiningRecipe.ResolvedOre;
import com.la3ert.singularitycore.smelter.recipe.OreSmeltingRecipe;
import com.la3ert.singularitycore.registry.ModItems;
import com.la3ert.singularitycore.registry.ModRecipes;
import com.la3ert.singularitycore.sideconfig.ISideConfigScreen;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

@EmiEntrypoint
public class SingularityEmiPlugin implements EmiPlugin {
    public static final EmiRecipeCategory ALLOY_SMELTING_CATEGORY = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "alloy_smelting"),
            EmiStack.of(ModItems.ALLOY_SMELTER_ITEM.get())
    );
    public static final EmiRecipeCategory PRESSING_CATEGORY = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "pressing"),
            EmiStack.of(ModItems.INDUSTRIAL_PRESS_ITEM.get())
    );
    public static final EmiRecipeCategory MINING_CATEGORY = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "mining"),
            EmiStack.of(ModItems.VIRTUAL_MINER_ITEM.get())
    );
    public static final EmiRecipeCategory ORE_SMELTING_CATEGORY = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "ore_smelting"),
            EmiStack.of(ModItems.ORE_SMELTER_ITEM.get())
    );

    public SingularityEmiPlugin() {}

    @Override
    public void register(EmiRegistry registry) {
        registry.addGenericExclusionArea((screen, consumer) -> {
            if (screen instanceof ISideConfigScreen sideScreen) {
                for (Rect2i rect : sideScreen.getSideConfigExtraAreas()) {
                    consumer.accept(new Bounds(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight()));
                }
            }
        });

        registry.addWorkstation(VanillaEmiRecipeCategories.SMELTING, EmiStack.of(ModItems.ELECTRIC_FURNACE_ITEM.get()));

        registry.addCategory(ALLOY_SMELTING_CATEGORY);
        registry.addWorkstation(ALLOY_SMELTING_CATEGORY, EmiStack.of(ModItems.ALLOY_SMELTER_ITEM.get()));
        for (RecipeHolder<AlloySmeltingRecipe> holder : registry.getRecipeManager().getAllRecipesFor(ModRecipes.ALLOY_SMELTING.get())) {
            registry.addRecipe(new AlloySmeltingEmiRecipe(ALLOY_SMELTING_CATEGORY, holder));
        }

        registry.addCategory(PRESSING_CATEGORY);
        registry.addWorkstation(PRESSING_CATEGORY, EmiStack.of(ModItems.INDUSTRIAL_PRESS_ITEM.get()));
        for (RecipeHolder<PressingRecipe> holder : registry.getRecipeManager().getAllRecipesFor(ModRecipes.PRESSING.get())) {
            registry.addRecipe(new PressingEmiRecipe(PRESSING_CATEGORY, holder));
        }

        registry.addCategory(MINING_CATEGORY);
        registry.addWorkstation(MINING_CATEGORY, EmiStack.of(ModItems.VIRTUAL_MINER_ITEM.get()));
        for (RecipeHolder<MiningRecipe> holder : registry.getRecipeManager().getAllRecipesFor(ModRecipes.MINING.get())) {
            List<ResolvedOre> resolved = holder.value().resolveOutputs();
            if (!resolved.isEmpty()) {
                registry.addRecipe(new MiningEmiRecipe(MINING_CATEGORY, holder, resolved));
            }
        }

        registry.addCategory(ORE_SMELTING_CATEGORY);
        registry.addWorkstation(ORE_SMELTING_CATEGORY, EmiStack.of(ModItems.ORE_SMELTER_ITEM.get()));
        for (RecipeHolder<OreSmeltingRecipe> holder : registry.getRecipeManager().getAllRecipesFor(ModRecipes.ORE_SMELTING.get())) {
            var out = holder.value().resolveOutput();
            if (!out.isEmpty()) {
                registry.addRecipe(new OreSmeltingEmiRecipe(ORE_SMELTING_CATEGORY, holder, out, holder.value().resolveByproduct()));
            }
        }
    }
}
