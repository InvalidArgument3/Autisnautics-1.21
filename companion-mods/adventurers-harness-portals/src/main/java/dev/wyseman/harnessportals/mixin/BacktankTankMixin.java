package dev.wyseman.harnessportals.mixin;

import com.kompot.adventurersharness.harness.Harness;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows all Adventurer's Harness items (including leather, iron, gold, diamond,
 * diamond warrior, etc.) to equip and be fueled by a Create Backtank, rather
 * than restricting the tank slot to CreateHarnessItem and Netherite tier.
 */
@Mixin(targets = "com.kompot.createharness.BacktankTank", remap = false)
public abstract class BacktankTankMixin {
    @Inject(method = "hasSlot", at = @At("HEAD"), cancellable = true)
    private void harnessportals$allowAllHarnesses(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (Harness.is(stack)) {
            cir.setReturnValue(true);
        }
    }
}
