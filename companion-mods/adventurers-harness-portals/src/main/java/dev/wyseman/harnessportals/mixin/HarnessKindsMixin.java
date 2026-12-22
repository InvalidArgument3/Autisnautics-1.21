package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.harness.HarnessKinds;
import dev.wyseman.harnessportals.BlazeHarnessItem;
import dev.wyseman.harnessportals.CopperHarnessItem;
import dev.wyseman.harnessportals.DiamondWarriorHarnessItem;
import dev.wyseman.harnessportals.GreatwoodHarnessItem;
import dev.wyseman.harnessportals.PsidustHarnessItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HarnessKinds.class, remap = false)
public abstract class HarnessKindsMixin {
    @Inject(method = "arms(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$customArms(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(CopperHarnessItem.COPPER_ARMS);
        } else if (stack.getItem() instanceof GreatwoodHarnessItem) {
            cir.setReturnValue(GreatwoodHarnessItem.GREATWOOD_ARMS);
        } else if (stack.getItem() instanceof PsidustHarnessItem) {
            cir.setReturnValue(PsidustHarnessItem.PSIDUST_ARMS);
        }
    }

    @Inject(method = "selection(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$customSelection(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(0);
        } else if (stack.getItem() instanceof GreatwoodHarnessItem) {
            cir.setReturnValue(GreatwoodHarnessItem.GREATWOOD_SELECTION);
        } else if (stack.getItem() instanceof PsidustHarnessItem) {
            cir.setReturnValue(PsidustHarnessItem.PSIDUST_SELECTION);
        }
    }

    @Inject(method = "reach(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$customReach(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof GreatwoodHarnessItem) {
            cir.setReturnValue(GreatwoodHarnessItem.GREATWOOD_REACH);
        } else if (stack.getItem() instanceof PsidustHarnessItem) {
            cir.setReturnValue(PsidustHarnessItem.PSIDUST_REACH);
        }
    }

    @Inject(method = "combat(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$customNoCombat(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof CopperHarnessItem
                || stack.getItem() instanceof GreatwoodHarnessItem
                || stack.getItem() instanceof PsidustHarnessItem) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "ranged(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$customNoRanged(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof BlazeHarnessItem) {
            // the Blaze Burner Harness carries Create potato cannons: ranged mode is built in (see PotatoCannonGuns)
            cir.setReturnValue(true);
        } else if (stack.getItem() instanceof CopperHarnessItem
                || stack.getItem() instanceof GreatwoodHarnessItem
                || stack.getItem() instanceof PsidustHarnessItem) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "weaponSlots(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"), cancellable = true)
    private static void harnessPortals$limitWeaponSlots(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof BlazeHarnessItem) {
            cir.setReturnValue(Math.min(BlazeHarnessItem.CANNON_SLOTS, HarnessKinds.arms(stack)));
        } else if (stack.getItem() instanceof CopperHarnessItem
                || stack.getItem() instanceof GreatwoodHarnessItem
                || stack.getItem() instanceof PsidustHarnessItem) {
            cir.setReturnValue(0);
        } else if (stack.getItem() instanceof DiamondWarriorHarnessItem && cir.getReturnValueI() > 1) {
            cir.setReturnValue(1);
        }
    }

    @Inject(method = "ammoColumns(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$customNoAmmo(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof BlazeHarnessItem) {
            cir.setReturnValue(BlazeHarnessItem.AMMO_COLUMNS);
        } else if (stack.getItem() instanceof CopperHarnessItem
                || stack.getItem() instanceof GreatwoodHarnessItem
                || stack.getItem() instanceof PsidustHarnessItem) {
            cir.setReturnValue(0);
        }
    }
}
