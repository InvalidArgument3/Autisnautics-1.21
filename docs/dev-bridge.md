# KubeJS Dev Bridge & Headless Testing Guide

Lightweight file-queue bridge and `portablemc` test harness for driving a running Minecraft client, singleplayer world, or dedicated server from scripts, tests, or AI agents.

See [`testing/README.md`](../testing/README.md) for the full automated testing architecture and Prism -> `portablemc` migration guide, and [`testing/bc250/README.md`](../testing/bc250/README.md) for the BC-250 blade harness.

## Files

- `kubejs/server_scripts/dev_bridge.js` — polls `testing/bridge/server_req.json` every 5 server ticks and writes `testing/bridge/server_res.json` (works on both integrated SP servers and headless dedicated servers).
- `kubejs/client_scripts/dev_bridge_client.js` — polls `testing/bridge/client_req.json` every 5 client ticks and writes `testing/bridge/client_res.json`.
- `testing/bridge.ps1` / `testing/bridge.sh` — PowerShell and Bash CLI helpers that stamp a request `id`, write the request file atomically, and wait for the matching response (support `-McDir` / `--mc-dir` / `AUTIS_MC_DIR`).
- `testing/bc250/autis-bridge` — BC-250 wrapper (`autis bridge <client|server|ds> '<json>' [timeout]`).
- `testing/launch-sp.ps1` / `testing/launch-sp.sh` — launches an isolated test copy via **`portablemc` v5.0.6** (offline profile, NeoForge `21.1.265`, Java 25) into a singleplayer world, multiplayer server, or title screen. Supports `-Dry`/`--dry` for headless library/asset priming.
- `testing/run-smoke.ps1` — end-to-end Windows smoke test runner (`-McDir`, `-Headless`, `-ShowWindow`, `-KeepRunning`).
- `testing/test-origins.py` — automated NeoOrigins & pack regression suite via `testing/bridge.sh` (or `--bridge <cmd>` / `AUTIS_BRIDGE_CMD`): tests all 14 origins, starting-item non-dupe, active skills, immunities, charcoal recipe/fuel, Harness+PassableFoliage, ore retrogen, and Ponder compile audit.
- `testing/stop-game.ps1` / `testing/stop-game.sh` — stops only the tracked `portablemc` + client JVM for that test directory (never disturbs unrelated Prism/Minecraft sessions) and restores `soundCategory_master` in `options.txt` if `-Headless`/`--headless` muted it.
- `testing/SparkReader.java` — parses local Spark `.sparkprofile` and `.sparkheap` protobuf dumps without uploading.

## Export Exclusion (Dev-Only)

This bridge is **dev/repo-only** and does not ship in exported client or server packs:
- `pakku.json` excludes `!kubejs/server_scripts/dev_bridge.js` and `!kubejs/client_scripts/dev_bridge_client.js` from `overrides`.
- `testing/` and `docs/` are not included in `overrides`, `client_overrides`, or `server_overrides`.
- `testing/bridge/` (runtime `*_req.json` / `*_res.json` / `prev_master_vol.txt` files) and `config/spark/*.sparkprofile` / `*.sparkheap` / `*.hprof` are gitignored.
- On BC-250 test blades, `autis update` explicitly copies `dev_bridge.js` and `dev_bridge_client.js` into the test client (`~/autis/client`) and `dev_bridge.js` into the test dedicated server (`~/autis/server`) unless `--no-bridge` is passed.

When idle (no request file or no new `id`), both scripts do a single `JsonIO.read` check every 5 ticks.

## Launching Tests (`portablemc`, Headless vs Windowed)

Always point `-McDir` / `--mc-dir` (or `AUTIS_MC_DIR`) at an isolated test copy—never at the owner's live Prism instance.

```powershell
# One-time headless prime (downloads portablemc 5.0.6 + MC 1.21.1 + NeoForge 21.1.265):
.\testing\launch-sp.ps1 -McDir E:\autis-test\client -DownloadPortableMc -Dry

# Headless singleplayer (muted audio via options.txt + pauseOnLostFocus=false):
.\testing\launch-sp.ps1 -McDir E:\autis-test\client -Headless

# Windowed singleplayer (normal audio):
.\testing\launch-sp.ps1 -McDir E:\autis-test\client -ShowWindow

# Single camera client against a local dedicated server (screenshots/video):
.\testing\launch-sp.ps1 -McDir E:\autis-test\client -Server 127.0.0.1:25565 -OfflineName CamTest -Resolution 1920x1080 -XmxMB 5120 -Headless

# End-to-end smoke test:
.\testing\run-smoke.ps1 -McDir E:\autis-test\client -Headless

# Always stop with stop-game.ps1 so soundCategory_master is restored:
.\testing\stop-game.ps1 -McDir E:\autis-test\client
```

### What `-Headless` / `--headless` Does
1. Saves the current `soundCategory_master` value from `options.txt` to `testing/bridge/prev_master_vol.txt` and sets `soundCategory_master:0.0` so the game is silent from startup (including loading/title screens).
2. Sets `pauseOnLostFocus:false` in `options.txt` so background automation does not pause singleplayer.
3. Sets `showLoadWarnings = false` in `config/neoforge-client.toml` so NeoForge's non-fatal mod-warning screen does not block Quick Play (`--join-world` / `--join-server`).
4. `stop-game.ps1` / `stop-game.sh` restores `soundCategory_master` from `prev_master_vol.txt` when done.

You can also mute/unmute live at runtime via the client bridge:
```powershell
.\testing\bridge.ps1 -McDir E:\autis-test\client client '{"cmd":"mute","muted":true}'
.\testing\bridge.ps1 -McDir E:\autis-test\client client '{"cmd":"mute","muted":false,"volume":1.0}'
```

## Quick Start (In-World)

While the game is running in a world (set `$env:AUTIS_MC_DIR = "E:\autis-test\client"` or pass `-McDir`):

```powershell
# Check client & server state
.\testing\bridge.ps1 client '{"cmd":"ping"}'
.\testing\bridge.ps1 server '{"cmd":"ping"}'

# Prevent singleplayer from pausing when the game window is unfocused
.\testing\bridge.ps1 client '{"cmd":"pauseOnLostFocus","value":false}'
.\testing\bridge.ps1 client '{"cmd":"closeScreen"}'

# Teleport across dimensions, hide HUD, and take a screenshot
.\testing\bridge.ps1 server '{"cmd":"command","command":"gamemode spectator @p"}'
.\testing\bridge.ps1 server '{"cmd":"tp","dim":"minecraft:the_nether","x":0,"y":70,"z":0,"yaw":45,"pitch":10}'
.\testing\bridge.ps1 server '{"cmd":"findView","yMin":36,"yMax":108,"radius":48,"step":8}'
.\testing\bridge.ps1 client '{"cmd":"hideHud","hide":true}'
.\testing\bridge.ps1 client '{"cmd":"screenshot","file":"nether_test.png"}'
.\testing\bridge.ps1 client '{"cmd":"hideHud","hide":false}'
```

Screenshots are saved to `screenshots/<file>` via `net.minecraft.client.Screenshot.grab`.

## Supported Commands

### Server (`.\testing\bridge.ps1 server '<json>'` or `autis bridge ds '<json>'`)

| `cmd` | Parameters | Description |
|---|---|---|
| `ping` | — | Returns server tick and online players (`name`, `dim`, `x`, `y`, `z`, `yaw`, `pitch`). |
| `command` | `command` (string) | Runs a server command silently via `server.runCommandSilent(...)`. |
| `accessoryEquip` | `item` (item ID), `player` (optional) | Creates and equips one item in the first compatible Accessories slot; reports the slot or `ok: false` if none is available. |
| `accessoryScreen` | `variant` (`EXPERIMENTAL_V1` or `ORIGINAL`; defaults to `EXPERIMENTAL_V1`), `player` (optional) | Requests the Accessories screen for the player; use client `ping` and a screenshot to confirm it opened and rendered. |
| `tp` | `dim`, `x`, `y`, `z`, `yaw`, `pitch`, `player` (all optional) | Cross-dimension teleport via `execute in <dim> run tp ...`. |
| `findView` | `x`, `y`, `z`, `yMin`, `yMax`, `radius` (48), `step` (8), `allowFluid` (false), `apply` (true) | Scans around `(x, y, z)` for an open pocket with the longest unobstructed forward sightline and teleports the player there. Useful for cave/underground dimensions. |
| `worlds` | — | Returns loaded chunk counts per dimension. |
| `inspectPlayer` | `player` (optional) | Returns origin, attributes, effects, tags, inventory, position, and harness climbing state. |
| `checkCharcoal`, `checkOreProgression`, `checkFlour`, `testRetrogen`, `assembleRecipe`, `recipeByIds`, `biomeScan`, `spawnCheck`, `tagCheck` | command-specific | Regression inspection helpers used by `testing/test-origins.py` and targeted checks. |

### Client (`.\testing\bridge.ps1 client '<json>'` or `autis bridge client '<json>'`)

| `cmd` | Parameters | Description |
|---|---|---|
| `ping` | — | Returns `inWorld`, `dim`, coords, rotation, `hideGui`, `paused`, `pauseOnLostFocus`, `screen`, window `width`/`height`. |
| `hideHud` | `hide` (bool) | Toggles `mc.options.hideGui` (same as F1). |
| `pauseOnLostFocus` | `value` (bool) | Sets `mc.options.pauseOnLostFocus` so background automation doesn't pause singleplayer. |
| `closeScreen` | — | Calls `mc.setScreen(null)` to dismiss pause/menu screens. |
| `fov` | `value` (number) | Sets `mc.options.fov()`. |
| `look` | `yaw`, `pitch` (numbers) | Sets client player rotation. |
| `screenshot` | `file` (string) | Captures the main render target to `screenshots/<file>`. |
| `mute` | `muted` (bool), `volume` (number, optional) | Mutes/unmutes `SoundSource.MASTER` live. |
| `clientCommand` | `command` (string) | Runs a client-side command (e.g. `sparkc profiler start`) via `mc.player.connection.sendCommand(...)`. |
| `openPonder`, `ponderAudit`, `ponderAuditAll`, `ponderReload`, `clientEffects`, `respawn`, `activateOriginSlot`, `activateOriginKey`, `assembleRecipe` | command-specific | Client regression helpers used by `testing/test-origins.py` and Ponder/recipe audits. |

## Spark Profiling & Local Analysis

Spark (`spark-1.10.124-neoforge`) is included in the pack. Use the bridge to capture local `.sparkprofile` / `.sparkheap` snapshots without uploading, then parse them with `testing/SparkReader.java`:

```powershell
# Note: config/spark/config.json sets backgroundProfiler: true.
# Cancel any active background profiler first if starting a custom/alloc run:
.\testing\bridge.ps1 server '{"cmd":"command","command":"spark profiler cancel"}'
.\testing\bridge.ps1 server '{"cmd":"command","command":"spark profiler start --thread *"}'
# wait 25-60s while playing/idling
.\testing\bridge.ps1 server '{"cmd":"command","command":"spark profiler stop --save-to-file"}'

# Heap summary (writes config/spark/heapsummary-*.sparkheap):
.\testing\bridge.ps1 server '{"cmd":"command","command":"spark heapsummary --save-to-file"}'

# Parse locally (CPU profile filters out idle park/wait frames):
java -cp mods\spark-1.10.124-neoforge.jar testing\SparkReader.java config\spark\<file.sparkprofile> 25
java -cp mods\spark-1.10.124-neoforge.jar testing\SparkReader.java config\spark\<file.sparkheap> 30
```

## Agent Notes & Gotchas

- **Process lifetime in automated shells:** Launching `portablemc` from a short-lived shell command may be terminated when that command exits on Windows (job object cleanup). Keep the launch, wait loop, bridge commands, and `stop-game.ps1` inside one long-running shell invocation when automating end-to-end.
- **No Prism updater hook:** Because `portablemc` launches NeoForge directly with explicit CLI flags instead of Prism's `instance.cfg`, `autis_updater_setup` cannot hijack pre-launch commands; `autis update` also removes `autis_updater_setup*.jar` and `autis/updater.jar` from test client copies.
- **Unpaused singleplayer:** If `server` commands time out while `client` responds, check `client ping` — singleplayer pauses `ServerEvents.tick` whenever `PauseScreen` is open. Send `pauseOnLostFocus: false` + `closeScreen`.
- **Fresh test world:** `ensure-test-world.ps1` clones `New World` if present; on BC-250, `autis world` generates a fresh world via headless server boot and copies it into `client/saves/AutisTest`.
- **KubeJS 7 / Rhino class filter:** `java.nio.file`, `java.io`, and `java.lang.Runtime` are blocked by KubeJS's class filter. Use `JsonIO.read` / `JsonIO.write`, and use `var` inside `handle()` (Rhino hoists `const`/`let` across sibling `if` blocks).
- **Hot-reloading scripts:** Edit either bridge script while running and POST to KubeJS's local web server (`kubejs/config/web_server.json`):
  ```powershell
  $cfg = Get-Content kubejs/config/web_server.json | ConvertFrom-Json
  $hdr = @{ Authorization = "Bearer $($cfg.auth)" }
  Invoke-RestMethod -Uri "http://127.0.0.1:$($cfg.port)/api/reload/client" -Method Post -Headers $hdr
  Invoke-RestMethod -Uri "http://127.0.0.1:$($cfg.port)/api/reload/server" -Method Post -Headers $hdr
  ```
