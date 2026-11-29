"""Batch 2 of 1.21.1 ports:
1. IEntityExtension#onRemovedFromWorld -> onRemovedFromLevel
2. ItemHelper.hurtAndBreak(stack, amt, entity, p -> p.broadcastBreakEvent(slot/hand)) -> stack.hurtAndBreak(...)
3. Missing `import net.minecraft.world.item.Item;` when `Item.TooltipContext` / `Item.Properties` is used
4. Ambiguous `new ClipContext(..., null)` -> `(Entity) null`
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def add_import(text: str, imp: str) -> str:
    if f"import {imp};" in text:
        return text
    m = re.search(r"^(package [^;]+;\s*\n)", text, re.MULTILINE)
    if m:
        return text[:m.end()] + f"\nimport {imp};\n" + text[m.end():]
    return text


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        # 1. onRemovedFromWorld -> onRemovedFromLevel
        text = re.sub(r"\bonRemovedFromWorld\b", "onRemovedFromLevel", text)

        # 2. ItemHelper.hurtAndBreak(..., x -> x.broadcastBreakEvent(EquipmentSlot.X))
        text = re.sub(
            r"ItemHelper\.hurtAndBreak\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*\w+\s*->\s*\w+\.broadcastBreakEvent\(\s*(EquipmentSlot\.\w+)\s*\)\s*\)",
            r"\1.hurtAndBreak(\2, \3, \4)",
            text,
        )
        # ItemHelper.hurtAndBreak(..., x -> x.broadcastBreakEvent(handExpr))
        text = re.sub(
            r"ItemHelper\.hurtAndBreak\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*\w+\s*->\s*\w+\.broadcastBreakEvent\(\s*([^)]+?)\s*\)\s*\)",
            r"\1.hurtAndBreak(\2, \3, net.minecraft.world.entity.LivingEntity.getSlotForHand(\4))",
            text,
        )

        # 3. Missing import net.minecraft.world.item.Item;
        if re.search(r"\bItem\.(TooltipContext|Properties)\b", text) and not re.search(
            r"^import\s+net\.minecraft\.world\.item\.Item;", text, re.MULTILINE
        ):
            # Don't import if class itself is named Item or package has Item
            if not re.search(r"\bclass\s+Item\b", text):
                text = add_import(text, "net.minecraft.world.item.Item")

        # 4. Ambiguous ClipContext(..., null)
        if "new ClipContext(" in text:
            text = re.sub(
                r"(new ClipContext\([^;{}]+,\s*)null(\s*\))",
                r"\1(net.minecraft.world.entity.Entity) null\2",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
