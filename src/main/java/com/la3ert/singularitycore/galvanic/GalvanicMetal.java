package com.la3ert.singularitycore.galvanic;

import java.util.function.Supplier;

import com.la3ert.singularitycore.Config;
import com.la3ert.singularitycore.registry.ModItems;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Metals usable as Galvanic Cell electrodes, defined by real standard electrode potentials (E° in V),
 * oxidation valence (z), and molar mass (g/mol) for Faraday's law capacity scaling.
 */
public enum GalvanicMetal {
    ZINC("Zn", -0.76, 2, 65.38, null, "ingots/zinc", null),
    IRON("Fe", -0.44, 2, 55.85, () -> Items.IRON_INGOT, "ingots/iron", () -> ModItems.IRON_OXIDE.get()),
    TIN("Sn", -0.14, 2, 118.71, null, "ingots/tin", () -> ModItems.TIN_OXIDE.get()),
    LEAD("Pb", -0.13, 2, 207.20, null, "ingots/lead", () -> ModItems.LEAD_OXIDE.get()),
    COPPER("Cu", 0.34, 2, 63.55, () -> Items.COPPER_INGOT, "ingots/copper", () -> ModItems.COPPER_OXIDE.get()),
    SILVER("Ag", 0.80, 1, 107.87, null, "ingots/silver", null),
    OSMIUM("Os", 0.85, 4, 190.23, null, "ingots/osmium", () -> ModItems.OSMIUM_OXIDE.get()),
    GOLD("Au", 1.50, 3, 196.97, () -> Items.GOLD_INGOT, "ingots/gold", null);

    private static final double IRON_CHARGE_PER_GRAM = 2.0 / 55.85;
    private static final GalvanicMetal[] VALUES = values();

    private final String symbol;
    private final double standardPotentialV;
    private final int valence;
    private final double molarMass;
    @Nullable
    private final Supplier<Item> directItem;
    private final TagKey<Item> ingotTag;
    @Nullable
    private final Supplier<Item> oxideSupplier;

    GalvanicMetal(
            String symbol,
            double standardPotentialV,
            int valence,
            double molarMass,
            @Nullable Supplier<Item> directItem,
            String commonTagPath,
            @Nullable Supplier<Item> oxideSupplier
    ) {
        this.symbol = symbol;
        this.standardPotentialV = standardPotentialV;
        this.valence = valence;
        this.molarMass = molarMass;
        this.directItem = directItem;
        this.ingotTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", commonTagPath));
        this.oxideSupplier = oxideSupplier;
    }

    public String getSymbol() {
        return symbol;
    }

    public double getStandardPotentialV() {
        return standardPotentialV;
    }

    public int getValence() {
        return valence;
    }

    public double getMolarMass() {
        return molarMass;
    }

    /**
     * Faraday's law charge (A*ticks) per 1 ingot of this metal acting as anode:
     * proportional to z / M (moles of electrons per unit mass).
     */
    public double getFaradayCharge() {
        double relativeSpecificCharge = ((double) valence / molarMass) / IRON_CHARGE_PER_GRAM;
        return Math.max(10.0, Config.GALVANIC_FARADAY_CHARGE_BASE.getAsDouble() * relativeSpecificCharge);
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (directItem != null && stack.is(directItem.get())) {
            return true;
        }
        return stack.is(ingotTag);
    }

    @Nullable
    public Item getOxideItem() {
        return oxideSupplier != null ? oxideSupplier.get() : null;
    }

    public int getSyncId() {
        return ordinal() + 1;
    }

    @Nullable
    public static GalvanicMetal bySyncId(int syncId) {
        if (syncId <= 0 || syncId > VALUES.length) {
            return null;
        }
        return VALUES[syncId - 1];
    }

    @Nullable
    public static GalvanicMetal fromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (GalvanicMetal metal : VALUES) {
            if (metal.matches(stack)) {
                return metal;
            }
        }
        return null;
    }

    public static boolean isElectrode(ItemStack stack) {
        return fromStack(stack) != null;
    }
}
