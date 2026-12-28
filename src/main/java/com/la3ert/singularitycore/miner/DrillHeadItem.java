package com.la3ert.singularitycore.miner;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Consumable tiered drill head (T1-T8) whose yield and durability scale into late game.
 * Supports automatic insertion via ME Interface / pipes when the Virtual Miner slot is empty.
 */
public class DrillHeadItem extends Item {
    private final DrillTier tier;

    public DrillHeadItem(DrillTier tier, Properties properties) {
        super(properties.stacksTo(1).durability(tier.getDefaultDurability()));
        this.tier = tier;
    }

    public DrillTier getTier() {
        return tier;
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return tier.getDurability();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.getDamageValue() > 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.singularitycore.tier", tier.getTier())
                .withStyle(style -> style.withColor(tier.getColor())));
        tooltip.add(Component.translatable("tooltip.singularitycore.drill_yield", tier.getYield())
                .withStyle(ChatFormatting.AQUA));
        int max = Math.max(1, getMaxDamage(stack));
        int remaining = Math.max(0, max - stack.getDamageValue());
        tooltip.add(Component.translatable("tooltip.singularitycore.drill_durability",
                        formatCount(remaining), formatCount(max))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.singularitycore.drill_autofeed")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String formatCount(int value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }
}
