package com.la3ert.singularitycore.matter;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class SingularityAlloyItem extends Item {
    private final SingularityAlloyTier tier;

    public SingularityAlloyItem(SingularityAlloyTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public SingularityAlloyTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.singularitycore.tier", tier.getTier())
                .withStyle(style -> style.withColor(tier.getColor())));
    }
}
