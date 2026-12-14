package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.ChunkCache;
import dev.wyseman.citadelchunkcacheguard.ChunkCacheGuard;
import dev.wyseman.citadelchunkcacheguard.ChunkCacheGuardAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Guards {@link ChunkCache}'s constructor before {@code new LevelChunk[i - chunkX + 1][j - chunkZ + 1]}.
 *
 * <p>When the requested chunk span exceeds {@link ChunkCacheGuard#MAX_CHUNK_SPAN} (or is invalid / overflows),
 * {@code chunkX} and {@code chunkZ} are reset to {@code 0} and {@code i}/{@code j} are clamped to {@code -1}.
 * The original constructor then allocates {@code new LevelChunk[0][0]}, sets {@code empty = true}, skips the
 * chunk-loading loop entirely ({@code 0 <= -1} is false), and initializes all final fields normally.
 * All {@code ChunkCache} read accessors already bounds-check against {@code chunkArray.length == 0}.
 */
@Mixin(value = ChunkCache.class, remap = false)
public abstract class ChunkCacheMixin implements ChunkCacheGuardAccess {

    @Shadow
    protected int chunkX;

    @Shadow
    protected int chunkZ;

    @Unique
    private boolean citadelChunkCacheGuard$oversized;

    @ModifyVariable(
        method = "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;ILnet/minecraft/world/level/dimension/DimensionType;)V",
        at = @At("STORE"),
        index = 6,
        remap = false
    )
    private int citadelChunkCacheGuard$clampEndChunkX(
        int endChunkX,
        Level worldIn,
        BlockPos posFromIn,
        BlockPos posToIn,
        int subIn,
        DimensionType type
    ) {
        if (ChunkCacheGuard.isOversized(posFromIn, posToIn, subIn)) {
            this.citadelChunkCacheGuard$oversized = true;
            this.chunkX = 0;
            this.chunkZ = 0;
            ChunkCacheGuard.logOversized(posFromIn, posToIn, subIn);
            return -1;
        }
        return endChunkX;
    }

    @ModifyVariable(
        method = "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;ILnet/minecraft/world/level/dimension/DimensionType;)V",
        at = @At("STORE"),
        index = 7,
        remap = false
    )
    private int citadelChunkCacheGuard$clampEndChunkZ(
        int endChunkZ,
        Level worldIn,
        BlockPos posFromIn,
        BlockPos posToIn,
        int subIn,
        DimensionType type
    ) {
        if (this.citadelChunkCacheGuard$oversized) {
            return -1;
        }
        return endChunkZ;
    }

    @Override
    public boolean citadelChunkCacheGuard$isOversized() {
        return this.citadelChunkCacheGuard$oversized;
    }
}
