#!/usr/bin/env bash
# Enable the inert superflat test-world datapack on a SUPERFLAT TEST SERVER ONLY.
#
# This copies "Autisnautics Flat Test" into config/paxi/datapacks and makes it the
# LAST entry of config/paxi/datapack_load_order.json so Paxi loads it last and its
# data/minecraft/dimension/overworld.json overrides ONLY the overworld generator.
set -euo pipefail

if [ "${1:-}" != "--yes" ]; then
  cat >&2 <<'EOF'

===============================================================================
  WARNING: SUPERFLAT TEST SERVER ONLY - DO NOT RUN ON LIVE
===============================================================================
  This script replaces the overworld generator with a flat plains world.

  Running it on the LIVE server (CT109) would flatten the shared overworld,
  because live auto-updates from main and this pack would then be loaded by
  Paxi. The live overworld must stay skylands.

  Re-run with an explicit flag to confirm this is the superflat test server:

      ./tools/superflat/enable-superflat.sh --yes
===============================================================================

EOF
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PACK_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"

if [ ! -d "$PACK_ROOT/config/paxi" ]; then
  echo "ERROR: $PACK_ROOT/config/paxi not found. Run this from inside the pack root (the directory that contains config/paxi)." >&2
  exit 1
fi

NAME="Autisnautics Flat Test"
SRC="$SCRIPT_DIR/$NAME"
DEST_DIR="$PACK_ROOT/config/paxi/datapacks"
DEST="$DEST_DIR/$NAME"
ORDER_FILE="$PACK_ROOT/config/paxi/datapack_load_order.json"

if [ ! -d "$SRC" ]; then
  echo "ERROR: source datapack not found at $SRC" >&2
  exit 1
fi

mkdir -p "$DEST_DIR"
rm -rf "$DEST"
cp -r "$SRC" "$DEST"
echo "Copied: $SRC"
echo "     -> $DEST"

DATAPACK_NAME="$NAME"
export ORDER_FILE DATAPACK_NAME

if command -v python3 >/dev/null 2>&1; then
  python3 - <<'PY'
import json, os

path = os.environ["ORDER_FILE"]
name = os.environ["DATAPACK_NAME"]

if os.path.exists(path):
    with open(path, "r", encoding="utf-8") as f:
        data = json.load(f)
else:
    data = {"loadOrder": []}

if not isinstance(data, dict):
    data = {"loadOrder": []}

order = data.get("loadOrder")
if not isinstance(order, list):
    order = []

order = [entry for entry in order if entry != name]
order.append(name)
data["loadOrder"] = order

with open(path, "w", encoding="utf-8") as f:
    json.dump(data, f, indent=2)
    f.write("\n")

print("Updated: " + path)
print("loadOrder: " + json.dumps(order))
PY
elif command -v node >/dev/null 2>&1; then
  node - <<'JS'
const fs = require("fs");
const path = process.env.ORDER_FILE;
const name = process.env.DATAPACK_NAME;

let data;
if (fs.existsSync(path)) {
  data = JSON.parse(fs.readFileSync(path, "utf8"));
} else {
  data = { loadOrder: [] };
}
if (typeof data !== "object" || data === null || Array.isArray(data)) {
  data = { loadOrder: [] };
}

let order = Array.isArray(data.loadOrder) ? data.loadOrder : [];
order = order.filter((entry) => entry !== name);
order.push(name);
data.loadOrder = order;

fs.writeFileSync(path, JSON.stringify(data, null, 2) + "\n");
console.log("Updated: " + path);
console.log("loadOrder: " + JSON.stringify(order));
JS
else
  echo "ERROR: need python3 or node to update $ORDER_FILE" >&2
  exit 1
fi

echo "Done. Restart the server so Paxi reloads the datapack."
