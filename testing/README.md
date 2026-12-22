# Autisnautics 1.21 Automated Testing (`portablemc`)

Automated testing for Autisnautics 1.21 uses standalone **`portablemc` v5.0.6** (`https://github.com/theorzr/portablemc`) for client launches and direct NeoForge `unix_args.txt` for headless dedicated-server checks, paired with the dev-only **KubeJS `dev_bridge`** (`kubejs/server_scripts/dev_bridge.js` + `kubejs/client_scripts/dev_bridge_client.js`).

Prism Launcher is **no longer used** by any automated test script. Player releases still ship Prism/CurseForge/Modrinth exports via Pakku, and live Prism instances are never modified by test scripts.

## What Was Kept vs Replaced

| Component | Status | Notes |
|---|---|---|
| KubeJS `dev_bridge.js` & `dev_bridge_client.js` | **Kept & expanded** | Still excluded from exported player packs via `pakku.json`; now automatically deployed into BC-250 test client and test dedicated server copies by `autis update` (pass `--no-bridge` to omit). |
| `testing/bridge.sh`, `testing/bridge.ps1`, `testing/bc250/autis-bridge` | **Kept & expanded** | Atomic JSON request/response bridge. Now supports `--mc-dir` / `-McDir` / `AUTIS_MC_DIR` and `autis bridge <client\|server\|ds>`. |
| Dedicated server scripts (`autis-server-start/stop/cmd/smoke`, `autis-world-check`, `autis-world`) | **Kept** | Already Prism-free; run NeoForge directly with Java 25 and fail fast on `LOADING_ERROR_RE`. |
| Log/screenshot/regression helpers (`watch-smoke.*`, `smoke-ignore.txt`, `autis-shot`, `autis-input`, `autis-dismiss`, `test-origins.py`, `SparkReader.java`) | **Kept & updated** | Process liveness checks now track `portablemc` + explicit `mc-dir` PIDs instead of Prism. |
| Prism Launcher client launch (`prismlauncher --dir ... --launch ...`) | **Replaced** | Replaced by `portablemc --main-dir ... start --mc-dir ... --jvm <java25> --username <name> neoforge::<LV>`. |
| `testing/bc250/autis-netproxy.py` & fake MSA stub in `accounts.json` | **Removed** | `portablemc` launches offline natively with `--username` (no `--auth`, no Microsoft calls). |
| `autis-prime` Demo-mode + `xdotool` GUI dialog clicking | **Replaced** | Replaced by headless `portablemc start --dry --jvm <java25> neoforge::<LV>`. |
| `instance.cfg` / `mmc-pack.json` patching & `Get-Process prismlauncher \| Stop-Process` | **Removed** | JVM heap/G1GC flags, Java 25 path, resolution, and NeoForge version are passed explicitly on the `portablemc` CLI; stopping only touches our tracked test client PID. |

## Entrypoints

### 1. BC-250 Test Blades (recommended for CI-like full-pack testing)

See [`testing/bc250/README.md`](bc250/README.md) for full details. Quick flow on a leased free blade:

```bash
# Deploy harness scripts + portablemc 5.0.6 + Java 25
testing/bc250/deploy-blade.sh bc1

# Build & deploy a branch/PR to ~/autis/client and ~/autis/server (with dev_bridge)
ssh bc1 "/home/tester/autis/bin/autis update <ref>"
ssh bc1 "/home/tester/autis/bin/autis prime"

# Mandatory headless gates
ssh bc1 "/home/tester/autis/bin/autis server-smoke"
ssh bc1 "/home/tester/autis/bin/autis world-check"

# Optional: drive the running dedicated server via KubeJS dev_bridge
ssh bc1 "/home/tester/autis/bin/autis server-start --wait"
ssh bc1 "/home/tester/autis/bin/autis bridge ds '{\"cmd\":\"ping\"}'"

# Optional: join with a single camera client for screenshots / video
ssh bc1 "/home/tester/autis/bin/autis client-start --server 127.0.0.1:25565 --name CamTest --resolution 1920x1080 --xmx 5120 --wait 600"
ssh bc1 "/home/tester/autis/bin/autis bridge client '{\"cmd\":\"screenshot\",\"file\":\"cap.png\"}'"
ssh bc1 "/home/tester/autis/bin/autis client-stop"
ssh bc1 "/home/tester/autis/bin/autis server-stop"
```

### 2. Local / Workstation Scripts (`testing/*.ps1` and `testing/*.sh`)

Always point `-McDir` / `--mc-dir` (or `AUTIS_MC_DIR`) at an **isolated test copy** of the pack—never at the owner's live Prism instance (the scripts explicitly refuse live Prism instance paths).

**Linux (`launch-sp.sh` / `watch-smoke.sh` / `bridge.sh` / `stop-game.sh`):**

```bash
# One-time headless prime (downloads MC 1.21.1 + NeoForge 21.1.265 into $AUTIS_PMC_DIR)
./testing/launch-sp.sh --mc-dir /path/to/test-copy --dry

# Launch singleplayer world (offline profile) and wait for join
./testing/launch-sp.sh --mc-dir /path/to/test-copy --world AutisTest --headless
./testing/watch-smoke.sh 600 --mc-dir /path/to/test-copy

# Drive via dev_bridge
./testing/bridge.sh --mc-dir /path/to/test-copy client '{"cmd":"ping"}'
./testing/bridge.sh --mc-dir /path/to/test-copy server '{"cmd":"ping"}'

# Stop cleanly (restores soundCategory_master; never touches unrelated Minecraft/Prism)
./testing/stop-game.sh --mc-dir /path/to/test-copy
```

**Windows PowerShell (`launch-sp.ps1` / `run-smoke.ps1` / `bridge.ps1` / `stop-game.ps1`):**

```powershell
# One-time download of portablemc 5.0.6 + headless prime
.\testing\launch-sp.ps1 -McDir E:\autis-test\client -DownloadPortableMc -Dry

# End-to-end smoke test against isolated test copy
.\testing\run-smoke.ps1 -McDir E:\autis-test\client -Headless

# Or launch a camera client against a local dedicated server
.\testing\launch-sp.ps1 -McDir E:\autis-test\client -Server 127.0.0.1:25565 -OfflineName CamTest -Resolution 1920x1080 -XmxMB 5120 -Headless
.\testing\bridge.ps1 -McDir E:\autis-test\client client '{"cmd":"ping"}'
.\testing\stop-game.ps1 -McDir E:\autis-test\client
```

## Migrating From Old Prism Test Scripts

1. **BC-250 blades**: re-run `testing/bc250/deploy-blade.sh <blade>` (or `autis setup` + `autis update <ref>` + `autis prime`).
   - Client directory moves from `~/autis/prism/instances/Autisnautics-1.21/minecraft` to `~/autis/client`.
   - Shared launcher data moves from `~/autis/prism` to `~/autis/portablemc`.
   - Old `~/autis/prism` is left untouched during migration and can be removed once verified.
   - `autis-netproxy.py` is deleted automatically on deploy/refresh.
2. **Workstation scripts**: replace `AUTIS_PRISM_EXE` / `AUTIS_PRISM_ROOT` with `AUTIS_PMC_DIR` (shared versions/libraries/assets), `AUTIS_PMC_EXE` / `AUTIS_PMC_BIN` (optional binary override), `AUTIS_JAVA_EXE` / `AUTIS_JAVA_BIN` (Java 25), and `AUTIS_MC_DIR` (isolated test game directory).
3. **Origin regression suite (`testing/test-origins.py`)**: now defaults to `testing/bridge.sh` (or `--bridge <cmd>` / `AUTIS_BRIDGE_CMD`) instead of requiring `~/bin/autis-test`.

See [`docs/dev-bridge.md`](../docs/dev-bridge.md) for the full KubeJS `dev_bridge` command reference.
