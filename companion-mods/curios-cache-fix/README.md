# Curios Cache Fix (#145 slice: Xaero / Iron's Spellbooks / Curios / EnigmaticLegacyPlus)

Client render-thread allocations in issue #145's Run 2 scaled with entity count:
`curios` 24.15% (1.17 GB/25s), `irons_spellbooks` 12.51% (607 MB),
`xaerominimap` 12.27% (595 MB) inclusive of the Render thread. Root chain:
Xaero `RadarSession.update()` -> `Entity.isInvisibleTo()` ->
Iron's `CurioBaseItem.isEquippedBy()` -> `Curios.findFirstCurio()` ->
`Curios.itemCacheKey()`, which stringifies every data component of every
equipped stack (stream + reduce + `Optional.toString`) on every call, for
every entity, every frame. Separately, EnigmaticLegacyPlus's overlay/fog
render handlers call `ISpellstone.get()` every frame, which rebuilds the
Curios capability (`CurioInventoryCapability.<init>` +
`AccessoriesCapability.get()`) and hammers Guava `LocalCache.getIfPresent`.

## Mixins

1. **`CuriosItemCacheKeyMixin`** (common, both sides) — memoizes
   `Curios.itemCacheKey(ItemStack)` in a synchronized `WeakHashMap`.
   Correctness: `itemCacheKey` is a pure function of (item, component map);
   ItemStack component mutations replace the component-map instance, so the
   cached entry is validated against the exact map reference and recomputed
   (via the original method) whenever equipment/components change. Weak keys
   drop entries with the stacks.
2. **`SpellstoneGetMixin`** (common, both sides) — interface mixin into
   `ISpellstone.get(LivingEntity)` (interface targets require an interface
   mixin class, which may not declare fields; the cache lives in
   `SpellstoneCache`). Caches the result per entity for at most 10 game
   ticks (0.5 s at 20 TPS). Overlay/fog effects are continuous while the
   spellstone is equipped, so the bounded staleness is not observable;
   equipping/unequipping is reflected within 0.5 s.
3. **`RadarSessionThrottleMixin`** (client only) — runs Xaero's
   `RadarSession.update(ClientLevel, Entity, Player)` sweep 1 call in 4.
   Radar positions are re-read every sweep, so worst-case icon lag is
   3 extra frames; entities still show/appear/disappear as before. This is
   a stride on frame calls, not a tick decimation: at 60 FPS the sweep runs
   15x/s (still faster than the 20 TPS entity tick that feeds it).

All targets are pinned by `neoforge.mods.toml` version ranges to the exact
shipped jars (Curios 9.5.1, EnigmaticLegacyPlus 1.21.1-1.1.2,
Xaero Minimap 26.6.0). The dedicated server never loads the client mixin
(it is in the config's `client` list) and has no Xaero dependency; shipping
the jar in `.pakku/overrides/mods/` (both sides, like `enigmaticlegacyfix`)
is therefore safe and also gives the server the `itemCacheKey` memoization.

## Build

ModDev (NeoForge 21.1.265), Java 21. Pinned upstream jars are fetched into
`build/deps/` by the `fetchDeps` task (URLs/sha1 expectations in
`build.gradle` from `pakku-lock.json`); nothing upstream is repacked.

```powershell
cd companion-mods/curios-cache-fix
.\gradlew.bat build
```

Built jar: `.pakku/overrides/mods/curioscachefix-<version>.jar` (LFS).

## Verification status

Build + javap signature checks done (see PR). In-game Spark/FPS
verification is **pending** an owner-approved test run: local launches
before the stop order surfaced and fixed an interface-mixin FATAL in
`SpellstoneGetMixin`; no further launches were made. Repro for the approved
run: launch the pack client on a local singleplayer instance copy, spawn/
stand near ~190 entities at spawn, run `/sparkc profiler --alloc --thread *`
for 25 s before/after, compare `curios` / `irons_spellbooks` /
`xaerominimap` inclusive alloc shares and FPS; confirm radar icons still
track entities and spellstone overlay/fog still render while equipped.
