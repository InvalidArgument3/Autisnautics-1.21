#!/usr/bin/env bash
# Launch Autisnautics 1.21 via portablemc (offline profile) on an active Linux display
# into a singleplayer world, multiplayer server, or title screen. Replaces PrismLauncher.
#
# Usage: ./testing/launch-sp.sh [--world AutisTest | --server HOST[:PORT] | --title-screen]
#                               [--offline Name] [--mc-dir PATH] [--main-dir PATH]
#                               [--pmc-bin PATH] [--jvm PATH] [--xmx MB] [--resolution WxH]
#                               [--headless|--show-window] [--offline-only] [--dry] [--wait]
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(dirname "$SCRIPT_DIR")"
MC_ROOT="${AUTIS_MC_DIR:-$REPO_ROOT}"
MAIN_DIR="${AUTIS_PMC_DIR:-${XDG_DATA_HOME:-$HOME/.local/share}/autis-portablemc}"
PMC_BIN="${AUTIS_PMC_BIN:-}"
JAVA_BIN="${AUTIS_JAVA_BIN:-}"

WORLD=""
SERVER=""
TITLE_SCREEN=0
OFFLINE="AutisTest"
HEADLESS=1
SHOW_WINDOW=0
OFFLINE_ONLY=0
DRY=0
WAIT=0
XMX_MB="${CLIENT_XMX_MB:-8192}"
RES="${CLIENT_RES:-1280x720}"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --world)        WORLD="$2"; shift 2 ;;
    --server)       SERVER="$2"; shift 2 ;;
    --title-screen) TITLE_SCREEN=1; shift ;;
    --offline|--name) OFFLINE="$2"; shift 2 ;;
    --mc-dir)       MC_ROOT="$2"; shift 2 ;;
    --main-dir)     MAIN_DIR="$2"; shift 2 ;;
    --pmc-bin)      PMC_BIN="$2"; shift 2 ;;
    --jvm)          JAVA_BIN="$2"; shift 2 ;;
    --xmx)          XMX_MB="$2"; shift 2 ;;
    --resolution)   RES="$2"; shift 2 ;;
    --headless)     HEADLESS=1; SHOW_WINDOW=0; shift ;;
    --show-window)  SHOW_WINDOW=1; HEADLESS=0; shift ;;
    --offline-only) OFFLINE_ONLY=1; shift ;;
    --dry)          DRY=1; shift ;;
    --wait)         WAIT=1; shift ;;
    -h|--help)      sed -n '2,9p' "$0"; exit 0 ;;
    *) echo "Unknown arg: $1" >&2; exit 2 ;;
  esac
done

# Refuse to mutate the live Prism instance directory directly.
if [[ "$MC_ROOT" == *"/PrismLauncher/instances/Autisnautics 1.21"* ]]; then
  echo "Refusing to run against live Prism instance ($MC_ROOT). Pass --mc-dir to an isolated test copy." >&2
  exit 2
fi

# Resolve portablemc binary
if [[ -z "$PMC_BIN" ]]; then
  if [[ -x "$MAIN_DIR/portablemc" ]]; then
    PMC_BIN="$MAIN_DIR/portablemc"
  elif command -v portablemc >/dev/null 2>&1; then
    PMC_BIN="$(command -v portablemc)"
  else
    echo "portablemc not found. Install v5.0.6 to $MAIN_DIR/portablemc or set AUTIS_PMC_BIN." >&2
    exit 1
  fi
fi

# Resolve Java 25
if [[ -z "$JAVA_BIN" ]]; then
  for cand in \
    "$HOME/autis/java/jre25/bin/java" \
    "${JAVA_HOME:-}/bin/java" \
    /usr/lib/jvm/zulu-25*/bin/java \
    /usr/lib/jvm/temurin-25*/bin/java \
    /usr/lib/jvm/java-25*/bin/java \
    "$(command -v java 2>/dev/null || true)"; do
    if [[ -n "$cand" && -x "$cand" ]]; then
      if "$cand" -version 2>&1 | head -1 | grep -qE '"25(\.|"|\+)'; then
        JAVA_BIN="$cand"
        break
      fi
    fi
  done
fi
if [[ -z "$JAVA_BIN" || ! -x "$JAVA_BIN" ]]; then
  echo "Java 25 not found (Autisnautics 1.21 requires Java 25). Pass --jvm /path/to/java or set AUTIS_JAVA_BIN." >&2
  exit 1
fi

# Resolve NeoForge version from pakku-lock.json (fallback 21.1.265)
NEOFORGE_VER=""
for lock in "$MC_ROOT/pakku-lock.json" "$REPO_ROOT/pakku-lock.json"; do
  if [[ -f "$lock" ]]; then
    if command -v jq >/dev/null 2>&1; then
      NEOFORGE_VER="$(jq -r '.loaders.neoforge // empty' "$lock" 2>/dev/null || true)"
    else
      NEOFORGE_VER="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1])).get("loaders",{}).get("neoforge",""))' "$lock" 2>/dev/null || true)"
    fi
    [[ -n "$NEOFORGE_VER" ]] && break
  fi
done
NEOFORGE_VER="${NEOFORGE_VER:-21.1.265}"

OUT_DIR="$MC_ROOT/testing/out"
PID_FILE="$OUT_DIR/client.pid"
mkdir -p "$OUT_DIR"

# Check if a test client is already running for THIS MC_ROOT
if [[ -f "$PID_FILE" ]] && kill -0 "$(cat "$PID_FILE" 2>/dev/null || echo 0)" 2>/dev/null; then
  echo "Test client already running for '$MC_ROOT' (pid $(cat "$PID_FILE")). Run stop-game.sh first." >&2
  exit 2
fi
if pgrep -u "$(id -u)" -f "java.*$MC_ROOT" >/dev/null 2>&1; then
  echo "Minecraft JVM already running for '$MC_ROOT'. Run stop-game.sh first." >&2
  exit 2
fi

if [[ "$DRY" -eq 0 && -z "$SERVER" && "$TITLE_SCREEN" -eq 0 && -z "$WORLD" ]]; then
  WORLD="AutisTest"
fi

if [[ "$DRY" -eq 0 && -n "$WORLD" && -z "$SERVER" && "$TITLE_SCREEN" -eq 0 ]]; then
  if [[ ! -d "$MC_ROOT/saves/$WORLD" ]]; then
    echo "World '$WORLD' not found in $MC_ROOT/saves" >&2
    exit 1
  fi
  rm -f "$MC_ROOT/saves/$WORLD/session.lock"
fi

# Mute master volume in headless mode and disable pauseOnLostFocus
BRIDGE_DIR="$MC_ROOT/testing/bridge"
mkdir -p "$BRIDGE_DIR"
VOL_BAK="$BRIDGE_DIR/prev_master_vol.txt"
OPTS="$MC_ROOT/options.txt"
if [[ "$DRY" -eq 0 && -f "$OPTS" ]]; then
  if grep -q '^pauseOnLostFocus:' "$OPTS"; then
    sed -i 's/^pauseOnLostFocus:.*/pauseOnLostFocus:false/' "$OPTS"
  else
    echo 'pauseOnLostFocus:false' >> "$OPTS"
  fi
  if [[ "$HEADLESS" -eq 1 ]]; then
    if [[ ! -f "$VOL_BAK" ]]; then
      grep -m1 '^soundCategory_master:' "$OPTS" | cut -d: -f2 > "$VOL_BAK" || true
    fi
    if grep -q '^soundCategory_master:' "$OPTS"; then
      sed -i 's/^soundCategory_master:.*/soundCategory_master:0.0/' "$OPTS"
    else
      echo 'soundCategory_master:0.0' >> "$OPTS"
    fi
  elif [[ "$SHOW_WINDOW" -eq 1 && -f "$VOL_BAK" ]]; then
    PREV="$(tr -d '\r\n' < "$VOL_BAK")"
    [[ -n "$PREV" ]] && sed -i "s/^soundCategory_master:.*/soundCategory_master:$PREV/" "$OPTS"
    rm -f "$VOL_BAK"
  fi
fi

# Prevent NeoForge's "Warnings while loading mods" screen from blocking headless Quick Play
if [[ "$DRY" -eq 0 && "$HEADLESS" -eq 1 ]]; then
  NFC="$MC_ROOT/config/neoforge-client.toml"
  mkdir -p "$MC_ROOT/config"
  if [[ -f "$NFC" ]]; then
    if grep -q '^showLoadWarnings' "$NFC"; then
      sed -i 's/^showLoadWarnings.*/showLoadWarnings = false/' "$NFC"
    else
      echo 'showLoadWarnings = false' >> "$NFC"
    fi
  else
    echo 'showLoadWarnings = false' > "$NFC"
  fi
fi

# Attach to live graphical desktop session when not in --dry mode
if [[ "$DRY" -eq 0 ]]; then
  UID_NUM="$(id -u)"
  export XDG_RUNTIME_DIR="${XDG_RUNTIME_DIR:-/run/user/$UID_NUM}"
  export DBUS_SESSION_BUS_ADDRESS="${DBUS_SESSION_BUS_ADDRESS:-unix:path=$XDG_RUNTIME_DIR/bus}"
  if [[ -z "${DISPLAY:-}" && -S /tmp/.X11-unix/X0 ]]; then
    export DISPLAY=":0"
  fi
  if [[ -z "${XAUTHORITY:-}" ]]; then
    XAUTH="$(ls -t "$XDG_RUNTIME_DIR"/xauth_* 2>/dev/null | head -n1 || true)"
    [[ -n "$XAUTH" ]] && export XAUTHORITY="$XAUTH"
  fi
  if [[ -z "${WAYLAND_DISPLAY:-}" ]]; then
    WSOCK="$(ls -t "$XDG_RUNTIME_DIR"/wayland-* 2>/dev/null | grep -v '\.lock$' | head -n1 || true)"
    [[ -n "$WSOCK" ]] && export WAYLAND_DISPLAY="$(basename "$WSOCK")"
  fi
fi

XMS_MB=2048
(( XMX_MB < XMS_MB )) && XMS_MB="$XMX_MB"
JVM_ARGS="-Xms${XMS_MB}M,-Xmx${XMX_MB}M,-XX:+UnlockExperimentalVMOptions,-XX:+UseG1GC,-XX:G1NewSizePercent=20,-XX:G1ReservePercent=20,-XX:MaxGCPauseMillis=50,-XX:G1HeapRegionSize=32M"

CMD=(
  "$PMC_BIN" --main-dir "$MAIN_DIR" start
  --mc-dir "$MC_ROOT"
  --jvm "$JAVA_BIN"
  "--jvm-arg=$JVM_ARGS"
  --username "$OFFLINE"
  --resolution "$RES"
)
[[ "$OFFLINE_ONLY" -eq 1 ]] && CMD+=(--fetch-exclude-all)
[[ "$DRY" -eq 1 ]] && CMD+=(--dry)
if [[ -n "$SERVER" ]]; then
  if [[ "$SERVER" == *:* ]]; then
    HOST="${SERVER%:*}"
    PORT="${SERVER##*:}"
  else
    HOST="$SERVER"
    PORT="25565"
  fi
  CMD+=(--join-server "$HOST" --join-server-port "$PORT")
elif [[ -n "$WORLD" && "$TITLE_SCREEN" -eq 0 ]]; then
  CMD+=(--join-world "$WORLD")
fi
CMD+=("neoforge::$NEOFORGE_VER")

LOG_OUT="$OUT_DIR/portablemc-launch.log"
echo "Launching: ${CMD[*]}"
if [[ "$DRY" -eq 1 ]]; then
  exec "${CMD[@]}"
fi
echo "Display: DISPLAY=${DISPLAY:-unset} WAYLAND_DISPLAY=${WAYLAND_DISPLAY:-unset} XAUTHORITY=${XAUTHORITY:-unset}"

if [[ "$WAIT" -eq 1 ]]; then
  exec "${CMD[@]}"
else
  setsid "${CMD[@]}" >"$LOG_OUT" 2>&1 < /dev/null &
  PMC_PID=$!
  echo "$PMC_PID" > "$PID_FILE"
  disown "$PMC_PID" 2>/dev/null || true
  echo "portablemc launched detached (pid $PMC_PID, log: $LOG_OUT)"
fi
