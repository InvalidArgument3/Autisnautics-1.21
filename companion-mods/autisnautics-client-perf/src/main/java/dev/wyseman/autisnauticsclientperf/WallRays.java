package dev.wyseman.autisnauticsclientperf;

import net.minecraft.world.phys.Vec3;

public final class WallRays {
    private WallRays() {
    }

    public static boolean isFinite(Vec3 from, Vec3 to) {
        // Any NaN or infinite component makes the sum non-finite.
        return Double.isFinite(from.x + from.y + from.z + to.x + to.y + to.z);
    }
}
