package dev.wyseman.packfixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.st0x0ef.stellaris.common.effects.RadioactiveEffect", remap = false)
abstract class StellarisRadioactiveEffectMixin {
    // Prevent Stellaris RadioactiveEffect from dealing damage if already active or applied externally.
    @Inject(method = "shouldApplyEffectTickThisTick", at = @At("HEAD"), cancellable = true)
    private void packfixes$disableEffectDamage(int duration, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
