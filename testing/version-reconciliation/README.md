# Version reconciliation validation (historical 1.3 baseline)

These results describe commit `8a64d89f`, before the requested Harness 1.4 upgrade. See [Harness 1.4 validation](../harness-1.4/README.md) for the current companion and runtime checks.

Base: `7823f9a8` (main). Dedicated server: Minecraft 1.21.1, NeoForge 21.1.265, Java 25, 6 GiB maximum heap, four active processors. Tests use isolated fresh worlds, loopback port 25599, seed 910407, and no production files/worlds. Analog Audio's file server was disabled only in the scratch configuration.

## Changes

- NeoVitae: select the already-pinned Modrinth 1.1.58 artifact instead of allowing CurseForge exports to select 1.1.57.
- BiomeSpy: select the already-pinned CurseForge 1.4.0 artifact instead of allowing Modrinth exports to select 1.3.3.
- Both projects permit redistribution (MIT and LGPL-3.0 respectively), so the chosen artifact can be included in the other platform's export. Disable automatic updates for these explicit pins.
- In Control 10.4.0 and SlashBlade 2.2.2 have different provider hashes but identical extracted contents except `META-INF/MANIFEST.MF`; leave their pins unchanged.
- Rebuild the harness companion from source, fix its constructor injection for pinned Harness 1.3, and publish the resulting bundled artifact as 1.6.5. Build dependency lookup now prefers 1.3 and declared compatibility is `[1.3,1.4)`.

## Verification

1. Compared extracted entries of both providers' artifacts to distinguish version differences from packaging metadata. All downloads matched their lockfile SHA-1 values.
2. Companion Gradle `build`: PASS. No Java unit tests exist in this companion.
3. Constructor regression check: fails against the original source targeting `(ILnet/minecraft/world/entity/player/Inventory;ZZIIZZI)V`, passes with the corrected `(ILnet/minecraft/world/entity/player/Inventory;ZZIIZZ)V` against the actual Harness 1.3 jar.

   ```sh
   JAVAP=/path/to/jdk/bin/javap python testing/version-reconciliation/check-harness-constructor.py /path/to/adventurers_harness-1.3-NeoForge-1.21.1.jar
   ```

4. Pakku fetch and all three exports: PASS. Inspected the actual serverpack, CurseForge manifest/overrides and Modrinth index/overrides: NeoVitae 1.1.58, BiomeSpy 1.4.0 and companion 1.6.5 are selected, without stale companion jars. The initial fetch exceeded a 1 GiB heap; a 4 GiB retry succeeded.
5. Full-pack smoke: PASS (`smoke-result.json`). Reached Done, loaded 11/11 startup and 71/71 server KubeJS scripts with zero errors, answered `list` and `neoforge tps`, saved all dimensions and stopped with exit 0. Overall TPS sample: 20.000 / 14.581 ms. Fresh `level.dat` created. Total run: 149 seconds.

6. Separate fresh-world check: PASS (`world-check-result.json`). A second new world reached Done, saved `level.dat` and all dimensions, and exited cleanly with no smoke-category failures in 150 seconds.

The first rebuilt 1.6.4 attempt failed during mod loading on the constructor injection. This was a genuine runtime failure despite a successful compilation; 1.6.5 fixes it. Smoke checks use the repository's crash/mixin/registry/KubeJS categories, plus process exit, successful startup and saved-world checks. A Python console runner was used because the scratch host lacks the BC-250 harness's tmux/jq dependencies.

## Limits and remaining warnings

- Analog Audio 0.1.6 logs a nonfatal Create movement-registration failure: `NoSuchMethodException` for `SimpleRegistryImpl$SingleImpl.register(Block, MovementBehaviour)`. Startup passing does not validate moving cassette players.
- Immersive Portals warns that Aeronautics 1.3.3 is newer than its tested 1.3.2 range. Portal/ship gameplay requires separate validation.
- Optional-compatibility, tag and loot-table noise is outside the smoke failure categories. Recipe parsing also logs AE2 paintball output stack-size errors; those are not covered by this startup check. This is not an error-free-log claim or a client/gameplay test.
- No production deployment, restart, local-instance update, or NPC changes were performed.
