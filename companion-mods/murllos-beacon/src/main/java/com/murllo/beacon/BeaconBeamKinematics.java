package com.murllo.beacon;

import java.util.ArrayList;
import java.util.List;

public final class BeaconBeamKinematics {
    private static final double K1 = Math.log(6.0);
    private static final double K2 = Math.log(1.6666666666666667);
    private static final double K3 = Math.log(20.0) / 2.0;
    private static final double H2 = 300.0 + 500.0 / K1;
    private static final double H3 = H2 + 400.0 / K2;
    public static final double THUNDER_HEIGHT_BLOCKS = 1000.0;
    public static final double LAUNCH_COMPLETE_SECONDS = 12.0;
    public static final long LAUNCH_COMPLETE_TICKS = 240L;
    public static final double ANIMATION_COMPLETE_SECONDS = 40.0;
    public static final long ANIMATION_COMPLETE_TICKS = 800L;
    public static final long THUNDER_TRIGGER_TICKS = Math.round(secondsAtHeight(1000.0) * 20.0);
    public static final double BEAM_DISSIPATE_PACE = 1.0;
    public static final double BEAM_DISSIPATE_SECONDS = 12.0;
    public static final double CLOUD_DISSIPATE_SECONDS = 40.0;
    public static final long CLOUD_DISSIPATE_TICKS = 800L;

    private BeaconBeamKinematics() {
    }

    public static double secondsAtHeight(double heightBlocks) {
        if (heightBlocks <= 0.0) return 0.0;
        if (heightBlocks <= 300.0) return heightBlocks / 100.0;
        if (heightBlocks <= H2) return 3.0 + Math.log(1.0 + K1 * (heightBlocks - 300.0) / 100.0) / K1;
        if (heightBlocks <= H3) return 4.0 + Math.log(1.0 + K2 * (heightBlocks - H2) / 600.0) / K2;
        return 5.0 + Math.log(1.0 + K3 * (heightBlocks - H3) / 1000.0) / K3;
    }

    public static double heightAtTicks(double elapsedTicks) {
        if (elapsedTicks <= 0.0) return 0.0;
        return evaluateCurveAtSeconds(elapsedTicks / 20.0);
    }

    public static double dissipateBottomHeightAtTicks(double deathElapsedTicks) {
        if (deathElapsedTicks <= 0.0) return 0.0;
        return evaluateCurveAtSeconds(deathElapsedTicks / 20.0 * BEAM_DISSIPATE_PACE);
    }

    public static double heightAtSeconds(double seconds) {
        return evaluateCurveAtSeconds(seconds);
    }

    public static List<double[]> getVisibleIntervals(double bottomY, double topY, double worldTimeSec, double periodSec) {
        if (topY <= bottomY) return List.of();
        double safePeriod = Math.max(0.5, Math.min(5.0, periodSec));
        double gapDuration = Math.min(0.45, safePeriod * 0.35);
        double phase = worldTimeSec % safePeriod;
        if (phase < 0.0) phase += safePeriod;
        List<double[]> visible = new ArrayList<>();
        visible.add(new double[]{bottomY, topY});
        for (double age = phase; age < 12.0 + gapDuration; age += safePeriod) {
            double gapTop = evaluateCurveAtSeconds(age);
            double gapBot = evaluateCurveAtSeconds(age - gapDuration);
            if (gapTop <= bottomY) continue;
            if (gapBot >= topY) break;
            List<double[]> next = new ArrayList<>(visible.size() + 1);
            for (double[] interval : visible) {
                double s0 = interval[0];
                double s1 = interval[1];
                if (gapTop <= s0 || gapBot >= s1) {
                    next.add(interval);
                    continue;
                }
                if (gapBot > s0) next.add(new double[]{s0, gapBot});
                if (gapTop < s1) next.add(new double[]{gapTop, s1});
            }
            visible = next;
            if (visible.isEmpty()) break;
        }
        return visible;
    }

    private static double evaluateCurveAtSeconds(double seconds) {
        if (seconds <= 0.0) return 0.0;
        if (seconds >= 12.0) return Double.POSITIVE_INFINITY;
        if (seconds <= 3.0) return 100.0 * seconds;
        if (seconds <= 4.0) return 300.0 + 100.0 / K1 * (Math.exp(K1 * (seconds - 3.0)) - 1.0);
        if (seconds <= 5.0) return H2 + 600.0 / K2 * (Math.exp(K2 * (seconds - 4.0)) - 1.0);
        return H3 + 1000.0 / K3 * (Math.exp(K3 * (seconds - 5.0)) - 1.0);
    }
}
