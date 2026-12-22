#!/usr/bin/env bash
# Stop the Autisnautics 1.21 test client JVM + portablemc wrapper and restore sound volume.
# Only touches processes belonging to this MC_ROOT, never unrelated Prism/Minecraft sessions.
# Usage: ./testing/stop-game.sh [--mc-dir PATH]
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MC_ROOT="${AUTIS_MC_DIR:-$(dirname "$SCRIPT_DIR")}"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mc-dir) MC_ROOT="$2"; shift 2 ;;
    -h|--help) sed -n '2,4p' "$0"; exit 0 ;;
    *) echo "Unknown arg: $1" >&2; exit 2 ;;
  esac
done

PID_FILE="$MC_ROOT/testing/out/client.pid"

find_pids() {
  local parent=""
  if [[ -f "$PID_FILE" ]]; then
    parent="$(cat "$PID_FILE" 2>/dev/null || true)"
  fi
  {
    if [[ -n "$parent" ]] && kill -0 "$parent" 2>/dev/null; then
      echo "$parent"
      pgrep -u "$(id -u)" -P "$parent" 2>/dev/null || true
    fi
    pgrep -u "$(id -u)" -f "portablemc.*$MC_ROOT" || true
    pgrep -u "$(id -u)" -f "java.*$MC_ROOT" || true
  } | sort -u
}

PIDS="$(find_pids)"
if [[ -n "$PIDS" ]]; then
  echo "Stopping PIDs: $PIDS"
  kill $PIDS 2>/dev/null || true
  for _ in $(seq 1 20); do
    sleep 1
    PIDS="$(find_pids)"
    [[ -z "$PIDS" ]] && break
  done
  if [[ -n "$PIDS" ]]; then
    echo "Force-killing PIDs: $PIDS"
    kill -9 $PIDS 2>/dev/null || true
  fi
fi

rm -f "$PID_FILE" "$MC_ROOT"/saves/*/session.lock

VOL_BAK="$MC_ROOT/testing/bridge/prev_master_vol.txt"
OPTS="$MC_ROOT/options.txt"
if [[ -f "$VOL_BAK" && -f "$OPTS" ]]; then
  PREV="$(tr -d '\r\n' < "$VOL_BAK")"
  if [[ -n "$PREV" ]]; then
    sed -i "s/^soundCategory_master:.*/soundCategory_master:$PREV/" "$OPTS"
    echo "Restored soundCategory_master:$PREV"
  fi
  rm -f "$VOL_BAK"
fi
echo "Game stopped."
