# Render Flush Guard

Client-only companion for #145 items 1-3. It does not edit Iris, Sable or
KubeJS. The pack loads `renderflushguard-1.0.0.jar` from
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

### 2. Sable particle wrap — mixin fast-path

Verified by `javap` on the shipped Sable jar:
`dev.ryanhcode.sable.mixin.particle.ParticleMixin#sable$moveWithSubLevels(DDD,
Operation)` allocates a `BoundingBox3d`, an `ObjectOpenHashSet` (the 119
MB/25s in #145 Run 1), five `Vector3d`s and more on every particle move,
then calls the original move once when no sub-level intersects.

`SableParticleMoveMixin` injects at HEAD of that handler. When the particle
has no tracking sub-level (`ParticleExtension#sable$getTrackingSubLevel`),
zero inherited velocity, and neither its current nor destination position
is inside a client sub-level (`Sable.HELPER.getContainingClient`), it calls
the original `Operation` directly and cancels the rest of the handler.
Particles inside/entering a sub-level, tracking one, or carrying inherited
velocity fall through to Sable untouched. Residual risk, stated plainly:
`getContainingClient` is plot-based while Sable's own query is
world-bounding-box intersection, so a particle in a rotated hull's
empty AABB corner (outside the plot, inside the world box) takes the fast
path — the destination check still catches entry into the hull itself.

ParticleRain amounts are Worker A's slice (#101); this PR deliberately does
not edit `config/particlerain.json` / `particlerain.json5`, to avoid a
conflicting double-edit. The fast-path helps whatever particles remain,
including campfire smoke and Ars glow particles at spawn.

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

- `./build.sh` succeeds (WSL, Java 21): `MixinAudit OK`, jar written with 6
  entries, no dependency classes leaked.
- No local singleplayer FPS/Spark before-after or screenshots in this
  session: this machine has no Prism instance or pack world (the #145
  profile machine is THEWORKSTATIONTM). Before/after FPS and Spark CPU at
  spawn (854x480), plus visual checks (rain/campfire particles, IE wires,
  GadgetsNGizmos particles, a KubeJS highlight), still need a run on a
  machine with the instance. That is the blocker for calling this verified
  in-game; the build/audit evidence above is what was verifiable here.

## Rollback

Delete `.pakku/client-overrides/mods/renderflushguard-1.0.0.jar` (and the
copy in `mods/`). Every hook falls back to upstream behaviour; no world or
config state changes.
