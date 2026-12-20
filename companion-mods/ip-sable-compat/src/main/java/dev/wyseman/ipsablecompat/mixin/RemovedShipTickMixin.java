package dev.wyseman.ipsablecompat.mixin;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Removal is processed after ship ticks, including in IP's fused physics loop. */
@Mixin(value = ServerSubLevel.class, remap = false)
public abstract class RemovedShipTickMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
    private void ipsablecompat$skipRemovedShip(CallbackInfo ci) {
        // Pending heat-map work must not assemble fragments from a dead plot.
        // Leave container removal and its observers to run in their normal phase.
        if (((ServerSubLevel) (Object) this).isRemoved()) ci.cancel();
    }
}
