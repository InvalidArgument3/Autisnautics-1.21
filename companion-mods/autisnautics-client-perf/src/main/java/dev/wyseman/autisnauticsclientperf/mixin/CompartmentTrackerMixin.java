package dev.wyseman.autisnauticsclientperf.mixin;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fast-paths CompartmentTracker.getLiedBlockState() with an immediate sealedBounds AABB check
 * before calling state.isAir() / getFluidState() / blocksMotion() / findSealedSublevel().
 */
@Mixin(value = CompartmentTracker.class, remap = false)
public abstract class CompartmentTrackerMixin {

    @Shadow
    private static volatile AABB sealedBounds;

    @Inject(
        method = "getLiedBlockState(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/state/BlockState;",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void autisnautics$fastBoundsReject(
            Level level,
            BlockPos pos,
            BlockState state,
            CallbackInfoReturnable<BlockState> cir
    ) {
        AABB bounds = sealedBounds;
        if (bounds == null) {
            cir.setReturnValue(state);
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        if (x < bounds.minX || x >= bounds.maxX
                || y < bounds.minY || y >= bounds.maxY
                || z < bounds.minZ || z >= bounds.maxZ) {
            cir.setReturnValue(state);
        }
    }
}
