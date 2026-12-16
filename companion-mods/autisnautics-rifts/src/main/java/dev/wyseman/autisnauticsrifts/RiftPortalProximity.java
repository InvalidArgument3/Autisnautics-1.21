package dev.wyseman.autisnauticsrifts;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;

/**
 * Determines whether a given position in a ServerLevel is close enough to an
 * actual dimensional rift for Immersive Portals' DimStack
 * {@link VerticalConnectingPortal} on that boundary to load destination chunks.
 *
 * <p>Uses a fast, bounded local probe (capped to {@code maxRiftRadius + margin},
 * cached per 32x32 cell) instead of {@link RiftLocator}'s 3200-block spiral search
 * so chunk-tracking queries never stall the server thread on a cache miss.
 */
public final class RiftPortalProximity {
    private static final int PROBE_STEP = 32;
    private static final int MAX_CACHE_ENTRIES = 4096;

    private record CellKey(String dimension, boolean ceiling, int cellX, int cellZ, int margin, int maxR, int spacing) {}

    private static final Map<CellKey, Boolean> NEAR_RIFT_CACHE = new ConcurrentHashMap<>();

    private RiftPortalProximity() {}

    public static void clearCache() {
        NEAR_RIFT_CACHE.clear();
    }

    /**
     * Returns {@code true} if {@code portal} should be allowed to load chunks for
     * a viewer at {@code pos} in {@code level}.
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
        RiftBoundary.DimensionFaces faces = RiftBoundary.resolveDimensionFaces(level);
        RiftBoundary.Face face = isCeiling ? faces.ceiling() : faces.floor();

        // Vertical range gate (e.g. high Skylands islands don't load Deepsea 500 blocks below,
        // and low Overworld ocean doesn't force-load Sky Islands hundreds of blocks overhead)
        int vertRange = RiftConfig.PORTAL_LOAD_VERTICAL_RANGE.get();
        if (Math.abs(pos.y - portal.getY()) > vertRange) {
            return false;
        }

        // No rift barrier on this face (e.g. seamless Overworld <-> Sky Islands boundary):
        // allow portal chunk loading everywhere horizontally within vertical range.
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

        int maxR = RiftConfig.MAX_RIFT_RADIUS.get();
        int spacing = RiftConfig.RIFT_GRID_SPACING.get();

        // Fast O(1) path for procedural Voronoi rifts
        if (AdaptiveRiftMask.usesCustomDensity() || !face.usesDensitySentinel()) {
            long salt = face.salt() != 0L ? face.salt() : AdaptiveRiftMask.boundarySalt("autisnautics", face.boundary());
            BlockPos center = AdaptiveRiftMask.findNearestCenter(level.getSeed(), salt, (int) Math.floor(pos.x), (int) Math.floor(pos.z), face.anchorY());
            if (center == null) {
                return false;
            }
            double maxRange = (double) maxR + margin;
            double dx = pos.x - (center.getX() + 0.5);
            double dz = pos.z - (center.getZ() + 0.5);
            return dx * dx + dz * dz <= maxRange * maxRange;
        }

        // Bounded local probe for density-sentinel rifts, cached per 32x32 cell
        int cellX = Math.floorDiv((int) Math.floor(pos.x), 32);
        int cellZ = Math.floorDiv((int) Math.floor(pos.z), 32);
        String dimId = level.dimension().location().toString();
        CellKey key = new CellKey(dimId, isCeiling, cellX, cellZ, margin, maxR, spacing);
        Boolean cached = NEAR_RIFT_CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        boolean near = probeDensitySentinelNearby(level, face, cellX * 32 + 16, cellZ * 32 + 16, margin + 24);
        if (NEAR_RIFT_CACHE.size() >= MAX_CACHE_ENTRIES) {
            NEAR_RIFT_CACHE.clear();
        }
        NEAR_RIFT_CACHE.put(key, near);
        return near;
    }

    /**
     * Checks whether any column within {@code searchRadius} blocks of {@code (cx, cz)}
     * hits the rift density sentinel. Since cellular rifts are at least 100 blocks wide
     * (min radius 50), a 32-block grid step is guaranteed to hit any rift overlapping
     * the search disc using only ~100-170 density evaluations.
     */
    private static boolean probeDensitySentinelNearby(ServerLevel level, RiftBoundary.Face face, int cx, int cz, int searchRadius) {
        ServerLevel queryLevel = level;
        RiftBoundary.Face queryFace = face;
        if (!face.enabled()) {
            for (ServerLevel other : level.getServer().getAllLevels()) {
                if (other == level) continue;
                for (RiftBoundary.Face of : RiftBoundary.resolveAllFaces(other)) {
                    if (of.enabled() && of.usesDensitySentinel() && of.boundary().equals(face.boundary())) {
                        queryLevel = other;
                        queryFace = of;
                        break;
                    }
                }
                if (queryLevel != level) break;
            }
        }

        DensityFunction density = queryLevel.getChunkSource().randomState().router().finalDensity();
        int anchorY = queryFace.anchorY();
        double sentinel = queryFace.sentinel();
        long rSq = (long) searchRadius * searchRadius;

        for (int dx = -searchRadius; dx <= searchRadius; dx += PROBE_STEP) {
            for (int dz = -searchRadius; dz <= searchRadius; dz += PROBE_STEP) {
                if ((long) dx * dx + (long) dz * dz > rSq) {
                    continue;
                }
                double v = density.compute(new DensityFunction.SinglePointContext(cx + dx, anchorY, cz + dz));
                if (Math.abs(v - sentinel) <= 0.1) {
                    return true;
                }
            }
        }
        return false;
    }
}
