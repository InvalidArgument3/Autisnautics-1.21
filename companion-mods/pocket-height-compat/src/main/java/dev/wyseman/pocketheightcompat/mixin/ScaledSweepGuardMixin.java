package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pym.internal.physics.ScaledSweepGuard;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sable's SubLevelPhysicsSystem.updatePose reads the new Rapier pose into logicalPose() without
 * calling updateBoundingBox(), leaving sub.boundingBox() at the previous tick's position (lagging
 * behind logicalPose().position() by -v * dt).
 *
 * Pym's ScaledSweepGuard.afterStep runs at updatePose RETURN and constructs its broadphase AABB
 * from sub.boundingBox().move(-pos), while its oriented collider parts are centered at pos.
 * When a small scaled ship moves faster than its own extent (e.g. a 0.25x ship falling at 15 m/s,
 * moving 0.75 blocks/tick), the stale broadphase AABB is completely disjoint from the oriented
 * parts, causing ScaledSweepGuard.isClear() to miss 1-block-thick floors and let the ship tunnel
 * through solid terrain.
 *
 * Refreshing sub.updateBoundingBox() immediately before ScaledSweepGuard.afterStep reads
 * sub.boundingBox() keeps the broadphase AABB aligned with the oriented parts.
 */
@Mixin(value = ScaledSweepGuard.class, remap = false)
public abstract class ScaledSweepGuardMixin {
    @Inject(
        method = "afterStep",
        at = @At(
            value = "INVOKE",
            target = "Ldev/ryanhcode/sable/sublevel/ServerSubLevel;boundingBox()Ldev/ryanhcode/sable/companion/math/BoundingBox3dc;"
        )
    )
    private static void autis$refreshBoundsBeforeSweep(
        PhysicsPipeline pipeline,
        ServerSubLevel sub,
        CallbackInfo ci
    ) {
        if (sub != null && !sub.isRemoved()) {
            sub.updateBoundingBox();
        }
    }
}
