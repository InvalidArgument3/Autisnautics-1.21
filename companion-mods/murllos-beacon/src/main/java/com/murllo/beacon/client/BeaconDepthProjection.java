package com.murllo.beacon.client;

/**
 * Shared strictly-monotonic radial shell depth mapping used identically by CPU beacon geometry
 * (beams, clouds, sky bridges, spell circles, rifts, and warp surges) and the GPU Voxy depth
 * occlusion shader ({@link VoxyDepthOcclusion}).
 *
 * <p>Distances up to {@code dProj} stay 1:1 exact so loaded-chunk and near-Voxy terrain align
 * pixel-for-pixel with vanilla depth. Distances beyond {@code dProj} compress smoothly and
 * monotonically into {@code (dProj, dMax)} well inside vanilla's far plane, preserving exact
 * front-to-back depth ordering between distant beacons and Voxy LOD mountains up to 48,000+ blocks.
 */
public final class BeaconDepthProjection {
    public static final double SHELL_K = 1600.0;

    private BeaconDepthProjection() {
    }

    /**
     * Starting distance for monotonic shell compression. Kept just past loaded vanilla chunks
     * (and capped below {@code 0.64 * effectiveFar}) to maximize 24-bit depth buffer precision
     * across Voxy's distant LOD range.
     */
    public static double shellStart(float effectiveFar, int loadedRadius) {
        double safeCap = Math.max(48.0, (double) effectiveFar * 0.64);
        if (loadedRadius > 0) {
            return Math.min(safeCap, Math.max(64.0, (double) loadedRadius * 1.15));
        }
        return safeCap;
    }

    /** Asymptotic far cap inside vanilla's clip frustum ({@code < effectiveFar}). */
    public static double shellMax(float effectiveFar, double dProj) {
        return Math.max(dProj + 16.0, (double) effectiveFar * 0.86);
    }

    /** Strictly monotonic map from true camera distance to compressed render distance. */
    public static double mappedDistance(double trueDist, double dProj, double dMax) {
        if (trueDist <= dProj) {
            return trueDist;
        }
        double excess = trueDist - dProj;
        return dProj + (dMax - dProj) * (excess / (excess + SHELL_K));
    }

    /** Radial scale factor {@code mappedDistance(trueDist) / trueDist} in {@code (0, 1]}. */
    public static double shellScale(double trueDist, double dProj, double dMax) {
        if (trueDist <= dProj) {
            return 1.0;
        }
        return Math.min(1.0, mappedDistance(trueDist, dProj, dMax) / Math.max(1.0, trueDist));
    }
}
