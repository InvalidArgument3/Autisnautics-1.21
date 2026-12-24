package dev.wyseman.portallinker.mixin;

import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import qouteall.imm_ptl.core.compat.ship_portals.IPShipPortalAnchors;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.DeltaUnilateralPortalState;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;

/** The public attach overload only drives the near end. Both drivers must share one holder. */
@Mixin(value = IPShipPortalAnchors.class, remap = false)
public interface ShipAnchorAccess {
    @Invoker("attach")
    static void portalLinker$attach(Portal holder, boolean near, UUID carrier,
            UnilateralPortalState plot, DeltaUnilateralPortalState delta) {
        throw new AssertionError();
    }
}
