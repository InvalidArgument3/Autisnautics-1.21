#!/usr/bin/env bash
# Stop Autisnautics 1.21 Minecraft JVM and Prism launcher process, restore sound volume.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MC_ROOT="$(dirname "$SCRIPT_DIR")"
INST_ROOT="$(dirname "$MC_ROOT")"
INST_ID="$(basename "$INST_ROOT")"

find_pids() {
  {
    pgrep -f "prismlauncher.*--launch.*$INST_ID" || true
    pgrep -f "java.*$INST_ID" || true
    pgrep -f "net.minecraft.client.main.Main" || true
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

VOL_BAK="$SCRIPT_DIR/bridge/prev_master_vol.txt"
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
