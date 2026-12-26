package dev.autis.shipcost.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.autis.shipcost.PhysicsTimer;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Immersive Portals cancels this method and steps every dimension from the first call, so wrap the
 * whole method: that covers its shared step as well as Sable's own.
 */
@Mixin(value = ServerSubLevelContainer.class, remap = false)
public abstract class ShipTickTimerMixin {
    @WrapMethod(method = "tick")
    private void shipcost$time(Operation<Void> original) {
        if (!PhysicsTimer.running) {
            original.call();
            return;
        }
        long start = System.nanoTime();
        try {
            original.call();
        } finally {
            PhysicsTimer.nanos += System.nanoTime() - start;
        }
    }
}
