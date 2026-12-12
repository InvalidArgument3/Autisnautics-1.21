package dev.autisnautics.voxysettings.mixin;

import dev.autisnautics.voxysettings.Lifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "me.cortex.voxy.client.config.VoxyConfigScreenPages", remap = false)
public abstract class MasterLifecycleMixin {
    @Inject(method = "lambda$registerConfigLate$2", at = @At("HEAD"), remap = false)
    private static void voxySettings$enable(Boolean enabled, CallbackInfo ci) {
        if (enabled) Lifecycle.ensureStreams();
    }
    @Inject(method = "lambda$registerConfigLate$2", at = @At(value = "INVOKE", target = "Lme/cortex/voxy/commonImpl/VoxyCommon;shutdownInstance()V"), remap = false)
    private static void voxySettings$beforeShutdown(Boolean enabled, CallbackInfo ci) {
        Lifecycle.shutdownSecondaries();
        Lifecycle.clearReturnedResources();
        Lifecycle.releaseStreams();
    }
}
