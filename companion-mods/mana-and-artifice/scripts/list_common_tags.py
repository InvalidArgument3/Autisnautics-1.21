"""List NeoForge 1.21.1 item/block common tags matching a keyword, to map 1.20.1 Forge tag names."""
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JAR = ROOT / "neoforge" / "build" / "moddev" / "artifacts" / "neoforge-21.1.265.jar"


def main():
    keywords = sys.argv[1:] or ["stone", "sand", "glass", "obsidian", "string", "netherrack"]
    with zipfile.ZipFile(JAR) as z:
        names = [n for n in z.namelist() if n.startswith(("data/c/tags/item/", "data/c/tags/block/"))]
    for kw in keywords:
        hits = sorted({n.split("/tags/")[1].split("/", 1)[1][:-5] for n in names if kw in n})
        print(f"{kw}: " + ", ".join(hits[:12]))


if __name__ == "__main__":
    main()
