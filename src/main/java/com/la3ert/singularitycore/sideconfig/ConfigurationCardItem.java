package com.la3ert.singularitycore.sideconfig;

import java.util.List;

import com.la3ert.singularitycore.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class ConfigurationCardItem extends Item {
    public ConfigurationCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ISideConfigurable configurable)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()) {
            SideConfigCardData data = new SideConfigCardData(
                    configurable.getSideConfig().pack(),
                    configurable.getConfigurableTranslationKey()
            );
            stack.set(ModDataComponents.SIDE_CONFIG_CARD.get(), data);
            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.45F);
            player.displayClientMessage(
                    Component.translatable("message.singularitycore.config_card.copied", configurable.getConfigurableName())
                            .withStyle(ChatFormatting.AQUA),
                    true
            );
            return InteractionResult.CONSUME;
        }

        SideConfigCardData cardData = stack.get(ModDataComponents.SIDE_CONFIG_CARD.get());
        if (cardData == null) {
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            if (player != null) {
                player.displayClientMessage(
                        Component.translatable("message.singularitycore.config_card.empty")
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
            }
            return InteractionResult.CONSUME;
        }

        configurable.getSideConfig().copyFromSanitized(cardData.toConfig(), configurable);
        configurable.onSideConfigChanged();
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.55F, 0.95F);
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable("message.singularitycore.config_card.applied", configurable.getConfigurableName())
                            .withStyle(ChatFormatting.GREEN),
                    true
            );
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.has(ModDataComponents.SIDE_CONFIG_CARD.get())) {
            if (!level.isClientSide()) {
                stack.remove(ModDataComponents.SIDE_CONFIG_CARD.get());
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS, 0.5F, 0.8F);
                player.displayClientMessage(
                        Component.translatable("message.singularitycore.config_card.cleared")
                                .withStyle(ChatFormatting.GRAY),
                        true
                );
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SideConfigCardData data = stack.get(ModDataComponents.SIDE_CONFIG_CARD.get());
        if (data == null) {
            tooltip.add(Component.translatable("tooltip.singularitycore.config_card.empty")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.singularitycore.config_card.hint_empty")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        tooltip.add(Component.translatable("tooltip.singularitycore.config_card.source",
                        Component.translatable(data.sourceTranslationKey()).withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GRAY));

        MachineSideConfig config = data.toConfig();

        // Item sides
        MutableComponent itemLine = Component.translatable("tooltip.singularitycore.config_card.items_prefix")
                .withStyle(ChatFormatting.AQUA);
        boolean anyItem = false;
        for (RelativeSide side : RelativeSide.values()) {
            SideMode mode = config.getMode(SideChannel.ITEM, side);
            if (mode == SideMode.NONE) {
                continue;
            }
            if (anyItem) {
                itemLine.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
            }
            anyItem = true;
            itemLine.append(Component.translatable(side.getShortTranslationKey()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable(mode.getTranslationKey())
                            .withStyle(style -> style.withColor(mode.getBorderColor(SideChannel.ITEM))));
        }
        if (!anyItem) {
            itemLine.append(Component.translatable("tooltip.singularitycore.config_card.all_disabled")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(itemLine);

        // Item Auto-I/O
        Component autoInState = Component.translatable(config.isItemAutoInput() ? "gui.singularitycore.on" : "gui.singularitycore.off")
                .withStyle(config.isItemAutoInput() ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY);
        Component autoOutState = Component.translatable(config.isItemAutoOutput() ? "gui.singularitycore.on" : "gui.singularitycore.off")
                .withStyle(config.isItemAutoOutput() ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY);
        tooltip.add(Component.translatable("tooltip.singularitycore.config_card.auto_io", autoInState, autoOutState)
                .withStyle(ChatFormatting.GRAY));

        // Energy summary
        int enabledEnergy = 0;
        for (RelativeSide side : RelativeSide.values()) {
            if (config.getMode(SideChannel.ENERGY, side) != SideMode.NONE) {
                enabledEnergy++;
            }
        }
        MutableComponent energyLine = Component.translatable("tooltip.singularitycore.config_card.energy_prefix")
                .withStyle(ChatFormatting.GREEN);
        if (enabledEnergy == 0) {
            energyLine.append(Component.translatable("tooltip.singularitycore.config_card.all_disabled")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else if (enabledEnergy == RelativeSide.values().length) {
            energyLine.append(Component.translatable("tooltip.singularitycore.config_card.all_input")
                    .withStyle(ChatFormatting.GREEN));
        } else {
            boolean first = true;
            for (RelativeSide side : RelativeSide.values()) {
                SideMode mode = config.getMode(SideChannel.ENERGY, side);
                if (mode == SideMode.NONE) {
                    continue;
                }
                if (!first) {
                    energyLine.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                }
                first = false;
                energyLine.append(Component.translatable(side.getShortTranslationKey())
                        .withStyle(style -> style.withColor(mode.getBorderColor(SideChannel.ENERGY))));
            }
        }
        tooltip.add(energyLine);

        tooltip.add(Component.translatable("tooltip.singularitycore.config_card.hint_filled")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
