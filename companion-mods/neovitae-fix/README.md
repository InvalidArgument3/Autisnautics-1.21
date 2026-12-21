# Neo Vitae Fix

Build with Java 21 and `./gradlew build` (`gradlew.bat build` on Windows). The jar is `build/libs/neovitaefix-1.0.0.jar`. The pack uses the copy in `.pakku/overrides/mods/`. Install the same jar on the client and the dedicated server.

Patches Neo Vitae 1.21.1 Torment Nexus bugs (#389, #388). Every mixin targets by string name, uses `remap = false` and `require = 0`, so a changed target only logs a warning.

- `MasterRitualStoneRangesMixin`: on first activation `MasterRitualStoneBlockEntity.initializeBlockRanges` treated the unset `rangesConfiguredFor` as "no presets" and replaced the range the ritual had just set from `neovitae-server.toml` (`torment_nexus.horizontal_range` / `vertical_range`) with the hard-coded default. Ranges configured during activation are now kept, so the server settings work for both the Torment Nexus and the Deus Torment Nexus.
- `TormentNexusSuppressionMixin`: `RitualTormentNexus.scanArea` now stores the real Master Ritual Stone position in `SpawnerSuppression` and `HARVESTED_SPAWNERS` instead of `getOriginPos()`. With a linked Ritual Anchor the old code stored the anchor, so `SpawnerSuppression.isSuppressed` found no Master Ritual Stone there, dropped the entry, and bound spawners kept spawning while powered spawners were never harvested. The scan area and visuals stay centered on the anchor.
- `TormentNexusOutputMixin`: keeps the anchor-centered loot chest and Ara Vitae search first, and falls back to the chest above the Master Ritual Stone / an Ara Vitae near the stone when the anchor-centered spot is missing, matching the Torment Nexus guide.
