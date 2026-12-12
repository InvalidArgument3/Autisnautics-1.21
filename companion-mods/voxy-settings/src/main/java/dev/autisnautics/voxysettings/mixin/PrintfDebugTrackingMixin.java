package dev.autisnautics.voxysettings.mixin;
import dev.autisnautics.voxysettings.Lifecycle;
import me.cortex.voxy.client.core.gl.shader.PrintfInjector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "me.cortex.voxy.client.core.rendering.util.PrintfDebugUtil", remap = false)
public abstract class PrintfDebugTrackingMixin {
    @Shadow @Final private static PrintfInjector PRINTF_object;
    @Inject(method = "<clinit>", at = @At("RETURN"), remap = false)
    private static void voxySettings$track(CallbackInfo ci) { if (PRINTF_object != null) Lifecycle.trackPrintf(PRINTF_object); }
}
