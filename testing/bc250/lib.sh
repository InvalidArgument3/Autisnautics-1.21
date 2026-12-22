#!/usr/bin/env bash
# Shared paths and helpers for the Autisnautics BC-250 test harness (portablemc).
# Sourced by every autis-* script. Everything lives under /home/tester/autis (or $AUTIS_HOME).
#
# Layout:
#   ~/autis/bin         these scripts
#   ~/autis/portablemc  portablemc binary + shared versions/libraries/assets (--main-dir)
#   ~/autis/client      deployed test client game directory (--mc-dir)
#   ~/autis/java/jre25  Temurin Java 25 JRE (pack needs Java 25; system Java is 21)
#   ~/autis/src         shallow clone of the repo at the ref last built (pakku work dir)
#   ~/autis/server      headless NeoForge dedicated server, worlds, logs
#   ~/autis/cache       Git-LFS blobs, serverpack stage, XDG cache
#   ~/autis/state       blade.env, version.json, build.json, locks, pids
#   ~/autis/out         screenshots, smoke reports, launch logs

AUTIS_HOME="${AUTIS_HOME:-/home/tester/autis}"
BIN_DIR="$AUTIS_HOME/bin"
PMC_DIR="$AUTIS_HOME/portablemc"
PMC_BIN="$PMC_DIR/portablemc"
PMC_VERSION="5.0.6"
PMC_URL="https://github.com/theorzr/portablemc/releases/download/v${PMC_VERSION}/portablemc-${PMC_VERSION}-linux-x86_64-gnu.tar.gz"
MC_DIR="$AUTIS_HOME/client"
JAVA25_DIR="$AUTIS_HOME/java/jre25"
JAVA25="$JAVA25_DIR/bin/java"
SRC_DIR="$AUTIS_HOME/src"
SERVER_DIR="$AUTIS_HOME/server"
CACHE_DIR="$AUTIS_HOME/cache"
STATE_DIR="$AUTIS_HOME/state"
OUT_DIR="$AUTIS_HOME/out"
REPO_SLUG="InvalidArgument3/Autisnautics-1.21"
REPO_URL="https://github.com/$REPO_SLUG.git"
SERVER_TMUX="${SERVER_TMUX:-autis-server}"
CLIENT_XMX_MB="${CLIENT_XMX_MB:-6144}"
SERVER_XMX_MB="${SERVER_XMX_MB:-6144}"
CLIENT_RES="${CLIENT_RES:-1280x720}"
TEST_WORLD="AutisTest"
DEFAULT_NEOFORGE="21.1.265"

say()  { printf '[autis] %s\n' "$*"; }
warn() { printf '[autis] WARN: %s\n' "$*" >&2; }
die()  { printf '[autis] ERROR: %s\n' "$*" >&2; exit "${2:-1}"; }

# Re-run the calling script as the tester user (the harness never runs as root).
# gui=1 goes through bc-gui, which also sets the virtual-screen environment.
as_tester() {
  local gui="${1:-0}"; shift || true
  [ "$(id -u)" -ne 0 ] && return 0
  cd /tmp 2>/dev/null || true
  if [ "$gui" = 1 ] && command -v bc-gui >/dev/null 2>&1; then
    exec bc-gui env AUTIS_HOME="$AUTIS_HOME" SERVER_TMUX="$SERVER_TMUX" "$0" "$@"
  fi
  exec runuser -u tester -- env HOME=/home/tester AUTIS_HOME="$AUTIS_HOME" SERVER_TMUX="$SERVER_TMUX" "$0" "$@"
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

# portablemc wrapper PID(s) belonging to this harness.
pmc_pids() {
  local pids=""
  if [ -f "$STATE_DIR/client.pid" ]; then
    local p; p=$(cat "$STATE_DIR/client.pid" 2>/dev/null || true)
    if [ -n "$p" ] && kill -0 "$p" 2>/dev/null; then
      pids="$p"
    fi
  fi
  {
    [ -n "$pids" ] && printf '%s\n' "$pids"
    pgrep -u "$(id -u)" -f "$PMC_BIN.*$MC_DIR" || true
  } | sort -u
}

# Minecraft client JVM belonging to THIS harness's $MC_DIR (never touches server or other clients).
client_pids() {
  local parent
  {
    pgrep -u "$(id -u)" -f "java.*$MC_DIR" || true
    for parent in $(pmc_pids); do
      pgrep -u "$(id -u)" -P "$parent" -f "java" || true
    done
  } | sort -u
}

server_pids() {
  pgrep -u "$(id -u)" -f "$JAVA25.*unix_args.txt|java.*$SERVER_DIR" || true
}

# Comma-separated JVM arguments passed to `portablemc start --jvm-arg=...` (mirrors docs/jvm-args.md).
client_jvm_args() {
  local xmx="${1:-$CLIENT_XMX_MB}"
  local xms=2048
  [ "$xmx" -lt "$xms" ] && xms="$xmx"
  printf '%s' "-Xms${xms}M,-Xmx${xmx}M,-XX:+UnlockExperimentalVMOptions,-XX:+UseG1GC,-XX:G1NewSizePercent=20,-XX:G1ReservePercent=20,-XX:MaxGCPauseMillis=50,-XX:G1HeapRegionSize=32M"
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
  # NeoForge's "Warnings while loading mods" screen blocks Quick Play (--join-world / --join-server)
  local nfc="$MC_DIR/config/neoforge-client.toml"
  if [ -f "$nfc" ]; then
    grep -q '^showLoadWarnings' "$nfc" && sed -i 's/^showLoadWarnings.*/showLoadWarnings = false/' "$nfc" \
      || echo 'showLoadWarnings = false' >> "$nfc"
  else printf 'showLoadWarnings = false\n' > "$nfc"; fi
  return 0
}

pack_loader_version() {  # NeoForge version from pakku-lock.json, build.json, or fallback
  local v=""
  if [ -f "$SRC_DIR/pakku-lock.json" ]; then
    v=$(jq -r '.loaders.neoforge // empty' "$SRC_DIR/pakku-lock.json" 2>/dev/null || true)
  fi
  if [ -z "$v" ] && [ -f "$STATE_DIR/build.json" ]; then
    v=$(jq -r '.neoforge // empty' "$STATE_DIR/build.json" 2>/dev/null || true)
  fi
  printf '%s' "${v:-$DEFAULT_NEOFORGE}"
}

# ---- loading-error detection (shared by the wait loops and the watch scripts) ----
# Registry/datapack/worldgen load failures plus client world-load failures. Every wait/watch
# loop fails fast on a match and prints the offending lines. Keep these patterns a superset
# of the REGISTRY_RE judging in autis-world-check and autis-server-smoke.
LOADING_ERROR_RE='Failed to load registries|Registry loading errors|Unbound values in registry|Failed to load (configured_)?feature|Failed to load worldgen|Failed to load (biome|structure|density_function|noise|processor_list|template_pool)|Unknown block|Failed to parse (data file|worldgen|configured_feature|placed_feature|biome_modifier)|Couldn.t parse element|RegistryDataLoader|Failed to load (world|level)|Failed to create a world'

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
