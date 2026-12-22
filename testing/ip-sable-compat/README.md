# Immersive Portals / Sable compatibility verification

## Mechanics and early teleport follow-up

IP Sable Compatibility 1.0.1 fixes a client disconnect exposed by the mechanics
fixture: a server teleport before the first world-render update left IP's fog
source dimension null. The guard initializes that source only when absent.
Both the original standalone exception and the full-client disconnect were
reproduced before the fix. Focused tests pass on Java 21 and 25.

Full-pack GPU runs on an RTX 2080 Ti with Sable 2.0.7 and Aeronautics 1.3.3 pass
on Java 21.0.7 and 25.0.5: active rope physics, live powered docking joints,
physical handle constraints, relocated packet coordinates, a player dimension
change while holding, Overworld/Nether round trip and release. Both clients
remain connected for 60 frames after the server passes, with no packet-handling
failure. See `results/mechanics-java*.txt` and the red fog failure excerpt.

The fixture directly drives IP's transfer bridge and portal callbacks; it does
not simulate keyboard-driven flight through a portal plane. Joint coverage now includes
powered docking connectors, spring-linked ships and assembled swivel bearings.
The spring/swivel follow-up passes Java 21.0.7 and 25.0.5; markers are in
`results/joints-java*.txt`. Both spring bodies resume applying forces and the
rotor/plate/native constraint survive the round trip. No additional physics fix
was needed. Exactly Aeronautics 1.3.3 is now exempt from the startup warning;
other versions remain warned. Arbitrary assemblies and rotated/scaled portals
are outside these targeted regressions.
The Sable warning exemption is scoped to 2.0.6/2.0.7 and now requires companion
1.0.1. The final versioned companion has byte-identical classes/configuration to
the tested jar; only its mod version metadata changed.


## Ship lifecycle fix: Sable 2.0.6 and 2.0.7

`ipsablecompat-1.0.1.jar` is now included in the common overrides. It prevents a
removed ship from running pending split work and enables IP 2.8.17's shared
physics provider for the audited 2.0.7 backend. It retains support for 2.0.6.

The disposable full-pack regression reproduced the production exception without
the fix: `Sub-level assembly attempted inside plot of already removed sub-level`.
The corrected build passed this matrix:

| Sable | Java | Removed ship cleanup / active splitting | IP bridge round trip | Shared physics / clean save and exit |
| --- | --- | --- | --- | --- |
| 2.0.6 | 21.0.7 | PASS | PASS | PASS |
| 2.0.6 | 25.0.5 | PASS | PASS | PASS |
| 2.0.7 | 21.0.7 | PASS | PASS | PASS |
| 2.0.7 | 25.0.5 | PASS | PASS | PASS |

Machine-readable reports are in `results/`. The 2.0.7 tests also include the
Bits n Tracks collision patch and the metadata-patched Walker addons. The
lifecycle suite does not run the Walker GameTests (`walker_fixture_pass: false`
in these reports means not run). Shader rendering is a separate client check.

`check-rapier.py sable206.jar sable207.jar` confirms that all 16 Rapier classes,
the compressed native binary bundle and other backend resources are identical;
only manifest/Fabric version metadata is excluded. `rapier-206-207.json` records
the hashes. This evidence does not admit any later Sable version.

Build the test fixture below, then run in an isolated full-pack server directory:

```sh
# TEST_ROOT/server must be a disposable server, not production.
touch TEST_ROOT/.autis-disposable
python3 testing/ip-sable-compat/run-lifecycle.py TEST_ROOT unique-label /path/to/java
```

This creates a fresh world, asserts the lifecycle and real IP bridge outcomes,
checks registry/mixin/KubeJS failures, and requires a clean process exit and saved
`level.dat`. Do not ship the test fixture. Existing historical results follow.

Pinned inputs: NeoForge 21.1.265, Minecraft 1.21.1, Sable 2.0.7,
Create Aeronautics/Simulated 1.3.3, IP Aeronautics 2.8.17,
Walker Convoys 0.1.1, Walker Pistons 0.2.2, Let It Walk 1.0.0.

## Static checks

`check-api.py CALLER.jar OLD_API.jar NEW_API.jar` reads classfile member
references, including nested jars and inherited members, without loading game
classes. Set `CHECK_PREFIX=dev/simulated_team/` for the Simulated comparison.
The JSON files record these results:

- Walker Convoys: 39/39 Sable references resolve in 2.0.6 and 2.0.7.
- Walker Pistons: 25/25 resolve in both.
- IP Aeronautics: all 333 baseline-resolvable Sable references remain present.
- IP Aeronautics: all 64 baseline-resolvable Simulated references remain present
  when moving from Aeronautics 1.3.2 to 1.3.3.

Baseline-unresolved entries belong to external inherited APIs outside the
provided jars. They are explicitly reported, not counted as passes. This scan
does not prove reflection, mixin targets, or physics semantics.

## Runtime fixture (never ship)

Build with Java 21 from the repository root:

```sh
companion-mods/client-resize-guard/gradlew \
  -p companion-mods/client-resize-guard --no-daemon \
  -PsableTestJar=/absolute/path/sable-neoforge-1.21.1-2.0.7.jar \
  -PsableCompanionTestJar=/absolute/path/sable-companion.jar resizeSmokeJar
```

The companion dependency is the nested Sable companion jar extracted from the
same Sable release. Install the resulting `autis-resize-smoke-1.0.0.jar` ONLY
in a disposable full-pack test instance. It mutates the test world.

The server probe creates a stone ship, calls the real IP ship-transfer bridge
Overworld → Nether → Overworld, and checks the UUID, destination container and
block at the relocated storage coordinates. It then executes the addons'
bundled piston, walker, wireless, copycat, dynamic-piston and convoy GameTests.
Both pass markers are required; a clean startup alone is insufficient.

The probe keeps test chunks loaded and uses Y=100, inside the dimension stack
boundaries. Portal transfers can relocate plot storage, so assertions track
`Moved.shift()` in absolute plot coordinates rather than assuming local zero
still identifies the block after transfer.

The client probe executes background-thread framebuffer resizes with Ixeris
and Client Resize Guard enabled. Full multiplayer portal traversal with occupied
ships, ropes, joints and handles is broader than the single-block transfer
probe; this fixture is not a claim of exhaustive assembly coverage.

## Walker runtime results

All 23 bundled Walker GameTests passed on Sable 2.0.7 with IP shared/native
physics active on Java 21.0.7 and 25.0.5. Both runs also passed the actual IP
ship bridge round trip, saved their fresh worlds and exited with code 0.
The final combined companion jar was used by the Java 21 dedicated server,
confirming that the Iris hooks remain client-only.

## Pack selection

This PR selects Sable 2.0.7 with metadata-patched Walker addons, their version
gate and the patched Bits n Tracks jar. The upstream Bits n Tracks lock entry is
removed to prevent duplicate mods. The IP companion also supports 2.0.6 with
its original Walker and Bits n Tracks jars, as tested above.

## Resolved deployment hold

The initial 2.0.7 run exposed Bits n Tracks CE alpha.70's obsolete `hasCollision`
injection. The pack was held on 2.0.6 while this was repaired. The replacement
mixin targets `getSubLevelEntityCollisionShape`, `sweep` and `shouldStopStepUp`,
requires all three injection sites and preserves the cogwheel collision hook.
The patch replaces exactly one class; its GPL source and rebuild task are in
`companion-mods/walker-sable-compat`.

## Shader compatibility rendering

The original compatibility framebuffer copies produced 61
`GL_INVALID_OPERATION in glCopyImageSubData(internalFormat mismatch)` errors
in the headless shader reproduction. The companion matches depth formats and
uses a color framebuffer blit for HDR conversion. Focused real OpenGL tests
exercise the actual mixin handlers on Java 21 and 25, including negative controls,
three depth formats, pixel values and restoration of GL bindings and scissor state.

The full-pack client uses Sable 2.0.7, Complementary Reimagined r5.9.3,
`compatibilityRenderMode=true`, and a private Xvfb/llvmpipe display. It requires
`IrisCompatibilityPortalRenderer`, 60 portal frames and a visible green Nether
wall, and runs 21 background-thread resizes with Ixeris enabled. Both Java 21 and Java 25
runs passed with zero format-mismatch errors; screenshots and markers are in
`results/`. This verifies the tested shader pack on Mesa software rendering;
it is not a guarantee for every shader pack or GPU driver.
