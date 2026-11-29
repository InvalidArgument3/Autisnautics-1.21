"""Verify every `c:` biome tag the mod's datapack references actually exists in NeoForge 1.21.1.

Forge 1.20.1 had `#forge:is_peak`, `#forge:is_slope`, `#forge:is_coniferous`; NeoForge 1.21.1 names
them `c:is_mountain/peak`, `c:is_mountain/slope`, `c:is_tree/coniferous`. A tag that does not exist
makes the whole enclosing tag fail to load.
"""
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "neoforge" / "src" / "main" / "resources" / "data"
JAR = ROOT / "neoforge" / "build" / "moddev" / "artifacts" / "neoforge-21.1.265.jar"

REF = re.compile(r'"#?c:([\w/._-]+)"')

# 1.20.1 Forge -> 1.21.1 NeoForge common tag renames
REMAP = {
    "is_peak": "is_mountain/peak",
    "is_slope": "is_mountain/slope",
    "is_coniferous": "is_tree/coniferous",
    "is_deciduous": "is_tree/deciduous",
    "is_tree": "is_tree/deciduous",
}


def neoforge_tags():
    with zipfile.ZipFile(JAR) as z:
        return {n[len("data/c/tags/worldgen/biome/"):-5]
                for n in z.namelist() if n.startswith("data/c/tags/worldgen/biome/")}


def main():
    known = neoforge_tags()
    fixed_files = 0
    missing = set()
    for f in DATA.rglob("*.json"):
        text = f.read_text(encoding="utf-8")
        new = text
        for m in set(REF.findall(text)):
            if m in known:
                continue
            target = REMAP.get(m)
            if target:
                new = new.replace(f'"c:{m}"', f'"c:{target}"').replace(f'"#c:{m}"', f'"#c:{target}"')
            else:
                missing.add(m)
        if new != text:
            f.write_text(new, encoding="utf-8")
            fixed_files += 1
    print(f"{fixed_files} files remapped")
    if missing:
        print("still unknown c: tags: " + ", ".join(sorted(missing)))


if __name__ == "__main__":
    main()
