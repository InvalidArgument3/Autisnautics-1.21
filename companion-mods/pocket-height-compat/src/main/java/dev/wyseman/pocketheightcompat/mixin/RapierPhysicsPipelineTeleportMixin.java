package dev.wyseman.pocketheightcompat.mixin;

import com.misterblusky9.pym.internal.physics.ScaledSweepGuard;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pym's ScaledSweepGuard tracks each scaled ServerSubLevel's previous position in LAST_POSITION
 * and sweeps from LAST_POSITION to the post-step pose to block high-speed tunneling. However,
 * explicit teleports (such as Let It Walk's BuiltLegDriver positioning articulated leg segments
 * via RigidBodyHandle.teleport, or portal/resize teleports) never call ScaledSweepGuard.forget().
 *
 * When a scaled articulated leg is teleported past a block boundary (e.g. an 8x walker standing up
 * over the floor), ScaledSweepGuard mistakes the explicit teleport for physics tunneling, snaps the
 * leg segments 14-35 blocks backward, and stretches the Rapier joints into a >80 m/s slingshot.
 *
 * Clearing LAST_POSITION on RapierPhysicsPipeline.teleport lets afterStep record the new pose
 * without sweeping across an intentional teleport, while leaving ScaledSweepGuard's own rollback
 * intact (ScaledSweepGuard.afterStep calls store() after pipeline.teleport()).
 */
@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline", remap = false)
public abstract class RapierPhysicsPipelineTeleportMixin {
    @Inject(
        method = "teleport(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Lorg/joml/Vector3dc;Lorg/joml/Quaterniondc;)V",
        at = @At("RETURN")
    )
    private void autis$forgetSweepOnTeleport(
        PhysicsPipelineBody body,
        Vector3dc pos,
        Quaterniondc rot,
        CallbackInfo ci
    ) {
        if (body instanceof ServerSubLevel sub && sub.getUniqueId() != null) {
            ScaledSweepGuard.forget(sub.getUniqueId());
        }
    }
}
