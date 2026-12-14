# Citadel ChunkCache Guard (Issue #244)

Prevents server `OutOfMemoryError: Java heap space` crashes caused by Citadel's `ChunkCache` allocating massive 2D `LevelChunk[][]` arrays when pathfinding across Sable sublevel plot coordinates (`~20.5M`) and Overworld coordinates (originally triggered by an `alexsmobs:leafcutter_anthill` placed on a Sable airship).

## Mixins

1. **`ChunkCacheMixin`** (`com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.ChunkCache`) — intercepts `endChunkX` (`i`, local slot 6) and `endChunkZ` (`j`, local slot 7) in `ChunkCache.<init>` before `multianewarray`. If the chunk span exceeds `64` chunks (1,024 blocks) in X or Z, is non-positive, or overflows 32-bit integer arithmetic, resets `chunkX = chunkZ = 0` and clamps `i = j = -1` so the constructor allocates `new LevelChunk[0][0]`, sets `empty = true`, skips the chunk-loading loop, and logs a rate-limited warning.
2. **`AbstractPathJobMixin`** (`com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.pathjobs.AbstractPathJob`) — short-circuits `call()` and `search()` to return `null` immediately when `world` is an oversized `ChunkCache`.
3. **`EntityLeafcutterAntMixin`** (`com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt`) & **`ReturnToHiveGoalMixin`** (`EntityLeafcutterAnt$ReturnToHiveGoal`) — secondary guard that clears `hivePos` if the stored hive is farther than `128` blocks from the ant or in a mismatched Sable sublevel / world coordinate space (`SableCompanion.isInPlotGrid` / `getContaining`), preventing repeated cross-space block entity queries, leaf-forage searches, and pathjobs.

## Build & Test

ModDev (NeoForge 21.1.265), Java 21. Pinned upstream jars (`citadel-1.21.1-2.7.6.jar`, `alexsmobs-1.22.17.jar`, `sable-neoforge-1.21.1-2.0.6.jar`) are fetched and SHA-1 verified into `build/deps/`.

```powershell
cd companion-mods/citadel-chunkcache-guard
.\gradlew.bat check build
```

Built jar: `.pakku/overrides/mods/citadelchunkcacheguard-1.0.0.jar` (LFS).
