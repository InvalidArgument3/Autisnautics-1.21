package dev.wyseman.walkerportalguard.mixin;

import dev.letitwalk.walker.WalkerGrab;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.wyseman.walkerportalguard.ConstraintAnchorGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = WalkerGrab.class, remap = false)
public abstract class WalkerGrabMixin {

    @Redirect(
            method = "take",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/ryanhcode/sable/api/physics/PhysicsPipeline;addConstraint(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Ldev/ryanhcode/sable/api/physics/constraint/PhysicsConstraintConfiguration;)Ldev/ryanhcode/sable/api/physics/constraint/PhysicsConstraintHandle;"
            )
    )
    private static <T extends PhysicsConstraintHandle> T wpg$safeAddConstraint(
            PhysicsPipeline pipeline,
            PhysicsPipelineBody body1,
            PhysicsPipelineBody body2,
            PhysicsConstraintConfiguration<T> config
    ) {
        return ConstraintAnchorGuard.safeAddConstraint(pipeline, body1, body2, config);
    }
}
