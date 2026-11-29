"""Rewrite M&A's 1.20.1 Forge biome tags to the NeoForge 1.21.1 common (`c:`) namespace.

`#forge:is_swamp`, `#forge:is_plateau`, ... became `#c:is_swamp`, ... in NeoForge 1.21.1; without the
rename the mod's worldgen biome tags fail to load
("Couldn't load tag mna:wellspring_earth ... #forge:is_swamp").
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "neoforge" / "src" / "main" / "resources" / "data"

TAG = re.compile(r'"#forge:([\w/._-]+)"')


def main():
    files = 0
    refs = 0
    for f in DATA.rglob("*.json"):
        text = f.read_text(encoding="utf-8")
        new, n = TAG.subn(lambda m: f'"#c:{m.group(1)}"', text)
        if n:
            f.write_text(new, encoding="utf-8")
            files += 1
            refs += n
    print(f"{refs} forge: biome tag references rewritten to c: in {files} files")


if __name__ == "__main__":
    main()
