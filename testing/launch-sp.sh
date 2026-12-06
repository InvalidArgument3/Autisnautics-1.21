#!/usr/bin/env bash
# Launch Autisnautics 1.21 via PrismLauncher on the active Linux display into singleplayer.
# Usage: ./testing/launch-sp.sh [--world AutisTest] [--offline Name] [--headless|--show-window] [--wait]
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MC_ROOT="$(dirname "$SCRIPT_DIR")"
INST_ROOT="$(dirname "$MC_ROOT")"
PRISM_ROOT="$(dirname "$(dirname "$INST_ROOT")")"
INST_ID="$(basename "$INST_ROOT")"

WORLD="AutisTest"
OFFLINE=""
HEADLESS=1
SHOW_WINDOW=0
WAIT=0

while [[ $# -gt 0 ]]; do
  case "$1" in
    --world) WORLD="$2"; shift 2 ;;
    --offline) OFFLINE="$2"; shift 2 ;;
    --headless) HEADLESS=1; SHOW_WINDOW=0; shift ;;
    --show-window) SHOW_WINDOW=1; HEADLESS=0; shift ;;
    --wait) WAIT=1; shift ;;
    *) echo "Unknown arg: $1" >&2; exit 2 ;;
  esac
done

# Check if Minecraft JVM is already running for this instance
if pgrep -af "java" | grep -qF "$INST_ID"; then
  echo "Minecraft already running for '$INST_ID'. Run stop-game.sh first." >&2
  exit 2
fi

# Ensure test world exists
if [[ ! -d "$MC_ROOT/saves/$WORLD" ]]; then
  echo "World '$WORLD' not found in $MC_ROOT/saves" >&2
  exit 1
fi
rm -f "$MC_ROOT/saves/$WORLD/session.lock"

# Dev updater bypass if autis/updater.jar absent
if [[ -f "$INST_ROOT/instance.cfg" && ! -f "$MC_ROOT/autis/updater.jar" ]]; then
  sed -i 's/^OverrideCommands=true$/OverrideCommands=false/' "$INST_ROOT/instance.cfg"
fi

# Mute master volume in headless mode and disable pauseOnLostFocus
BRIDGE_DIR="$SCRIPT_DIR/bridge"
mkdir -p "$BRIDGE_DIR"
VOL_BAK="$BRIDGE_DIR/prev_master_vol.txt"
OPTS="$MC_ROOT/options.txt"
if [[ -f "$OPTS" ]]; then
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
  fi
fi

# Attach to live graphical desktop session (KDE Wayland + Xwayland :0)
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

CMD=(prismlauncher --dir "$PRISM_ROOT" --launch "$INST_ID" --world "$WORLD")
[[ -n "$OFFLINE" ]] && CMD+=(--offline "$OFFLINE")
[[ "$SHOW_WINDOW" -eq 1 ]] && CMD+=(--show-window)

LOG_OUT="$SCRIPT_DIR/out/prism-launch.log"
mkdir -p "$SCRIPT_DIR/out"
echo "Launching: ${CMD[*]}"
echo "Display: DISPLAY=${DISPLAY:-unset} WAYLAND_DISPLAY=${WAYLAND_DISPLAY:-unset} XAUTHORITY=${XAUTHORITY:-unset}"

if [[ "$WAIT" -eq 1 ]]; then
  exec "${CMD[@]}"
else
  setsid -f "${CMD[@]}" >"$LOG_OUT" 2>&1 < /dev/null
  echo "Prism launched detached (log: $LOG_OUT)"
fi
