package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.harness.HarnessKinds;
import dev.wyseman.harnessportals.CopperHarnessItem;
import dev.wyseman.harnessportals.DiamondWarriorHarnessItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HarnessKinds.class, remap = false)
public abstract class HarnessKindsMixin {
    @Inject(method = "arms(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$copperArms(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(CopperHarnessItem.COPPER_ARMS);
        }
    }

    @Inject(method = "selection(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$copperNoSelection(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "combat(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$copperNoCombat(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "ranged(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$copperNoRanged(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "weaponSlots(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"), cancellable = true)
    private static void harnessPortals$limitWeaponSlots(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(0);
        } else if (stack.getItem() instanceof DiamondWarriorHarnessItem && cir.getReturnValueI() > 1) {
            cir.setReturnValue(1);
        }
    }

    @Inject(method = "ammoColumns(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private static void harnessPortals$copperNoAmmo(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof CopperHarnessItem) {
            cir.setReturnValue(0);
        }
    }
}
