package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.VoxyConfigHelper;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Short-circuits Voxy's LevelRenderer.voxy$createRenderer() immediately when Voxy
 * is disabled (enabled=false or enableRendering=false), preventing per-frame
 * CrossDimPortalManager/logger work when Sodium's MixinDefaultChunkRenderer
 * attempts lazy creation on a disabled client.
 */
@Mixin(value = LevelRenderer.class, priority = 1500)
public abstract class VoxyLevelRendererGuardMixin {
    @Inject(
        method = "voxy$createRenderer()V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0
    )
    private void autisnautics$skipCreateRendererWhenDisabled(CallbackInfo ci) {
        if (!VoxyConfigHelper.isRenderingEnabled()) {
            ci.cancel();
        }
    }
}
