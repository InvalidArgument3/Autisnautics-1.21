"""Check every literal ResourceLocation for characters 1.21.1 rejects.

`ResourceLocation.parse` throws `ResourceLocationException: Non [a-z0-9/._-] character in path` for
upper-case or spaced ids, which only shows up when that code path runs (e.g. during RegisterEvent).
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"
VALID = re.compile(r"^[a-z0-9/._-]+$")

LITERALS = [
    re.compile(r'ResourceLocation\.(?:parse|tryParse)\("([^"]+)"\)'),
    re.compile(r'ResourceLocation\.fromNamespaceAndPath\("[^"]*",\s*"([^"]+)"\)'),
    re.compile(r'new ResourceLocation\("[^"]*",\s*"([^"]+)"\)'),
]


def main():
    bad = []
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        for rx in LITERALS:
            for m in rx.finditer(text):
                value = m.group(1).split(":")[-1]
                if not VALID.match(value):
                    bad.append((f.name, m.group(1)))
    for name, value in sorted(set(bad)):
        print(f"{name}: {value}")
    print(f"\n{len(set(bad))} invalid resource locations")


if __name__ == "__main__":
    main()
