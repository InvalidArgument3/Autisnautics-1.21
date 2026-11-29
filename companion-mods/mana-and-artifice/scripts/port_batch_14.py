"""Batch 14 of 1.21.1 ports:
GeckoLib 4.9.3 & MC 1.21.1 Model#renderToBuffer:
(float red, float green, float blue, float alpha) -> int colour
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if "float alpha" in text and ("actuallyRender" in text or "renderRecursively" in text or "renderCubesOfBone" in text or "renderToBuffer" in text):
            text = re.sub(
                r"float red\s*,\s*float green\s*,\s*float blue\s*,\s*float alpha",
                "int colour",
                text,
            )
            text = re.sub(
                r"\bred\s*,\s*green\s*,\s*blue\s*,\s*alpha\b",
                "colour",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
