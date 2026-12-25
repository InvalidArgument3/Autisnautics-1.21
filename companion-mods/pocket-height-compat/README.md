# Pocket Cross-Height Compatibility (`pocket_height_compat`)

Install the same `pocketheightcompat` version on both the server and all clients alongside `pym-0.8.6`, `pocket-0.40.8`, and `sable-neoforge-1.21.1-2.0.7`.

## What it fixes

1. **Cross-height plot rebasing (`PlotsMixin`, `PocketCaseItemMixin`, `PlotHeightCompat`)**
   - Autisnautics uses a 720-block-tall Overworld (`-64..656`, 45 sections) alongside the 256-block-tall Nether (`0..256`, 16 sections). Pym 0.8.6's `Plots.restack` shifted sections by `srcMinSection - dstMinSection` and silently dropped sections above `dstSectionCount - 1`, leaving bottled Overworld ships at section 22 with empty bounds in the Nether (`invalid plot bounds: EMPTY`).
   - Clamps the plot-wide `[minUsed, maxUsed]` section span into `[0, dstSectionCount - 1]`, shifts `block_entities`, `block_ticks`, and `fluid_ticks` by the exact `blockShiftY`, updates `min_section_y`, rejects builds taller than the destination dimension (`pocket.case.too_tall`), and injects `blockShiftY` into `PocketCaseItem`'s root and welded member `Plots.delta` returns.
2. **Cross-dimension client preview mirrors & disconnect safety (`BuildMirrorRequestPayloadMixin`, `BuildMirrorsMixin`, `MirrorsMixin`, `ClientSubLevelMixin`)**
   - Rebases preview mirrors and welded rider plots + relative poses across both dimension height differences and cross-dimension plot-slot collisions.
   - Evicts stale wrong-dimension mirrors under Immersive Portals, defensively purges unfinalized client mirrors, and null-guards `ClientSubLevel.renderData` before `close()` on disconnect.
3. **Scaled sub-level anti-tunneling (`ScaledSweepGuardMixin`)**
   - Refreshes `sub.updateBoundingBox()` right before `ScaledSweepGuard.afterStep` reads `sub.boundingBox()`, stopping `0.25x` and `0.0625x` ships from tunneling through Nether stone floors.
4. **False sweep snapbacks on explicit teleports (`RapierPhysicsPipelineTeleportMixin`)**
   - Clears `ScaledSweepGuard` tracking on `RapierPhysicsPipeline.teleport` so explicit articulated-leg teleports (e.g. `Let It Walk`'s `BuiltLegDriver`) are not mistaken for physics tunneling and snapped backward.
5. **Scaled walker `scale^2` tipping-torque over-amplification (`WalkerPhysicsScaleMixin`, conditional via `PocketHeightCompatMixinPlugin`)**
   - Only applied when `let_it_walk` is present on the classpath.
   - Divides the two off-center support-torque cross products in `WalkerPhysics.substep` by Pym's active `forceFactors[1] / forceFactors[0]` (`== scale^2`) so Pym's `scale^5` angular impulse scaling delivers exact `r_world x J_rapier` torque at every scale (instead of `9x` at 3x and `64x` at 8x).

## Build

From this directory with Java 21 (pass `-PpackMods=/path/to/mods` or individual `-PpymJar=...`, `-PpocketJar=...`, `-PsableJar=...`, `-PletItWalkJar=...`, `-PcreateJar=...` if outside default locations):

```sh
./gradlew build
```

Built jar: `build/libs/pocketheightcompat-1.0.0.jar` (packaged into `.pakku/overrides/mods/pocketheightcompat-1.0.0.jar`).
