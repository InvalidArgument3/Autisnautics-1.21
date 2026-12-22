# BC-250 test harness (`portablemc`)

Scripts that let a test worker run an Autisnautics **client** (via standalone `portablemc` 5.0.6) or
**dedicated server** on any free AMD BC-250 blade (Fedora 43, 15 GB shared with the GPU). Everything
lives under `/home/tester/autis` (or `$AUTIS_HOME`) on the blade; nothing is installed with `dnf`,
no system service is touched, and Prism Launcher is not used.

```
/home/tester/autis/
  bin/         these scripts
  portablemc/  portablemc 5.0.6 binary + shared versions/libraries/assets (--main-dir)
  client/      deployed test client game directory (--mc-dir): mods, config, kubejs, saves, logs
  java/jre25   Temurin 25 (the pack needs Java 25; system Java is 21)
  src/         shallow clone of the repo, build dir for pakku
  server/      headless NeoForge server (same pack build), worlds, logs
  cache/       Git-LFS blobs (by sha256), serverpack stage, XDG cache
  state/       blade.env, version.json (what is deployed), build.json, client.pid
  out/         screenshots, smoke reports, portablemc-launch.log
```

## Rules (see the fleet guide)

* `bc-lease claim '<worker>' '<purpose>' <hours>` before anything; if it prints BUSY use another blade.
  `bc-lease release '<worker>'` when done. One lease covers the whole blade.
* **One client per blade / RAM limits.** BC-250 blades have ~15 GB shared between CPU and GPU.
  They are ideal for headless dedicated-server checks (`autis server-smoke`, `autis world-check`,
  `autis bridge ds`) and lightweight/minimal client checks. Launching the full 478-mod pack client
  alongside a local dedicated server on a blade can hit swap/RAM limits; use `THEWORKSTATIONTM`
  or `catchyl14` (32 GB RAM) for full-pack client tests.
* Never `bc250-8core-ensure`, never stop bc6's fan service, no `dnf`, no reboots. Ramp load blade by blade.
* Never touch CT109 (the live server).

## Install on a blade (done once per blade)

From a checkout, with the lease held:

```bash
testing/bc250/deploy-blade.sh bc1               # scripts + Java 25 + portablemc 5.0.6 (fast)
testing/bc250/deploy-blade.sh bc1 --full main   # ... + build main + headless prime + server smoke + title-screen shot
```

`--full` takes roughly 15–20 minutes on a fresh blade (it downloads ~460 mods, builds with pakku,
installs NeoForge via `portablemc --dry`, runs `server-smoke` + `world-check`, and captures
`title-bcN.png`). You can also override `AUTIS_HOME=/home/tester/autis-scratch` to test in an
isolated root.

## Commands (run on the blade as root or tester; `ssh bcN /home/tester/autis/bin/autis ...`)

| command | what it does |
|---|---|
| `autis setup [bcN]` | one-time install of `portablemc` 5.0.6, Temurin Java 25, and server/client directories |
| `autis status` | lease, memory, `portablemc`/Java 25, deployed pack ref, `dev_bridge` status, client/server state |
| `autis update [REF]` | build REF (`main`, branch, tag, sha, or PR#) and deploy to client **and** server (including dev-only KubeJS `dev_bridge`). Flags: `--client`, `--server`, `--no-build`, `--no-bridge`, `--refresh-scripts` |
| `autis prime [--force] [--loader VER]` | headless one-time download of MC 1.21.1, assets, libraries, and NeoForge via `portablemc start --dry` (no GUI or xdotool) |
| `autis server-smoke` | boot a fresh world headless on port 25599, wait for `Done`, run `list` and `neoforge tps`, stop. Greps for crashes, registry/worldgen parse errors, real mixin failures and KubeJS errors. Exit 0 = PASS. Report in `~/autis/out/smoke-*.txt` |
| `autis world-check` | **mandatory fresh-world creation check**: wipes and boots a brand-new scratch world headless, waits for `Done`, saves/stops, checks `level.dat`, and fails on registry/worldgen datapack errors (`Failed to load registries`, non-loot `Couldn't parse element`, bad `configured_feature`/`placed_feature`/`biome_modifier`/worldgen JSON). Exit 0 = PASS. Report in `~/autis/out/world-check-*.txt` |
| `autis server-start [--port N] [--world W] [--fresh] [--wait]` / `server-stop` / `server-cmd "<cmd>"` | long-running test server in tmux session `autis-server`. With `--wait`, fails fast on loading errors (`RESULT: loading-error`, exit 1) and prints the offending lines |
| `autis world [NAME] [--recreate]` | create the single-player test world `AutisTest` (copy of a generated smoke world) |
| `autis client-start [--world W \| --server H[:P]] [--wait N] [--name P] [--resolution WxH] [--xmx MB] [--offline] [--dry]` | launch one offline client on the virtual screen (sway) via `portablemc`. No target = title screen. With `--wait`, fails fast on crashes and loading errors |
| `autis client-stop` | close the client window (saves world), then TERM/KILL only this harness's JVM and `portablemc` wrapper |
| `autis bridge <client\|server\|ds> '<json>' [timeout]` | send an atomic JSON command to KubeJS `dev_bridge` on the client, singleplayer integrated server (`server`), or dedicated server (`ds`) |
| `autis shot [FILE]` | screenshot the virtual screen (`grim`); prints the path. **Open it and look at it.** |
| `autis input <xdotool args>` | click / type, e.g. `autis input mousemove 1280 620 click 1` |
| `autis dismiss [N]` | click away stacked "Config Reset" modals on the title screen |

**World creation is a mandatory gate on every PR and every release**, even for small patches:
run `autis world-check` (headless/CLI is fine) after `autis server-smoke`; it catches broken
datapack/worldgen JSON, missing block/item references and registry load failures that only show
up on "Create World". Before testing also grep `config/paxi/datapacks` and `kubejs` for references
to removed mods/blocks. For client-side risk, also verify the client path: `autis world --recreate`,
`autis client-start --world AutisTest --wait 900`, then `autis shot` (or `autis bridge client '{"cmd":"screenshot","file":"cap.png"}'`) and confirm the world loads with no registry/datapack parse errors.

Typical test:
```bash
autis update my-branch
autis prime
autis server-smoke
autis world-check
```

Optional multiplayer / single camera client pattern (screenshots or video):
```bash
autis server-start --port 25565 --wait
autis bridge ds '{"cmd":"ping"}'
autis client-start --server 127.0.0.1:25565 --name CamTest --resolution 1920x1080 --xmx 5120 --wait 600
autis bridge client '{"cmd":"hideHud","hide":true}'
autis bridge client '{"cmd":"screenshot","file":"scene.png"}'
# For video capture on sway: bc-gui timeout -s INT 20 wf-recorder -D -r 30 -c libopenh264 -f ~/autis/out/take.mp4
autis client-stop
autis server-stop
```

`autis update` refuses to run while a client or server is running, and takes a lock so two runs
cannot overlap. Worlds, `server.properties`, `eula.txt` and `user_jvm_args.txt` survive an update.

## How it works / gotchas

* **Native offline launches, no Microsoft or proxy.** `portablemc start --username <NAME>` (without
  `--auth`) launches offline natively. The old Prism `accounts.json` placeholder stub and
  `autis-netproxy.py` HTTP filter proxy are gone.
* **Headless priming.** `autis prime` runs `portablemc --main-dir ~/autis/portablemc start --dry --mc-dir ~/autis/client --jvm ~/autis/java/jre25/bin/java neoforge::<LV>`. It downloads MC 1.21.1,
  assets, libraries, and runs the NeoForge installer processors headless—no Demo mode, no `xdotool`.
  Once primed, you can pass `--offline` to `client-start` (`--fetch-exclude-all`) to skip manifest checks.
* **KubeJS `dev_bridge` in test builds.** `pakku.json` keeps `dev_bridge.js` and `dev_bridge_client.js`
  excluded from exported player packs. `autis update` copies them explicitly into `~/autis/client/kubejs/`
  and `~/autis/server/kubejs/` so `autis bridge <client|server|ds>` works out of the box (pass `--no-bridge`
  to omit them).
* **No git-lfs.** `lfs-fetch.py` resolves the LFS pointer files in `.pakku/*overrides/mods` from
  `media.githubusercontent.com` (public repo) and checks sha256.
* **Pack updater is disabled** in the test client (`autis_updater_setup`, `autis/updater.jar`),
  otherwise it would sync to the latest release.
* `patch_options` (in `lib.sh`) forces test-friendly settings after every deploy: no sound,
  render distance 8, `pauseOnLostFocus=false`, `showLoadWarnings = false` in `config/neoforge-client.toml`
  (so NeoForge's mod-warning screen does not block Quick Play), and AnalogLib/Vista first-run modals off.
* Server smoke judging: `smoke-ignore.txt` lists known noise (`Couldn't load tag ... missing following
  references`). ~27 optional-mixin "target not found" WARNs and ~390 datapack/loot ERROR lines are
  baseline and only printed as info.
* **Loading-error fail-fast.** The `--wait` loops of `server-start`/`client-start` and the
  `testing/watch-smoke.{sh,ps1}` pollers watch for registry/datapack/worldgen load failures via
  `LOADING_ERROR_RE` + `loading_error_lines` in `bc250/lib.sh`. A match prints the offending lines
  (deduplicated, capped at 25 lines x 260 chars) and exits `RESULT: loading-error` (1) immediately.
* Pack finding: `config/aero_player_tilt-client.toml` and `config/aero_cam_sync-client.toml` ship
  `configSchemaVersion = 0`, so a fresh install shows two "Config Reset / outdated" modals over the
  title screen. The harness clicks them away (`autis dismiss`) or closes them with
  `autis bridge client '{"cmd":"closeScreen"}'`.
* Migrating an existing Prism blade: running `deploy-blade.sh bcN` installs `portablemc` into
  `~/autis/portablemc` and removes `~/autis/bin/autis-netproxy.py`. Any legacy `~/autis/prism` folder
  is left untouched until you delete it manually.
