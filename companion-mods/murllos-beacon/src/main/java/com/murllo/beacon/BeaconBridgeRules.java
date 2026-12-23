package com.murllo.beacon;

/**
 * Shared sky-bridge connectivity rules used by both the server (waypoint teleport validation)
 * and the client ({@code BeaconLinkRenderer}) so visual bridges and warp links always match.
 */
public final class BeaconBridgeRules {
    public static final double ANCHOR_UP_OFFSET = 104.0;
    public static final double MIN_LINK_DISTANCE = 2.0;
    public static final double DEFAULT_MAX_RANGE = 15000.0;

    private BeaconBridgeRules() {
    }

    public static double maxRange(
        boolean bridgesA, boolean matchingA, boolean combinedA,
        boolean pausedA, BeaconOptics opticsA, int colorAtAnchorA, int radiusA,
        boolean bridgesB, boolean matchingB, boolean combinedB,
        boolean pausedB, BeaconOptics opticsB, int colorAtAnchorB, int radiusB
    ) {
        if (!bridgesA || !bridgesB || pausedA || pausedB) {
            return 0.0;
        }
        if (!opticsA.visibleAt(ANCHOR_UP_OFFSET) || !opticsB.visibleAt(ANCHOR_UP_OFFSET)) {
            return 0.0;
        }
        if ((matchingA || matchingB) && ((colorAtAnchorA ^ colorAtAnchorB) & 0xFFFFFF) != 0) {
            return 0.0;
        }
        return (combinedA || combinedB)
            ? (double) Math.max(0, radiusA) + Math.max(0, radiusB)
            : DEFAULT_MAX_RANGE;
    }

    public static boolean isConnected(
        double worldDist,
        boolean bridgesA, boolean matchingA, boolean combinedA,
        boolean pausedA, BeaconOptics opticsA, int colorAtAnchorA, int radiusA,
        boolean bridgesB, boolean matchingB, boolean combinedB,
        boolean pausedB, BeaconOptics opticsB, int colorAtAnchorB, int radiusB
    ) {
        double range = maxRange(
            bridgesA, matchingA, combinedA, pausedA, opticsA, colorAtAnchorA, radiusA,
            bridgesB, matchingB, combinedB, pausedB, opticsB, colorAtAnchorB, radiusB
        );
        return range > MIN_LINK_DISTANCE && worldDist >= MIN_LINK_DISTANCE && worldDist <= range;
    }
}
