package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.harness.HarnessKinds;
import dev.wyseman.harnessportals.DiamondWarriorHarnessItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HarnessKinds.class, remap = false)
public abstract class HarnessKindsMixin {
    @Inject(method = "weaponSlots(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"), cancellable = true)
    private static void harnessPortals$limitDiamondWarriorGunSlots(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof DiamondWarriorHarnessItem && cir.getReturnValueI() > 1) {
            cir.setReturnValue(1);
        }
    }
}
