package dev.autisnautics.voxysettings.mixin;
import dev.autisnautics.voxysettings.Lifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "me.cortex.voxy.client.core.VoxyRenderSystem", remap = false)
public abstract class RenderShutdownMixin {
    @Inject(method = "shutdown", at = @At("HEAD"), remap = false)
    private void voxySettings$flushUploads(CallbackInfo ci) { Lifecycle.flushUploads(); }
}
