# Render Flush Guard

Client-only companion for #145 items 1-3. It does not edit Iris, Sable or
KubeJS. The pack loads `renderflushguard-1.0.1.jar` from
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

## Local test evidence

- `./build.sh` succeeds (WSL, Java 21): `MixinAudit OK` (including the
  no-mixin-into-mixin assertion, negative-tested against a dummy mixin
  targeting Sable's `ParticleMixin`), jar written with 5 entries, no
  dependency classes leaked, and the build asserts
  `required:false`/`defaultRequire:0` in the mixin config.
- No local singleplayer FPS/Spark before-after or screenshots in this
  session: this machine has no Prism instance or pack world (the #145
  profile machine is THEWORKSTATIONTM). Before/after FPS and Spark CPU at
  spawn (854x480), plus visual checks (rain/campfire particles, IE wires,
  GadgetsNGizmos particles, a KubeJS highlight), still need a run on a
  machine with the instance. That is the blocker for calling this verified
  in-game; the build/audit evidence above is what was verifiable here.

## Rollback

Replace `.pakku/client-overrides/mods/renderflushguard-1.0.1.jar` (and the
copy in `mods/`) with the previous 1.0.0 jar to roll back the sampler change.
Removing the companion entirely restores all upstream behavior.
