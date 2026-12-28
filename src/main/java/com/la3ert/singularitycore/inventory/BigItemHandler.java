package com.la3ert.singularitycore.inventory;

import java.util.Arrays;
import java.util.function.BiPredicate;
import java.util.function.IntSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * 1.21.1-safe deep item inventory whose per-slot capacity scales dynamically (maxStack * parallelCount).
 * Stores count=1 template ItemStacks and separate int counts so NBT never violates the 1.21.1 count<=99 codec cap.
 * If capacity shrinks (e.g. Parallelism Module removed), existing items stay safe (soft cap: no new inserts until below cap).
 */
public class BigItemHandler implements IItemHandlerModifiable {
    public static final int HARD_MAX_COUNT = 65_535;

    private final int size;
    private final IntSupplier multiplierSupplier;
    private final BiPredicate<Integer, ItemStack> validator;
    private final Runnable onChanged;

    private final ItemStack[] templates;
    private final int[] counts;

    public BigItemHandler(
            int size,
            IntSupplier multiplierSupplier,
            BiPredicate<Integer, ItemStack> validator,
            Runnable onChanged
    ) {
        this.size = size;
        this.multiplierSupplier = multiplierSupplier;
        this.validator = validator;
        this.onChanged = onChanged;
        this.templates = new ItemStack[size];
        this.counts = new int[size];
        Arrays.fill(this.templates, ItemStack.EMPTY);
    }

    public int getMultiplier() {
        return Math.max(1, multiplierSupplier.getAsInt());
    }

    public int getCapacityFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return (int) Math.min(HARD_MAX_COUNT, 64L * getMultiplier());
        }
        int maxStack = Math.max(1, stack.getMaxStackSize());
        if (maxStack == 1) {
            return 1;
        }
        return (int) Math.min(HARD_MAX_COUNT, (long) maxStack * getMultiplier());
    }

    public int getCount(int slot) {
        validateSlot(slot);
        return templates[slot].isEmpty() ? 0 : counts[slot];
    }

    public ItemStack getTemplate(int slot) {
        validateSlot(slot);
        if (templates[slot].isEmpty() || counts[slot] <= 0) {
            return ItemStack.EMPTY;
        }
        return templates[slot].copyWithCount(1);
    }

    @Override
    public int getSlots() {
        return size;
    }

    /**
     * Returns an in-memory ItemStack with exact count so external mods (AE2 Storage Bus, Jade, recipes)
     * see the full stored amount. Never serialize this stack directly without chunking <= 64.
     */
    @Override
    public ItemStack getStackInSlot(int slot) {
        validateSlot(slot);
        if (templates[slot].isEmpty() || counts[slot] <= 0) {
            return ItemStack.EMPTY;
        }
        return templates[slot].copyWithCount(counts[slot]);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        validateSlot(slot);
        if (stack.isEmpty() || stack.getCount() <= 0) {
            templates[slot] = ItemStack.EMPTY;
            counts[slot] = 0;
        } else {
            templates[slot] = stack.copyWithCount(1);
            counts[slot] = Math.min(HARD_MAX_COUNT, stack.getCount());
        }
        onChanged.run();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        validateSlot(slot);
        if (!isItemValid(slot, stack)) {
            return stack;
        }
        return insertInternalCore(slot, stack, stack.getCount(), simulate);
    }

    public int insertInternal(int slot, ItemStack prototype, int amount, boolean simulate) {
        if (prototype.isEmpty() || amount <= 0) {
            return 0;
        }
        validateSlot(slot);
        ItemStack leftover = insertInternalCore(slot, prototype, amount, simulate);
        return amount - leftover.getCount();
    }

    public int insertStackedInternal(ItemStack prototype, int amount) {
        if (prototype.isEmpty() || amount <= 0) {
            return 0;
        }
        int remaining = amount;
        for (int i = 0; i < size && remaining > 0; i++) {
            if (!templates[i].isEmpty() && ItemStack.isSameItemSameComponents(templates[i], prototype)) {
                remaining -= insertInternal(i, prototype, remaining, false);
            }
        }
        for (int i = 0; i < size && remaining > 0; i++) {
            if (templates[i].isEmpty()) {
                remaining -= insertInternal(i, prototype, remaining, false);
            }
        }
        return amount - remaining;
    }

    public int insertStackedValidated(ItemStack stack, int amount) {
        if (stack.isEmpty() || amount <= 0) {
            return 0;
        }
        int remaining = amount;
        for (int i = 0; i < size && remaining > 0; i++) {
            if (!templates[i].isEmpty()
                    && ItemStack.isSameItemSameComponents(templates[i], stack)
                    && isItemValid(i, stack)) {
                remaining = insertInternalCore(i, stack, remaining, false).getCount();
            }
        }
        for (int i = 0; i < size && remaining > 0; i++) {
            if (templates[i].isEmpty() && isItemValid(i, stack)) {
                remaining = insertInternalCore(i, stack, remaining, false).getCount();
            }
        }
        return amount - remaining;
    }

    private ItemStack insertInternalCore(int slot, ItemStack prototype, int amount, boolean simulate) {
        int limit = getCapacityFor(prototype);
        if (templates[slot].isEmpty() || counts[slot] <= 0) {
            int toAdd = Math.min(amount, limit);
            if (toAdd <= 0) {
                return prototype.copyWithCount(amount);
            }
            if (!simulate) {
                templates[slot] = prototype.copyWithCount(1);
                counts[slot] = toAdd;
                onChanged.run();
            }
            int rem = amount - toAdd;
            return rem <= 0 ? ItemStack.EMPTY : prototype.copyWithCount(rem);
        }

        if (!ItemStack.isSameItemSameComponents(templates[slot], prototype)) {
            return prototype.copyWithCount(amount);
        }

        // Soft cap: if existing count already exceeds shrunk limit, accept 0 without losing items.
        int space = limit - counts[slot];
        if (space <= 0) {
            return prototype.copyWithCount(amount);
        }
        int toAdd = Math.min(amount, space);
        if (!simulate) {
            counts[slot] += toAdd;
            onChanged.run();
        }
        int rem = amount - toAdd;
        return rem <= 0 ? ItemStack.EMPTY : prototype.copyWithCount(rem);
    }

    /**
     * External extraction clamped to template.getMaxStackSize() (<= 64) so downstream vanilla/modded
     * containers and 1.21.1 ItemStack codecs never receive oversized stacks.
     */
    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        validateSlot(slot);
        if (templates[slot].isEmpty() || counts[slot] <= 0) {
            return ItemStack.EMPTY;
        }
        int maxExtract = Math.min(amount, Math.min(counts[slot], Math.max(1, templates[slot].getMaxStackSize())));
        ItemStack out = templates[slot].copyWithCount(maxExtract);
        if (!simulate) {
            counts[slot] -= maxExtract;
            if (counts[slot] <= 0) {
                templates[slot] = ItemStack.EMPTY;
                counts[slot] = 0;
            }
            onChanged.run();
        }
        return out;
    }

    public int shrinkInternal(int slot, int amount) {
        if (amount <= 0) {
            return 0;
        }
        validateSlot(slot);
        if (templates[slot].isEmpty() || counts[slot] <= 0) {
            return 0;
        }
        int take = Math.min(amount, counts[slot]);
        counts[slot] -= take;
        if (counts[slot] <= 0) {
            templates[slot] = ItemStack.EMPTY;
            counts[slot] = 0;
        }
        onChanged.run();
        return take;
    }

    public int countAvailableSpace(ItemStack prototype) {
        if (prototype.isEmpty()) {
            return 0;
        }
        int limit = getCapacityFor(prototype);
        long space = 0L;
        for (int i = 0; i < size; i++) {
            if (templates[i].isEmpty() || counts[i] <= 0) {
                space += limit;
            } else if (ItemStack.isSameItemSameComponents(templates[i], prototype)) {
                space += Math.max(0, limit - counts[i]);
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, space);
    }

    public boolean isEmpty() {
        for (int i = 0; i < size; i++) {
            if (!templates[i].isEmpty() && counts[i] > 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int getSlotLimit(int slot) {
        validateSlot(slot);
        return getCapacityFor(templates[slot]);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        validateSlot(slot);
        return validator.test(slot, stack);
    }

    public void dropAll(Level level, BlockPos pos) {
        for (int i = 0; i < size; i++) {
            if (templates[i].isEmpty() || counts[i] <= 0) {
                continue;
            }
            int remaining = counts[i];
            int maxStack = Math.max(1, templates[i].getMaxStackSize());
            while (remaining > 0) {
                int chunk = Math.min(remaining, maxStack);
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), templates[i].copyWithCount(chunk));
                remaining -= chunk;
            }
            templates[i] = ItemStack.EMPTY;
            counts[i] = 0;
        }
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < size; i++) {
            if (!templates[i].isEmpty() && counts[i] > 0) {
                CompoundTag entry = new CompoundTag();
                entry.putInt("Slot", i);
                entry.putInt("Count", counts[i]);
                entry.put("Item", templates[i].copyWithCount(1).save(registries));
                list.add(entry);
            }
        }
        tag.put("BigSlots", list);
        return tag;
    }

    public void load(HolderLookup.Provider registries, CompoundTag tag) {
        Arrays.fill(templates, ItemStack.EMPTY);
        Arrays.fill(counts, 0);

        if (tag.contains("BigSlots", Tag.TAG_LIST)) {
            ListTag list = tag.getList("BigSlots", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                int slot = entry.getInt("Slot");
                int count = entry.getInt("Count");
                if (slot >= 0 && slot < size && count > 0 && entry.contains("Item", Tag.TAG_COMPOUND)) {
                    ItemStack parsed = ItemStack.parseOptional(registries, entry.getCompound("Item"));
                    if (!parsed.isEmpty()) {
                        templates[slot] = parsed.copyWithCount(1);
                        counts[slot] = Math.min(HARD_MAX_COUNT, count);
                    }
                }
            }
            return;
        }

        // Backward compatibility with legacy ItemStackHandler NBT ("Items" list).
        if (tag.contains("Items", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                int slot = entry.getInt("Slot");
                if (slot >= 0 && slot < size) {
                    ItemStack parsed = ItemStack.parseOptional(registries, entry);
                    if (!parsed.isEmpty()) {
                        templates[slot] = parsed.copyWithCount(1);
                        counts[slot] = Math.min(HARD_MAX_COUNT, parsed.getCount());
                    }
                }
            }
        }
    }

    private void validateSlot(int slot) {
        if (slot < 0 || slot >= size) {
            throw new IndexOutOfBoundsException("Slot " + slot + " out of range [0, " + size + ")");
        }
    }
}
