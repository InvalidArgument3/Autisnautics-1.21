package dev.wyseman.autisnauticsclientperf.mixin;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pigcart.particlerain.ParticleSpawner;

/**
 * Skips Particle Rain's tickBlockFX() when invoked from Sable's sublevel plot animateTick pass,
 * avoiding duplicate weather/mist/streak scanning on remote sublevel plot coordinates.
 */
@Mixin(value = ParticleSpawner.class, remap = false)
public abstract class ParticleSpawnerMixin {

    @Inject(
        method = "tickBlockFX(Lnet/minecraft/core/BlockPos$MutableBlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void autisnautics$skipSubLevelPlotBlockFX(
            BlockPos.MutableBlockPos pos,
            BlockState state,
            RandomSource random,
            CallbackInfo ci
    ) {
        if (Sable.HELPER.getContainingClient(pos) != null) {
            ci.cancel();
        }
    }
}
