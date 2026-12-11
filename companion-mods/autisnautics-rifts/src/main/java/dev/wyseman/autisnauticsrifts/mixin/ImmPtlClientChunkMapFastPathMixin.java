package dev.wyseman.autisnauticsrifts.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.chunk_loading.ImmPtlClientChunkMap;

/**
 * ip_aeronautics 2.8.17 {@code ImmPtlClientChunkMap.getChunk/isChunkLoaded}
 * allocate a capturing {@code Function} lambda on every call (passed to
 * {@code readChunkMap(Function)}). Issue #145 measured 241 MB/25s on the
 * EntityCulling CullThread plus 223-289 MB/25s on the render thread.
 * This replicates {@code readChunkMap}'s thread branching inline with no
 * lambda allocation. Behavior is identical to 2.8.17's lambda bodies:
 * main thread reads {@code chunkMapForMainThread} directly; other threads
 * synchronize on {@code chunkMapForOtherThreads}.
 *
 * <p>Pinned to 2.8.17 bytecode (fields {@code chunkMapForMainThread},
 * {@code chunkMapForOtherThreads}, {@code mainThread}, inherited
 * {@code emptyChunk}). Upstream main (2.10.x) still uses capturing lambdas
 * but adds a Sable plot-chunk check before the map read in getChunk; if the
 * pack bumps ip_aeronautics, this mixin must be re-audited for that check.
 * {@code getCopiedChunkList}/{@code getLoadedChunksCount} use non-capturing
 * lambdas (singleton invokedynamic, no per-call allocation) and are left alone.
 */
@Mixin(value = ImmPtlClientChunkMap.class, remap = false)
public abstract class ImmPtlClientChunkMapFastPathMixin {
    @Shadow protected Long2ObjectOpenHashMap<LevelChunk> chunkMapForMainThread;
    @Shadow protected Long2ObjectOpenHashMap<LevelChunk> chunkMapForOtherThreads;
    @Shadow public Thread mainThread;
    // No @Shadow emptyChunk: it is declared private final on the MC superclass
    // ClientChunkCache, not on ImmPtlClientChunkMap. A remap=false shadow on
    // the subclass fails in SRG production ("field emptyChunk was not located").
    // Read it via ClientChunkCacheEmptyChunkAccessor (remapped accessor).

    @Inject(method = "getChunk", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void autisnautics$getChunkNoLambda(int x, int z, ChunkStatus chunkStatus, boolean create, CallbackInfoReturnable<LevelChunk> cir) {
        long pos = ChunkPos.asLong(x, z);
        LevelChunk chunk;
        if (Thread.currentThread() == this.mainThread) {
            chunk = this.chunkMapForMainThread.get(pos);
        } else {
            synchronized (this.chunkMapForOtherThreads) {
                chunk = this.chunkMapForOtherThreads.get(pos);
            }
        }
        LevelChunk fallback = create
            ? ((ClientChunkCacheEmptyChunkAccessor) (Object) this).autisnautics$getEmptyChunk()
            : null;
        cir.setReturnValue(chunk != null ? chunk : fallback);
    }

    @Inject(method = "isChunkLoaded", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void autisnautics$isChunkLoadedNoLambda(int x, int z, CallbackInfoReturnable<Boolean> cir) {
        long pos = ChunkPos.asLong(x, z);
        boolean loaded;
        if (Thread.currentThread() == this.mainThread) {
            loaded = this.chunkMapForMainThread.containsKey(pos);
        } else {
            synchronized (this.chunkMapForOtherThreads) {
                loaded = this.chunkMapForOtherThreads.containsKey(pos);
            }
        }
        cir.setReturnValue(loaded);
    }
}
