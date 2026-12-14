package dev.wyseman.citadelchunkcacheguard;

import com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;

/**
 * Guard and ship-hive reachability rules for {@code EntityLeafcutterAnt} hive references.
 *
 * <ul>
 *   <li>Live ship-bound anthills (inside an active Sable {@code SubLevel} with a valid
 *       {@code TileEntityLeafcutterAnthill}) remain valid even across plot-to-world coordinates;
 *       ship mixins project coordinates and tether ants back onto the ship.</li>
 *   <li>Orphaned plot-grid coordinates, removed {@code SubLevel}s, or destroyed ship anthills
 *       are rejected and cleared immediately.</li>
 *   <li>World-space hives are rejected if farther than {@link #MAX_HIVE_DISTANCE} blocks away
 *       or in a mismatched Sable coordinate space.</li>
 * </ul>
 */
public final class LeafcutterAntGuard {
    public static final double MAX_HIVE_DISTANCE = 128.0;
    public static final double MAX_HIVE_DISTANCE_SQR = MAX_HIVE_DISTANCE * MAX_HIVE_DISTANCE;
    public static final double SHIP_TETHER_MARGIN = 4.0;

    public enum HiveSpaceState {
        LIVE_SHIP_HIVE,
        INVALID_SHIP_HIVE,
        WORLD_SPACE
    }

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

    public static boolean isOutsideBounds(
        double x, double y, double z,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        double margin
    ) {
        return x < minX - margin || x > maxX + margin
            || y < minY - margin || y > maxY + margin
            || z < minZ - margin || z > maxZ + margin;
    }

    /**
     * Pure reachability predicate used both at runtime and in unit tests.
     */
    public static boolean isHiveReachable(HiveSpaceState hiveState, boolean sameSpace, boolean withinMaxDistance) {
        return switch (hiveState) {
            case LIVE_SHIP_HIVE -> true;
            case INVALID_SHIP_HIVE -> false;
            case WORLD_SPACE -> sameSpace && withinMaxDistance;
        };
    }

    public static boolean isHiveReachable(@Nullable EntityLeafcutterAnt ant, @Nullable BlockPos hivePos) {
        if (ant == null || hivePos == null) {
            return false;
        }
        HiveSpaceState state = SableSpaceHelper.classifyHive(ant.level(), hivePos);
        if (state == HiveSpaceState.LIVE_SHIP_HIVE) {
            return true;
        }
        if (state == HiveSpaceState.INVALID_SHIP_HIVE) {
            return false;
        }
        boolean withinDistance = isWithinMaxDistance(ant.getX(), ant.getY(), ant.getZ(), hivePos);
        boolean sameSpace = withinDistance && SableSpaceHelper.isSameSpace(ant.level(), ant.blockPosition(), hivePos);
        return isHiveReachable(state, sameSpace, withinDistance);
    }
}
