# Autisnautics Ship Claims 0.2.0

Minecraft 1.21.1, NeoForge 21.1.265, Sable 2.0.6-2.0.7, Open Parties and Claims 0.33.0-0.34.x, with FTB Teams + OPAC party/ally integration.

## What changed in 0.2.0

- **Separate ship claim quota (fixes `CLAIM_LIMIT_REACHED`):** Claimed ships now register their Sable plot chunks under a dedicated per-owner virtual OPAC claim identity rather than consuming the player's 121-chunk OPAC land quota or tripping OPAC's 5-chunk `maxClaimDistance` cap. Each player gets their own configurable ship limit (`max_claimed_ships_per_player = 5` by default in `shipclaims-server.toml`, `0` = unlimited). Legacy 0.1.1 player-owned plot chunks migrate automatically and release land quota back to the owner.
- **Custom Contraption Claim Console GUI:** Replaced the 27-slot vanilla chest menu with a real brass-and-slate NeoForge screen synced over custom C2S/S2C network payloads, with tabs for **Overview**, **Access & Trust** (Private / Team & Allies / Public + per-ship trusted players with online quick-add), **Chunk Loading** (OPAC plot loading & Sable physics ticket), and **OPAC Parties** (shown when owning an OPAC party), plus custom ship naming and live status feedback.
- **FTB Teams + OPAC party support:** `Team & Allies` mode now checks OPAC's `PlayerPartySystemManager` and FTB Teams directly (matching the pack's `primaryPartySystem = "ftb_teams"`), in addition to OPAC built-in parties.
- **Expanded ship-tool protection:** Protects claimed ships against unauthorized `create:wrench`, `create:super_glue`, and `create_aeronautics_toolgun:*` interactions in addition to full OPAC block/entity/automation protection.
- **Remote slot management commands:** `/shipclaims list`, `/shipclaims unclaim <id|name>`, and `/shipclaims unclaimall` let players inspect and release ship slots even for unloaded ships in other dimensions.

## Server config (`shipclaims-server.toml`)

- `max_claimed_ships_per_player` (default `5`, `0` = unlimited)
- `max_chunks_per_ship` (default `256`, `0` = unlimited)
- `ops_bypass_ship_limit` (default `true`)
- `allow_plot_chunk_force_load` (default `false`)
- `allow_physics_force_load` (default `false`)
- `max_forceloaded_ships_per_player` (default `1`, `0` = unlimited)

## Build and test

```bash
cd companion-mods/shipclaims
JAVA_HOME=/path/to/java21 ./gradlew test build
```

You can override local dependency paths with `-PsableJar=...`, `-PopacJar=...`, and `-PftbTeamsJar=...`.
