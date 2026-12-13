package dev.wyseman.autisnauticsrifts;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;

/**
 * Determines whether a given position in a ServerLevel is close enough to an
 * actual dimensional rift for Immersive Portals' DimStack
 * {@link VerticalConnectingPortal} on that boundary to load destination chunks.
 */
public final class RiftPortalProximity {
    private RiftPortalProximity() {}

    /**
     * Returns {@code true} if {@code portal} should be allowed to load chunks for
     * a viewer at {@code pos} in {@code level}.
     *
     * <p>Non-DimStack portals and boundaries not managed by {@link RiftBoundary}
     * are always allowed. For managed floor/ceiling {@link VerticalConnectingPortal}s,
     * returns {@code true} only when {@code pos} is horizontally within
     * {@code riftRadius + portalLoadMarginBlocks} of the nearest rift center (or
     * the Made-in-Abyss central shaft if enabled).
     */
    public static boolean shouldLoadPortal(ServerLevel level, Vec3 pos, Portal portal) {
        if (!(portal instanceof VerticalConnectingPortal)) {
            return true;
        }
        if (!RiftConfig.RIFT_ONLY_PORTAL_LOADING.get()) {
            return true;
        }

        // VerticalConnectingPortal: floor portal has normal pointing +Y (up into level);
        // ceiling portal has normal pointing -Y (down into level).
        boolean isCeiling = portal.getNormal().y < 0.0;
        RiftBoundary.Face face = RiftBoundary.resolveFace(level, isCeiling);
        if (face == null) {
            return true;
        }

        int margin = RiftConfig.PORTAL_LOAD_MARGIN_BLOCKS.get();

        // Fast path for Made-in-Abyss central shaft around (0, 0)
        if (RiftConfig.MADE_IN_ABYSS_MODE.get()) {
            double abyssRange = (double) RiftConfig.MADE_IN_ABYSS_RADIUS.get() + margin;
            double originDistSq = pos.x * pos.x + pos.z * pos.z;
            if (originDistSq <= abyssRange * abyssRange) {
                return true;
            }
            if (RiftConfig.MADE_IN_ABYSS_DISABLES_CELLULAR_RIFTS.get()) {
                return false;
            }
        }

        BlockPos queryPos = BlockPos.containing(pos.x, pos.y, pos.z);
        RiftTarget nearest = RiftLocator.findNearestRift(level, queryPos, isCeiling);
        if (nearest == null || !nearest.found()) {
            return false;
        }

        double maxRange = (double) RiftConfig.MAX_RIFT_RADIUS.get() + margin;
        double dx = pos.x - (nearest.targetX() + 0.5);
        double dz = pos.z - (nearest.targetZ() + 0.5);
        return dx * dx + dz * dz <= maxRange * maxRange;
    }
}
