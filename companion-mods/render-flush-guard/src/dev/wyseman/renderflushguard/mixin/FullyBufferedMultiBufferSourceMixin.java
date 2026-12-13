package dev.wyseman.renderflushguard.mixin;

import net.irisshaders.batchedentityrendering.impl.FullyBufferedMultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FullyBufferedMultiBufferSource.class, remap = false)
public class FullyBufferedMultiBufferSourceMixin {
    // Iris 1.8.14 scans every holder to choose a 1, 5 or 10 second timeout.
    // Cobblemon can create a fresh layer per draw, making that scan and each
    // subsequent clear expensive. Use the shortest native idle budget directly.
    // Iris still checks lastUse and owns every clear, close and OOM retry.
    @Inject(method = "getTargetClearTime()I", at = @At("HEAD"), cancellable = true, remap = false)
    private void renderflushguard$limitIdleTime(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(1_000);
    }
}
