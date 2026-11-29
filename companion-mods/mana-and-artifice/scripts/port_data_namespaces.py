"""Move the mod's datapack from the Forge namespaces to NeoForge 1.21.1's.

* `data/<mod>/forge/biome_modifier/*`            -> `data/<mod>/neoforge/biome_modifier/*`
* `"type": "forge:add_features"|"add_spawns"`    -> `"neoforge:..."`
* `data/forge/tags/**`                            -> `data/c/tags/**`
* tag references `forge:<name>` (id or "#forge:<name>") -> `c:<name>`, except the few NeoForge keeps
  under `neoforge:` (biome_modifier types handled above).
"""
import json
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "neoforge" / "src" / "main" / "resources" / "data"

RENAMES = [
    ("forge:add_features", "neoforge:add_features"),
    ("forge:add_spawns", "neoforge:add_spawns"),
    ("forge:remove_features", "neoforge:remove_features"),
    ("forge:remove_spawns", "neoforge:remove_spawns"),
]

TAG_VALUE = re.compile(r'"#?forge:([\w/._-]+)"')


def main():
    moved = 0
    # 1. biome-modifier directory
    for mod_dir in DATA.iterdir():
        if not mod_dir.is_dir():
            continue
        src = mod_dir / "forge"
        if src.exists():
            dst = mod_dir / "neoforge"
            dst.mkdir(exist_ok=True)
            for child in src.iterdir():
                shutil.move(str(child), str(dst / child.name))
            src.rmdir()
            moved += 1

    # 2. common tag namespace
    common = DATA / "forge"
    if common.exists():
        target = DATA / "c"
        if target.exists():
            for child in common.iterdir():
                shutil.move(str(child), str(target / child.name))
            common.rmdir()
        else:
            common.rename(target)
        moved += 1

    # 3. json contents
    touched = 0
    for f in DATA.rglob("*.json"):
        text = f.read_text(encoding="utf-8")
        new = text
        for old, replacement in RENAMES:
            new = new.replace(f'"{old}"', f'"{replacement}"')
        new = TAG_VALUE.sub(lambda m: f'"c:{m.group(1)}"' if m.group(0).startswith('"c:') is False else m.group(0), new)
        if new != text:
            f.write_text(new, encoding="utf-8")
            touched += 1
    print(f"{moved} directories renamed, {touched} files rewritten")


if __name__ == "__main__":
    main()
