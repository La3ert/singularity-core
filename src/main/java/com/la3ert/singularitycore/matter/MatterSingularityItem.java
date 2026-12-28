package com.la3ert.singularitycore.matter;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class MatterSingularityItem extends Item {
    private final MatterTier tier;

    public MatterSingularityItem(MatterTier tier, Properties properties) {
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
    }
}
