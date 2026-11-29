"""Sync the port's shim sources both ways without losing the newer side.

`shim/` is a backup of `com/mna/port`, but several helpers were only ever written into the tree.
Run this before any rebuild: it copies files the tree does not have, and refreshes `shim/` from the
tree for files that exist in both.
"""
import filecmp
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SHIM = ROOT / "shim"
TREE = ROOT / "neoforge" / "src" / "main" / "java"


def main():
    added = refreshed = 0
    for src in (SHIM / "com" / "mna" / "port").rglob("*.java"):
        rel = src.relative_to(SHIM)
        dst = TREE / rel
        if not dst.exists():
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, dst)
            added += 1
    for dst in (TREE / "com" / "mna" / "port").rglob("*.java"):
        rel = dst.relative_to(TREE)
        src = SHIM / rel
        if not src.exists() or not filecmp.cmp(src, dst, shallow=False):
            src.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(dst, src)
            refreshed += 1
    print(f"{added} shim files restored into the tree, {refreshed} shim files refreshed from the tree")


if __name__ == "__main__":
    main()
