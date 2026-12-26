package dev.autis.shipcost;

/**
 * What one sample saw of one ship.
 *
 * @param awakeTicks ticks in which the ship's position or rotation changed at all
 * @param speed      average speed over the sample, in blocks per second
 * @param scanned    false if the time budget ran out before the ship's blocks were looked at
 */
record ShipStats(String name, String dimension, int x, int y, int z, int blocks, double mass, int awakeTicks,
                 int ticks, double speed, int touching, int againstShips, int inLiquid, int shipsTouched, boolean scanned) {
    /** Slower than this is only settling or jitter. */
    private static final double MOVING_SPEED = 0.05;

    double awakeFraction() {
        return ticks == 0 ? 0 : (double) awakeTicks / ticks;
    }

    String state() {
        if (awakeTicks == 0) return "at rest";
        return speed >= MOVING_SPEED ? "moving" : "jittering";
    }
}
