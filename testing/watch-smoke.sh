#!/usr/bin/env bash
# Poll logs/latest.log until world join, crash, exit, or timeout.
set -euo pipefail
TIMEOUT="${1:-600}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MC_ROOT="$(dirname "$SCRIPT_DIR")"
INST_ID="$(basename "$(dirname "$MC_ROOT")")"
LOG="$MC_ROOT/logs/latest.log"
START_EPOCH="$(date +%s)"
DEADLINE=$((START_EPOCH + TIMEOUT))
SAW_FRESH=0

echo "Watching $LOG (timeout ${TIMEOUT}s)"
while (( $(date +%s) < DEADLINE )); do
  if [[ -f "$LOG" ]]; then
    MTIME="$(stat -c %Y "$LOG" 2>/dev/null || echo 0)"
    if (( MTIME >= START_EPOCH - 5 )); then SAW_FRESH=1; fi
    if (( SAW_FRESH == 1 )); then
      if grep -qE -e "---- Minecraft Crash Report ----|Failed to load registries due to above errors|\]: Fatal errors were detected|Reported exception thrown!" "$LOG"; then
        echo "RESULT: crash"
        tail -n 30 "$LOG"
        exit 1
      fi
      if grep -qE "[Jj]oined the game" "$LOG"; then
        sleep 5
        if grep -qE -e "---- Minecraft Crash Report ----|Reported exception thrown!" "$LOG"; then
          echo "RESULT: crash"
          exit 1
        fi
        echo "RESULT: ok"
        exit 0
      fi
    fi
  fi
  if (( SAW_FRESH == 1 )) && ! pgrep -f "java.*$INST_ID|net.minecraft.client.main.Main|prismlauncher.*$INST_ID" >/dev/null 2>&1; then
    echo "RESULT: exited"
    tail -n 30 "$LOG" 2>/dev/null || true
    exit 1
  fi
  sleep 2
done
echo "RESULT: timeout"
exit 3
