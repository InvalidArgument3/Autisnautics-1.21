package dev.wyseman.autisnauticsrifts.mixin;

import dev.wyseman.autisnauticsrifts.VoxyConfigHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses high-frequency Voxy log spam (and the Throwable.getStackTrace()
 * allocation inside Logger.callClsName()) when:
 * 1. Voxy is disabled (enabled=false or enableRendering=false) and
 *    MixinDefaultChunkRenderer.doRender() retries lazy creation 120+ times/sec.
 * 2. Async Node Manager logs benign "Recieved geometry update but not watching it, discarding".
 */
@Mixin(targets = "me.cortex.voxy.common.Logger", remap = false)
public abstract class VoxyLoggerFilterMixin {
    @Inject(method = "info", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void autisnautics$filterDisabledInfoSpam(Object[] args, CallbackInfoReturnable<String> cir) {
        if (args == null || args.length == 0 || !(args[0] instanceof String msg)) {
            return;
        }
        if (!VoxyConfigHelper.isRenderingEnabled()
            && (msg.startsWith("Voxy render hook saw null renderer")
                || msg.startsWith("Attempting to create Voxy renderer:"))) {
            cir.setReturnValue("");
        }
    }

    @Inject(method = "warn", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void autisnautics$filterNodeManagerWarnSpam(Object[] args, CallbackInfo ci) {
        if (args != null && args.length > 0 && "Recieved geometry update but not watching it, discarding".equals(args[0])) {
            ci.cancel();
        }
    }
}
