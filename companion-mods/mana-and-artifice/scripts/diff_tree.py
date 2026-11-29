"""Diff two source trees, printing the first N changed files and a total count.

Usage: py scripts/diff_tree.py <before-dir> <after-dir> [--show N]
"""
import difflib
import sys
from pathlib import Path


def main():
    before = Path(sys.argv[1])
    after = Path(sys.argv[2])
    show = int(sys.argv[sys.argv.index("--show") + 1]) if "--show" in sys.argv else 3
    n = 0
    for f in sorted(after.rglob("*.java")):
        rel = f.relative_to(after)
        old_path = before / rel
        old = old_path.read_text(encoding="utf-8") if old_path.exists() else ""
        new = f.read_text(encoding="utf-8")
        if new != old:
            n += 1
            if n <= show:
                print(f"=== {rel}")
                for line in list(difflib.unified_diff(old.splitlines(), new.splitlines(), lineterm="", n=0))[:16]:
                    print(line)
    print(f"changed files: {n}")


if __name__ == "__main__":
    main()
