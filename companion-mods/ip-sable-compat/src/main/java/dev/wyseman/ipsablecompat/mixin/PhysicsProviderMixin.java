package dev.wyseman.ipsablecompat.mixin;

import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "qouteall.imm_ptl.core.compat.sable_physics.IPPhysicsPipelineProvider", remap = false)
public abstract class PhysicsProviderMixin {
    @Shadow @Final @Mutable private static Set<String> SUPPORTED_SABLE_VERSIONS;

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 1)
    private static void ipsablecompat$admitVerifiedBackend(CallbackInfo ci) {
        // check-rapier.py verifies every class and the compressed native bundle.
        // Keep an exact allow-list: later Sable releases require another audit.
        SUPPORTED_SABLE_VERSIONS = Set.of("2.0.6", "2.0.7");
    }
}
