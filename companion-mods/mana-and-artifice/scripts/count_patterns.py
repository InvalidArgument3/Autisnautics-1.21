"""Count files/occurrences of regex patterns in the port tree.

Usage: py scripts/count_patterns.py "PATTERN1" "PATTERN2" ...
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def main():
    pats = [(p, re.compile(p)) for p in sys.argv[1:]]
    files = list(SRC.rglob("*.java"))
    texts = [(f, f.read_text(encoding="utf-8", errors="replace")) for f in files]
    print(f"{len(files)} files")
    for raw, rx in pats:
        nf = sum(1 for _, t in texts if rx.search(t))
        no = sum(len(rx.findall(t)) for _, t in texts)
        print(f"{nf:>5} files {no:>6} hits  {raw}")


if __name__ == "__main__":
    main()
