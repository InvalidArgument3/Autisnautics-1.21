package dev.wyseman.citadelchunkcacheguard;

/**
 * Duck interface implemented by {@code ChunkCacheMixin} so {@code AbstractPathJobMixin}
 * can tell whether a {@code ChunkCache} was clamped empty due to an oversized chunk span.
 */
public interface ChunkCacheGuardAccess {
    boolean citadelChunkCacheGuard$isOversized();
}
