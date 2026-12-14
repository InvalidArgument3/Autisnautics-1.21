package dev.wyseman.citadelchunkcacheguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.wyseman.citadelchunkcacheguard.LeafcutterAntGuard.HiveSpaceState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ChunkCacheGuardTest {

    @Test
    void rejectsIssue244SablePlotToOverworldSpan() {
        assertTrue(ChunkCacheGuard.isOversized(-538, 7177, 20481031, 20511774, 32));
        assertTrue(ChunkCacheGuard.isOversized(-538, 7177, 20481031, 20511774, 160));
    }

    @Test
    void allowsNormalLocalPathfindingSpans() {
        assertFalse(ChunkCacheGuard.isOversized(-538, 7177, -500, 7210, 32));
        assertFalse(ChunkCacheGuard.isOversized(0, 0, 0, 0, 0));
        assertFalse(ChunkCacheGuard.isOversized(-100, -100, 100, 100, 64));
    }

    @Test
    void enforcesExactMaxChunkSpanBoundary() {
        // 64 chunks: chunk 0 to chunk 63 inclusive => span = 64 (allowed)
        assertFalse(ChunkCacheGuard.isOversized(0, 0, 63 * 16, 63 * 16, 0));

        // 65 chunks in X: chunk 0 to chunk 64 inclusive => span = 65 (rejected)
        assertTrue(ChunkCacheGuard.isOversized(0, 0, 64 * 16, 0, 0));

        // 65 chunks in Z: chunk 0 to chunk 64 inclusive => span = 65 (rejected)
        assertTrue(ChunkCacheGuard.isOversized(0, 0, 0, 64 * 16, 0));
    }

    @Test
    void rejectsInvalidNegativeInvertedNullAndOverflowBounds() {
        assertTrue(ChunkCacheGuard.isOversized(null, null, 16));
        assertTrue(ChunkCacheGuard.isOversized(0, 0, 16, 16, -1));

        // Inverted posFrom > posTo with range 0 -> negative chunk span (would throw NegativeArraySizeException)
        assertTrue(ChunkCacheGuard.isOversized(64, 64, 0, 0, 0));

        // 32-bit int overflow in posFrom - range or posTo + range
        assertTrue(ChunkCacheGuard.isOversized(Integer.MIN_VALUE, 0, 0, 0, 16));
        assertTrue(ChunkCacheGuard.isOversized(0, 0, Integer.MAX_VALUE, 0, 16));
    }

    @Test
    void leafcutterAntDistanceGuardMatches128BlockThreshold() {
        assertTrue(LeafcutterAntGuard.isWithinMaxDistance(100.5, 64.5, 200.5, 100, 64, 200));
        assertTrue(LeafcutterAntGuard.isWithinMaxDistance(228.5, 64.5, 200.5, 100, 64, 200)); // exact 128.0 blocks
        assertFalse(LeafcutterAntGuard.isWithinMaxDistance(229.0, 64.5, 200.5, 100, 64, 200)); // 128.5 blocks
        assertFalse(LeafcutterAntGuard.isWithinMaxDistance(100.5, 64.5, 200.5, null));

        // Issue #244 coordinates: Overworld ant vs Sable sublevel plot anthill
        assertFalse(LeafcutterAntGuard.isWithinMaxDistance(-538.0, 504.0, 7177.0, 20481031, 280, 20511774));
    }

    @Test
    void leafcutterAntShipHiveReachabilityReconcilesLiveInvalidAndWorldHives() {
        // Live ship-bound hive remains valid even across plot-to-world space and >128 block raw distance
        assertTrue(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.LIVE_SHIP_HIVE, false, false));
        assertTrue(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.LIVE_SHIP_HIVE, true, true));

        // Removed SubLevel, orphaned plot-grid hivePos, or broken ship anthill is always rejected
        assertFalse(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.INVALID_SHIP_HIVE, true, true));
        assertFalse(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.INVALID_SHIP_HIVE, false, false));

        // Non-ship world hive requires both same space and <=128 block distance
        assertTrue(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.WORLD_SPACE, true, true));
        assertFalse(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.WORLD_SPACE, false, true));
        assertFalse(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.WORLD_SPACE, true, false));
        assertFalse(LeafcutterAntGuard.isHiveReachable(HiveSpaceState.WORLD_SPACE, false, false));

        // Null ant / null hivePos always rejected
        assertFalse(LeafcutterAntGuard.isHiveReachable(null, BlockPos.ZERO));
        assertFalse(LeafcutterAntGuard.isHiveReachable(null, null));
    }

    @Test
    void shipTetherBoundsCheckHonorsMarginOnAllSixFaces() {
        double margin = LeafcutterAntGuard.SHIP_TETHER_MARGIN;
        // Box [10, 60, 20] .. [20, 70, 30] with margin 4.0 => allowed [6, 56, 16] .. [24, 74, 34]
        assertFalse(LeafcutterAntGuard.isOutsideBounds(15, 65, 25, 10, 60, 20, 20, 70, 30, margin));
        assertFalse(LeafcutterAntGuard.isOutsideBounds(6, 56, 16, 10, 60, 20, 20, 70, 30, margin));
        assertFalse(LeafcutterAntGuard.isOutsideBounds(24, 74, 34, 10, 60, 20, 20, 70, 30, margin));

        assertTrue(LeafcutterAntGuard.isOutsideBounds(5.99, 65, 25, 10, 60, 20, 20, 70, 30, margin));
        assertTrue(LeafcutterAntGuard.isOutsideBounds(24.01, 65, 25, 10, 60, 20, 20, 70, 30, margin));
        assertTrue(LeafcutterAntGuard.isOutsideBounds(15, 55.99, 25, 10, 60, 20, 20, 70, 30, margin));
        assertTrue(LeafcutterAntGuard.isOutsideBounds(15, 74.01, 25, 10, 60, 20, 20, 70, 30, margin));
        assertTrue(LeafcutterAntGuard.isOutsideBounds(15, 65, 15.99, 10, 60, 20, 20, 70, 30, margin));
        assertTrue(LeafcutterAntGuard.isOutsideBounds(15, 65, 34.01, 10, 60, 20, 20, 70, 30, margin));
    }

    @Test
    void sableSpaceHelperDegradesGracefullyWithoutRuntimeLevel() {
        Vec3 sample = new Vec3(12.5, 65.0, -3.25);
        assertFalse(SableSpaceHelper.isSameSpace(null, BlockPos.ZERO, BlockPos.ZERO));
        assertFalse(SableSpaceHelper.isInPlotGrid(null, BlockPos.ZERO));
        assertFalse(SableSpaceHelper.hasLiveSubLevel(null, BlockPos.ZERO));
        assertFalse(SableSpaceHelper.isLiveShipHive(null, BlockPos.ZERO));
        assertEquals(HiveSpaceState.WORLD_SPACE, SableSpaceHelper.classifyHive(null, BlockPos.ZERO));
        assertFalse(SableSpaceHelper.isOnSubLevel(null));
        assertSame(sample, SableSpaceHelper.projectOut(null, sample));
        assertSame(sample, SableSpaceHelper.projectIntoSubLevel(null, BlockPos.ZERO, sample));
        assertNull(SableSpaceHelper.getPlotBounds(null, BlockPos.ZERO));
        assertFalse(SableSpaceHelper.isOutsideShipBounds(null, BlockPos.ZERO, sample, 4.0));
    }
}
