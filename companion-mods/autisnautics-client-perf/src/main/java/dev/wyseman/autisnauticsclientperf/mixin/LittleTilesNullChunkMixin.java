package dev.wyseman.autisnauticsclientperf.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

/**
 * Guards LittleTiles' LittleRenderPipelineType.beforeCompileEnds / endCompile against
 * a null RenderChunkExtender when vanilla SectionCompiler.compile runs on a worker
 * thread (e.g. Sable sublevel or portal section rebuilds) without LittleTiles having
 * bound a chunk extender.
 */
@Pseudo
@Mixin(targets = "team.creative.littletiles.client.render.cache.pipeline.LittleRenderPipelineType", remap = false)
public abstract class LittleTilesNullChunkMixin {
    @Inject(
        method = "beforeCompileEnds(Lteam/creative/littletiles/client/render/mc/RenderChunkExtender;Ljava/util/function/Function;Ljava/util/function/Function;)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private static void autisnautics$guardBeforeCompileEndsNullChunk(
        @Coerce Object chunk,
        Function<?, ?> uploader,
        Function<?, ?> buffers,
        CallbackInfo ci
    ) {
        if (chunk == null) {
            ci.cancel();
        }
    }

    @Inject(
        method = "endCompile(Lteam/creative/littletiles/client/render/mc/RenderChunkExtender;)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private static void autisnautics$guardEndCompileNullChunk(
        @Coerce Object chunk,
        CallbackInfo ci
    ) {
        if (chunk == null) {
            ci.cancel();
        }
    }
}
