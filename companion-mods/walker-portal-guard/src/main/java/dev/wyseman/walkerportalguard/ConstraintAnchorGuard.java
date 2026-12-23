package dev.wyseman.walkerportalguard;

import dev.letitwalk.content.WalkerCoreBlockEntity;
import dev.letitwalk.walker.BuiltLeg;
import dev.letitwalk.walker.BuiltLegDriver;
import dev.letitwalk.walker.LegRuntime;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.FreeConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.UUID;

public final class ConstraintAnchorGuard {
    private static volatile long lastWarnMs = 0L;

    private ConstraintAnchorGuard() {}

    @SuppressWarnings("unchecked")
    public static <T extends PhysicsConstraintHandle> T safeAddConstraint(
            PhysicsPipeline pipeline,
            PhysicsPipelineBody body1,
            PhysicsPipelineBody body2,
            PhysicsConstraintConfiguration<T> config
    ) {
        if (pipeline == null || body1 == null || body2 == null || config == null) {
            return null;
        }

        ServerSubLevel sub1 = (body1 instanceof ServerSubLevel s) ? s : null;
        ServerSubLevel sub2 = (body2 instanceof ServerSubLevel s) ? s : null;

        // Guard against missing plots or cross-dimension mismatch while crossing a portal
        if (sub1 != null && sub1.getPlot() == null) {
            warnRateLimited("Skipping constraint: body1 sub-level {} has null plot", sub1.getUniqueId());
            return null;
        }
        if (sub2 != null && sub2.getPlot() == null) {
            warnRateLimited("Skipping constraint: body2 sub-level {} has null plot", sub2.getUniqueId());
            return null;
        }
        if (sub1 != null && sub2 != null && sub1.getLevel() != sub2.getLevel()) {
            warnRateLimited(
                    "Skipping cross-dimension constraint between {} ({}) and {} ({})",
                    sub1.getUniqueId(),
                    sub1.getLevel() != null ? sub1.getLevel().dimension().location() : "null",
                    sub2.getUniqueId(),
                    sub2.getLevel() != null ? sub2.getLevel().dimension().location() : "null"
            );
            return null;
        }

        PhysicsConstraintConfiguration<T> effectiveConfig = config;
        if (config instanceof FreeConstraintConfiguration free) {
            Vector3dc p1 = free.pos1();
            Vector3dc p2 = free.pos2();
            boolean changed = false;

            if (sub1 != null && (p1 == null || !sub1.getPlot().contains(p1))) {
                p1 = safeInPlotAnchor(sub1);
                changed = true;
            }
            if (sub2 != null && (p2 == null || !sub2.getPlot().contains(p2))) {
                p2 = safeInPlotAnchor(sub2);
                changed = true;
            }
            if (changed) {
                if (p1 == null || p2 == null) {
                    return null;
                }
                warnRateLimited(
                        "Re-anchored stale FreeConstraintConfiguration plot coords for {} <-> {} after plot/dimension change",
                        sub1 != null ? sub1.getUniqueId() : "world",
                        sub2 != null ? sub2.getUniqueId() : "world"
                );
                effectiveConfig = (PhysicsConstraintConfiguration<T>) new FreeConstraintConfiguration(p1, p2, free.orientation());
            }
        }

        try {
            return pipeline.addConstraint(body1, body2, effectiveConfig);
        } catch (IllegalArgumentException e) {
            warnRateLimited(
                    "Suppressed Sable constraint validation failure ({} <-> {}): {}",
                    sub1 != null ? sub1.getUniqueId() : body1.getClass().getSimpleName(),
                    sub2 != null ? sub2.getUniqueId() : body2.getClass().getSimpleName(),
                    e.getMessage()
            );
            return null;
        }
    }

    private static Vector3dc safeInPlotAnchor(ServerSubLevel sub) {
        ServerLevelPlot plot = sub.getPlot();
        if (plot == null) {
            return null;
        }
        try {
            Vector3dc rotPt = sub.logicalPose().rotationPoint();
            if (rotPt != null && Double.isFinite(rotPt.x()) && Double.isFinite(rotPt.y()) && Double.isFinite(rotPt.z())
                    && plot.contains(rotPt)) {
                return new Vector3d(rotPt);
            }
        } catch (Throwable ignored) {
        }
        BlockPos center = plot.getCenterBlock();
        return new Vector3d(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
    }

    /**
     * Checks whether any leg's cached plot coordinates are out of sync with the sub-level plots in
     * the current dimension (e.g. right after crossing an Immersive Portals dimensional boundary).
     * Releases stale contact filters and marks jointsReady=false so they re-bind cleanly.
     */
    public static void sanitizeStalePlots(WalkerCoreBlockEntity core, ServerSubLevel hullSub) {
        if (core == null || hullSub == null || core.legs == null || core.legs.isEmpty()) {
            return;
        }
        ServerLevel level = hullSub.getLevel();
        if (level == null) {
            return;
        }
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }

        boolean foundStale = false;
        for (LegRuntime rt : core.legs) {
            if (rt == null || rt.built == null) {
                continue;
            }
            BuiltLeg built = rt.built;
            if (built.joints == null || built.joints.isEmpty()) {
                continue;
            }
            for (BuiltLeg.Joint j : built.joints) {
                if (j == null) {
                    continue;
                }
                if (isOutsidePlot(container, j.parent, j.parentPlot) || isOutsidePlot(container, j.child, j.childPlot)) {
                    foundStale = true;
                    break;
                }
            }
            if (foundStale) {
                break;
            }
        }

        if (foundStale && core.jointsReady) {
            warnRateLimited(
                    "Detected stale leg plot coordinates on walker {} in {}; releasing old contact filters for safe re-bind",
                    hullSub.getUniqueId(),
                    level.dimension().location()
            );
            BuiltLegDriver.releaseAll(core);
            core.jointsReady = false;
        }
    }

    private static boolean isOutsidePlot(ServerSubLevelContainer container, UUID subId, Vec3 plotPos) {
        if (subId == null || plotPos == null) {
            return false;
        }
        if (!(container.getSubLevel(subId) instanceof ServerSubLevel sub)) {
            return false;
        }
        ServerLevelPlot plot = sub.getPlot();
        if (plot == null) {
            return false;
        }
        return !plot.contains(new Vector3d(plotPos.x, plotPos.y, plotPos.z));
    }

    private static void warnRateLimited(String msg, Object... args) {
        long now = System.currentTimeMillis();
        if (now - lastWarnMs >= 10_000L) {
            lastWarnMs = now;
            WalkerPortalGuard.LOGGER.warn("[WalkerPortalGuard] " + msg, args);
        }
    }
}
