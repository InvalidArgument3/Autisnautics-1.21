"""Map the remaining 1.20.1 Forge common-tag names onto NeoForge 1.21.1's `c:` names.

Forge 1.20.1 used singular material tags (`forge:stone`, `forge:glass`, `forge:string`, ...); NeoForge
1.21.1 renamed most to plural / `_blocks` forms, and a tag that resolves to nothing makes the whole
enclosing tag fail to load.
"""
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "neoforge" / "src" / "main" / "resources" / "data"
JAR = ROOT / "neoforge" / "build" / "moddev" / "artifacts" / "neoforge-21.1.265.jar"

REMAP = {
    "stone": "stones",
    "cobblestone/normal": "cobblestones/normal",
    "cobblestone/mossy": "cobblestones/mossy",
    "glass": "glass_blocks",
    "glass_panes": "glass_panes",
    "obsidian": "obsidians",
    "sand": "sands",
    "sandstone": "sandstone/blocks",
    "netherrack": "netherracks",
    "string": "strings",
    "end_stones": "end_stones",
    "gems/amethyst": "gems/amethyst",
}

REF = re.compile(r'"#?c:([\w/._-]+)"')


def known_tags():
    with zipfile.ZipFile(JAR) as z:
        return {n.split("/tags/")[1].split("/", 1)[1][:-5]
                for n in z.namelist()
                if n.startswith(("data/c/tags/item/", "data/c/tags/block/", "data/c/tags/worldgen/biome/"))}


def main():
    known = known_tags()
    changed = 0
    unresolved = set()
    for f in DATA.rglob("*.json"):
        text = f.read_text(encoding="utf-8")
        new = text
        for m in set(REF.findall(text)):
            if m in known:
                continue
            target = REMAP.get(m)
            if target and target in known:
                new = new.replace(f'"#c:{m}"', f'"#c:{target}"').replace(f'"c:{m}"', f'"c:{target}"')
            else:
                unresolved.add(m)
        if new != text:
            f.write_text(new, encoding="utf-8")
            changed += 1
    print(f"{changed} files remapped")
    if unresolved:
        print("unresolved: " + ", ".join(sorted(unresolved)))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
