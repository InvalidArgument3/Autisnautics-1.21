"""Verify every `c:` tag reference in the mod's datapack exists in NeoForge 1.21.1 (item, block, biome)."""
import re
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "neoforge" / "src" / "main" / "resources" / "data"
JAR = ROOT / "neoforge" / "build" / "moddev" / "artifacts" / "neoforge-21.1.265.jar"

REF = re.compile(r'"#?c:([\w/._-]+)"')


def tags(kind):
    with zipfile.ZipFile(JAR) as z:
        prefix = f"data/c/tags/{kind}/"
        return {n[len(prefix):-5] for n in z.namelist() if n.startswith(prefix)}


def main():
    known = set()
    for kind in ("item", "block", "worldgen/biome"):
        known |= tags(kind)

    unknown = {}
    for f in DATA.rglob("*.json"):
        for m in REF.findall(f.read_text(encoding="utf-8")):
            if m not in known:
                unknown.setdefault(m, f.name)
    if unknown:
        for name, where in sorted(unknown.items()):
            print(f"{name}  (first seen in {where})")
    print(f"\n{len(unknown)} unknown c: tag references")


if __name__ == "__main__":
    main()
