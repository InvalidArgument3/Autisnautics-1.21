# Voxy Settings companion (work in progress)

This NeoForge 1.21.1 client mod compiles against the pack's Voxy ipa11l jar without modifying it. Build with Java 21:

```powershell
./gradlew.bat build
```

The build checks the SHA-256 of the ipa11l input and resolves the pinned Sodium 0.8.13 Modrinth bundle, checking its SHA-256 before extracting its nested compile dependency. The output is `build/libs/voxy-settings-0.1.0.jar`. Its mixins target the ipa11l implementation; the jar's internal Voxy mod version is `0.2.17-alpha-sodium08-portal-lods-ipa11h` even though the pack artifact is ipa11l. Do not use it with a different Voxy build without re-auditing every hook.

The geometry setting selects Auto or a fixed geometry-buffer capacity and applies to the next Voxy session (restart Minecraft, or toggle Voxy off and on); changing it clears returned geometry buffers from Voxy's reuse cache but never frees a buffer still in use. The tooltip reports the primary renderer's own geometry usage, capacity, and sparse commitment if applicable; these are not physical VRAM measurements. Existing `-Dvoxy.portalCrossDim=false` arguments do not override a saved portal preference. On first use an explicit legacy `true` is treated as an opt-in.

The master switch shuts down tracked secondary renderers before clearing the returned resource caches. Upload and download stream buffers are drained and released after renderer shutdown; pending uploads or fences cause the stream buffers to be retained instead of freeing a live resource. The existing Voxy render-only switch is separate.

This code is not ready for distribution until portal rendering, lifecycle edge cases and workstation cleanup have been verified.
