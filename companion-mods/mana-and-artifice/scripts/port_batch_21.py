"""Batch 21 of 1.21.1 ports:
1. Minecraft#getFrameTime() -> getTimer().getGameTimeDeltaPartialTick(true)
2. ObjectSelectionList 6-arg super(mc, w, h, y0, y1, ih) -> 5-arg super(mc, w, h, y0, ih) + drop setRenderSelection(false)
3. EntityRenderer#renderNameTag(..., int packedLight, float partialTick)
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if ".getFrameTime()" in text:
            text = text.replace(".getFrameTime()", ".getTimer().getGameTimeDeltaPartialTick(true)")

        if "setRenderSelection(" in text:
            text = re.sub(r"\s*this\.setRenderSelection\([^)]+\);\s*\n", "\n", text)
            text = re.sub(
                r"super\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*[^,]+?\s*,\s*([^)]+?)\s*\);",
                r"super(\1, \2, \3, \4, \5);",
                text,
            )

        if "renderNameTag(" in text:
            text = re.sub(
                r"protected void renderNameTag\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*(int \w+)\s*\)",
                r"protected void renderNameTag(\1, \2, \3, \4, \5, float partialTick)",
                text,
            )
            text = re.sub(
                r"super\.renderNameTag\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,)]+?)\s*\);",
                r"super.renderNameTag(\1, \2, \3, \4, \5, partialTick);",
                text,
            )
            if f.name in ("RitualRenderer.java", "DisplayReagentsRenderer.java"):
                text = re.sub(
                    r"this\.renderNameTag\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,)]+?)\s*\);",
                    r"this.renderNameTag(\1, \2, \3, \4, \5, partialTicks);",
                    text,
                )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
