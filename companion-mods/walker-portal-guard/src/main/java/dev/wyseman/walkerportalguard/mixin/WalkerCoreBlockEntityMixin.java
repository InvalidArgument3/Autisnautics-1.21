package dev.wyseman.walkerportalguard.mixin;

import dev.letitwalk.content.WalkerCoreBlockEntity;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.wyseman.walkerportalguard.ConstraintAnchorGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WalkerCoreBlockEntity.class, remap = false)
public abstract class WalkerCoreBlockEntityMixin {

    @Inject(method = "tickOnSubLevel", at = @At("HEAD"))
    private void wpg$sanitizeStalePlots(ServerSubLevel sub, CallbackInfo ci) {
        ConstraintAnchorGuard.sanitizeStalePlots((WalkerCoreBlockEntity) (Object) this, sub);
    }
}
