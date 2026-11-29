"""Batch 18 of 1.21.1 ports:
1. Remove super.renderBg(...) in AbstractContainerScreen subclasses
2. mouseScrolled(x, y, delta) -> mouseScrolled(x, y, scrollX, delta)
3. PigDragon AttributeModifier ResourceLocation
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in (SRC / "com" / "mna" / "gui").rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        text = re.sub(r"\s*super\.renderBg\([^;]+\);\s*\n", "\n", text)

        if "mouseScrolled(" in text:
            text = re.sub(
                r"public boolean mouseScrolled\(\s*double\s+(\w+)\s*,\s*double\s+(\w+)\s*,\s*double\s+(\w+)\s*\)",
                r"public boolean mouseScrolled(double \1, double \2, double scrollX, double \3)",
                text,
            )
            text = re.sub(
                r"super\.mouseScrolled\(\s*(\w+)\s*,\s*(\w+)\s*,\s*(\w+)\s*\)",
                r"super.mouseScrolled(\1, \2, scrollX, \3)",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1

    pig = SRC / "com" / "mna" / "entities" / "boss" / "PigDragon.java"
    if pig.exists():
        t = pig.read_text(encoding="utf-8")
        nt = t.replace(
            'UUID.fromString("22b8d8eb-16a3-4ee3-80b7-73b19b8e9006"), "dive bonus", 1.0, Operation.ADD_VALUE',
            'net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mna", "dive_bonus"), 1.0, Operation.ADD_VALUE',
        )
        if nt != t:
            pig.write_text(nt, encoding="utf-8")
            changed += 1

    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
