package dev.wyseman.voxyviewguard.mixin;

import dev.wyseman.voxyviewguard.VoxyViewGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gadgets and Gizmos 2.2.3's ViewSceneVoxyConfigMixin targets the wrong package
 * (me.cortex.voxy.client.config.VoxyConfig). In Voxy 0.2.17 the class lives at
 * me.cortex.voxy.common.config.VoxyConfig, so the mixin is silently skipped.
 *
 * Returning false from isRenderingEnabled() while ViewSceneRenderer.isCapturing()
 * prevents Voxy's DefaultChunkRenderer hook from calling LevelRenderer.voxy$createRenderer()
 * during glasses/view capture, which otherwise throws IllegalStateException: Cannot have multiple renderers.
 */
@Pseudo
@Mixin(targets = "me.cortex.voxy.common.config.VoxyConfig", remap = false)
public abstract class VoxyConfigMixin {
    @Inject(method = "isRenderingEnabled", at = @At("HEAD"), cancellable = true)
    private void voxyviewguard$skipDuringViewCapture(CallbackInfoReturnable<Boolean> cir) {
        if (VoxyViewGuard.isViewSceneCapturing()) {
            cir.setReturnValue(false);
        }
    }
}
