#!/usr/bin/env bash
# Shared paths and helpers for the Autisnautics BC-250 test harness.
# Sourced by every autis-* script. Everything lives under /home/tester/autis.
#
# Layout:
#   ~/autis/bin      these scripts           ~/autis/prism    the ONE portable Prism install (reuse it)
#   ~/autis/java     Java 25 JRE (pack needs it; system Java is 21)
#   ~/autis/src      checkout of the repo at the ref last built (also the pakku work dir)
#   ~/autis/server   headless dedicated server  ~/autis/cache  LFS jar + serverpack cache
#   ~/autis/state    blade.env, version.json, locks, pids       ~/autis/out  screenshots, smoke reports

AUTIS_HOME="${AUTIS_HOME:-/home/tester/autis}"
BIN_DIR="$AUTIS_HOME/bin"
PRISM_DIR="$AUTIS_HOME/prism"
JAVA25_DIR="$AUTIS_HOME/java/jre25"
JAVA25="$JAVA25_DIR/bin/java"
SRC_DIR="$AUTIS_HOME/src"
SERVER_DIR="$AUTIS_HOME/server"
CACHE_DIR="$AUTIS_HOME/cache"
STATE_DIR="$AUTIS_HOME/state"
OUT_DIR="$AUTIS_HOME/out"
INST_ID="Autisnautics-1.21"            # no spaces, so `prismlauncher --launch` accepts it
INST_DIR="$PRISM_DIR/instances/$INST_ID"
MC_DIR="$INST_DIR/minecraft"
PRISM_VERSION="12.0.0"
REPO_SLUG="InvalidArgument3/Autisnautics-1.21"
REPO_URL="https://github.com/$REPO_SLUG.git"
SERVER_TMUX="autis-server"
CLIENT_XMX_MB=6144
SERVER_XMX_MB=6144
TEST_WORLD="AutisTest"

say()  { printf '[autis] %s\n' "$*"; }
warn() { printf '[autis] WARN: %s\n' "$*" >&2; }
die()  { printf '[autis] ERROR: %s\n' "$*" >&2; exit "${2:-1}"; }

# Re-run the calling script as the tester user (the harness never runs as root).
# gui=1 goes through bc-gui, which also sets the virtual-screen environment.
as_tester() {
  local gui="${1:-0}"; shift || true
  [ "$(id -u)" -ne 0 ] && return 0
  if [ "$gui" = 1 ] && command -v bc-gui >/dev/null 2>&1; then
    exec bc-gui "$0" "$@"
  fi
  exec runuser -u tester -- env HOME=/home/tester "$0" "$@"
}

# Point at the blade's headless sway session (same variables bc-gui sets).
gui_env() {
  export XDG_RUNTIME_DIR="${XDG_RUNTIME_DIR:-/run/user/$(id -u)}"
  if [ -z "${WAYLAND_DISPLAY:-}" ]; then
    local s; s=$(ls "$XDG_RUNTIME_DIR"/wayland-* 2>/dev/null | grep -v '\.lock$' | head -1 || true)
    [ -n "$s" ] && export WAYLAND_DISPLAY="$(basename "$s")"
  fi
  if [ -z "${DISPLAY:-}" ]; then
    local x; x=$(ls /tmp/.X11-unix 2>/dev/null | sed 's/^X/:/' | head -1 || true)
    export DISPLAY="${x:-:0}"
  fi
  if [ -z "${SWAYSOCK:-}" ]; then
    local w; w=$(ls "$XDG_RUNTIME_DIR"/sway-ipc.* 2>/dev/null | head -1 || true)
    [ -n "$w" ] && export SWAYSOCK="$w"
  fi
  [ -n "${WAYLAND_DISPLAY:-}" ] || die "no Wayland socket: is bc-display.service running on this blade?"
}

load_blade() {
  mkdir -p "$STATE_DIR" "$OUT_DIR" "$CACHE_DIR"
  # shellcheck disable=SC1091
  [ -f "$STATE_DIR/blade.env" ] && . "$STATE_DIR/blade.env"
  BLADE="${BLADE:-$(hostname -s | sed 's/^inval//')}"
  OFFLINE_NAME="${OFFLINE_NAME:-Autis_${BLADE^^}}"
}

mem_avail_mb() { awk '/^MemAvailable:/{print int($2/1024)}' /proc/meminfo; }

# Minecraft client JVM of OUR instance (Prism passes the instance path on the java command line).
client_pids() { pgrep -u "$(id -u)" -f "java.*$INST_DIR" || true; }
prism_pids()  { pgrep -u "$(id -u)" -f "$PRISM_DIR/(bin/)?prismlauncher" || true; }
server_pids() { pgrep -u "$(id -u)" -f "java.*$SERVER_DIR|java.*unix_args.txt" || true; }

# cfg_set FILE KEY VALUE : set or add KEY=VALUE in a Prism ini file (inside [General]).
cfg_set() {
  local f="$1" k="$2" v="$3"
  [ -f "$f" ] || printf '[General]\n' > "$f"
  if grep -q "^${k}=" "$f"; then
    local esc; esc=$(printf '%s' "$v" | sed 's/[\\&|]/\\&/g')
    sed -i "s|^${k}=.*|${k}=${esc}|" "$f"
  else
    local esc; esc=$(printf '%s' "$v" | sed 's/[\\&]/\\&/g')
    sed -i "/^\[General\]/a ${k}=${esc}" "$f"
  fi
}

# Write the harness settings into instance.cfg (memory, Java 25, updater hook off).
patch_instance_cfg() {
  local f="$INST_DIR/instance.cfg"
  [ -f "$f" ] || return 0
  cfg_set "$f" name "Autisnautics 1.21"
  cfg_set "$f" iconKey default
  cfg_set "$f" OverrideCommands false
  cfg_set "$f" PreLaunchCommand ""
  cfg_set "$f" OverrideMemory true
  cfg_set "$f" MaxMemAlloc "$CLIENT_XMX_MB"
  cfg_set "$f" MinMemAlloc 2048
  cfg_set "$f" OverrideJavaLocation true
  cfg_set "$f" JavaPath "$JAVA25"
  cfg_set "$f" AutomaticJava false
  cfg_set "$f" IgnoreJavaCompatibility true
  cfg_set "$f" OverrideWindow true
  cfg_set "$f" LaunchMaximized false
  cfg_set "$f" MinecraftWinWidth 1280
  cfg_set "$f" MinecraftWinHeight 720
  cfg_set "$f" ShowConsole false
  cfg_set "$f" ShowConsoleOnError false
  cfg_set "$f" CloseAfterLaunch false
  cfg_set "$f" QuitAfterGameStop true
}

# Options that keep a test client light and unattended.
patch_options() {
  local o="$MC_DIR/options.txt"
  mkdir -p "$MC_DIR"; touch "$o"
  set_opt() { if grep -q "^$1:" "$o"; then sed -i "s|^$1:.*|$1:$2|" "$o"; else echo "$1:$2" >> "$o"; fi; }
  set_opt pauseOnLostFocus false
  set_opt soundCategory_master 0.0
  set_opt renderDistance 8
  set_opt simulationDistance 6
  set_opt maxFps 30
  set_opt enableVsync false
  set_opt fullscreen false
  set_opt onboardAccessibility false
  set_opt tutorialStep none
  set_opt skipMultiplayerWarning true
  set_opt joinedFirstServer true
  # AnalogLib's first-run "install ffmpeg/yt-dlp?" modal would sit on top of every screenshot
  local al="$MC_DIR/config/analoglib/analoglib.client.toml"
  mkdir -p "$MC_DIR/config/analoglib"
  if [ -f "$al" ]; then
    grep -q '^dependencyWelcomeScreen' "$al" && sed -i 's/^dependencyWelcomeScreen.*/dependencyWelcomeScreen = false/' "$al" \
      || echo 'dependencyWelcomeScreen = false' >> "$al"
  else echo 'dependencyWelcomeScreen = false' > "$al"; fi
  # Vista's first-run "install FFmpeg?" modal (it comes back on every fresh config)
  local vc="$MC_DIR/config/vista-client.toml"
  if [ -f "$vc" ]; then sed -i 's/ffmpeg_enabled = true/ffmpeg_enabled = false/' "$vc"
  else printf '[wave_gate]\n\tffmpeg_enabled = false\n' > "$vc"; fi
  return 0
}

NETPROXY_PORT=18128
# Local filter proxy so Prism never reaches Microsoft sign-in (see autis-netproxy.py).
start_netproxy() {
  cfg_set "$PRISM_DIR/prismlauncher.cfg" ProxyType HTTP
  cfg_set "$PRISM_DIR/prismlauncher.cfg" ProxyAddr 127.0.0.1
  cfg_set "$PRISM_DIR/prismlauncher.cfg" ProxyPort "$NETPROXY_PORT"
  if ! (echo > "/dev/tcp/127.0.0.1/$NETPROXY_PORT") 2>/dev/null; then
    setsid -f python3 "$BIN_DIR/autis-netproxy.py" "$NETPROXY_PORT" > "$OUT_DIR/netproxy.log" 2>&1 < /dev/null
    sleep 1
  fi
}
stop_netproxy() { pkill -u "$(id -u)" -f "autis-netproxy.py" 2>/dev/null || true; }

pack_loader_version() {  # prints the NeoForge version from the checked-out pakku-lock.json
  jq -r '.loaders.neoforge // empty' "$SRC_DIR/pakku-lock.json"
}

# ---- loading-error detection (shared by the wait loops and the watch scripts) ----
# Registry/datapack/worldgen load failures plus client world-load failures. Before this the
# wait loops (server-start/client-start --wait) only watched for "Done" and hard-crash lines:
# a world-load failure that logs these errors without those exact lines sat until timeout and
# printed nothing. Every wait/watch loop now fails fast on a match and prints the offending
# lines. Keep these patterns a superset of the REGISTRY_RE judging in autis-world-check and
# autis-server-smoke.
LOADING_ERROR_RE='Failed to load registries|Registry loading errors|Unbound values in registry|Failed to load (configured_)?feature|Failed to load worldgen|Failed to load (biome|structure|density_function|noise|processor_list|template_pool)|Unknown block|Failed to parse (data file|worldgen|configured_feature|placed_feature|biome_modifier)|Couldn.t parse element|RegistryDataLoader|Failed to load (world|level)|Failed to create a world|Exception loading blockstate'

filter_known_noise() {  # drop smoke-ignore.txt patterns from stdin (one grep -E pattern per line; # and blanks skipped)
  local f="${1:-$BIN_DIR/smoke-ignore.txt}"
  if [ -f "$f" ] && grep -qvE '^\s*(#|$)' "$f"; then
    grep -vEf <(grep -vE '^\s*(#|$)' "$f") || true
  else
    cat
  fi
}

# Print the distinct loading-error lines found in $1, deduplicated and bounded the way the
# world-check judge shows them: up to 25 lines cut to 260 chars, known noise from
# smoke-ignore.txt dropped and the LootDataType loot-table baseline excluded.
# Returns 0 if any lines were found, 1 if the log is clean.
loading_error_lines() {
  local log="${1:?usage: loading_error_lines LOG [IGNORE_FILE]}"; local ignore="${2:-$BIN_DIR/smoke-ignore.txt}"
  local out
  out=$(grep -E "$LOADING_ERROR_RE" "$log" 2>/dev/null || true)
  out=$(printf '%s\n' "$out" | grep -v 'LootDataType' || true)
  out=$(printf '%s\n' "$out" | sed -E 's/^\[[0-9A-Za-z: .]*\] //' | filter_known_noise "$ignore" | sed '/^$/d' | sort -u | cut -c1-260 | head -n 25)
  [ -n "$out" ] || return 1
  printf '%s\n' "$out"
}
