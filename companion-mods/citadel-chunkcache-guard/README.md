# Citadel ChunkCache Guard (Issue #244 & Sable Ship Anthills)

Prevents server `OutOfMemoryError: Java heap space` crashes caused by Citadel's `ChunkCache` allocating massive 2D `LevelChunk[][]` arrays when pathfinding across Sable sublevel plot coordinates (`~20.5M`) and Overworld coordinates, and enables Alex's Mobs `leafcutter_anthill` colonies to live, forage, and return natively on Sable ships.

## Mixins

1. **`ChunkCacheMixin`** (`com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.ChunkCache`) — intercepts `endChunkX` (`i`, local slot 6) and `endChunkZ` (`j`, local slot 7) in `ChunkCache.<init>` before `multianewarray`. If the chunk span exceeds `64` chunks (1,024 blocks) in X or Z, is non-positive, or overflows 32-bit integer arithmetic, resets `chunkX = chunkZ = 0` and clamps `i = j = -1` so the constructor allocates `new LevelChunk[0][0]`, sets `empty = true`, skips the chunk-loading loop, and logs a rate-limited warning.
2. **`AbstractPathJobMixin`** (`com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.pathjobs.AbstractPathJob`) — short-circuits `call()` and `search()` to return `null` immediately when `world` is an oversized `ChunkCache`.
3. **`TileEntityLeafcutterAnthillMixin`** (`com.github.alexthe666.alexsmobs.tileentity.TileEntityLeafcutterAnthill`) — projects ant spawn coordinates out of Sable SubLevel plot space into world space in `addAntToWorld`, binds released ants to their ship anthill `BlockPos`, and projects the search center out of SubLevel space in `getAntsInAreaCount`.
4. **`EntityLeafcutterAntMixin`** (`com.github.alexthe666.alexsmobs.entity.EntityLeafcutterAnt`) — preserves live ship-bound `hivePos` references, tethers stray ship ants back onto their ship if they drift outside `sub.boundingBox() + 4.0`, and clears invalid/removed ship hives or unreachable (>128 blocks / cross-space) world hives.
5. **`ReturnToHiveGoalMixin`** (`EntityLeafcutterAnt$ReturnToHiveGoal`) — skips Overworld POI scans for unlinked ants on a Sable SubLevel, steers ship-bound ants to the projected world-space anthill position via `MoveControl` + `tryEnterHive` (with stuck-timeout fallback), and prevents cross-space `startMovingToFar` pathjobs.
6. **`LeafcutterAntAIForageLeavesMixin`** (`com.github.alexthe666.alexsmobs.entity.ai.LeafcutterAntAIForageLeaves`) — searches SubLevel leaf blocks around a ship anthill (transforming the ant's position into plot space once), overrides `canContinueToUse`, `shouldRecalculatePath`, `start`, and `tick` to walk toward projected world coordinates and harvest leaves on the ship without triggering cross-space pathfinding.

## Build & Test

ModDev (NeoForge 21.1.265), Java 21. Pinned upstream jars (`citadel-1.21.1-2.7.6.jar`, `alexsmobs-1.22.17.jar`, `sable-neoforge-1.21.1-2.0.6.jar`) are fetched and SHA-1 verified into `build/deps/`.

```powershell
cd companion-mods/citadel-chunkcache-guard
.\gradlew.bat check build
```

Built jar: `.pakku/overrides/mods/citadelchunkcacheguard-1.0.0.jar` (LFS).
