"""Batch 17 of 1.21.1 ports:
1. MnaRegistry<Item> itemRegistry = BuiltInRegistries.ITEM -> Registry<Item> + .get(...)
2. LootDrop.java: new ItemStack(item, 1, tag) -> ItemHelper.stack(item, 1, tag)
3. .getEnchantmentLevel(Enchantments.X) -> .getEnchantmentLevel(Enchants.holder(Enchantments.X))
   + 1.21.1 Enchantments renames (BLOCK_FORTUNE->FORTUNE, BLOCK_EFFICIENCY->EFFICIENCY, FLAMING_ARROWS->FLAME, POWER_ARROWS->POWER, FISHING_SPEED->LURE)
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"

ENCH_RENAMES = {
    "BLOCK_FORTUNE": "FORTUNE",
    "BLOCK_EFFICIENCY": "EFFICIENCY",
    "FLAMING_ARROWS": "FLAME",
    "POWER_ARROWS": "POWER",
    "FISHING_SPEED": "LURE",
}


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if "MnaRegistry<Item>" in text:
            text = text.replace("MnaRegistry<Item> itemRegistry = BuiltInRegistries.ITEM;", "net.minecraft.core.Registry<Item> itemRegistry = BuiltInRegistries.ITEM;")
            text = text.replace("itemRegistry.getValue(", "itemRegistry.get(")

        if f.name == "LootDrop.java":
            text = text.replace("new ItemStack(item, 1, tag)", "com.mna.port.ItemHelper.stack(item, 1, tag)")

        if "Enchantments." in text:
            for old, new in ENCH_RENAMES.items():
                text = re.sub(rf"\bEnchantments\.{old}\b", f"Enchantments.{new}", text)
            text = re.sub(
                r"\.getEnchantmentLevel\(\s*(Enchantments\.\w+)\s*\)",
                r".getEnchantmentLevel(com.mna.port.Enchants.holder(\1))",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
