package dev.autisnautics.voxysettings.mixin;
import dev.autisnautics.voxysettings.Lifecycle;
import me.cortex.voxy.client.core.rendering.util.DownloadStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.util.DownloadStream", remap = false)
public abstract class DownloadStreamTrackingMixin {
    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void voxySettings$track(long size, CallbackInfo ci) { Lifecycle.track((DownloadStream)(Object)this); }
}
