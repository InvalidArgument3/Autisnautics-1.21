package dev.wyseman.autisnauticsrifts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Raises Voxy's WorldEngine idle shutdown timeout from 10 seconds (10_000 ms) to
 * 10 minutes (600_000 ms).
 *
 * On dedicated servers there is no client VoxyRenderSystem holding a persistent ref
 * on active WorldEngines, so a 10s idle timeout causes Voxy's Active World Cleaner
 * to shut down Overworld / Deep Sea databases every 15-50s, forcing 350-1000ms
 * synchronous Server-thread stalls when reopening them moments later.
 */
@Mixin(targets = "me.cortex.voxy.common.world.WorldEngine", remap = false)
public abstract class VoxyIdleWorldTimeoutMixin {
    @ModifyConstant(
        method = "isWorldIdle",
        constant = @Constant(longValue = 10000L),
        remap = false,
        require = 0
    )
    private long autisnautics$extendIdleWorldTimeout(long original) {
        return 600_000L;
    }
}
