#!/usr/bin/env bash
# Pre-release boot + world-load verification gate for Autisnautics 1.21.
# Launches BOTH:
#   1. Dedicated server -> generates/loads a fresh world -> confirms Done + level.dat
#   2. Client (via portablemc, headless with xvfb-run when no DISPLAY/WAYLAND_DISPLAY)
#      -> loads into the world -> confirms world join/load with zero crashes or mixin collisions.
#
# Exit 0 ONLY if both server and client boot and load into a world cleanly.
# Optionally posts the GitHub commit status `release-boot-world-load` on the exact SHA.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

SERVER_ZIP=""
CLIENT_ZIP=""
SERVER_DIR=""
CLIENT_DIR=""
WORK_DIR=""
JAVA_BIN="${AUTIS_JAVA_BIN:-}"
PMC_BIN="${AUTIS_PMC_BIN:-}"
PMC_DIR="${AUTIS_PMC_DIR:-$HOME/.cache/autis-portablemc}"
LOADER_VERSION="${AUTIS_LOADER_VERSION:-}"
WORLD_NAME="ReleaseGateWorld"
SERVER_PORT="${AUTIS_GATE_PORT:-25599}"
SERVER_TIMEOUT="${AUTIS_SERVER_TIMEOUT:-600}"
CLIENT_TIMEOUT="${AUTIS_CLIENT_TIMEOUT:-600}"
SERVER_XMX="${AUTIS_SERVER_XMX:-6144M}"
CLIENT_XMX="${AUTIS_CLIENT_XMX:-5120}"
REPORT_PATH=""
PUBLISH_STATUS=0
COMMIT_SHA="${AUTIS_SHA:-}"
GH_REPO="${GITHUB_REPOSITORY:-InvalidArgument3/Autisnautics-1.21}"
STATUS_CONTEXT="release-boot-world-load"
KEEP_WORK=0

usage() {
  cat <<EOF
Usage: $(basename "$0") [options]

Inputs (provide zips OR pre-staged dirs):
  --server-zip PATH        Built *-serverpack.zip
  --client-zip PATH        Built *-client.zip
  --server-dir PATH        Pre-staged dedicated server directory
  --client-dir PATH        Pre-staged client game directory

Options:
  --work-dir PATH          Temp working directory (default: mktemp)
  --java PATH              Java 25 binary (default: auto-detect)
  --pmc-bin PATH           portablemc binary (default: auto-detect or PATH)
  --pmc-dir PATH           portablemc shared --main-dir (default: ~/.cache/autis-portablemc)
  --loader-version VER     NeoForge version (default: read from pakku-lock.json)
  --world NAME             Test world name (default: ReleaseGateWorld)
  --port N                 Dedicated server port (default: 25599)
  --server-timeout SEC     Dedicated server timeout (default: 600)
  --client-timeout SEC     Client timeout (default: 600)
  --server-xmx SIZE        Dedicated server -Xmx (default: 6144M)
  --client-xmx MB          Client -Xmx in MB (default: 5120)
  --report PATH            Write JSON report to PATH
  --sha SHA                Commit SHA for report / GitHub status (default: git rev-parse HEAD)
  --publish-status         Post commit status '$STATUS_CONTEXT' to GitHub via gh api
  --repo OWNER/REPO        GitHub repo for --publish-status (default: $GH_REPO)
  --keep-work              Do not delete temp work directory on exit
  -h, --help               Show this help
EOF
}

while [ $# -gt 0 ]; do
  case "$1" in
    --server-zip) SERVER_ZIP="$2"; shift 2 ;;
    --client-zip) CLIENT_ZIP="$2"; shift 2 ;;
    --server-dir) SERVER_DIR="$2"; shift 2 ;;
    --client-dir) CLIENT_DIR="$2"; shift 2 ;;
    --work-dir) WORK_DIR="$2"; shift 2 ;;
    --java) JAVA_BIN="$2"; shift 2 ;;
    --pmc-bin) PMC_BIN="$2"; shift 2 ;;
    --pmc-dir) PMC_DIR="$2"; shift 2 ;;
    --loader-version) LOADER_VERSION="$2"; shift 2 ;;
    --world) WORLD_NAME="$2"; shift 2 ;;
    --port) SERVER_PORT="$2"; shift 2 ;;
    --server-timeout) SERVER_TIMEOUT="$2"; shift 2 ;;
    --client-timeout) CLIENT_TIMEOUT="$2"; shift 2 ;;
    --server-xmx) SERVER_XMX="$2"; shift 2 ;;
    --client-xmx) CLIENT_XMX="$2"; shift 2 ;;
    --report) REPORT_PATH="$2"; shift 2 ;;
    --sha) COMMIT_SHA="$2"; shift 2 ;;
    --publish-status) PUBLISH_STATUS=1; shift ;;
    --repo) GH_REPO="$2"; shift 2 ;;
    --keep-work) KEEP_WORK=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "ERROR: unknown option: $1" >&2; usage >&2; exit 2 ;;
  esac
done

if [ -z "$COMMIT_SHA" ]; then
  COMMIT_SHA="$(git -C "$REPO_ROOT" rev-parse HEAD 2>/dev/null || echo "unknown")"
fi

if [ -z "$LOADER_VERSION" ] && [ -f "$REPO_ROOT/pakku-lock.json" ]; then
  LOADER_VERSION="$(python3 -c 'import json,sys; d=json.load(open(sys.argv[1])); l=d.get("loaders",{}); print(l.get("neoforge",""))' "$REPO_ROOT/pakku-lock.json")"
fi

if [ -z "$JAVA_BIN" ]; then
  for cand in \
    "$HOME/autis/java/jre25/bin/java" \
    "/usr/lib/jvm/temurin-25/bin/java" \
    "/usr/lib/jvm/java-25/bin/java" \
    "$(command -v java || true)"; do
    if [ -n "$cand" ] && [ -x "$cand" ]; then
      JAVA_BIN="$cand"
      break
    fi
  done
fi

if [ -z "$PMC_BIN" ]; then
  for cand in \
    "$HOME/autis/portablemc/portablemc" \
    "$(command -v portablemc || true)"; do
    if [ -n "$cand" ] && [ -x "$cand" ]; then
      PMC_BIN="$cand"
      break
    fi
  done
fi

if [ -z "$WORK_DIR" ]; then
  WORK_DIR="$(mktemp -d -t autis-release-gate.XXXXXX)"
  CLEANUP_WORK=1
else
  mkdir -p "$WORK_DIR"
  CLEANUP_WORK=0
fi

REPORT_PATH="${REPORT_PATH:-$WORK_DIR/release-boot-report.json}"
SERVER_PID=""
CLIENT_PID=""

cleanup() {
  if [ -n "$CLIENT_PID" ] && kill -0 "$CLIENT_PID" 2>/dev/null; then
    kill -TERM "$CLIENT_PID" 2>/dev/null || true
    sleep 2
    kill -KILL "$CLIENT_PID" 2>/dev/null || true
  fi
  if [ -n "$SERVER_PID" ] && kill -0 "$SERVER_PID" 2>/dev/null; then
    kill -TERM "$SERVER_PID" 2>/dev/null || true
    sleep 2
    kill -KILL "$SERVER_PID" 2>/dev/null || true
  fi
  if [ "$CLEANUP_WORK" -eq 1 ] && [ "$KEEP_WORK" -eq 0 ]; then
    rm -rf "$WORK_DIR"
  fi
}
trap cleanup EXIT

# Patterns that indicate fatal crashes, mixin collisions, or registry/worldgen load failures.
# Shared with testing/bc250/lib.sh conventions.
FATAL_RE='MixinApplyError|MixinTransformerError|InvalidMixinException|InjectionError|Critical injection failure|ClassMetadataNotFoundException|Failed to load registries|Failed to start the minecraft server|This crash report has been saved to|Encountered an unexpected exception|Exception in server tick loop|net\.minecraft\.ReportedException'

write_report() {
  local server_ok="$1" client_ok="$2" world_loaded="$3" reason="$4" duration="$5"
  python3 - "$REPORT_PATH" "$COMMIT_SHA" "$server_ok" "$client_ok" "$world_loaded" "$reason" "$duration" <<'PY'
import json, sys
path, sha, s_ok, c_ok, w_ok, reason, dur = sys.argv[1:]
data = {
    "sha": sha,
    "server_ok": s_ok == "1",
    "client_ok": c_ok == "1",
    "world_loaded": w_ok == "1",
    "ok": (s_ok == "1" and c_ok == "1" and w_ok == "1"),
    "reason": reason,
    "duration_sec": int(dur),
}
with open(path, "w", encoding="utf-8") as f:
    json.dump(data, f, indent=2)
print(json.dumps(data))
PY
}

post_status() {
  local state="$1" desc="$2"
  if [ "$PUBLISH_STATUS" -ne 1 ]; then
    return 0
  fi
  if ! command -v gh >/dev/null 2>&1; then
    echo "WARN: gh CLI not found; cannot publish GitHub status" >&2
    return 1
  fi
  gh api -X POST "repos/${GH_REPO}/statuses/${COMMIT_SHA}" \
    -f state="$state" \
    -f context="$STATUS_CONTEXT" \
    -f description="$desc" >/dev/null
  echo "Posted GitHub status: ${GH_REPO}@${COMMIT_SHA} ${STATUS_CONTEXT}=${state} (${desc})"
}

START_TS="$(date +%s)"
SERVER_OK=0
CLIENT_OK=0
WORLD_LOADED=0
FAIL_REASON=""

fail_gate() {
  FAIL_REASON="$1"
  local dur=$(( $(date +%s) - START_TS ))
  echo "::error::Release boot gate FAILED: $FAIL_REASON" >&2
  write_report "$SERVER_OK" "$CLIENT_OK" "$WORLD_LOADED" "$FAIL_REASON" "$dur" || true
  post_status "failure" "${FAIL_REASON:0:140}" || true
  exit 1
}

if [ -z "$JAVA_BIN" ] || [ ! -x "$JAVA_BIN" ]; then
  fail_gate "Java binary not found (set --java or AUTIS_JAVA_BIN)"
fi

if [ -z "$SERVER_DIR" ]; then
  if [ -z "$SERVER_ZIP" ] || [ ! -f "$SERVER_ZIP" ]; then
    fail_gate "Server input missing (provide --server-zip or --server-dir)"
  fi
  SERVER_DIR="$WORK_DIR/server"
  mkdir -p "$SERVER_DIR"
  echo "[gate] Extracting server zip: $SERVER_ZIP -> $SERVER_DIR"
  unzip -q "$SERVER_ZIP" -d "$SERVER_DIR"
  if [ -d "$SERVER_DIR/overrides" ] && [ ! -d "$SERVER_DIR/mods" ]; then
    cp -a "$SERVER_DIR/overrides/." "$SERVER_DIR/"
  fi
fi

if [ -z "$CLIENT_DIR" ]; then
  if [ -z "$CLIENT_ZIP" ] || [ ! -f "$CLIENT_ZIP" ]; then
    fail_gate "Client input missing (provide --client-zip or --client-dir)"
  fi
  CLIENT_DIR="$WORK_DIR/client"
  mkdir -p "$CLIENT_DIR"
  echo "[gate] Extracting client zip: $CLIENT_ZIP -> $CLIENT_DIR"
  unzip -q "$CLIENT_ZIP" -d "$CLIENT_DIR"
fi

# ---------------------------------------------------------------------------
# Phase 1: Dedicated Server boot + fresh world load
# ---------------------------------------------------------------------------
echo "[gate] Phase 1: Dedicated server boot & world load (port=$SERVER_PORT, world=$WORLD_NAME)"
rm -rf "$SERVER_DIR/$WORLD_NAME" "$SERVER_DIR/logs/latest.log" "$SERVER_DIR/crash-reports"
mkdir -p "$SERVER_DIR/logs"
printf 'eula=true\n' > "$SERVER_DIR/eula.txt"
cat > "$SERVER_DIR/server.properties" <<EOF
server-port=${SERVER_PORT}
level-name=${WORLD_NAME}
online-mode=false
enable-rcon=false
spawn-protection=0
motd=Autisnautics Release Boot Gate
EOF

SERVER_UNIX_ARGS="$(find "$SERVER_DIR" -maxdepth 6 -name 'unix_args.txt' -path '*/neoforge/*' | head -n 1 || true)"
if [ -z "$SERVER_UNIX_ARGS" ]; then
  fail_gate "Could not find NeoForge unix_args.txt under $SERVER_DIR"
fi

SERVER_CONSOLE_LOG="$WORK_DIR/server-console.log"
SERVER_FIFO="$WORK_DIR/server.stdin"
rm -f "$SERVER_FIFO"
mkfifo "$SERVER_FIFO"

(
  cd "$SERVER_DIR"
  exec "$JAVA_BIN" -Xmx"$SERVER_XMX" -Xms1024M "@$SERVER_UNIX_ARGS" nogui < "$SERVER_FIFO" > "$SERVER_CONSOLE_LOG" 2>&1
) &
SERVER_PID=$!
exec 3>"$SERVER_FIFO"

S_DEADLINE=$(( $(date +%s) + SERVER_TIMEOUT ))
SERVER_READY=0
while [ "$(date +%s)" -lt "$S_DEADLINE" ]; do
  if ! kill -0 "$SERVER_PID" 2>/dev/null; then
    break
  fi
  if [ -d "$SERVER_DIR/crash-reports" ] && [ -n "$(ls -A "$SERVER_DIR/crash-reports" 2>/dev/null)" ]; then
    echo "--- server crash report ---" >&2
    head -n 60 "$SERVER_DIR"/crash-reports/* >&2 || true
    exec 3>&- || true
    fail_gate "Dedicated server produced a crash report"
  fi
  if [ -f "$SERVER_DIR/logs/latest.log" ]; then
    if grep -Eq "$FATAL_RE" "$SERVER_DIR/logs/latest.log"; then
      echo "--- server fatal log lines ---" >&2
      grep -En "$FATAL_RE" "$SERVER_DIR/logs/latest.log" | head -n 25 >&2 || true
      exec 3>&- || true
      fail_gate "Dedicated server logged a fatal/mixin/registry error"
    fi
    if grep -Eq 'Done \([0-9.]+s\)! For help, type "help"' "$SERVER_DIR/logs/latest.log"; then
      SERVER_READY=1
      break
    fi
  fi
  sleep 2
done

if [ "$SERVER_READY" -ne 1 ]; then
  echo "--- tail server console ---" >&2
  tail -n 60 "$SERVER_CONSOLE_LOG" >&2 || true
  exec 3>&- || true
  fail_gate "Dedicated server did not reach Done within ${SERVER_TIMEOUT}s"
fi

echo "[gate] Dedicated server ready; requesting clean save & stop"
printf 'save-all\nstop\n' >&3 || true
exec 3>&- || true
wait "$SERVER_PID" || true
SERVER_PID=""

if [ ! -f "$SERVER_DIR/$WORLD_NAME/level.dat" ]; then
  fail_gate "Dedicated server stopped without creating $WORLD_NAME/level.dat"
fi
SERVER_OK=1
echo "[gate] Phase 1 PASS: Dedicated server booted and created $WORLD_NAME/level.dat"

# ---------------------------------------------------------------------------
# Phase 2: Client boot + world load (catches client-only mixin collisions)
# ---------------------------------------------------------------------------
if [ -z "$PMC_BIN" ] || [ ! -x "$PMC_BIN" ]; then
  fail_gate "portablemc binary not found (set --pmc-bin or AUTIS_PMC_BIN)"
fi
if [ -z "$LOADER_VERSION" ]; then
  fail_gate "NeoForge loader version unknown (set --loader-version or ensure pakku-lock.json exists)"
fi

echo "[gate] Phase 2: Client boot & world load (neoforge::$LOADER_VERSION, world=$WORLD_NAME)"
mkdir -p "$CLIENT_DIR/saves" "$CLIENT_DIR/logs"
rm -rf "$CLIENT_DIR/saves/$WORLD_NAME" "$CLIENT_DIR/logs/latest.log" "$CLIENT_DIR/crash-reports"
cp -a "$SERVER_DIR/$WORLD_NAME" "$CLIENT_DIR/saves/$WORLD_NAME"

# Ensure offline test-friendly client launch without blocking warnings
if [ -f "$CLIENT_DIR/config/neoforge-client.toml" ]; then
  sed -i -E 's/^([[:space:]]*showLoadWarnings[[:space:]]*=[[:space:]]*)true/\1false/' "$CLIENT_DIR/config/neoforge-client.toml" || true
fi

DISPLAY_WRAPPER=()
if [ -z "${DISPLAY:-}" ] && [ -z "${WAYLAND_DISPLAY:-}" ]; then
  if command -v xvfb-run >/dev/null 2>&1; then
    DISPLAY_WRAPPER=(xvfb-run -a -s "-screen 0 1280x720x24")
  elif [ -S "/run/user/$(id -u)/wayland-0" ]; then
    export XDG_RUNTIME_DIR="/run/user/$(id -u)"
    export WAYLAND_DISPLAY="wayland-0"
  else
    fail_gate "No DISPLAY/WAYLAND_DISPLAY, no wayland-0 socket, and xvfb-run is not installed"
  fi
fi

CLIENT_CONSOLE_LOG="$WORK_DIR/client-console.log"
mkdir -p "$PMC_DIR"

"${DISPLAY_WRAPPER[@]}" "$PMC_BIN" --main-dir "$PMC_DIR" start \
  --mc-dir "$CLIENT_DIR" \
  --jvm "$JAVA_BIN" \
  --jvm-arg="-Xmx${CLIENT_XMX}M,-Dfml.earlyprogresswindow=false" \
  --username "ReleaseGateBot" \
  --join-world "$WORLD_NAME" \
  "neoforge::${LOADER_VERSION}" \
  > "$CLIENT_CONSOLE_LOG" 2>&1 &
CLIENT_PID=$!

C_DEADLINE=$(( $(date +%s) + CLIENT_TIMEOUT ))
while [ "$(date +%s)" -lt "$C_DEADLINE" ]; do
  if ! kill -0 "$CLIENT_PID" 2>/dev/null; then
    break
  fi
  if [ -d "$CLIENT_DIR/crash-reports" ] && [ -n "$(ls -A "$CLIENT_DIR/crash-reports" 2>/dev/null)" ]; then
    echo "--- client crash report ---" >&2
    head -n 60 "$CLIENT_DIR"/crash-reports/* >&2 || true
    fail_gate "Client produced a crash report"
  fi
  if [ -f "$CLIENT_DIR/logs/latest.log" ]; then
    if grep -Eq "$FATAL_RE" "$CLIENT_DIR/logs/latest.log"; then
      echo "--- client fatal log lines ---" >&2
      grep -En "$FATAL_RE" "$CLIENT_DIR/logs/latest.log" | head -n 25 >&2 || true
      fail_gate "Client logged a fatal/mixin/registry error"
    fi
    if grep -Eq 'ReleaseGateBot.*joined the game|Changing view distance to|Loaded [0-9]+ advancements|Started IntegratedServer' "$CLIENT_DIR/logs/latest.log"; then
      WORLD_LOADED=1
      CLIENT_OK=1
      break
    fi
  fi
  sleep 2
done

if [ "$CLIENT_OK" -ne 1 ] || [ "$WORLD_LOADED" -ne 1 ]; then
  echo "--- tail client console ---" >&2
  tail -n 60 "$CLIENT_CONSOLE_LOG" >&2 || true
  fail_gate "Client did not load into world $WORLD_NAME within ${CLIENT_TIMEOUT}s"
fi

kill -TERM "$CLIENT_PID" 2>/dev/null || true
wait "$CLIENT_PID" 2>/dev/null || true
CLIENT_PID=""

DUR=$(( $(date +%s) - START_TS ))
echo "[gate] Phase 2 PASS: Client booted and loaded into $WORLD_NAME (${DUR}s total)"
write_report 1 1 1 "ok" "$DUR"
post_status "success" "Server and client booted and loaded into ${WORLD_NAME} (${DUR}s)"
