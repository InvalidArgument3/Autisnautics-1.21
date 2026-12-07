package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.Harness;
import com.kompot.adventurersharness.harness.HarnessFuel;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.taint.item.ItemEssentiaCrystal;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * Scoped Vis Crystal fuel support for Thaumaturge-line harnesses
 * (ThaumaturgeHarnessItem, GreatwoodHarnessItem, ThaumaturgeWarriorHarnessItem).
 *
 * Accepts energy/fire-themed thaumaturge:essentia_crystal aspects alongside normal
 * burnables (coal = 1600 ticks, Thaumaturge Alumentum = 4800 ticks):
 * - thaumaturge:ignis         (Primal Fire)                  ->  800 ticks (0.5x coal)
 * - thaumaturge:lux           (Aer + Ignis, Radiance)        ->  800 ticks (0.5x coal)
 * - thaumaturge:praecantatio  (Potentia + Aer, Arcane Magic) -> 1200 ticks (0.75x coal)
 * - thaumaturge:potentia      (Ordo + Ignis, Pure Energy)    -> 1600 ticks (1.0x coal)
 * - thaumaturge:auram         (Praecantatio + Aer, Aura Vis) -> 2400 ticks (1.5x coal)
 *
 * Non-Thaumaturge harnesses and vanilla furnaces are completely unaffected.
 */
public final class ThaumaturgeCrystalFuel {
    private static final Map<ResourceLocation, Integer> CRYSTAL_BURN_TIMES = Map.of(
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "ignis"), 800,
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "lux"), 800,
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "praecantatio"), 1200,
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "potentia"), 1600,
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "auram"), 2400
    );

    private ThaumaturgeCrystalFuel() {
    }

    public static boolean supportsCrystalFuel(ItemStack harness) {
        if (harness == null || harness.isEmpty()) {
            return false;
        }
        Item item = harness.getItem();
        return item instanceof ThaumaturgeHarnessItem
                || item instanceof GreatwoodHarnessItem
                || item instanceof ThaumaturgeWarriorHarnessItem;
    }

    public static int crystalBurnTime(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof ItemEssentiaCrystal)) {
            return 0;
        }
        Holder<IAspect> aspect = ItemEssentiaCrystal.aspectOf(stack);
        if (aspect == null) {
            return 0;
        }
        ResourceLocation id = aspect.unwrapKey().map(ResourceKey::location).orElse(null);
        if (id == null) {
            return 0;
        }
        return CRYSTAL_BURN_TIMES.getOrDefault(id, 0);
    }

    public static boolean isCrystalFuel(ItemStack stack) {
        return crystalBurnTime(stack) > 0;
    }

    public static int burnTimeFor(ItemStack harness, ItemStack fuel) {
        int vanilla = HarnessFuel.burnTime(fuel);
        if (vanilla > 0) {
            return vanilla;
        }
        if (supportsCrystalFuel(harness)) {
            return crystalBurnTime(fuel);
        }
        return 0;
    }

    public static boolean isFuelFor(ItemStack harness, ItemStack fuel) {
        return burnTimeFor(harness, fuel) > 0;
    }

    /**
     * Handles bundle-style right-clicking a Thaumaturge harness onto a crystal fuel stack in a slot.
     */
    public static boolean tryBundleInsertOnOther(ItemStack harness, Slot slot, ClickAction action, Player player) {
        if (harness.getCount() != 1 || action != ClickAction.SECONDARY || !Harness.burnsFuel(harness)) {
            return false;
        }
        ItemStack slotItem = slot.getItem();
        if (slotItem.isEmpty() || !isCrystalFuel(slotItem)) {
            return false;
        }
        int canTake = HarnessFuel.insert(harness.copy(), slotItem.copy());
        if (canTake <= 0) {
            return false;
        }
        ItemStack taken = slot.safeTake(canTake, canTake, player);
        if (taken.isEmpty()) {
            return false;
        }
        HarnessFuel.insert(harness, taken);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return true;
    }

    /**
     * Handles bundle-style right-clicking a carried crystal fuel stack onto a Thaumaturge harness in a slot.
     */
    public static boolean tryBundleInsertOtherOnMe(
            ItemStack harness,
            ItemStack carried,
            Slot slot,
            ClickAction action,
            Player player,
            SlotAccess access
    ) {
        if (harness.getCount() != 1
                || action != ClickAction.SECONDARY
                || !slot.allowModification(player)
                || !Harness.burnsFuel(harness)
                || carried.isEmpty()
                || !isCrystalFuel(carried)) {
            return false;
        }
        int inserted = HarnessFuel.insert(harness, carried);
        if (inserted <= 0) {
            return false;
        }
        carried.shrink(inserted);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return true;
    }
}
