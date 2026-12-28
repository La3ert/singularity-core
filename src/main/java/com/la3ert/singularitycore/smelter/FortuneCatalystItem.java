package com.la3ert.singularitycore.smelter;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Reusable Fortune Catalyst (T1-T8) multiplying ore smelting yield randomly (e.g. T1: 1-4, T8: 128-512)
 * while increasing FE usage. Has no durability, is not consumed, and is hidden from pipes/automation.
 */
public class FortuneCatalystItem extends Item {
    private final FortuneCatalystTier tier;

    public FortuneCatalystItem(FortuneCatalystTier tier, Properties properties) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public FortuneCatalystTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.singularitycore.tier", tier.getTier())
                .withStyle(style -> style.withColor(tier.getColor())));
        tooltip.add(Component.translatable("tooltip.singularitycore.catalyst_range",
                        tier.getMinYield(), tier.getMaxYield())
                .withStyle(ChatFormatting.GOLD));
        String multStr = String.format(Locale.ROOT, "×%.1f", tier.getEnergyMult());
        tooltip.add(Component.translatable("tooltip.singularitycore.catalyst_energy_mult", multStr)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.singularitycore.catalyst_not_consumed")
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.singularitycore.catalyst_hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
