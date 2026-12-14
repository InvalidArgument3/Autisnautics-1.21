package dev.wyseman.citadelsablecompat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.concurrent.atomic.AtomicLong;

public final class SableAnthillHelper {
    public static final int MAX_CHUNK_SPAN = 64;
    public static final int MAX_CACHE_RANGE = 256;
    public static final double MAX_PATH_DIST_SQR = 1024.0 * 1024.0;
    public static final double SHIP_TETHER_MARGIN = 4.0;

    private static final AtomicLong LAST_WARN_MS = new AtomicLong(0L);

    private SableAnthillHelper() {}

    @Nullable
    public static SubLevel getSubLevel(@Nullable Level level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        return Sable.HELPER.getContaining(level, pos);
    }

    public static boolean isInPlotGrid(@Nullable Level level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return false;
        }
        return Sable.HELPER.isInPlotGrid(level, pos.getX(), pos.getZ());
    }

    public static Vec3 projectOut(Level level, Vec3 plotPos) {
        return Sable.HELPER.projectOutOfSubLevel(level, plotPos);
    }

    public static Vec3 projectOutBlockCenter(Level level, BlockPos plotPos) {
        return projectOut(level, Vec3.atCenterOf(plotPos));
    }

    public static Vec3 projectOutAbove(Level level, BlockPos plotPos) {
        return projectOut(level, Vec3.upFromBottomCenterOf(plotPos, 1.0));
    }

    public static boolean isOutsideSubLevelBounds(SubLevel sub, Vec3 worldPos, double margin) {
        BoundingBox3dc bb = sub.boundingBox();
        if (bb == null) {
            return false;
        }
        return worldPos.x < bb.minX() - margin || worldPos.x > bb.maxX() + margin
            || worldPos.y < bb.minY() - margin || worldPos.y > bb.maxY() + margin
            || worldPos.z < bb.minZ() - margin || worldPos.z > bb.maxZ() + margin;
    }

    public static void logClampedSpan(BlockPos minPos, BlockPos maxPos, int range, long spanX, long spanZ) {
        long now = System.currentTimeMillis();
        long prev = LAST_WARN_MS.get();
        if (now - prev >= 10_000L && LAST_WARN_MS.compareAndSet(prev, now)) {
            CitadelSableCompatMod.LOGGER.warn(
                "Blocked oversized Citadel ChunkCache allocation: min={} max={} range={} chunkSpan=({},{})",
                minPos, maxPos, range, spanX, spanZ
            );
        }
    }
}
