"""Inventory M&A's enchantments so the data-driven JSON can be generated.

1.21.1 enchantments are datapack JSON (`data/mna/enchantment/<id>.json`), but the port still builds them
as code instances behind `EnchantmentHolder`, so the enchantment registry is empty, `Enchants.holder(...)`
returns null and `EnchantmentInit.onPlayerTick` NPEs. This extracts, per enchantment: its registry id, the
class that implements it and the `Rarity` passed in the constructor (which becomes weight/costs).

Writes docs/enchantment-inventory.md.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
INIT = ROOT / "neoforge/src/main/java/com/mna/enchantments/framework/EnchantmentInit.java"
OUT = ROOT / "docs/enchantment-inventory.md"

ENTRY = re.compile(
    r'EnchantmentHolder<(\w+)>\s+(\w+)\s*=\s*register\(\s*"([\w/.-]+)",\s*\(\)\s*->\s*new\s+(\w+)\(\s*Rarity\.(\w+)',
    re.S)

RULES = {"COMMON": (10, 1, 21), "UNCOMMON": (5, 11, 31), "RARE": (2, 21, 41), "EPIC": (1, 31, 51),
         "VERY_RARE": (1, 31, 51)}


def main():
    text = INIT.read_text(encoding="utf-8")
    rows = []
    for m in ENTRY.finditer(text):
        holder_type, field, ident, cls, rarity = m.groups()
        weight, min_cost, max_cost = RULES.get(rarity, RULES["COMMON"])
        rows.append((ident, field, cls, rarity, weight, min_cost, max_cost))

    lines = ["# M&A enchantment inventory", "",
             "Extracted from `EnchantmentInit` by `scripts/enchantment_inventory.py`. In 1.20.1 these were",
             "code-registered `Enchantment` instances; 1.21.1 wants one JSON per id under",
             "`data/mna/enchantment/`, so this is the input for generating them.", "",
             "| id | field | class | rarity | weight | min_cost | max_cost |",
             "| --- | --- | --- | --- | --- | --- | --- |"]
    for ident, field, cls, rarity, weight, min_cost, max_cost in sorted(rows):
        lines.append(f"| `mna:{ident}` | {field} | {cls} | {rarity} | {weight} | {min_cost} | {max_cost} |")
    lines += ["", f"{len(rows)} enchantments.", "",
              "Still needed per entry: `supported_items` tag and `slots` (from the class's",
              "`EnchantmentCategory` in its constructor), `max_level`, and the `description` key",
              "(`enchantment.mna.<id with _>`), plus removing the code registration so the registry holds",
              "the datapack entries instead."]
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{len(rows)} enchantments written to {OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
