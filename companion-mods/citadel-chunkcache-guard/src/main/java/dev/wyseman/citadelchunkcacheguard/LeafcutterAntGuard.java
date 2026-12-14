package dev.wyseman.citadelchunkcacheguard;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;

/**
 * Secondary guard for {@code EntityLeafcutterAnt} hive references: rejects {@code hivePos}
 * entries that are farther than {@link #MAX_HIVE_DISTANCE} blocks from the ant or in a
 * mismatched Sable sublevel vs world coordinate space.
 */
public final class LeafcutterAntGuard {
    public static final double MAX_HIVE_DISTANCE = 128.0;
    public static final double MAX_HIVE_DISTANCE_SQR = MAX_HIVE_DISTANCE * MAX_HIVE_DISTANCE;

    private LeafcutterAntGuard() {}

    public static boolean isWithinMaxDistance(double antX, double antY, double antZ, @Nullable BlockPos hivePos) {
        if (hivePos == null) {
            return false;
        }
        return isWithinMaxDistance(antX, antY, antZ, hivePos.getX(), hivePos.getY(), hivePos.getZ());
    }

    public static boolean isWithinMaxDistance(double antX, double antY, double antZ, int hiveX, int hiveY, int hiveZ) {
        double dx = antX - (hiveX + 0.5);
        double dy = antY - (hiveY + 0.5);
        double dz = antZ - (hiveZ + 0.5);
        return (dx * dx + dy * dy + dz * dz) <= MAX_HIVE_DISTANCE_SQR;
    }

    public static boolean isHiveReachable(@Nullable EntityLeafcutterAnt ant, @Nullable BlockPos hivePos) {
        if (ant == null || hivePos == null) {
            return false;
        }
        if (!isWithinMaxDistance(ant.getX(), ant.getY(), ant.getZ(), hivePos)) {
            return false;
        }
        return SableSpaceHelper.isSameSpace(ant.level(), ant.blockPosition(), hivePos);
    }
}
