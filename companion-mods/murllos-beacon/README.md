# Murllo's Beacons for Autisnautics

The NeoForge 21.1.265 build **1.2.7-nf.7** runs on Minecraft 1.21.1. It extends our 1.2.7 port with visual effects based on the [1.2.8 demonstration](https://youtu.be/TLZic1SUTfc?t=43). The timing and dimensions are estimates from the footage.

Use the same build on the client and server. Version 2 of the beam sync packet carries the limits imposed by glass and the block color under the beacon. Older saved beacon records default to an open column until the next scan. For Sable grids, use the 1.0.1 companion on both sides.

## Visual settings

Open **Mods → Murllo's Beacons → Config**. The main page retains beam visibility, pulse and cloud controls. Settings are saved in `config/murllos-beacon-client.json`.

- **Local Effects → Light Funnel** selects circles, triangles, squares, pentagons, hexagons or octagons. Each tier adds a wider ring. Beam color follows the stained glass at the ring's height. Other choices include white, a color based on the block immediately under the beacon and a spectrum. Rotation, resonance and contractions can be toggled independently.
- **Local Effects → Ignition & Light Plates** controls the flat flash, sparks and small shapes ascending the shaft. A second outline opens in the sky about a second later. Switch it off in **Sky Effects**.
- **Local Effects → Particle Vortex** adjusts particle color, path, count, curvature, speed and size. **Orbiting Debris** adjusts the outer belt of cubes, including capture, tilt and count or radius scaling by tier.
- **Sky Effects** controls the celestial halo, sky shockwave, aurora and bridges. The aurora defaults to night only, with 50% transparency and scaling by level. It also appears on single beacons. Choose the default palette, white or beam color.
- **Sky Bridges** join active beams 104 blocks above their bases. The default reach is 15,000 blocks. Combined gameplay reach is optional. The matching-color filter samples the two anchors. The renderer limits the frame to 64 bridges, prioritizing pairs near the camera.

The funnel and debris fade out by 1,024 blocks, close particles by 256 and the aurora and halo by 4,096. The beam visibility setting can shorten these ranges. Iris shadow passes skip the extra geometry. The port retains its Voxy projection, per-dimension state for Immersive Portals and Sable transform hooks.

## Shared pyramid test

Build the entire base before activating any beacons. Each beacon checks its own square layers, keeps its own activation cost and grants its own effects. Beacons on the same grid at the same height can share overlapping valid base layers. The original proximity rule still applies to separate builds.

For the five-beacon layout tested here, place a center beacon and four others at horizontal offsets (±4, ±4). Use an 11×11 top layer, then 13×13 and so on down to a 29×29 tenth layer. Vary the material directly beneath each beacon to distinguish its vortex. Use tinted glass five blocks above each outer beacon to keep the central shaft and funnel prominent.

Plain glass clips the visual effects above it. Tinted glass also ends the beam there. Stained glass colors the beam. Powers and visuals work under solid roofs. In each beacon’s **Sky** tab, **Through Blocks** starts on. Turn it off to stop the beam at the first opaque block while keeping effects and sky bridges active. Watch for changes within ten game ticks.

## Build and verify

Use a Java 21 JDK and the Gradle wrapper in this module. If the Gradle cache is symlinked, setting `GRADLE_USER_HOME` to its canonical parent avoids duplicate NeoForge modules during GameTest startup.

```bash
./gradlew build
./gradlew runGameTestServer
```

The build includes headless geometry, settings and packet tests. The GameTest server checks the shared pyramid, pause and resume, glass changes and a blocked beam. Its temporary world lives under `build/gametest`. The test fixture is excluded from `build/libs/murllos-beacon-1.2.7-nf.7.jar`.

This build focuses on the beacon visuals. The video's Sky Rift, Sky Shattering and Sky Tearing sequence, redstone controls and some advanced settings are outside this update. Verify bloom, motion and visibility in the actual shader pack before release.
