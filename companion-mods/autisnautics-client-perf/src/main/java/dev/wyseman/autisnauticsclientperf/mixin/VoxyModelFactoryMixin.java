package dev.wyseman.autisnauticsclientperf.mixin;

import dev.wyseman.autisnauticsclientperf.VoxyBakeryReleasable;
import me.cortex.voxy.client.core.model.ModelFactory;
import me.cortex.voxy.client.core.model.bakery.SoftwareModelTextureBakery;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.ConcurrentLinkedDeque;

@Mixin(value = ModelFactory.class, remap = false)
public abstract class VoxyModelFactoryMixin {
    @Unique private static final long AUTIS$IDLE_RELEASE_NANOS = 5_000_000_000L;

    @Shadow @Final public SoftwareModelTextureBakery bakery2;
    @Shadow @Final private ConcurrentLinkedDeque<?> bakeQueue;

    @Inject(method = "processAllThings", at = @At("TAIL"))
    private void autis$releaseBakeryTextureWhenIdle(CallbackInfo ci) {
        if (this.bakeQueue.isEmpty() && this.bakery2 instanceof VoxyBakeryReleasable releasable) {
            releasable.autis$releaseIfIdle(AUTIS$IDLE_RELEASE_NANOS);
        }
    }
}
