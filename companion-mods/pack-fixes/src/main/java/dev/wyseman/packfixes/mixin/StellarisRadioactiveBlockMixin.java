package dev.wyseman.packfixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.st0x0ef.stellaris.common.blocks.entities.RadioactiveBlockEntity", remap = false)
abstract class StellarisRadioactiveBlockMixin {
    // Disable Stellaris block radiation aura so NuclearCraft rads are the single radiation system.
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void packfixes$skipBlockRadiation(CallbackInfo ci) {
        ci.cancel();
    }
}
