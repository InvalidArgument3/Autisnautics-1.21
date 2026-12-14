package dev.wyseman.citadelsablecompat.mixin;

import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.ChunkCache;
import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.PathResult;
import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.pathjobs.AbstractPathJob;
import dev.wyseman.citadelsablecompat.SableAnthillHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = AbstractPathJob.class, remap = false)
public abstract class AbstractPathJobMixin {
    @Shadow @Final protected LevelReader world;
    @Shadow @Final protected BlockPos start;
    @Shadow protected BlockPos end;
    @Shadow @Final protected PathResult result;

    @ModifyArgs(
        method = {
            "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;ILcom/github/alexthe666/citadel/server/entity/pathfinding/raycoms/PathResult;Lnet/minecraft/world/entity/LivingEntity;)V",
            "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;IZLcom/github/alexthe666/citadel/server/entity/pathfinding/raycoms/PathResult;Lnet/minecraft/world/entity/LivingEntity;Lcom/github/alexthe666/citadel/server/entity/pathfinding/raycoms/AbstractAdvancedPathNavigate$RestrictionType;)V"
        },
        at = @At(
            value = "INVOKE",
            target = "Lcom/github/alexthe666/citadel/server/entity/pathfinding/raycoms/ChunkCache;<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;ILnet/minecraft/world/level/dimension/DimensionType;)V"
        )
    )
    private void citadelsablecompat$clampChunkCacheArgs(Args args) {
        citadelsablecompat$guardChunkCacheArgs(args);
    }

    @Unique
    private static void citadelsablecompat$guardChunkCacheArgs(Args args) {
        BlockPos minPos = args.get(1);
        BlockPos maxPos = args.get(2);
        int range = args.get(3);
        if (minPos == null || maxPos == null) {
            return;
        }
        long spanX = Math.abs((long) (maxPos.getX() >> 4) - (long) (minPos.getX() >> 4));
        long spanZ = Math.abs((long) (maxPos.getZ() >> 4) - (long) (minPos.getZ() >> 4));
        if (spanX > SableAnthillHelper.MAX_CHUNK_SPAN
            || spanZ > SableAnthillHelper.MAX_CHUNK_SPAN
            || range > SableAnthillHelper.MAX_CACHE_RANGE
            || range < 0) {
            SableAnthillHelper.logClampedSpan(minPos, maxPos, range, spanX, spanZ);
            args.set(2, minPos);
            args.set(3, 0);
        }
    }

    @Inject(method = "search", at = @At("HEAD"), cancellable = true)
    private void citadelsablecompat$abortOversizedSearch(CallbackInfoReturnable<Path> cir) {
        boolean emptyCache = this.world instanceof ChunkCache cc && cc.isEmpty();
        boolean tooFar = this.start != null && this.end != null
            && this.start.distSqr(this.end) > SableAnthillHelper.MAX_PATH_DIST_SQR;
        if (emptyCache || tooFar) {
            if (this.result != null) {
                this.result.setPathReachesDestination(false);
            }
            cir.setReturnValue(null);
        }
    }
}
