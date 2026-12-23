# Murllo's Beacon - Sable Compat

Companion mod (`murllos_beacon_sable_compat`) integrating **Murllo's Beacons (`murllos_beacon`)** with **Sable 2.0.7** moving/rotating `SubLevel` grids for **Autisnautics 1.21**.

## Behavior

- **Grid-Local Sky Check**: Beacons mounted on a Sable grid check clear sky strictly within their own Sable plot column (`LevelPlot.toLocal(...)` chunk heightmap, filled sections, and plot bounds). External world terrain, roofs, or other grids above the ship do not block a Sable grid beacon; opaque blocks inside the grid still deactivate it. Tinted glass caps the beam while keeping the beacon active.
- **World-Space Effect Application**: Projects both Sable beacon anchors (`SubLevel.logicalPose()`) and player positions (`Sable.HELPER.projectOutOfSubLevel(...)`) into world space so active Sable beacons grant effects to players standing on the Sable grid itself as well as players in the surrounding world (and nearby grids), updating as the grid moves.
- **Live Moving/Tilted Beams, Clouds & Inter-Beacon Links**: Resolves live interpolated client poses (`ClientSubLevel.renderPose(partialTick)`, isolated in `ClientSablePoseHelper` for dedicated-server safety) so tilted ship beams, telescopic sky continuations, orbiting clouds, and beacon-to-beacon sky-arc links track smoothly while the ship moves and rotates.
- **Cross-Dimension Migration & Cleanup**: Tracks `SubLevelObserver` removals (`SubLevelRemovalReason.REMOVED` vs `UNLOADED`) and cross-dimension SubLevel migrations (e.g. via Immersive Portals) so stored beacon data migrates cleanly across dimensions and prunes permanently destroyed ships without leaving phantom beams.

## Build

Build `companion-mods/murllos-beacon` first, then:

```bash
JAVA_HOME=/path/to/java-21 ./gradlew build --no-daemon
```

`build.gradle` automatically extracts `sable-companion-*.jar` from `sable-neoforge-1.21.1-2.0.7.jar` into `build/extracted-deps/`.

Output jar: `build/libs/murllos-beacon-sable-compat-1.0.1.jar` -> staged in `.pakku/overrides/mods/`.
