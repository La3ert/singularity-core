package com.la3ert.singularitycore.miner;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Reusable ore probe defining the weighted ore pool mined by the Virtual Miner.
 */
public class OreProbeItem extends Item {
    private final MinerProbeType probeType;

    public OreProbeItem(MinerProbeType probeType, Properties properties) {
        super(properties.stacksTo(1));
        this.probeType = probeType;
    }

    public MinerProbeType getProbeType() {
        return probeType;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.singularitycore.probe." + probeType.getItemId())
                .withStyle(style -> style.withColor(probeType.getColor())));
        tooltip.add(Component.translatable("tooltip.singularitycore.probe_not_consumed")
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.singularitycore.probe_hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
