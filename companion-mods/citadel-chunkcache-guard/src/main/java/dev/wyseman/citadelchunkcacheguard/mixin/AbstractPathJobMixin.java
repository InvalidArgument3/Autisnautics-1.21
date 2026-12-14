package dev.wyseman.citadelchunkcacheguard.mixin;

import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.pathjobs.AbstractPathJob;
import dev.wyseman.citadelchunkcacheguard.ChunkCacheGuardAccess;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits {@link AbstractPathJob#call()} and {@link AbstractPathJob#search()} to return
 * {@code null} immediately when the job's {@code ChunkCache} was clamped empty as oversized.
 */
@Mixin(value = AbstractPathJob.class, remap = false)
public abstract class AbstractPathJobMixin {

    @Shadow
    protected LevelReader world;

    @Inject(method = "call()Lnet/minecraft/world/level/pathfinder/Path;", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$abortOversizedCall(CallbackInfoReturnable<Path> cir) {
        if (this.world instanceof ChunkCacheGuardAccess guard && guard.citadelChunkCacheGuard$isOversized()) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "search()Lnet/minecraft/world/level/pathfinder/Path;", at = @At("HEAD"), cancellable = true, remap = false)
    private void citadelChunkCacheGuard$abortOversizedSearch(CallbackInfoReturnable<Path> cir) {
        if (this.world instanceof ChunkCacheGuardAccess guard && guard.citadelChunkCacheGuard$isOversized()) {
            cir.setReturnValue(null);
        }
    }
}
