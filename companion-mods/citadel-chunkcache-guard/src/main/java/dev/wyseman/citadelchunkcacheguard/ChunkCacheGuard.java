package dev.wyseman.citadelchunkcacheguard;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bounds check and rate-limited diagnostics for Citadel {@code ChunkCache} allocations.
 *
 * <p>Citadel's {@code ChunkCache} allocates {@code new LevelChunk[endChunkX - chunkX + 1][endChunkZ - chunkZ + 1]}.
 * When start and end coordinates span Sable sublevel plot space (~20.5M) and Overworld coordinates,
 * that single allocation requests >1.6 trillion references (~13 TB) and OOMs the server.
 */
public final class ChunkCacheGuard {
    public static final int MAX_CHUNK_SPAN = 64;

    private static final Logger LOGGER = LoggerFactory.getLogger("citadelchunkcacheguard");
    private static final long LOG_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(30);
    private static final AtomicLong LAST_LOG_NANOS = new AtomicLong(Long.MIN_VALUE);
    private static final AtomicInteger SUPPRESSED_LOGS = new AtomicInteger();

    private ChunkCacheGuard() {}

    /**
     * Returns {@code true} if constructing a Citadel {@code ChunkCache} for {@code [posFrom - range, posTo + range]}
     * would allocate an array larger than {@link #MAX_CHUNK_SPAN} in X or Z, have a non-positive span,
     * or overflow 32-bit integer arithmetic.
     */
    public static boolean isOversized(@Nullable BlockPos posFrom, @Nullable BlockPos posTo, int range) {
        if (posFrom == null || posTo == null) {
            return true;
        }
        return isOversized(posFrom.getX(), posFrom.getZ(), posTo.getX(), posTo.getZ(), range);
    }

    public static boolean isOversized(int fromX, int fromZ, int toX, int toZ, int range) {
        if (range < 0) {
            return true;
        }
        long minChunkX = ((long) fromX - (long) range) >> 4;
        long minChunkZ = ((long) fromZ - (long) range) >> 4;
        long maxChunkX = ((long) toX + (long) range) >> 4;
        long maxChunkZ = ((long) toZ + (long) range) >> 4;

        // Also guard against 32-bit int overflow in Citadel's own arithmetic.
        int intMinChunkX = (fromX - range) >> 4;
        int intMinChunkZ = (fromZ - range) >> 4;
        int intMaxChunkX = (toX + range) >> 4;
        int intMaxChunkZ = (toZ + range) >> 4;
        if (intMinChunkX != minChunkX
            || intMinChunkZ != minChunkZ
            || intMaxChunkX != maxChunkX
            || intMaxChunkZ != maxChunkZ) {
            return true;
        }

        long spanX = maxChunkX - minChunkX + 1L;
        long spanZ = maxChunkZ - minChunkZ + 1L;
        return spanX <= 0L || spanZ <= 0L || spanX > MAX_CHUNK_SPAN || spanZ > MAX_CHUNK_SPAN;
    }

    public static void logOversized(@Nullable BlockPos posFrom, @Nullable BlockPos posTo, int range) {
        long now = System.nanoTime();
        long prev = LAST_LOG_NANOS.get();
        if (prev == Long.MIN_VALUE || (now - prev) >= LOG_INTERVAL_NANOS) {
            if (LAST_LOG_NANOS.compareAndSet(prev, now)) {
                int suppressed = SUPPRESSED_LOGS.getAndSet(0);
                long spanX = posFrom != null && posTo != null
                    ? (((long) posTo.getX() + (long) range) >> 4) - (((long) posFrom.getX() - (long) range) >> 4) + 1L
                    : -1L;
                long spanZ = posFrom != null && posTo != null
                    ? (((long) posTo.getZ() + (long) range) >> 4) - (((long) posFrom.getZ() - (long) range) >> 4) + 1L
                    : -1L;
                LOGGER.warn(
                    "Blocked oversized Citadel ChunkCache allocation: from={} to={} range={} chunkSpan={}x{} (limit {}, suppressed={})",
                    posFrom, posTo, range, spanX, spanZ, MAX_CHUNK_SPAN, suppressed);
                return;
            }
        }
        SUPPRESSED_LOGS.incrementAndGet();
    }
}
