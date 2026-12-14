package dev.wyseman.citadelchunkcacheguard;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
