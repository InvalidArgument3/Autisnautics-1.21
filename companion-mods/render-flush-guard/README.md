# Render Flush Guard

Client-only companion for #145 items 1-3, plus a crash guard for More Red
wire inside a Gadgets n Gizmos hologram (item 4). It does not edit Iris,
Sable, KubeJS, More Red or Gadgets n Gizmos. The pack loads `renderflushguard-1.0.3.jar` from
`.pakku/client-overrides/mods/` (Git LFS), the same place as
`neodymiumguard`. It does not go in `.pakku/overrides/mods`, because that
folder is copied onto the server and every hook here is client rendering.

Minecraft 1.21.1, NeoForge 21.1.265. Built with `build.sh` and Java 21. The
compile classpath is the shipped `sable-neoforge-1.21.1-2.0.6.jar` (sha1
`cf46f7e8c1511f170abcdbee739944f0540549bf`), `kubejs-neoforge-2101.7.2-build.381.jar`
(sha1 `b282ba250cdd247f319c016df02ff9e600caadb1`), the jarjar-nested
`sable-companion-common-1.21.1-1.6.0.jar` extracted from the Sable jar, and a
Mojmap remap of the official 1.21.1 client. Those jars are audit inputs and
are not copied into the mod jar. `build.sh` runs `MixinAudit`, which asserts
every target class and method below exists in the shipped jars.

## What it changes

### Gaussian color sampling

The client accumulates the 216 weighted samples in scalar doubles instead of
allocating two temporary vectors per sample. It keeps the vanilla kernel,
iteration order, fetch calls, and arithmetic order. A standalone comparison
against the shipped Minecraft implementation checked 10,000 randomized
positions bit-for-bit; `MixinAudit` also checks the target method signature.
To run the comparison as part of `build.sh`, set `SAMPLER_TEST_CP` to a
colon-separated classpath containing the Minecraft runtime dependency jars.
Without it, the build reports that the comparison was skipped.

In a single-session ABBA test of 0.1.144 on THEWORKSTATIONTM, with the existing
guard enabled and Dynamic FPS disabled for all four windows, JFR captured 43
and 37 render-thread allocation samples with `CubicSampler` in the stack in
the baseline windows, versus 0 and 1 with the new hook. The sampled weights
were approximately 104 and 77 KiB per rendered frame in baseline versus 0 and
0.7 KiB in the candidate windows; these are sampling estimates, not exact
allocation counts. Average FPS was 104 and 119 in baseline versus 105 and
128 with the hook, which is too variable to establish an FPS improvement.
All four windows used the same fixed view at 854x480 and passed focus, frame
limit, screen, position, and rotation telemetry checks.

### 1. Iris flush storm — config-none, mixin coalesce

`FullyBufferedMultiBufferSource.endBatch()` (Iris 1.8.14-beta.1) draws its
segments, then calls `SegmentedBufferBuilder.clearBuffers(int)` on every
builder. `clearBuffers` is `buffers.values().removeIf(...)`; the predicate
calls `ByteBufferBuilderHolder.deleteOrClear(int)`, which calls
`System.currentTimeMillis()` (`clock_gettime`) per holder. The #145 Run 2
profile attributes ~11.5% of the render thread to five hooks calling
`endBatch()` per frame: GadgetsNGizmos (4.91%), Immersive Engineering
(1.81%), Theurgy (1.67%), OctoLib (1.66%) and Iris itself (1.52%).

No shipped config in those mods switches their flush calls off (checked
against the shipped jars/configs in this repo; IE's `LevelStageRenders`
flushes unconditionally in `finish()`). `SegmentedBufferBuilderMixin`
instead coalesces at the Iris end: `getBuffer(RenderType)` RETURN sets a
per-builder dirty flag, and `clearBuffers` HEAD cancels when nothing was
drawn since the previous clear. `getBuffer` is the only entry that puts
vertices into a builder, so an empty repeat skips only the
`removeIf`/`currentTimeMillis` expiry pass; idle-holder deletion is delayed
by one flush. Any flush that follows real drawing (IE wires after a draw,
GadgetsNGizmos deferred geometry after a draw) still runs its clear.

In 1.0.2, `FullyBufferedMultiBufferSourceMixin` selects the shortest normal
Iris idle timeout (1,000 ms) directly. In the pinned Iris build,
`getTargetClearTime()` sums every holder's capacity solely to choose among
1,000, 5,000 and 10,000 ms. The new hook avoids that scan. A shorter cache
lifetime also matters because Cobblemon's `PosableModel.makeLayer` creates
fresh render types. Thousands of one-use holders can otherwise accumulate
and get scanned on every nonempty flush.

Iris still draws the segments before clearing and tracks each holder's last
use. It still clears recently used buffers, frees expired ones and handles
allocation failures. Layers reused after more than a second may allocate a
new buffer sooner. Check that tradeoff on other scenes and re-audit the
timeout choices and call site before updating Iris.

### 2. Sable particle wrap — DROPPED (upstream-only)

The first build of this companion shipped a `SableParticleMoveMixin` with
`@Mixin(targets="dev.ryanhcode.sable.mixin.particle.ParticleMixin")`. The
production test (2026-12-10) failed during mod construction:
`NoClassDefFoundError: dev.ryanhcode.sable.mixin.particle.ParticleMixin is
invalid` — production Mixin rejects mixing into a mixin class, regardless
of the dev-environment signature checks the old audit performed. That
mixin is removed; this jar contains no Sable hook.

Redesign analysis (`javap -c -p -v` on the shipped jars):

- Sable's cost is `ParticleMixin#sable$moveWithSubLevels(DDD, Operation)`,
  annotated `@WrapMethod(method=["move"])` on a mixin whose config
  (`sable.mixins.json`) sets no priority, i.e. the default 1000. It wraps
  the whole of `net.minecraft.client.particle.Particle.move(DDD)V`: every
  call allocates a `BoundingBox3d`, an `ObjectOpenHashSet` (the 119 MB/25s
  in #145 Run 1), five `Vector3d`s and more, then calls the wrapped
  operation once when no sub-level intersects.
- A competing `@WrapMethod` on `Particle.move` cannot bypass it: whichever
  wrapper is outermost, calling `original.call(...)` enters the next
  handler in the chain — Sable's, with its allocations already done — and
  the real method body is not otherwise reachable from a handler. The only
  way to skip Sable's handler is to not call `original` and reimplement
  vanilla `Particle.move` (collision/clipping against the level), which is
  exactly the behaviour particles rely on everywhere; that is not a safe
  guard patch.
- An `@Inject(HEAD, cancellable)` on `Particle.move` has the same problem
  from the other side: cancelling skips the wrapped body too, and invoking
  the move again from the handler re-enters the wrap chain.
- `@Redirect`/`@WrapOperation` on the `ObjectOpenHashSet.<init>` inside
  Sable's handler targets an instruction that exists only in a mixin-added
  method, i.e. the same mixin-into-mixin targeting production rejects.

So there is no production-safe mixin design that provably skips Sable's
per-particle allocations while preserving its semantics. The allocation is
**upstream-only** (a Sable fix: early-out before allocating the set when
`getAllIntersecting` is empty and nothing is tracked). In-pack mitigation
is PR #147's ParticleRain caps, which reduce the particle count that pays
this cost; this PR does not edit `config/particlerain.json` /
`particlerain.json5` (Worker A's file).

`MixinAudit` now asserts no `@Mixin` target of ours is itself a `@Mixin`
class in any shipped jar it is given (KubeJS, Iris, and the Sable jar when
present), and was negative-tested against a dummy mixin targeting
`ParticleMixin`: it fails with `mixin-into-mixin target ... is itself a
@Mixin class`. The mixin config is also `required: false` with
`defaultRequire: 0`: these are perf-only guard hooks, and a single failed
target must degrade to upstream behaviour, never to a fatal broken-state
exit.

### 3. KubeJS highlight depth — mixin guard

`HighlightRenderer.renderAfterLevel` calls `updateDepth(Minecraft)`
unconditionally; each non-null chain's `clearDepth` blits depth
(`glBlitFramebuffer`). The consuming draws already no-op when idle:
`renderAfterEntities` returns unless a shader is loaded and blocks or
entities are highlighted. `HighlightRendererMixin` cancels `updateDepth`
at HEAD when the world side is idle (no chain, no shader, or both highlight
maps empty) and the GUI side is idle (no chain or no hovered slots). When
something is highlighted the blit runs exactly as before.

Veil/Ars multi-pass sky rendering is upstream behaviour with no pack-owned
config found in this repo; untouched.

### 4. Null-level block tint crash - More Red wire in a hologram projector

Seen live on pack 0.1.147: a Create: Gadgets n Gizmos `world_hologram_projector`
whose area contained More Red red alloy wire crashed every nearby client with
`NullPointerException: Cannot invoke "BlockAndTintGetter.getBlockEntity(BlockPos)"
because "world" is null` at `commoble.morered.client.ColorHandlers.getRedAlloyWireBlockTint`,
called from `HologramProjectionRenderer.blockColor`.

The projector (`gadgetsngizmos` 2.1.3, `HologramProjectionRenderer.blockColor`)
calls `BlockColors.getColor(state, null, null, tintIndex)` for every tinted quad.
Vanilla allows a null level and position there, and every vanilla handler copes,
but More Red 6.0.0.3 does not check.

Handlers checked in the shipped More Red jar (`javap -c` on `ColorHandlers` and the
`RegisterColorHandlersEvent.Block` registrations in `ClientProxy`): five block tint
handlers are registered, for the logic plates, latch, pulse gate, redwire posts
(three blocks) and red alloy wire. Only `getRedAlloyWireBlockTint` reads the level
or position; the other four compute from the `BlockState` and tint index alone and
are safe with null.

* `RedAlloyWireTintMixin` injects at HEAD of `getRedAlloyWireBlockTint`. With a null
  level or position it returns the colour of a wire with zero power (`UNLIT`,
  `lerp(86, 255, 0) << 16`) for tint indices 0-18, and `NO_TINT` outside the model's
  range, which is exactly what the handler already answers when it does not read the
  level. With a level and position the handler runs untouched.
* `HologramBlockColorMixin` wraps the one `BlockColors.getColor` call in
  `HologramProjectionRenderer.blockColor` and catches a `RuntimeException`. The block is
  drawn untinted (`-1`, vanilla's "no handler" answer) and the failure is logged at WARN
  once per block with its stack trace, so another mod's tint handler with the same flaw
  cannot crash the client and is not hidden. This is a second line of defence; the
  More Red hook is the fix.

Both hooks are skipped by `GuardMixinPlugin` when `morered` / `gadgetsngizmos` is
not installed.

## Verification

`build.sh` runs `MixinAudit` against the target jars, `BufferGuardCheck`
against the handlers, and `TintGuardCheck`. `TintGuardCheck` loads the real
shipped More Red `ColorHandlers`, shows it throws "world is null" for every wire tint
index with a null level, then checks the mixin handler and `TintGuard` fallback
(cancel and answer for a null level or position, hands off when both are present,
and the fallback equals the real handler's answer for the indices it resolves
without a level). `MixinAudit` also asserts the More Red handler and the projector's
`blockColor` exist with the expected signature and that `blockColor` has exactly one
`BlockColors.getColor` call to wrap. The latter checks the timeout and a sequence of
empty, single-draw and multi-draw flushes. With `SAMPLER_TEST_CP` set, the
10,000 exact sampler comparisons also passed on Java 21.

### Singleplayer measurements

[Per-window results](iris-trials.csv) cover two randomized crossover runs
on build `7820bf81` at 854x480, with a 260 FPS limit, an RTX 3060 Laptop GPU,
private Gamescope and no active shader pack. Each run used a 180 s warmup,
20 s after each switch, then 5 s before each scene. Samples span six
four-second intervals plus bridge latency. The fixed view was (12.6, 220,
12.5), yaw 0, pitch 20. Movement repeated half-block teleports across 1.5
blocks along X, so these figures do not predict chunk exploration.

* `prod` used 1.0.1. A temporary Java agent switched between upstream timeout
  selection (P) and capping the clear argument at 1,000 ms (C).
* `release` used the packaged 1.0.2. An agent switched the new handler off
  (P) and on (R), verifying 10,000 and 1,000 ms at runtime. Each trial
  had two pairs in each order. The agents and frame probe are test-only.

The CPU-bound comparison was specified before these two runs, after an
exploratory dirty-set test. It required render CPU at least 90% of one core
and mean GPU load below 65%. Reject windows with invalid view, focus,
resolution or cap telemetry, lost render thread, three consecutive samples
at 95% GPU or higher, or three above 50% background SM use. Reject pairs
with over 15 points difference in mean background SM use. All pairs
qualified. GPU clocks varied with throughput. The separate original 10%
clock match kept just one fixed pair per run (+8.5% and -1.5%) and no
movement pairs, too few for a clock-matched conclusion.

| Trial | Scene | Median FPS P → enabled | Median p99 ms P → enabled | Median paired FPS change |
| --- | --- | --- | --- | --- |
| prod | Fixed | 114.8 → 174.3 | 15.28 → 11.40 | +42.9% |
| prod | Movement | 116.6 → 168.0 | 15.93 → 11.66 | +41.8% |
| release | Fixed | 106.6 → 162.7 | 17.02 → 12.39 | +53.1% |
| release | Movement | 121.3 → 166.3 | 15.61 → 11.63 | +40.4% |

In the packaged run, render-thread JFR samples with `clearBuffers` in
the stack fell from 31.3% to 8.5%. `SegmentedBufferBuilder.getAllocatedSize`
fell from 2.3% to zero samples. A separate in-game builder test verified
hot reuse, empty clear coalescing, expiry and replacement. Screenshots
showed the world and HUD before, during and after a minimal shader test.
Both versions showed a Colorwheel compatibility warning and an Iris Bonk
framebuffer error with that shader. Full shader compatibility remains
unverified.

## Rollback

Replace `.pakku/client-overrides/mods/renderflushguard-1.0.3.jar` and any
installed copy with version 1.0.2 to remove the null-level tint guards (item 4)
while keeping the earlier optimizations. Version 1.0.1 additionally restores
Iris's adaptive idle timeout. Keep only one version installed.
