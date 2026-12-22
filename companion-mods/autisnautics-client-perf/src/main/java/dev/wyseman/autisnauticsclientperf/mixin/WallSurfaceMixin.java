package dev.wyseman.autisnauticsclientperf.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wyseman.autisnauticsclientperf.WallRays;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import strm.touchnmotion.interaction.SubLevels;
import strm.touchnmotion.wallhand.WallSurface;

import java.util.List;

/**
 * Touch 'n Motion casts each wall ray once per space (the world, then every nearby Sable ship)
 * and converts the hit with that same space. Sable's clip already searches the world and all
 * ships, so a ray cast for one space can return a hit from another. A ship hit read as a world
 * position is millions of blocks away; WallHand then takes the square root of a negative number
 * and casts a ray whose Y is NaN, which BlockGetter.traverseBlocks may never finish (#441).
 */
@Mixin(value = WallSurface.class, remap = false)
public abstract class WallSurfaceMixin {

    @Inject(method = "clip", at = @At("HEAD"), cancellable = true)
    private static void autisnautics$rejectNonFiniteRay(AbstractClientPlayer player, Vec3 from, Vec3 to,
            List<SubLevels.Space> spaces, CallbackInfoReturnable<WallSurface.Hit> cir) {
        if (!WallRays.isFinite(from, to)) {
            cir.setReturnValue(null);
        }
    }

    /** A hit marked "inside" is skipped, so a hit from another space is reported as one. */
    @WrapOperation(method = "clip", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/BlockHitResult;isInside()Z"))
    private static boolean autisnautics$skipHitFromOtherSpace(BlockHitResult hit, Operation<Boolean> original,
            @Local(argsOnly = true) AbstractClientPlayer player, @Local SubLevels.Space space) {
        return original.call(hit) || !SubLevels.at(player.level(), hit.getBlockPos()).same(space);
    }
}
