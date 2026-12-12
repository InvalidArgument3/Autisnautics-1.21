package dev.autisnautics.voxysettings.mixin;
import dev.autisnautics.voxysettings.Lifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.util.SharedIndexBuffer", remap = false)
public abstract class SharedIndexTrackingMixin {
    @Inject(method = "<init>(ZZ)V", at = @At("RETURN"), remap = false)
    private void voxySettings$track(boolean bytes, boolean bb, CallbackInfo ci) { Lifecycle.trackSharedIndexes(); }
    @Inject(method = "<init>(Z)V", at = @At("RETURN"), remap = false)
    private void voxySettings$trackByte(boolean bytes, CallbackInfo ci) { Lifecycle.trackSharedIndexes(); }
    @Inject(method = "<init>()V", at = @At("RETURN"), remap = false)
    private void voxySettings$trackDefault(CallbackInfo ci) { Lifecycle.trackSharedIndexes(); }
}
