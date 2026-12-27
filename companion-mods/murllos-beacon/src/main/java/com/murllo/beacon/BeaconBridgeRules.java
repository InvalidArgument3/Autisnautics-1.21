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

    /**
     * Resolves the sky-bridge anchor height for a beacon. Open-sky beacons (and high rifts)
     * anchor at {@link #ANCHOR_UP_OFFSET} (104 blocks). Beacons with a lower Dimensional Rift
     * (e.g. caverns, Nether, or high-altitude builds where {@code 64 <= riftHeight <= 104})
     * anchor right below their rift aperture so same-dimension sky bridges still connect.
     */
    public static double anchorHeight(BeaconOptics optics) {
        if (optics != null && optics.hasDimensionalRift()) {
            return Math.min(ANCHOR_UP_OFFSET, Math.max(16.0, optics.riftHeight() - 1.0));
        }
        return ANCHOR_UP_OFFSET;
    }

    /**
     * Returns true when a beacon's optical column permits sky bridges (not blocked by clear or
     * tinted glass below its bridge anchor). Having a Dimensional Rift unlocked never prevents
     * same-dimension sky bridges.
     */
    public static boolean canBridge(BeaconOptics optics) {
        if (optics == null) return false;
        double anchor = anchorHeight(optics);
        if (optics.effectsLimit() != 0 && anchor >= optics.effectsLimit()) {
            return false;
        }
        return optics.beamLimit() == 0 || anchor < optics.beamLimit();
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
        if (!canBridge(opticsA) || !canBridge(opticsB)) {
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
