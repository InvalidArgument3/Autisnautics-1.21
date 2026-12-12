package dev.autisnautics.voxysettings.mixin;

import dev.autisnautics.voxysettings.Settings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "me.cortex.voxy.client.core.RenderResourceReuse", remap = false)
public abstract class GeometryBudgetMixin {
    @Inject(method = "getGeometryBufferSize", at = @At("HEAD"), cancellable = true, remap = false)
    private static void voxySettings$budget(CallbackInfoReturnable<Long> cir) {
        int mib = Settings.get().geometryMiB;
        if (mib != 0) cir.setReturnValue((long) mib * 1024 * 1024);
    }
}
