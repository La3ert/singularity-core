package com.la3ert.singularitycore.galvanic;

import java.util.Set;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Electrolytes governing internal resistance R_int (Ohms), ionic charge capacity (A*ticks),
 * and aqueous dissolution requirement (mB of water).
 */
public enum GalvanicElectrolyte {
    ORGANIC(2.0, 250.0, 0),
    SALT(0.8, 600.0, 250),
    REDSTONE(0.6, 900.0, 250),
    SULFUR(0.4, 1_200.0, 250);

    private static final Set<Item> ORGANIC_ITEMS = Set.of(
            Items.POTATO,
            Items.APPLE,
            Items.SWEET_BERRIES,
            Items.GLOW_BERRIES,
            Items.MELON_SLICE,
            Items.BEETROOT
    );

    private static final TagKey<Item> TAG_SALT =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "dusts/salt"));
    private static final TagKey<Item> TAG_REDSTONE =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "dusts/redstone"));
    private static final TagKey<Item> TAG_SULFUR =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "dusts/sulfur"));

    private final double resistanceOhms;
    private final double chargeCapacity;
    private final int waterCostMb;

    GalvanicElectrolyte(double resistanceOhms, double chargeCapacity, int waterCostMb) {
        this.resistanceOhms = resistanceOhms;
        this.chargeCapacity = chargeCapacity;
        this.waterCostMb = waterCostMb;
    }

    public double getResistanceOhms() {
        return resistanceOhms;
    }

    public double getChargeCapacity() {
        return chargeCapacity;
    }

    public int getWaterCostMb() {
        return waterCostMb;
    }

    public boolean requiresWater() {
        return waterCostMb > 0;
    }

    @Nullable
    public static GalvanicElectrolyte fromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (ORGANIC_ITEMS.contains(stack.getItem())) {
            return ORGANIC;
        }
        if (stack.is(TAG_SALT)) {
            return SALT;
        }
        if (stack.is(Items.REDSTONE) || stack.is(TAG_REDSTONE)) {
            return REDSTONE;
        }
        if (stack.is(TAG_SULFUR)) {
            return SULFUR;
        }
        return null;
    }

    public static boolean isElectrolyte(ItemStack stack) {
        return fromStack(stack) != null;
    }
}
