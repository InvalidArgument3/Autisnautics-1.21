package dev.wyseman.resizeguard.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GLFW callbacks may arrive on Ixeris's event thread; framebuffer work must not. */
@Mixin(value = Window.class, priority = 2000)
public abstract class WindowResizeMixin {
    @Shadow private void onFramebufferResize(long window, int width, int height) {
        throw new AssertionError("shadow");
    }

    @Inject(method = "onFramebufferResize", at = @At("HEAD"), cancellable = true)
    private void autis$queueResize(long window, int width, int height, CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread()) {
            RenderSystem.recordRenderCall(() -> this.onFramebufferResize(window, width, height));
            ci.cancel();
        }
    }
}
