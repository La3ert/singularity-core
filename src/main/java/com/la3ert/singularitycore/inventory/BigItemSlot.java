package com.la3ert.singularitycore.inventory;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Menu slot backed by a BigItemHandler on the server and synced via count=1 template + ContainerData exact count.
 * Prevents 1.21.1 ClientboundContainerSetSlotPacket / ItemStack codec errors for counts > 99.
 */
public class BigItemSlot extends Slot {
    private static final SimpleContainer DUMMY_CONTAINER = new SimpleContainer(0);

    private final BigItemHandler handler;
    private final int handlerSlot;
    private final boolean outputOnly;
    private final Predicate<ItemStack> placeValidator;
    private final BooleanSupplier isClientSide;
    private final IntSupplier syncedCountGetter;
    private final IntConsumer syncedCountSetter;
    private final IntSupplier parallelCountSupplier;

    private ItemStack clientTemplate = ItemStack.EMPTY;

    public BigItemSlot(
            BigItemHandler handler,
            int handlerSlot,
            int x,
            int y,
            boolean outputOnly,
            Predicate<ItemStack> placeValidator,
            BooleanSupplier isClientSide,
            IntSupplier syncedCountGetter,
            IntConsumer syncedCountSetter,
            IntSupplier parallelCountSupplier
    ) {
        super(DUMMY_CONTAINER, handlerSlot, x, y);
        this.handler = handler;
        this.handlerSlot = handlerSlot;
        this.outputOnly = outputOnly;
        this.placeValidator = placeValidator;
        this.isClientSide = isClientSide;
        this.syncedCountGetter = syncedCountGetter;
        this.syncedCountSetter = syncedCountSetter;
        this.parallelCountSupplier = parallelCountSupplier;
    }

    public boolean isOutputOnly() {
        return outputOnly;
    }

    public BigItemHandler getHandler() {
        return handler;
    }

    public int getHandlerSlot() {
        return handlerSlot;
    }

    public int getActualCount() {
        if (isClientSide.getAsBoolean()) {
            return clientTemplate.isEmpty() ? 0 : syncedCountGetter.getAsInt();
        }
        return handler.getCount(handlerSlot);
    }

    public int getCapacityForCurrent() {
        ItemStack tmpl = getTemplate();
        return getCapacityForStack(tmpl);
    }

    public int getCapacityForStack(ItemStack stack) {
        int mult = Math.max(1, parallelCountSupplier.getAsInt());
        if (stack.isEmpty()) {
            return (int) Math.min(BigItemHandler.HARD_MAX_COUNT, 64L * mult);
        }
        int maxStack = Math.max(1, stack.getMaxStackSize());
        if (maxStack == 1) {
            return 1;
        }
        return (int) Math.min(BigItemHandler.HARD_MAX_COUNT, (long) maxStack * mult);
    }

    public ItemStack getTemplate() {
        if (isClientSide.getAsBoolean()) {
            return clientTemplate.isEmpty() ? ItemStack.EMPTY : clientTemplate.copyWithCount(1);
        }
        return handler.getTemplate(handlerSlot);
    }

    @Override
    public ItemStack getItem() {
        return getTemplate();
    }

    @Override
    public boolean hasItem() {
        return !getTemplate().isEmpty() && getActualCount() > 0;
    }

    @Override
    public void set(ItemStack stack) {
        if (isClientSide.getAsBoolean()) {
            clientTemplate = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
            if (stack.isEmpty()) {
                syncedCountSetter.accept(0);
            }
            return;
        }
        if (stack.isEmpty()) {
            handler.setStackInSlot(handlerSlot, ItemStack.EMPTY);
        } else {
            handler.setStackInSlot(handlerSlot, stack);
        }
    }

    @Override
    public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
        set(newStack);
    }

    @Override
    public void setChanged() {}

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !outputOnly && !stack.isEmpty() && placeValidator.test(stack);
    }

    @Override
    public boolean mayPickup(Player player) {
        return hasItem();
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.isEmpty() ? 64 : stack.getMaxStackSize();
    }

    @Override
    public ItemStack remove(int amount) {
        return extractAmount(amount);
    }

    public ItemStack extractAmount(int amount) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (isClientSide.getAsBoolean()) {
            int cur = getActualCount();
            if (clientTemplate.isEmpty() || cur <= 0) {
                return ItemStack.EMPTY;
            }
            int take = Math.min(amount, Math.min(cur, Math.max(1, clientTemplate.getMaxStackSize())));
            ItemStack out = clientTemplate.copyWithCount(take);
            int next = cur - take;
            syncedCountSetter.accept(next);
            if (next <= 0) {
                clientTemplate = ItemStack.EMPTY;
            }
            return out;
        }
        return handler.extractItem(handlerSlot, amount, false);
    }

    public int insertAmount(ItemStack stack, int amount) {
        if (outputOnly || stack.isEmpty() || amount <= 0 || !placeValidator.test(stack)) {
            return 0;
        }
        if (isClientSide.getAsBoolean()) {
            int limit = getCapacityForStack(stack);
            int cur = getActualCount();
            if (clientTemplate.isEmpty() || cur <= 0) {
                int add = Math.min(amount, limit);
                if (add <= 0) {
                    return 0;
                }
                clientTemplate = stack.copyWithCount(1);
                syncedCountSetter.accept(add);
                return add;
            }
            if (!ItemStack.isSameItemSameComponents(clientTemplate, stack)) {
                return 0;
            }
            int space = limit - cur;
            if (space <= 0) {
                return 0;
            }
            int add = Math.min(amount, space);
            syncedCountSetter.accept(cur + add);
            return add;
        }
        ItemStack probe = stack.copyWithCount(amount);
        ItemStack leftover = handler.insertItem(handlerSlot, probe, false);
        return amount - leftover.getCount();
    }
}
