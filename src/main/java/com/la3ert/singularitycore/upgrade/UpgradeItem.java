package com.la3ert.singularitycore.upgrade;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class UpgradeItem extends Item implements IUpgradeModule {
    private final UpgradeType type;
    private final UpgradeTier tier;

    public UpgradeItem(UpgradeType type, UpgradeTier tier, Properties properties) {
        super(properties.stacksTo(1));
        this.type = type;
        this.tier = tier;
    }

    @Override
    public UpgradeType getUpgradeType() {
        return type;
    }

    @Override
    public UpgradeTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.singularitycore.tier", tier.getTier())
                .withStyle(style -> style.withColor(tier.getColor())));

        if (type == UpgradeType.PARALLEL) {
            tooltip.add(Component.translatable("tooltip.singularitycore.upgrade_parallel", tier.getParallelCount())
                    .withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.singularitycore.upgrade_parallel_desc")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            if (tier.isInstantOneTick()) {
                tooltip.add(Component.translatable("tooltip.singularitycore.upgrade_speed_instant")
                        .withStyle(ChatFormatting.GOLD));
            } else {
                tooltip.add(Component.translatable("tooltip.singularitycore.upgrade_speed", tier.getSpeedMultiplier())
                        .withStyle(ChatFormatting.AQUA));
            }
            tooltip.add(Component.translatable("tooltip.singularitycore.upgrade_energy_mult",
                            String.format(Locale.ROOT, "×%.2f", tier.getSpeedEnergyMultiplier()))
                    .withStyle(ChatFormatting.GRAY));
        }

        tooltip.add(Component.translatable("tooltip.singularitycore.upgrade_hint")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
