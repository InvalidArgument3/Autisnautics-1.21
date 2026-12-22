# Murllo's Beacons (Minecraft 1.21.1 / NeoForge Port)

NeoForge 21.1.265 port of **Murllo's Beacons 1.2.7** (originally Minecraft 26.3 / Fabric) for **Autisnautics 1.21**.

## Key Changes from Upstream 1.2.7

- Rebuilt on **Minecraft 1.21.1 + NeoForge 21.1.265** (Java 21 bytecode, verified on Java 21 and Java 25).
- Preserves all core features: 10-tier pyramids with weighted block radius, tiered activation costs, pause/resume with rising beam pulses, renegade opt-out (>100 blocks) & recovery (<100 blocks), Haste swing-duration clamping, Speed FOV capping, auto-placing beacon pyramid helpers, long-range telescopic sky beams, procedural orbiting clouds, distant beacon audio, custom Beacon GUI, and in-game settings screen (`BeaconSettingsScreen` via NeoForge's config screen hook).
- **Shader & Iris Compatibility**:
  - Drops the incompatible MC 26.3 `rendertype_beacon_beam.fsh` core shader override so Iris (`1.8.14`), `iris_bonk`, and Complementary Shaders (`Reimagined` & `Unbound` r5.10.1) work natively.
  - Replaces `RenderType.eyes` in cloud glow boost with translucent `RenderType.beaconBeam` to avoid Complementary `gbuffers_spidereyes.glsl` tint artifacts.
  - Skips custom beam/cloud/link rendering during Iris shadow passes (`ShadowRenderer.ACTIVE`).
  - Handles Complementary's `DoBorderFog` when shaders are active without Voxy by handing off distant local beams to the perspective-projected sky-shell pass while preserving occlusion behind nearer terrain.
- **Custom Voxy Compatibility**:
  - Detects custom Voxy (`voxy-0.2.17-alpha-sodium08-portal-lods-ipa11l`) at runtime and aligns distant beam/cloud/link projection with Voxy's render distance and depth buffer.
  - Per-dimension client beam state to stay safe across Immersive Portals views.
- **Inter-Beacon Visual Links (`BeaconLinkRenderer`)**:
  - Renders luminous curved sky-arc links between active, non-paused beacons within combined reach (`radiusA + radiusB`), updating live each frame (toggleable via **Beacon Links** in settings).
- **Extensible Grid Hook API (`com.murllo.beacon.api.BeaconHooks`)**:
  - Allows companion mods such as `murllos-beacon-sable-compat` to integrate moving/tilting sub-level grids without coupling `murllos_beacon` to Sable.

## Build

```bash
JAVA_HOME=/path/to/java-21 ./gradlew build --no-daemon
```

Output jar: `build/libs/murllos-beacon-1.2.7-nf.1.jar` -> staged in `.pakku/overrides/mods/`.
