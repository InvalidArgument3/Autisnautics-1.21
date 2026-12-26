package dev.autis.shipcost;

/** Time spent in Sable's ship tick across all dimensions. Server thread only; off unless sampling. */
public final class PhysicsTimer {
    public static boolean running;
    public static long nanos;

    private PhysicsTimer() {}

    static void start() {
        nanos = 0;
        running = true;
    }

    static void stop() {
        running = false;
    }
}
