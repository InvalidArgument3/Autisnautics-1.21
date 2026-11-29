"""Batch 8 of 1.21.1 ports:
1. onAddedToWorld() -> onAddedToLevel()
2. canChangeDimensions() -> canChangeDimensions(Level, Level)
3. ItemStack#getTooltipLines(player, flag) -> getTooltipLines(Item.TooltipContext.of(...), player, flag)
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        # 1. onAddedToWorld -> onAddedToLevel
        if "onAddedToWorld" in text:
            text = re.sub(r"\bonAddedToWorld\b", "onAddedToLevel", text)

        # 2. canChangeDimensions()
        if "canChangeDimensions()" in text:
            text = re.sub(
                r"public\s+boolean\s+canChangeDimensions\(\s*\)",
                "public boolean canChangeDimensions(net.minecraft.world.level.Level oldLevel, net.minecraft.world.level.Level newLevel)",
                text,
            )
            text = re.sub(
                r"([\w.()]+(?:\([^)]*\))?)\.canChangeDimensions\(\)",
                r"\1.canChangeDimensions(\1.level(), \1.level())",
                text,
            )

        # 3. getTooltipLines(player, flag) -> getTooltipLines(Item.TooltipContext, player, flag)
        if ".getTooltipLines(" in text:
            text = re.sub(
                r"\.getTooltipLines\(\s*null\s*,",
                ".getTooltipLines(net.minecraft.world.item.Item.TooltipContext.EMPTY, null,",
                text,
            )
            text = re.sub(
                r"\.getTooltipLines\(\s*(?!net\.minecraft\.world\.item\.Item\.TooltipContext)([^,]+?)\s*,\s*(Default\.|mc\.options)",
                r".getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(net.minecraft.client.Minecraft.getInstance().level), \1, \2",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
