# Immersive Portals / Sable compatibility

Pack-local companion for **IP Aeronautics 2.8.17**, **Sable 2.0.6 or 2.0.7**,
Minecraft 1.21.1 and NeoForge 21.1.265. Compile with Java 21.

The archived workspace's `ip_report.md` identifies the packaged core as the
published 2.8.17 jar (SHA-256
`cc1b420f0f637d93e6f5e31b7d3a347619dad5ade2fa0ebe68497b1591ba8c12`).
Local portal/Voxy integration sources are separate. This companion preserves
that core and those integrations rather than replacing them with a newer fork.

## Changes

* A removed `ServerSubLevel` must not run its pending heat-map split work.
  Both Sable's container and IP's fused loop tick ships before processing queued
  removals. Sable's tick still reaches splitting when `isRemoved()` is true;
  assembly then throws `Sub-level assembly attempted inside plot of already
  removed sub-level`. Return before that tick and leave normal container removal
  and observer notification intact. Active ships continue to tick and split.
* Admit exactly 2.0.6 and 2.0.7 to IP's shared physics provider. Their nested
  Rapier backend classes and compressed native bundle are byte-identical.
  `testing/ip-sable-compat/check-rapier.py` reproduces this comparison, excluding
  only the manifest and Fabric version metadata. IP's stock-physics opt-out and
  incompatible-mod checks remain effective.

* Match the compatibility renderer depth texture to the Iris source format.
  Copy color with a framebuffer blit so HDR shader targets can convert to the
  portal target legally. Preserve framebuffer, texture, pixel-unpack and scissor
  state. These hooks are client-only.

* Initialize the fog context's source dimension when a server teleport arrives
  before the first world-render update. Without it, the client disconnects with
  a null-context error even though the server successfully transfers the player.

## Build and test

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew --no-daemon \
  -PsableJar=/path/to/sable.jar -PcompanionJar=/path/to/sable-companion.jar build
python3 ../../testing/ip-sable-compat/check-rapier.py /path/to/sable206.jar /path/to/sable207.jar
```

The test-only `autis-resize-smoke` fixture, built in `client-resize-guard`, selects
the lifecycle regression with `-Dautis.lifecycleSmoke=true`. Use a disposable
world: it creates and removes ships. It must reproduce the exact assembly
exception without this companion, then pass removed-ship cleanup, active-ship
splitting, actual IP transfer and shared-backend assertions with it. A clean save
and exit are required too. Never distribute the fixture in a player pack.

Run `glCopyTest` under a private X display to exercise the actual mixin handlers
with real OpenGL. Add `-PtestJava=/path/to/java25` to repeat with Java 25. It checks
three depth formats, HDR color conversion, pixels, state restoration, and the
original copy failure as a negative control.

The full client fixture uses `-Dautis.renderSmoke=true`, an isolated game directory
and a disposable singleplayer world. It creates a portal scene, requires active
shaders and the Iris compatibility renderer, captures 60 portal frames, and
checks the green destination wall. It also exercises the Ixeris resize guard.
Runtime evidence and remaining coverage limits are in
`testing/ip-sable-compat/README.md`.

## Startup warning metadata

`patch-ip-metadata.py ORIGINAL.jar OUTPUT.jar` verifies the original core hash
and changes only `META-INF/neoforge.mods.toml`. It exempts exactly Sable 2.0.6
and 2.0.7 from the discouraged-version warning and requires this companion.
All classes and other resources remain byte-identical. Aeronautics/Simulated
1.3.3 is also exempt after the mechanics and spring/swivel tests below. Warnings
for other versions remain intact.

## Mechanics regression

`MechanicsSmoke` in the test-only fixture verifies active rope physics, a live
powered docking-connector joint, and a physical handle constraint during an
Overworld → Nether → Overworld transfer. It exercises the real IP transfer
bridge, anchor/joint relocation and handle callbacks, including a player
changing dimensions while holding a handle. Continuous server grip updates
model the normal client's packets. It asserts stale-coordinate routing, release,
and a connected destination client for 60 frames after the server completes.

These are integration tests of transfer and interaction code, not automated
keyboard-driven flight through the portal plane. The separate `JointSmoke` fixture adds spring and swivel-bearing coverage.
Rotated/scaled portals are not covered.
The client teleport exposed the early fog-context failure and is required in
addition to the server pass marker. A server-only pass is insufficient.

Run the fixture only in a disposable singleplayer world with
`-Dautis.mechanicsSmoke=true`. It creates ships and changes the player's dimension.
Require both `MECHANICS_SMOKE PASS` and `MECHANICS_CLIENT PASS`, and no
`MECHANICS_SMOKE FAIL`, failed packet handling or disconnect. The standalone
`fogTeleportTest` Gradle task reproduces the original exception and calls the
actual guard, then checks early and normal round-trip context transitions.

## Spring and swivel-bearing regression

`-Dautis.jointSmoke=true` in a disposable singleplayer world creates a pair of
spring-linked ships and assembles a swivel bearing with a separate rotor. Before,
after and on return from the real IP transfer bridge it requires reciprocal
spring positions/UUIDs, initialized force accumulators on both spring bodies,
a preserved assembled bearing/rotor/plate and a valid native rotary constraint.
Fresh destination block entities must resume physics; stale source state cannot
satisfy that assertion. Both client and server pass markers are required.

Full-pack GPU runs with Sable 2.0.7, Aeronautics 1.3.3 and IP 2.8.17 passed on
Java 21.0.7 and 25.0.5. No additional runtime fix was required. These are targeted
unrotated transfer regressions, not proof for every assembly or portal geometry.
