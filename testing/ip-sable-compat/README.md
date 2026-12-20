# Sable 2.0.7 compatibility verification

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
probe; the upstream IP version warning is retained.

## Deployment hold (2026-12-20)

The Java 25 full-pack test passed the IP ship bridge round trip, but the bundled
Walker tests then loaded Sable's entity collision code and exposed this failure:

```text
bits_n_tracks.mixins.json:SubLevelEntityCollisionMixin
bnt$collideWithPhysicsCogwheel failed injection check: (1/2) succeeded
```

This is a real runtime incompatibility in another Sable addon. Sable 2.0.7 and
the patched Walker jars were withdrawn from the active pack; production and the
main client were restored to 2.0.6. The companion sources and test harness remain
for the follow-up. Java 21 reached server startup but did not complete the runtime
probes, and its client resize probe did not complete. Neither is reported as a
full compatibility pass. The Ixeris resize guard remains active.

## Collision follow-up source

The optional Bits n Tracks patch adapts its collision mixin to Sable 2.0.7's
`getSubLevelEntityCollisionShape`, `sweep` and `shouldStopStepUp` methods and
requires all three injection sites. Java 21 compilation and archive comparison
pass: exactly that class changes. A Java 25 full-pack run again completed the
IP transfer round trip and progressed into entity ticking without the previous
critical collision injection failure. The extended suite was interrupted by
unrelated CobbleGen GameTests in the global registry; the fixture now filters
by the two Walker namespaces. A complete filtered rerun remains outstanding.
This follow-up source does not enable 2.0.7 in the released pack.
