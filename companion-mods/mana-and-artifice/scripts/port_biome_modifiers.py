"""Convert M&A's biome-modifier JSON to the NeoForge 1.21.1 codec shapes.

NeoForge's `neoforge:add_spawns` takes `spawners` as a **list** of SpawnerData, and
`neoforge:add_features` takes `features` as a **list** of ids; the 1.20.1 Forge files used single
objects / a bare string, which fails to parse:
  IllegalStateException: Failed to parse mna:neoforge/biome_modifier/barkling_spawning.json
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DIR = ROOT / "neoforge" / "src" / "main" / "resources" / "data" / "mna" / "neoforge" / "biome_modifier"


def main():
    fixed = 0
    for f in sorted(DIR.glob("*.json")):
        data = json.loads(f.read_text(encoding="utf-8"))
        changed = False
        spawners = data.get("spawners")
        if isinstance(spawners, dict):
            data["spawners"] = [spawners]
            changed = True
        features = data.get("features")
        if isinstance(features, str):
            data["features"] = [features]
            changed = True
        elif isinstance(features, dict):
            data["features"] = [features]
            changed = True
        if changed:
            f.write_text(json.dumps(data, indent="\t") + "\n", encoding="utf-8")
            fixed += 1
    print(f"{fixed} biome modifier files converted to list form")


if __name__ == "__main__":
    main()
