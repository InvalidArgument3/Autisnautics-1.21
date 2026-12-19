#!/usr/bin/env bash
# Poll logs/latest.log until world join, crash, loading error, exit, or timeout.
# Loading-error detection mirrors LOADING_ERROR_RE in testing/bc250/lib.sh (keep in sync):
# a world/registry load failure without a hard-crash line used to sit here until timeout.
set -euo pipefail
TIMEOUT="${1:-600}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MC_ROOT="$(dirname "$SCRIPT_DIR")"
INST_ID="$(basename "$(dirname "$MC_ROOT")")"
LOG="$MC_ROOT/logs/latest.log"
START_EPOCH="$(date +%s)"
DEADLINE=$((START_EPOCH + TIMEOUT))
SAW_FRESH=0

LOADING_RE='Failed to load registries|Registry loading errors|Unbound values in registry|Failed to load (configured_)?feature|Failed to load worldgen|Failed to load (biome|structure|density_function|noise|processor_list|template_pool)|Unknown block|Failed to parse (data file|worldgen|configured_feature|placed_feature|biome_modifier)|Couldn.t parse element|RegistryDataLoader|Failed to load (world|level)|Failed to create a world|Exception loading blockstate'

# Print distinct loading-error lines from $1 (LootDataType loot-table baseline excluded),
# deduplicated, up to 25 lines cut to 260 chars. Returns 0 if any found, 1 if clean.
loading_error_lines() {
  local out
  out=$(grep -E "$LOADING_RE" "$1" 2>/dev/null || true)
  [ -n "$out" ] || return 1
  out=$(printf '%s\n' "$out" | grep -v 'LootDataType' || true)
  out=$(printf '%s\n' "$out" | sed -E 's/^\[[0-9A-Za-z: .]*\] //' | sed '/^$/d' | sort -u | cut -c1-260 | head -n 25)
  [ -n "$out" ] || return 1
  printf '%s\n' "$out"
}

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
      if LE_LINES=$(loading_error_lines "$LOG"); then
        echo "RESULT: loading-error"
        printf '%s\n' "$LE_LINES"
        tail -n 20 "$LOG"
        exit 1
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
if LE_LINES=$(loading_error_lines "$LOG"); then
  echo "loading-error lines found in $LOG:"
  printf '%s\n' "$LE_LINES"
fi
exit 3
