#!/usr/bin/env bash
# Send a JSON command to KubeJS dev_bridge (server or client).
# Usage: ./testing/bridge.sh [--mc-dir PATH] <server|client> '{"cmd":"ping"}' [timeout_sec]
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MC_ROOT="${AUTIS_MC_DIR:-$(dirname "$SCRIPT_DIR")}"

if [[ "${1:-}" == "--mc-dir" ]]; then
  MC_ROOT="${2:?missing path after --mc-dir}"
  shift 2
fi

TARGET="${1:?usage: bridge.sh [--mc-dir PATH] <server|client> <json> [timeout_sec]}"
PAYLOAD="${2:?usage: bridge.sh [--mc-dir PATH] <server|client> <json> [timeout_sec]}"
TIMEOUT="${3:-30}"
if [[ "$TARGET" != "server" && "$TARGET" != "client" ]]; then
  echo "target must be server or client" >&2; exit 2
fi
BRIDGE_DIR="$MC_ROOT/testing/bridge"
mkdir -p "$BRIDGE_DIR"
exec python3 - "$BRIDGE_DIR" "$TARGET" "$PAYLOAD" "$TIMEOUT" <<'PY'
import json, os, sys, time, uuid

bridge_dir, target, payload, timeout = sys.argv[1], sys.argv[2], sys.argv[3], float(sys.argv[4])
req_path = os.path.join(bridge_dir, f"{target}_req.json")
res_path = os.path.join(bridge_dir, f"{target}_res.json")

obj = json.loads(payload)
req_id = uuid.uuid4().hex
obj["id"] = req_id

tmp_path = req_path + ".tmp"
with open(tmp_path, "w", encoding="utf-8") as f:
    json.dump(obj, f, separators=(",", ":"))
os.replace(tmp_path, req_path)

deadline = time.monotonic() + timeout
while time.monotonic() < deadline:
    if os.path.exists(res_path):
        try:
            with open(res_path, "r", encoding="utf-8") as f:
                text = f.read()
            if req_id in text:
                print(text.strip())
                sys.exit(0)
        except OSError:
            pass
    time.sleep(0.15)

print(f"Bridge timeout ({timeout:.0f}s) waiting for {target} response in {bridge_dir}", file=sys.stderr)
sys.exit(2)
PY
