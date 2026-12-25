package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pym.internal.physics.InternalForceScaleContext;
import dev.letitwalk.content.WalkerCoreBlockEntity;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes a scale^2 tipping-torque over-amplification between Let It Walk's WalkerPhysics.substep
 * and Pym's RigidBodyHandleForceScaleMixin.
 *
 * Inside ServerSubLevel.prePhysicsTick, Pym's InternalForceScaleContext scales linear impulses by
 * forceFactors[0] = M_eff / m (scale^3) and angular impulses by forceFactors[1] = I_eff / I
 * (forceFactors[0] * scale^2 = scale^5). WalkerPhysics.substep correctly passes linear impulse as
 * (m * dv_local) * scale and righting torque as I_unscaled * dOmega (scale^0). However, its two
 * off-center support/tipping torques cross a world-scaled lever arm (r_local * scale) with a
 * world-scaled linear impulse (J_local * scale), producing scale^2 * (r_local x J_local).
 *
 * When Pym then multiplies angImpulse by forceFactors[1] = scale^5, Rapier receives scale^7 torque
 * against scale^5 inertia — i.e., scale^2 times the intended angular impulse (9x at 3x scale and
 * 64x at 8x scale). On the first single-leg stance tick of an 8x walker, this delivers ~4.3 rad/s
 * in a single 25 ms substep, whipping the 56-block hull edge downward into the floor and catapulting
 * the walker skyward at >80 m/s.
 *
 * Dividing the two support-torque cross products by (forceFactors[1] / forceFactors[0]) == scale^2
 * when Pym's internal force scaling is active restores the exact physical torque r_world x J_rapier
 * at every scale s > 0 while remaining a strict no-op at scale 1.0 or outside Pym force scaling.
 */
@Mixin(targets = "dev.letitwalk.walker.WalkerPhysics", remap = false)
public abstract class WalkerPhysicsScaleMixin {
    @Redirect(
        method = "substep(Ldev/letitwalk/content/WalkerCoreBlockEntity;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/api/physics/handle/RigidBodyHandle;D)V",
        at = @At(
            value = "INVOKE",
            target = "Lorg/joml/Vector3d;cross(Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"
        )
    )
    private static Vector3d autis$unscaleSupportTorque(
        Vector3d leverArm,
        Vector3dc force,
        Vector3d dest,
        WalkerCoreBlockEntity core,
        ServerSubLevel sub,
        RigidBodyHandle body,
        double dt
    ) {
        Vector3d result = leverArm.cross(force, dest);
        if (sub != null) {
            double[] factors = InternalForceScaleContext.forceFactors(sub);
            if (factors != null && factors.length >= 2 && factors[0] > 0.0 && factors[1] > 0.0) {
                double ratio = factors[1] / factors[0];
                if (Double.isFinite(ratio) && Math.abs(ratio - 1.0) > 1.0e-6) {
                    result.div(ratio);
                }
            }
        }
        return result;
    }
}
