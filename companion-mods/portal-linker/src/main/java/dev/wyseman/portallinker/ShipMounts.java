package dev.wyseman.portallinker;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.wyseman.portallinker.mixin.ShipAnchorAccess;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.compat.ship_portals.IPShipPortalDriver;
import qouteall.imm_ptl.core.compat.ship_portals.IPShipPortals;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.animation.DeltaUnilateralPortalState;
import qouteall.imm_ptl.core.portal.animation.UnilateralPortalState;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;

/** IP animates a cluster from one portal. Its two reference poses are in separate coordinate systems. */
final class ShipMounts {
    private final Side a;
    private final Side b;
    private final UnilateralPortalState nearPlot;
    private final UnilateralPortalState farPlot;

    ShipMounts(List<GeneralBreakablePortal> template, FrameEnd from, FrameEnd to) {
        nearPlot = template.get(0).getThisSideState();
        farPlot = template.get(0).getOtherSideState();
        a = Side.of((ServerLevel) template.get(0).level(), from, nearPlot);
        b = Side.of((ServerLevel) template.get(2).level(), to, farPlot);
    }

    void attach(Portal holder) {
        a.attach(holder, true, nearPlot);
        b.attach(holder, false, farPlot);
    }

    private record Side(FrameEnd end, @Nullable DeltaUnilateralPortalState delta) {
        static Side of(ServerLevel level, FrameEnd end, UnilateralPortalState plot) {
            if (end.carrier == null) return new Side(end, null);
            SubLevel ship = Sable.HELPER.getContaining(level, end.anchor);
            if (ship == null || ship.isRemoved() || !end.carrier.equals(ship.getUniqueId())) {
                throw new IllegalStateException("Frame lost its ship " + end.carrier);
            }
            return new Side(end, IPShipPortalDriver.deltaFor(ship.logicalPose(), plot.position()));
        }

        UnilateralPortalState world(UnilateralPortalState local) {
            return delta == null ? local : local.apply(delta);
        }

        void attach(Portal holder, boolean near, UnilateralPortalState plot) {
            if (delta != null) ShipAnchorAccess.portalLinker$attach(holder, near, end.carrier, plot, delta);
        }
    }

    /**
     * The template is never spawned in plot space. Use the same face order as LinkService.build.
     * On a retune the holder can be any of the four faces (assembly can select a different one).
     */
    void place(List<GeneralBreakablePortal> template, List<GeneralBreakablePortal> live) {
        for (int i = 0; i < 4; i++) {
            var face = live.get(i);
            var near = template.get(i).getThisSideState();
            var far = template.get(i).getOtherSideState();
            Side source = i < 2 ? a : b;
            Side target = i < 2 ? b : a;
            face.setPortalState(UnilateralPortalState.combine(source.world(near), target.world(far)));
            face.updateCache();
            if (IPShipPortals.mountOf(face) != null || IPShipPortals.otherSideMountOf(face) != null) {
                face.animation.thisSideReferenceState = near;
                face.animation.otherSideReferenceState = far;
            }
            face.animation.defaultAnimation.durationTicks = 0;
        }
    }
}
