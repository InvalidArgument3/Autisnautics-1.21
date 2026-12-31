package dev.wyseman.packfixes.mixin;

import dev.wyseman.packfixes.HarnessDigContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.kompot.adventurersharness.ability.HarnessMining", remap = false)
abstract class HarnessDigMixin {
    @Inject(method = "dig", at = @At("HEAD"), remap = false)
    private static void packfixes$enterDig(CallbackInfoReturnable<Boolean> cir) {
        HarnessDigContext.ACTIVE.set(Boolean.TRUE);
    }

    @Inject(method = "dig", at = @At("RETURN"), remap = false)
    private static void packfixes$exitDig(CallbackInfoReturnable<Boolean> cir) {
        HarnessDigContext.ACTIVE.remove();
    }
}
