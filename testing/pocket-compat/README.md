# Shrink / Pocket integration notes

Status: integrated into the pack with `pocketheightcompat-1.0.0.jar` (`companion-mods/pocket-height-compat`) and verified headlessly on Java 21.0.7, Java 25.0.5, and dedicated NeoForge server + headless client with Sable 2.0.7.

## Candidate inputs

Minecraft 1.21.1, NeoForge 21.1.265, Sable 2.0.7, Aeronautics 1.3.3,
Shrink 2.0.2.53, Pocket 0.40.8 and Pym 0.8.6. See `candidates.json` for hashes.
Architectury 13.0.12, PolyLib 2100.1.0-build.183 and Pehkui 3.8.3 are already
in the pack. Pocket's current release requires Pym separately.

## Custom IP build

The old IP 2.8.17 backend explicitly falls back to stock Sable physics when Pym
is present. Removing that guard alone would leave Pym's hooks on a different
physics implementation. This candidate uses stable upstream IP 2.10.7, whose
backend loads IP's native library underneath Sable's own Rapier classes and
contains the Pym scale, portal handoff, network and Pocket capture integration.

A Voxy constructor redirect is also made static: our Voxy build reads the level
before its delegating constructor call, where an instance mixin handler cannot run.
The first candidate reproduced an InvalidInjectionException; the source overlay
retains the redirect behavior without accessing an uninitialized instance.

Pym 0.8.5 failed to apply its `hasCollision` shadow against Sable 2.0.7's
rewritten entity collision class. Upstream Pym 0.8.6, released December 21,
explicitly fixes Sable 2.0.7 and is required by this candidate.

Walker Swim Fix 1.3.4 also has private IP hooks for the old signatures.
The `pocketWalkerOverlayJar` task compiles adapted traversal and straddle hooks
(the predicate and arrival-hop parameters, and portal-aware crossing groups).
The hooks leave resizing/held Pocket builds to IP's normal path.
`patch-walker-pocket.py` applies those classes to the pinned 1.3.4 jar and produces
1.3.5 for this custom IP version only. It removes the old `IPShipJointsMixin` from
the active configuration because upstream IPWalkerCompat now remaps walker legs;
applying both would move joint coordinates twice. Other swim/pilot code is retained.

The pack's custom changes remain in the separate companion:

- Skip ticks on removed Sable ships.
- Match Iris depth texture formats and blit HDR color into the compatibility target.
- Initialize the fog context before an early server-driven dimension change.

The backend version allow-list is now read during mixin configuration, too early
for the old PhysicsProviderMixin. A small source overlay admits exactly Sable
2.0.6 and 2.0.7. `rapier.json` records their identical nested Rapier classes and
native library content. `api.json` records the upstream IP reference comparison;
the inherited Minecraft `PlotChunkHolder.getPos` reference is outside that
Sable-only check, not a newly missing Sable API.

Build from `companion-mods/ip-sable-compat` with Java 21:

```sh
./gradlew pocketOverlayJar pocketCompatJar \
  -PsableJar=/path/to/sable-neoforge-1.21.1-2.0.7.jar \
  -PcompanionJar=/path/to/extracted/sable-companion.jar
python3 patch-ip-pocket.py \
  /path/to/immersive_portals_revamped-2.10.7.jar \
  build/libs/ip-pocket-overlay-1.0.1.jar \
  /path/to/ip_aeronautics-2.10.7-autis.1.jar
```

The patcher requires upstream SHA-256
`1e8dc894a243b2802ac1ccd94ebcc31d3826cd60e3c878b241bf9e1b2be1c139`.
It replaces the backend allow-list class, the Voxy constructor redirect class and NeoForge metadata; every other
entry's bytes, including the native libraries and upstream notices, are preserved.
The result requires `ipsablecompat-1.1.0.jar`, which in turn requires exactly this
custom core version. The ordinary companion build remains for IP 2.8.17.
The overlay source remains covered by upstream's license notice.

Upstream artifact:
https://github.com/Alex-Guha/immersive-portals-revamped/releases/tag/v2.10.7

## Runtime probes

The test-only fixture is built with `resizeSmokeJar` in
`companion-mods/client-resize-guard`. Never include it in a distributed pack.

- `-Dautis.shrinkSmoke=true`: call the real Shrink device to shrink and restore
  a player and cow; check cow NBT persistence, player collision width, IP
  dimension round trip and client attribute synchronization.
- Also set `-Dautis.pocketSmoke=true`: after Shrink, check the shared backend is
  active; drop a quarter-sized Sable ship through a real horizontal portal;
  check scale, UUID and block preservation through the portal; grow and shrink it; capture with
  Pocket and deploy across dimensions; reject duplicate live ships. Pocket intentionally replaces the ship UUID when
  unpacking across dimensions; the probe checks for one restored ship and no
  live copy of the old identity. Cargo checks use the relocated plot bounds.
- The combined run then executes the existing rope/docking/handle and
  spring/swivel probes against the new core. These attachment probes use the
  transfer bridge and callbacks rather than driving complete joined ships
  through a portal plane. On the new bridge they request a straddle handoff, which
  leaves standing players to cross independently; the return-handle assertion also
  verifies that the player remains in the opposite dimension.
- The combined client requires 60 portal frames with shaders enabled and the
  Iris compatibility renderer. After the world probes it also checks 21 background-thread
  framebuffer resize callbacks, sampling the final dimensions on the render queue.
  It exits after all fixture assertions pass.

The reproducible launcher uses cached Prism libraries and an offline test identity:

```sh
python3 testing/pocket-compat/launch.py \
  --prism-root /path/to/PrismLauncher \
  --game-dir /path/to/disposable-game \
  --java /path/to/java/bin/java --world Pocket21 \
  --log /path/to/pocket-java21.log --pocket
```

The disposable directory must contain `.autis-disposable` and the prepared world.
The launcher reports the process exit code and requires every server/client PASS
marker; missing markers, fixture failures and IP mixin application failures fail
the run. It never reads an account cache or contacts production.

Use disposable game directories and worlds. Capture full logs, the Java version,
artifact hashes and explicit server/client PASS lines. Launch success alone is
not a passing result. A first fixture revision passed the Java 21 server checks
but restored player scale while the client was still initializing recipes;
the revised fixture waits for rendered client scale synchronization.

## Remaining coverage boundaries

These probes do not certify every origin, harness ability, death/respawn behavior,
multiplayer reconnect, hat/hat-stand interaction, welded multi-ship bottle, rotated
or resizing portal, or differently scaled mechanical assembly. The source test
pack already has unrelated tag/recipe/model warnings; compare new failures with
its baseline rather than calling the complete log clean.

## Walker overlay build

From `companion-mods/ip-sable-compat`:

```sh
./gradlew pocketWalkerOverlayJar \
  -PsableJar=/path/to/sable.jar -PcompanionJar=/path/to/sable-companion.jar \
  -PpocketIpJar=/path/to/immersive_portals_revamped-2.10.7.jar \
  -PwalkerSwimJar=/path/to/walkerswimfix-1.3.4.jar \
  -PletItWalkJar=/path/to/let_it_walk-1.0.0.jar \
  -PoctoJar=/path/to/octolegs-0.7.5+mc1.21.1.jar \
  -PcreateJar=/path/to/create-1.21.1-6.0.10.jar \
  -PponderJar=/path/to/extracted/ponder.jar
python3 patch-walker-pocket.py /path/to/walkerswimfix-1.3.4.jar \
  build/libs/walker-pocket-overlay-1.0.1.jar /path/to/walkerswimfix-1.3.5.jar
```

The input Walker Swim Fix SHA-256 is
`6f76e306887869e6a173177f43d17651eb62381571ca6d233914ede795c6e2ab`.

## Evidence and fixture corrections

`java21.json` and `java25.json` record the baseline Dec 21 runs with all eight PASS markers
and process exit 0. Java 21 rendered 137 portal frames and Java 25 rendered 214
with the shader compatibility renderer; both passed the resize callbacks. The exact installed inputs are in `candidates.json`.
Follow-up Dec 24 headless runs with `pocketheightcompat-1.0.0.jar` additionally verified
Overworld (720-tall) ↔ Nether (256-tall) single and welded deploys + live previews,
genuine `0.25x` Survival fall death and vanilla respawn, all 5/5 assembled `Let It Walk`
scaled walkers (0.5x, 3x, 8x, and both jet spiders), and all 8/8 integrated suite markers
on both Java 21.0.7 and Java 25.0.5.

The earlier return-handle failure came from the fixture selecting a non-straddled
bridge transfer: IP carried the nearby player with the hull, while the fixture
expected a remote player. The corrected handoff flag leaves standing players
behind and explicitly asserts their dimension before testing the live constraint.
This required no handle behavior patch.

The resize probe previously checked the window on a later client tick after only
waiting for the callback producer. It now samples immediately after the final
callback on the render queue, checking both the thread and restored dimensions.

Sable 2.0.6 has static API/backend checks only for this candidate. The runtime
results apply to Sable 2.0.7. Dedicated-server multiplayer reconnects and complete
walker assemblies have not been exercised by this new suite.

The baseline comparison also reproduces ModularItem API smithing-generation
errors and KubeJS recipe-viewer errors for `createdeco:netherite_sheet`,
`biomesoplenty:blood`, `chiselsandbits:block_bit`, and a null data-component codec.
These were present in the earlier attachment-test log before adding Shrink/Pocket.

The recorded runtime fixture is preserved by hash in `candidates.json` and in
`test-tools/autis-resize-smoke-1.0.0.jar`. A subsequent fixture-only cleanup factors
the repeated grip check into a helper, calls the same eight-argument bridge
directly, and adds an outbound-player dimension assertion. That source compiles;
the two runtime reports use the preceding fixture binary. Candidate mod binaries
are identical in both runs and in `candidate-mods/`.
