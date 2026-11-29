"""1:1 NeoForge 1.21.1 class/enum renames (word-boundary safe, idempotent)."""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"

REPLACEMENTS = [
    (re.compile(r"\bBus\.FORGE\b"), "Bus.GAME"),
    (re.compile(r"\bForgeSlider\b"), "ExtendedSlider"),
    (re.compile(r"\bToolAction\b"), "ItemAbility"),
    (re.compile(r"\bToolActions\b"), "ItemAbilities"),
    (re.compile(r"\bIForgeBlockEntity\b"), "IBlockEntityExtension"),
]


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text
        for pat, rep in REPLACEMENTS:
            text = pat.sub(rep, text)
        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
