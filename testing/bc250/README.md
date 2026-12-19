# BC-250 test harness

Scripts that let a test worker run an Autisnautics **client** or **dedicated server** on any free
AMD BC-250 blade (Fedora 43, 15 GB shared with the GPU), the same way `testing/*.sh` does on the
workstation. Everything lives under `/home/tester/autis` on the blade; nothing is installed with
`dnf` and no service is touched.

```
/home/tester/autis/
  bin/      these scripts
  prism/    ONE portable Prism Launcher 12.0.0 (this is the launcher for the blade; never make another)
            instances/Autisnautics-1.21/minecraft  = the client, a deployed copy of a pack build
  java/jre25  Temurin 25 (the pack needs Java 25; system Java is 21)
  src/      shallow clone of the repo, build dir for pakku
  server/   headless NeoForge server (same pack build), worlds, logs
  cache/    Git-LFS blobs, by sha256
  state/    blade.env, version.json (what is deployed), build.json
  out/      screenshots, smoke reports, logs
```

## Rules (see the fleet guide)

* `bc-lease claim '<worker>' '<purpose>' <hours>` before anything; if it prints BUSY use another blade.
  `bc-lease release '<worker>'` when done. One lease covers the whole blade.
* **One client per blade.** Client ~6 GB heap + server ~6 GB heap on a 15 GB box is very tight; run
  them one after the other unless you really need both (multiplayer: server + one client). Verified on bc3:
  server + one client joined fine, but free memory dropped to ~0.5 GB at the peak (client loading); stop
  everything else and expect slowness.
* Never `bc250-8core-ensure`, never stop bc6's fan service, no `dnf`, no reboots. Ramp load blade by blade.
* Never touch CT109 (the live server).

## Install on a blade (done once per blade)

From a checkout, with the lease held:

```bash
testing/bc250/deploy-blade.sh bc4               # scripts + Java 25 + Prism + accounts (fast)
testing/bc250/deploy-blade.sh bc4 --full main   # ... + build main + prime + server smoke + title-screen shot
```

`--full` takes roughly 15-20 minutes on a fresh blade (it downloads ~460 mods, builds with pakku,
installs NeoForge) and copies `title-bcN.png` back so you can look at it.

## Commands (run on the blade as root or tester; `ssh bcN /home/tester/autis/bin/autis ...`)

| command | what it does |
|---|---|
| `autis status` | lease, memory, Prism/Java, deployed pack ref, client/server state |
| `autis update [REF]` | build REF (`main`, a branch, tag, sha, or a PR number) and deploy to client **and** server. `--client`, `--server`, `--no-build`, `--refresh-scripts` |
| `autis server-smoke` | boot a fresh world headless on port 25599, wait for `Done`, run `list` and `neoforge tps`, stop. Greps for crashes, registry/worldgen parse errors, real mixin failures and KubeJS errors. Exit 0 = PASS. Report in `~/autis/out/smoke-*.txt` |
| `autis world-check` | **mandatory fresh-world creation check**: wipes and boots a brand-new scratch world headless, waits for `Done`, saves/stops, checks `level.dat`, and fails on registry/worldgen datapack errors (`Failed to load registries`, non-loot `Couldn't parse element`, bad `configured_feature`/`placed_feature`/`biome_modifier`/worldgen JSON). Exit 0 = PASS. Report in `~/autis/out/world-check-*.txt` |
| `autis server-start [--port N] [--world W] [--wait]` / `server-stop` / `server-cmd "<cmd>"` | long-running test server in tmux session `autis-server`. With `--wait`, fails fast on loading errors (`RESULT: loading-error`, exit 1) and prints the offending lines |
| `autis world` | create the single-player test world `AutisTest` (copy of a generated smoke world) |
| `autis client-start [--world W \| --server HOST:PORT] [--wait N]` | one client on the virtual screen (sway). No args = title screen. With `--wait`, fails fast on loading errors (title screen, world or server targets) and prints the offending lines |
| `autis shot [FILE]` | screenshot (grim); prints the path. **Open it and look at it.** |
| `autis input <xdotool args>` | click / type, e.g. `autis input mousemove 1280 620 click 1` |
| `autis dismiss [N]` | click away stacked "Config Reset" modals on the title screen |
| `autis client-stop` | close the client, then Prism and the offline-auth proxy |
| `autis prime` | one-time download of libraries/assets/NeoForge through Prism (setup/deploy runs it) |

**World creation is a mandatory gate on every PR and every release**, even for small patches:
run `autis world-check` (headless/CLI is fine) after `autis server-smoke`; it catches broken
datapack/worldgen JSON, missing block/item references and registry load failures that only show
up on "Create World" (for example the 0.1.150 cobgyms `ancient_relic` crash). Before testing also
grep `config/paxi/datapacks` and `kubejs` for references to removed mods/blocks. For client-side
risk, also verify the client path: `autis world --recreate` (fresh world),
`autis client-start --world AutisTest --wait 900`, then `autis shot` and confirm the world actually
loads and the client log has no registry/datapack parse errors.

Typical test: `autis update my-branch` -> `autis server-smoke` -> `autis world-check` ->
(only if needed) `autis client-start --server 127.0.0.1:25565 --wait 600` after
`autis server-start --wait` -> `autis shot` -> `autis client-stop`, `autis server-stop` ->
`bc-lease release`.

`autis update` refuses to run while a client or server is running, and takes a lock so two runs
cannot overlap. Worlds, `server.properties`, `eula.txt` and `user_jvm_args.txt` survive an update.

## How it works / gotchas

* **Offline accounts, no Microsoft.** Prism refuses to launch without a Microsoft account that
  owns Minecraft. Each blade has an Offline account `Autis_BCn` plus a placeholder MSA stub, and
  `autis-netproxy.py` (a local proxy on 127.0.0.1:18128 that drops Microsoft hosts) makes the
  stub's silent refresh fail with a *network* error, so Prism launches `--offline` without a modal.
  `client-start` starts/stops the proxy for you.
* **Priming.** A launch in Offline mode never downloads libraries. `autis prime` therefore does one
  Demo-mode launch (Prism downloads everything), drives its dialogs with xdotool under xcb and kills
  the game as soon as the JVM exists.
* **No git-lfs.** `lfs-fetch.py` resolves the LFS pointer files in `.pakku/*overrides/mods` from
  `media.githubusercontent.com` (public repo) and checks sha256.
* **Pack updater is disabled** in the test instance (`autis_updater_setup`, `autis/updater.jar`),
  otherwise it re-patches Prism and syncs to the latest release.
* `patch_options` (in `lib.sh`) forces test-friendly settings after every deploy: window 1280x720,
  no sound, render distance 8, `pauseOnLostFocus=false`, AnalogLib/Vista first-run modals off.
* Server smoke judging: `smoke-ignore.txt` lists known noise (`Couldn't load tag ... missing following
  references`). ~27 optional-mixin "target not found" WARNs and ~390 datapack/loot ERROR lines are
  baseline and only printed as info.
* **Loading-error fail-fast.** The `--wait` loops of `server-start`/`client-start` and the
  `testing/watch-smoke.{sh,ps1}` pollers also watch for registry/datapack/worldgen load failures
  (`Failed to load registries`, `Failed to parse ...`, `Failed to load worldgen`, unknown blocks,
  client `Failed to load world`/`Failed to create a world`/`Exception loading blockstate`, ...) via
  `LOADING_ERROR_RE` + `loading_error_lines` in `bc250/lib.sh`. A match prints the offending lines
  (deduplicated, capped at 25 lines x 260 chars) and exits `RESULT: loading-error` (1) immediately
  instead of sitting until timeout; timeouts print any loading-error lines found. The same known-noise
  filtering applies: `smoke-ignore.txt` patterns and the LootDataType loot-table baseline are dropped,
  so healthy boots do not trip it. `world-check`/`server-smoke` keep judging the full log afterwards.
* Pack finding: `config/aero_player_tilt-client.toml` and `config/aero_cam_sync-client.toml` ship
  `configSchemaVersion = 0`, so a fresh install shows two "Config Reset / outdated" modals over the
  title screen (real players see them too). The harness just clicks them away (`autis dismiss`).
* The game window is called "Autisnautics II", so `swaymsg '[title=^Minecraft]' kill` does not match;
  `client-stop` falls back to TERM/KILL when a window close does not work.
* Loading the single-player world on these blades is slow (several minutes: JEI/EMI recipe
  registration with ~2 GB free). For most patches the headless server smoke is the better test.
