package dev.wyseman.littletilescompat.mixin;

import dev.wyseman.littletilescompat.client.LittleClientLeakGuard;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.util.thread.ProcessorMailbox;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import team.creative.littletiles.client.level.LittleAnimationHandlerClient;
import team.creative.littletiles.common.entity.LittleEntity;

import java.util.Collections;
import java.util.Iterator;
import java.util.Queue;
import java.util.concurrent.PriorityBlockingQueue;

@Mixin(value = LittleAnimationHandlerClient.class, remap = false)
public abstract class LittleAnimationHandlerClientMixin {

    @Shadow
    @Final
    private SectionBufferBuilderPool bufferPool;

    @Shadow
    private volatile boolean closed;

    @Shadow
    @Final
    private PriorityBlockingQueue<?> toBatchHighPriority;

    @Shadow
    @Final
    private Queue<?> toBatchLowPriority;

    @Shadow
    @Final
    private Queue<Runnable> toUpload;

    @Shadow
    @Final
    private ProcessorMailbox<Runnable> mailbox;

    @Inject(method = "unload", at = @At("TAIL"))
    private void ltc$freeNativeBuffersOnUnload(CallbackInfo ci) {
        if (this.closed) {
            return;
        }
        this.closed = true;
        if (this.toBatchHighPriority != null) {
            this.toBatchHighPriority.clear();
        }
        if (this.toBatchLowPriority != null) {
            this.toBatchLowPriority.clear();
        }
        if (this.toUpload != null) {
            this.toUpload.clear();
        }
        if (this.mailbox != null) {
            try {
                this.mailbox.close();
            } catch (Throwable ignored) {
            }
        }
        int freed = LittleClientLeakGuard.freeBufferPool(this.bufferPool);
        if (freed > 0) {
            LittleClientLeakGuard.LOGGER.debug("[LittleTilesCompat] Freed {} native SectionBufferBuilderPack(s) on LittleAnimationHandlerClient unload", freed);
        }
    }

    @Inject(method = "iterator", at = @At("HEAD"), cancellable = true)
    private void ltc$emptyIteratorWhenClosed(CallbackInfoReturnable<Iterator<LittleEntity>> cir) {
        if (this.closed) {
            cir.setReturnValue(Collections.emptyIterator());
        }
    }

    @Inject(
            method = {
                    "tick(Lnet/neoforged/neoforge/client/event/RenderLevelStageEvent;)V",
                    "renderChunkLayer(Lnet/neoforged/neoforge/client/event/RenderLevelStageEvent;)V"
            },
            at = @At("HEAD"),
            cancellable = true
    )
    private void ltc$skipWhenClosed(RenderLevelStageEvent event, CallbackInfo ci) {
        if (this.closed) {
            ci.cancel();
        }
    }
}
