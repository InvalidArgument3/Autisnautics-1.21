package dev.wyseman.autisnauticsclientperf.mixin;

import com.sablexaeromaps.SublevelMapTexture;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds a 15-tick (0.75 s) minimum re-raster cooldown to SublevelMapTexture.rasterTrigger()
 * after the initial bake. Xaero still draws the cached ship texture smoothly at its live pose
 * every frame; this only stops spinning propellers/bearings from triggering full-plot block
 * scans on the Render thread multiple times per second.
 */
@Mixin(value = SublevelMapTexture.class, remap = false)
public abstract class SublevelMapTextureMixin {

    @Unique
    private static final long AUTISNAUTICS$MIN_RASTER_INTERVAL_TICKS = 15L;

    @Shadow
    private boolean baked;

    @Shadow
    private long lastRasterGameTime;

    @Inject(
        method = "rasterTrigger(Ldev/ryanhcode/sable/sublevel/ClientSubLevel;JLdev/ryanhcode/sable/companion/math/BoundingBox3ic;Ldev/ryanhcode/sable/companion/math/Pose3dc;FI)Ljava/lang/String;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void autisnautics$throttleRasterTrigger(
            ClientSubLevel subLevel,
            long gameTime,
            BoundingBox3ic bounds,
            Pose3dc pose,
            float skyBrightness,
            int caveLayer,
            CallbackInfoReturnable<String> cir
    ) {
        if (this.baked) {
            long elapsed = gameTime - this.lastRasterGameTime;
            if (elapsed >= 0L && elapsed < AUTISNAUTICS$MIN_RASTER_INTERVAL_TICKS) {
                cir.setReturnValue(null);
            }
        }
    }
}
