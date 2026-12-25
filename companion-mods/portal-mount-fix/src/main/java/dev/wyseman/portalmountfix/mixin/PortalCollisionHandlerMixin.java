package dev.wyseman.portalmountfix.mixin;

import dev.wyseman.portalmountfix.PortalLoadingStop;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.collision.PortalCollisionHandler;
import qouteall.imm_ptl.core.portal.Portal;

@Mixin(value = PortalCollisionHandler.class, remap = false)
public abstract class PortalCollisionHandlerMixin {
    // IP has already applied this side's block collisions. Record only the subsequent
    // correction from the missing-chunk branch. Leave IP's movement restriction intact.
    @Inject(method = "handleOtherSideChunkNotLoaded", at = @At("RETURN"))
    private static void portalmountfix$loadingStop(Entity entity, Vec3 attempted, Portal portal, AABB box,
                                                   CallbackInfoReturnable<Vec3> cir) {
        if (entity instanceof PortalLoadingStop aircraft) {
            aircraft.portalmountfix$recordStop(attempted, cir.getReturnValue());
        }
    }
}
