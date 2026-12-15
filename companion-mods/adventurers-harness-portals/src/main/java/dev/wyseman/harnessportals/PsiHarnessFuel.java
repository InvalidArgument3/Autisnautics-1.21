package dev.wyseman.harnessportals;

import com.kompot.adventurersharness.harness.Harness;
import com.kompot.adventurersharness.harness.HarnessFuel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * Scoped Psi-material fuel support for Psi-line harnesses
 * (PsidustHarnessItem, PsimetalHarnessItem, PsiWarriorHarnessItem).
 *
 * Accepts Psi catalysts alongside normal burnables and Backtanks:
 * - psi:psidust           ->  800 ticks (0.5x coal)
 * - psi:ebony_substance   -> 1600 ticks (1.0x coal)
 * - psi:ivory_substance   -> 1600 ticks (1.0x coal)
 * - psi:psigem            -> 3200 ticks (2.0x coal)
 * - psi:psidust_block     -> 7200 ticks (4.5x coal, 9x psidust)
 *
 * Non-Psi harnesses and vanilla furnaces are completely unaffected.
 */
public final class PsiHarnessFuel {
    private static final Map<ResourceLocation, Integer> PSI_BURN_TIMES = Map.of(
            ResourceLocation.fromNamespaceAndPath("psi", "psidust"), 800,
            ResourceLocation.fromNamespaceAndPath("psi", "ebony_substance"), 1600,
            ResourceLocation.fromNamespaceAndPath("psi", "ivory_substance"), 1600,
            ResourceLocation.fromNamespaceAndPath("psi", "psigem"), 3200,
            ResourceLocation.fromNamespaceAndPath("psi", "psidust_block"), 7200
    );

    private PsiHarnessFuel() {
    }

    public static boolean supportsPsiFuel(ItemStack harness) {
        return harness != null && !harness.isEmpty() && harness.getItem() instanceof PsiHarnessTiered;
    }

    public static int psiBurnTime(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return PSI_BURN_TIMES.getOrDefault(id, 0);
    }

    public static boolean isPsiFuel(ItemStack stack) {
        return psiBurnTime(stack) > 0;
    }

    public static int burnTimeFor(ItemStack harness, ItemStack fuel) {
        if (BlazeHeat.isBlazeHarness(harness)) {
            return BlazeHeat.burnTime(fuel);
        }
        int vanilla = HarnessFuel.burnTime(fuel);
        if (vanilla > 0) {
            return vanilla;
        }
        if (ThaumaturgeCrystalFuel.supportsCrystalFuel(harness)) {
            return ThaumaturgeCrystalFuel.crystalBurnTime(fuel);
        }
        if (supportsPsiFuel(harness)) {
            return psiBurnTime(fuel);
        }
        return 0;
    }

    public static boolean isFuelFor(ItemStack harness, ItemStack fuel) {
        return burnTimeFor(harness, fuel) > 0;
    }

    public static boolean tryBundleInsertOnOther(ItemStack harness, Slot slot, ClickAction action, Player player) {
        if (harness.getCount() != 1 || action != ClickAction.SECONDARY || !Harness.burnsFuel(harness)) {
            return false;
        }
        ItemStack slotItem = slot.getItem();
        if (slotItem.isEmpty() || !isPsiFuel(slotItem)) {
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
                || !isPsiFuel(carried)) {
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
