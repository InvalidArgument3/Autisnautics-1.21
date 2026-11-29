# Mana and Artifice -> NeoForge 1.21.1 port

Unofficial, from-scratch port of the closed-source Mana and Artifice jar (Forge 1.20.1, SRG-named) to
NeoForge 21.1.265 / MC 1.21.1, because no source is published. Everything here is derived from
`mna-forge-1.20.1-3.1.11-all.jar` (Modrinth version `odH1eB1x`, sha512 verified).

Status and the runtime landmine list live in [STATUS.md](STATUS.md); the 1.21.1 API shapes are in
[docs/PORTING-NOTES.md](docs/PORTING-NOTES.md) with a local mirror of the NeoForge docs under
`docs/neoforge-1.21.1/`.

## Layout

| path | what | in git |
| --- | --- | --- |
| `mna-forge-1.20.1-3.1.11-all.jar` | the input jar, unmodified | no (upstream code) |
| `maps/` | 1.20.1 mappings: Mojang proguard txt, `mcp_config` joined.tsrg, generated tsrg files | no (regenerate) |
| `libs/` | deobfuscated 1.20.1 client jar, Forge universal, curios/geckolib/patchouli/jei/lootr 1.21.1 | no (third-party) |
| `tools/` | Vineflower, FART | no (refetch) |
| `work/` | throwaway remap output, logs, parked jars | no |
| `src/` | decompiled, official-named 1.20.1 source (1871 files) | no (upstream code, kept locally) |
| `neoforge/` | the port itself: ModDevGradle project, 1875 java files, resources | **yes** |
| `scripts/` | the decompile/migrate/verify pipeline | **yes** |
| `shim/` | backup of `com.mna.port` (the compatibility shims) | **yes** |

## Pipeline

```sh
py scripts/make_mappings.py             # Mojang txt + joined.tsrg -> obf2official/srg2official tsrg
# one-off: FART obf->official on libs/client-1.20.1-obf.jar -> libs/client-1.20.1-official.jar
pwsh scripts/decompile.ps1              # Vineflower over the raw jar -> src/
py scripts/rename_srg.py                # m_12345_/f_67890_ -> official names
py scripts/convert_at.py                # accesstransformer.cfg -> official names
pwsh scripts/run_passes.ps1             # shim sync + every mechanical 1.21.1 migration pass
```

Why the SRG rename happens on source text: FART cannot do a member-only remap (identity class lines
plus official-named libs make it NPE resolving inheritance), and SRG ids are globally unique per
member, so a textual pass is equivalent apart from two known collisions handled in `rename_srg.py`.

## Build and verify

```sh
cd neoforge
$env:JAVA_HOME="C:\Program Files\Zulu\zulu-21"
gradle build                       # jar in build/libs
pwsh ..\scripts\test-dev-server.ps1    # headless dedicated server: registries, datapacks, recipes, world
pwsh ..\scripts\test-gameplay-rcon.ps1 # headless RCON sweep: blocks, block entities, mobs, /mna commands
py ..\scripts\preflight.py         # structural checks: bus handlers, abstract events, mixin targets, tags
```

Dependency jars for a dev run go in `neoforge/libs` (curios 9.5.1, geckolib 4.9.3, patchouli 93,
jei, lootr - the versions the target pack runs). The dev jar can be dropped into a pack's `mods/`; it
declares curios/geckolib/patchouli as required.

## Compatibility

Built against NeoForge 21.1.265 / MC 1.21.1. Verified booting a dedicated server and exercising blocks,
block entities, mob spawning and the mod's command tree headlessly; compatibility with a large modpack
(spawn eggs, recipes, structures, spells in-world) is still to be tested.
