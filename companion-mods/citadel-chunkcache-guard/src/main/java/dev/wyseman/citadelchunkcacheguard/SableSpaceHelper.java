package dev.wyseman.citadelchunkcacheguard;

import com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Optional, guarded Sable coordinate-space and ship-bound SubLevel bridge.
 *
 * <p>All Sable API types are isolated inside {@link SableBridge} and guarded against
 * {@link LinkageError} / {@link RuntimeException} so unit tests and environments without Sable
 * degrade cleanly.
 */
public final class SableSpaceHelper {
    private static final boolean SABLE_PRESENT = detectSable();

    private SableSpaceHelper() {}

    private static boolean detectSable() {
        try {
            Class.forName("dev.ryanhcode.sable.companion.SableCompanion", false, SableSpaceHelper.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        }
    }

    /**
     * Returns {@code true} if Sable is not installed or if both positions belong to the same space
     * (either both in world space, or both inside the same Sable sublevel).
     */
    public static boolean isSameSpace(@Nullable Level level, @Nullable BlockPos posA, @Nullable BlockPos posB) {
        if (level == null || posA == null || posB == null) {
            return false;
        }
        if (!SABLE_PRESENT) {
            return true;
        }
        try {
            return SableBridge.isSameSpace(level, posA, posB);
        } catch (LinkageError | RuntimeException ignored) {
            return true;
        }
    }

    public static boolean isInPlotGrid(@Nullable Level level, @Nullable BlockPos pos) {
        if (level == null || pos == null || !SABLE_PRESENT) {
            return false;
        }
        try {
            return SableBridge.isInPlotGrid(level, pos);
        } catch (LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    public static boolean hasLiveSubLevel(@Nullable Level level, @Nullable BlockPos pos) {
        if (level == null || pos == null || !SABLE_PRESENT) {
            return false;
        }
        try {
            return SableBridge.hasLiveSubLevel(level, pos);
        } catch (LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    public static boolean isLiveShipHive(@Nullable Level level, @Nullable BlockPos hivePos) {
        return classifyHive(level, hivePos) == LeafcutterAntGuard.HiveSpaceState.LIVE_SHIP_HIVE;
    }

    public static LeafcutterAntGuard.HiveSpaceState classifyHive(@Nullable Level level, @Nullable BlockPos hivePos) {
        if (level == null || hivePos == null || !SABLE_PRESENT) {
            return LeafcutterAntGuard.HiveSpaceState.WORLD_SPACE;
        }
        try {
            return SableBridge.classifyHive(level, hivePos);
        } catch (LinkageError | RuntimeException ignored) {
            return LeafcutterAntGuard.HiveSpaceState.WORLD_SPACE;
        }
    }

    public static boolean isOnSubLevel(@Nullable Entity entity) {
        if (entity == null || !SABLE_PRESENT) {
            return false;
        }
        try {
            return SableBridge.isOnSubLevel(entity);
        } catch (LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    public static Vec3 projectOut(@Nullable Level level, Vec3 plotPos) {
        if (level == null || !SABLE_PRESENT) {
            return plotPos;
        }
        try {
            return SableBridge.projectOut(level, plotPos);
        } catch (LinkageError | RuntimeException ignored) {
            return plotPos;
        }
    }

    public static Vec3 projectOutBlockCenter(@Nullable Level level, BlockPos plotPos) {
        return projectOut(level, Vec3.atCenterOf(plotPos));
    }

    public static Vec3 projectOutAbove(@Nullable Level level, BlockPos plotPos) {
        return projectOut(level, Vec3.upFromBottomCenterOf(plotPos, 1.0));
    }

    public static Vec3 projectIntoSubLevel(@Nullable Level level, @Nullable BlockPos plotRefPos, Vec3 worldPos) {
        if (level == null || plotRefPos == null || !SABLE_PRESENT) {
            return worldPos;
        }
        try {
            return SableBridge.projectIntoSubLevel(level, plotRefPos, worldPos);
        } catch (LinkageError | RuntimeException ignored) {
            return worldPos;
        }
    }

    @Nullable
    public static int[] getPlotBounds(@Nullable Level level, @Nullable BlockPos plotRefPos) {
        if (level == null || plotRefPos == null || !SABLE_PRESENT) {
            return null;
        }
        try {
            return SableBridge.getPlotBounds(level, plotRefPos);
        } catch (LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    public static boolean isOutsideShipBounds(@Nullable Level level, @Nullable BlockPos hivePos, Vec3 worldPos, double margin) {
        if (level == null || hivePos == null || !SABLE_PRESENT) {
            return false;
        }
        try {
            return SableBridge.isOutsideShipBounds(level, hivePos, worldPos, margin);
        } catch (LinkageError | RuntimeException ignored) {
            return false;
        }
    }

    /**
     * Separate nested class so Sable API types are only linked when Sable is present.
     */
    private static final class SableBridge {
        private static boolean isRemoved(SubLevelAccess sub) {
            return sub instanceof SubLevel sl && sl.isRemoved();
        }

        static boolean isSameSpace(Level level, BlockPos posA, BlockPos posB) {
            SableCompanion sable = SableCompanion.INSTANCE;
            boolean aPlot = sable.isInPlotGrid(level, posA);
            boolean bPlot = sable.isInPlotGrid(level, posB);
            if (aPlot != bPlot) {
                return false;
            }
            if (aPlot) {
                return sable.getContaining(level, posA) == sable.getContaining(level, posB);
            }
            return true;
        }

        static boolean isInPlotGrid(Level level, BlockPos pos) {
            return SableCompanion.INSTANCE.isInPlotGrid(level, pos);
        }

        static boolean hasLiveSubLevel(Level level, BlockPos pos) {
            SubLevelAccess sub = SableCompanion.INSTANCE.getContaining(level, pos);
            return sub != null && !isRemoved(sub);
        }

        static LeafcutterAntGuard.HiveSpaceState classifyHive(Level level, BlockPos hivePos) {
            SableCompanion sable = SableCompanion.INSTANCE;
            SubLevelAccess sub = sable.getContaining(level, hivePos);
            if (sub != null) {
                if (isRemoved(sub)) {
                    return LeafcutterAntGuard.HiveSpaceState.INVALID_SHIP_HIVE;
                }
                if (!(level.getBlockEntity(hivePos) instanceof TileEntityLeafcutterAnthill)) {
                    return LeafcutterAntGuard.HiveSpaceState.INVALID_SHIP_HIVE;
                }
                return LeafcutterAntGuard.HiveSpaceState.LIVE_SHIP_HIVE;
            }
            if (sable.isInPlotGrid(level, hivePos)) {
                return LeafcutterAntGuard.HiveSpaceState.INVALID_SHIP_HIVE;
            }
            return LeafcutterAntGuard.HiveSpaceState.WORLD_SPACE;
        }

        static boolean isOnSubLevel(Entity entity) {
            SubLevelAccess sub = SableCompanion.INSTANCE.getTrackingSubLevel(entity);
            return sub != null && !isRemoved(sub);
        }

        static Vec3 projectOut(Level level, Vec3 plotPos) {
            return SableCompanion.INSTANCE.projectOutOfSubLevel(level, plotPos);
        }

        static Vec3 projectIntoSubLevel(Level level, BlockPos plotRefPos, Vec3 worldPos) {
            SubLevelAccess sub = SableCompanion.INSTANCE.getContaining(level, plotRefPos);
            if (sub == null || isRemoved(sub)) {
                return worldPos;
            }
            return sub.logicalPose().transformPositionInverse(worldPos);
        }

        @Nullable
        static int[] getPlotBounds(Level level, BlockPos plotRefPos) {
            SubLevelAccess sub = SableCompanion.INSTANCE.getContaining(level, plotRefPos);
            if (!(sub instanceof SubLevel sl) || sl.isRemoved()) {
                return null;
            }
            LevelPlot plot = sl.getPlot();
            if (plot == null) {
                return null;
            }
            BoundingBox3ic bb = plot.getBoundingBox();
            if (bb == null) {
                return null;
            }
            return new int[] { bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ() };
        }

        static boolean isOutsideShipBounds(Level level, BlockPos hivePos, Vec3 worldPos, double margin) {
            SubLevelAccess sub = SableCompanion.INSTANCE.getContaining(level, hivePos);
            if (sub == null || isRemoved(sub)) {
                return false;
            }
            BoundingBox3dc bb = sub.boundingBox();
            if (bb == null) {
                return false;
            }
            return LeafcutterAntGuard.isOutsideBounds(
                worldPos.x, worldPos.y, worldPos.z,
                bb.minX(), bb.minY(), bb.minZ(),
                bb.maxX(), bb.maxY(), bb.maxZ(),
                margin
            );
        }
    }
}
