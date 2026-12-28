package com.la3ert.singularitycore.galvanic;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Oxidized anode byproduct produced by the Galvanic Cell; can be carbothermically reduced
 * back into metal ingots in the Alloy Smelter using Coal or Charcoal.
 */
public class MetalOxideItem extends Item {
    private final String chemicalFormula;
    private final int formulaColor;

    public MetalOxideItem(String chemicalFormula, int formulaColor, Properties properties) {
        super(properties);
        this.chemicalFormula = chemicalFormula;
        this.formulaColor = formulaColor;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(chemicalFormula)
                .withStyle(style -> style.withColor(formulaColor)));
        tooltip.add(Component.translatable("tooltip.singularitycore.oxide_byproduct")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.singularitycore.oxide_reduce_hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
