package dev.wyseman.autisnauticsclientperf;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/** Runs Minecraft's own traverseBlocks on the ray WallHand.ahead builds from a hit in the wrong space (#441). */
public final class WallRayTest {
    private static final int LIMIT = 5_000_000;

    private static final class Endless extends RuntimeException {
    }

    private static int steps(Vec3 from, Vec3 to) {
        int[] steps = {0};
        try {
            BlockGetter.traverseBlocks(from, to, 0, (context, pos) -> {
                if (++steps[0] >= LIMIT) {
                    throw new Endless();
                }
                return null;
            }, context -> 0);
        } catch (Endless endless) {
            return -1;
        }
        return steps[0];
    }

    /** Same arithmetic as WallHand.ahead and WallHand.contact in touch_n_motion 1.0.4. */
    private static Vec3[] contactRay(Vec3 shoulder, Vec3 forward, Vec3 normal, Vec3 hit) {
        double arm = 0.55;
        double distance = hit.subtract(shoulder).dot(forward);
        if (distance > arm) {
            return null;
        }
        double below = Math.sqrt(arm * arm - distance * distance);
        Vec3 palm = shoulder.add(forward.scale(distance)).add(normal.scale(0.02)).add(0.0, -below, 0.0);
        return new Vec3[]{palm.add(normal.scale(0.12)), palm.subtract(normal.scale(0.12))};
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
        System.out.println("ok: " + what);
    }

    public static void main(String[] args) {
        Vec3 shoulder = new Vec3(235.4, 122.4, -1585.3);
        Vec3 west = new Vec3(-1, 0, 0);
        Vec3 east = new Vec3(1, 0, 0);

        Vec3[] near = contactRay(shoulder, west, east, new Vec3(235.0, 122.4, -1585.3));
        check(WallRays.isFinite(near[0], near[1]) && steps(near[0], near[1]) > 0, "ordinary wall: ray is kept and ends");

        // The same wall on a ship, left in Sable plot coordinates.
        Vec3[] plot = contactRay(shoulder, west, east, new Vec3(20481024.0, 122.4, 20485120.5));
        check(Double.isNaN(plot[0].y) && Double.isFinite(plot[0].x), "plot-space hit: only Y of the ray is NaN");
        check(steps(plot[0], plot[1]) == -1, "plot-space hit: unguarded traverseBlocks does not end");
        check(!WallRays.isFinite(plot[0], plot[1]), "plot-space hit: guard rejects the ray");
        System.out.println("WALL_RAY PASS");
    }
}
