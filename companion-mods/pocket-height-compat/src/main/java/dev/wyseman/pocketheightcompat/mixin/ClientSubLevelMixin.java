package dev.wyseman.pocketheightcompat.mixin;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientSubLevel.class, remap = false)
public abstract class ClientSubLevelMixin {
    @Shadow
    private SubLevelRenderData renderData;

    @Inject(
        method = "onRemove",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/sublevel/render/SubLevelRenderData;close()V"
        ),
        cancellable = true
    )
    private void autis$guardNullRenderDataOnRemove(CallbackInfo ci) {
        if (this.renderData == null) {
            ci.cancel();
        }
    }
}
