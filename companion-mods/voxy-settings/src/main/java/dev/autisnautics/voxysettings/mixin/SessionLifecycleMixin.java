package dev.autisnautics.voxysettings.mixin;

import dev.autisnautics.voxysettings.Lifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "me.cortex.voxy.client.ClientSessionEvents", remap = false)
public abstract class SessionLifecycleMixin {
    @Inject(method = "sessionStart", at = @At("HEAD"), remap = false)
    private static void voxySettings$start(CallbackInfo ci) {
        if (me.cortex.voxy.common.config.VoxyConfig.CONFIG.enabled) Lifecycle.ensureStreams();
    }
    @Inject(method = "sessionEnd", at = @At(value = "INVOKE", target = "Lme/cortex/voxy/commonImpl/VoxyCommon;shutdownInstance()V"), remap = false)
    private static void voxySettings$beforeShutdown(CallbackInfo ci) {
        Lifecycle.shutdownSecondaries();
        Lifecycle.clearReturnedResources();
        Lifecycle.releaseStreams();
    }
}
