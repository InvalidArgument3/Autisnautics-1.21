package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.HarnessData;
import com.kompot.adventurersharness.harness.HarnessFuel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Set;

/**
 * Heat model and fuel rules for the Blaze Burner Adventurer's Harness.
 *
 * Heat levels (derived from the fuel slots, so they are visible on both sides without extra sync):
 * - COLD:        no fuel loaded; the integrated blaze sleeps.
 * - KINDLED:     any fuel loaded; fire/lava immunity.
 * - SUPERHEATED: a Blaze Cake or Blaze Roll is loaded; blue-flame bonuses.
 */
public final class BlazeHeat {
    public enum Level { COLD, KINDLED, SUPERHEATED }

    /** Blaze-kin fuels burn 1.5x as long in the Blaze Harness. */
    private static final Set<ResourceLocation> SUPERHEAT_FUELS = Set.of(
            ResourceLocation.fromNamespaceAndPath("create", "blaze_cake"),
            ResourceLocation.fromNamespaceAndPath("blazinghot", "blaze_roll")
    );

    private static final int CREATIVE_BURN_GUARD = 1_000_000;

    private BlazeHeat() {
    }

    public static boolean isBlazeHarness(ItemStack harness) {
        return harness != null && !harness.isEmpty() && harness.getItem() instanceof BlazeHarnessItem;
    }

    public static boolean isSuperheatFuel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return SUPERHEAT_FUELS.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static boolean isBlazeKin(ItemStack stack) {
        if (isSuperheatFuel(stack)) {
            return true;
        }
        Item item = stack.getItem();
        return item == Items.BLAZE_ROD || item == Items.BLAZE_POWDER;
    }

    /** Burn time of {@code fuel} inside a Blaze Harness (vanilla value, boosted for blaze-kin fuels). */
    public static int burnTime(ItemStack fuel) {
        int vanilla = HarnessFuel.burnTime(fuel);
        if (vanilla > 0 && vanilla < CREATIVE_BURN_GUARD && isBlazeKin(fuel)) {
            return vanilla + vanilla / 2;
        }
        return vanilla;
    }

    public static Level levelOf(ItemStack harness) {
        if (!isBlazeHarness(harness)) {
            return Level.COLD;
        }
        boolean fuel = false;
        for (ItemStack stack : HarnessData.fuel(harness)) {
            if (stack.isEmpty()) {
                continue;
            }
            if (isSuperheatFuel(stack)) {
                return Level.SUPERHEATED;
            }
            fuel = true;
        }
        return fuel ? Level.KINDLED : Level.COLD;
    }
}
