package dev.wyseman.autisnauticsclientperf.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
abstract class WindowFramebufferMixin {
    @Shadow protected abstract void onFramebufferResize(long window, int width, int height);

    // A native resize can arrive on the event polling thread. Replay the entire
    // callback so vanilla compares and updates its dimensions on the GL thread
    // before notifying listeners (including Veil).
    @Inject(method = "onFramebufferResize(JII)V", at = @At("HEAD"), cancellable = true, require = 1)
    void autisnautics$deferFramebufferResize(long window, int width, int height, CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread()) {
            RenderSystem.recordRenderCall(() -> onFramebufferResize(window, width, height));
            ci.cancel();
        }
    }
}
