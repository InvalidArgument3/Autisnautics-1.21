package dev.wyseman.packfixes.mixin;

import dev.wyseman.packfixes.HarnessDigContext;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "tschipp.carryon.events.CommonEvents", remap = false)
abstract class CarryOnBreakMixin {
    @Inject(method = "onBreakBlock", at = @At("HEAD"), cancellable = true, remap = false)
    private static void packfixes$allowHarnessDig(BlockEvent.BreakEvent event, CallbackInfo ci) {
        if (Boolean.TRUE.equals(HarnessDigContext.ACTIVE.get())) {
            ci.cancel();
        }
    }
}
