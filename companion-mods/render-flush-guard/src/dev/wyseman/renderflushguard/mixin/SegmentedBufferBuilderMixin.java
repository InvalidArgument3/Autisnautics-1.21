package dev.wyseman.renderflushguard.mixin;

import net.irisshaders.batchedentityrendering.impl.SegmentedBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coalesces redundant Iris buffer clears (#145 item 1).
 *
 * <p>{@code FullyBufferedMultiBufferSource.endBatch()} ends by calling
 * {@code SegmentedBufferBuilder.clearBuffers(int)} on every builder, and
 * {@code clearBuffers} runs a {@code removeIf} whose predicate calls
 * {@code ByteBufferBuilderHolder.deleteOrClear(int)} ->
 * {@code System.currentTimeMillis()} per holder. GadgetsNGizmos, Immersive
 * Engineering, Theurgy, OctoLib and Iris itself each call {@code endBatch()}
 * on a render stage every frame, so after the first flush most repeats clear
 * buffers nobody drew into since the last clear.
 *
 * <p>{@code getBuffer} is the only entry that can put vertices into a
 * builder, so if it has not run since the previous {@code clearBuffers} the
 * holders are already cleared; skipping the repeat only delays the
 * time-based idle-holder expiry ({@code deleteOrClear} vs the clear-time
 * budget) by one flush. A flush that follows real drawing still runs: the
 * draw went through {@code getBuffer}.
 */
@Mixin(value = SegmentedBufferBuilder.class, remap = false)
public class SegmentedBufferBuilderMixin {

    @Unique
    private boolean renderflushguard$drawnSinceClear;

    @Inject(method = "getBuffer", at = @At("RETURN"), remap = false)
    private void renderflushguard$markDrawn(
        net.minecraft.client.renderer.RenderType type,
        CallbackInfoReturnable<com.mojang.blaze3d.vertex.VertexConsumer> cir
    ) {
        this.renderflushguard$drawnSinceClear = true;
    }

    @Inject(method = "clearBuffers", at = @At("HEAD"), cancellable = true, remap = false)
    private void renderflushguard$skipEmptyClear(int clearTimeMs, CallbackInfo ci) {
        if (!this.renderflushguard$drawnSinceClear) {
            ci.cancel();
            return;
        }
        this.renderflushguard$drawnSinceClear = false;
    }
}
