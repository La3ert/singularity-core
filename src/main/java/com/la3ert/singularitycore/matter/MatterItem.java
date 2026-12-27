package com.la3ert.singularitycore.matter;

import java.util.List;

import com.la3ert.singularitycore.util.EnergyFormat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class MatterItem extends Item {
    private final MatterTier tier;

    public MatterItem(MatterTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public MatterTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.singularitycore.tier", tier.getTier())
                .withStyle(style -> style.withColor(tier.getColor())));
        tooltip.add(Component.translatable("tooltip.singularitycore.matter_cost",
                EnergyFormat.formatFe(tier.getEnergyCost()))
                .withStyle(ChatFormatting.GRAY));
    }
}
