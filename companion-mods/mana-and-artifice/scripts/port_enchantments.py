"""Generate M&A's enchantments as 1.21.1 datapack JSON.

In 1.20.1 every enchantment was a code-registered `Enchantment` subclass. 1.21.1 loads them from
`data/<ns>/enchantment/<id>.json`, so the port needs one file per id or the enchantment registry stays
empty (`Enchants.holder(..)` -> null -> NPE on the first player tick).

Sources of the metadata:
* id + class + rarity: `EnchantmentInit` (the `register("<id>", () -> new Cls(Rarity.X...))` calls)
* slots and supported items: the original `EnchantmentCategory` / `EquipmentSlot[]` in the decompiled
  upstream source (`src/com/mna/enchantments/**`)
* max level: the upstream `getMaxLevel()` overrides

M&A applies its enchantment behaviour from its own handlers, so `effects` is empty: the JSON only carries
the vanilla-facing metadata (description, applicability, weight, cost, level cap).
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
INIT = ROOT / "neoforge/src/main/java/com/mna/enchantments/framework/EnchantmentInit.java"
OUT = ROOT / "neoforge/src/main/resources/data/mna/enchantment"

# rarity -> (weight, min base cost, max base cost, anvil cost)
RARITY = {
    "COMMON": (10, 1, 21, 1),
    "UNCOMMON": (5, 11, 31, 2),
    "RARE": (2, 21, 41, 4),
    "EPIC": (1, 31, 51, 8),
    "VERY_RARE": (1, 31, 51, 8),
}

# class -> (supported_items tag, slots, max_level)
BY_CLASS = {
    "Aura": ("#minecraft:enchantable/armor", ["chest"], 1),
    "Bouncing": ("#minecraft:enchantable/foot_armor", ["feet"], 1),
    "Cloudstep": ("#minecraft:enchantable/foot_armor", ["feet"], 3),
    "TransitoryStep": ("#minecraft:enchantable/foot_armor", ["feet"], 1),
    "ExperienceToSouls": ("#minecraft:enchantable/armor", ["armor"], 3),
    "Gilded": ("#minecraft:enchantable/armor", ["armor"], 1),
    "Fireproof": ("#minecraft:enchantable/durability", ["any"], 1),
    "ManaRepair": ("#minecraft:enchantable/durability", ["any"], 1),
    "Returning": ("#minecraft:enchantable/durability", ["any"], 1),
    "Soulbound": ("#minecraft:enchantable/durability", ["any"], 1),
    "Beheading": ("#minecraft:enchantable/weapon", ["hand"], 5),
    "Bludgeoning": ("#minecraft:enchantable/weapon", ["hand"], 5),
    "DurationModifier": ("#minecraft:enchantable/weapon", ["hand"], 5),
    "RangeModifier": ("#minecraft:enchantable/weapon", ["hand"], 5),
    "SpeedModifier": ("#minecraft:enchantable/weapon", ["hand"], 5),
}

ENTRY = re.compile(r'EnchantmentHolder<\w+>\s+\w+\s*=\s*register\(\s*"([\w/.-]+)",\s*\(\)\s*->\s*new\s+(\w+)\((.*?)\)\s*\)\s*;', re.S)
RARITY_RE = re.compile(r"Rarity\.(\w+)")


def class_rarities():
    """Rarity hardcoded in the upstream subclass constructor (super(Rarity.X, ...))."""
    out = {}
    src = ROOT / "src" / "com" / "mna" / "enchantments"
    if not src.exists():
        return out
    for f in src.rglob("*.java"):
        m = re.search(r"super\(Rarity\.(\w+)", f.read_text(encoding="utf-8", errors="replace"))
        if m:
            out[f.stem] = m.group(1)
    return out


def main():
    text = INIT.read_text(encoding="utf-8")
    HARDCODED = class_rarities()
    OUT.mkdir(parents=True, exist_ok=True)
    made = []
    for m in ENTRY.finditer(text):
        ident, cls, args = m.group(1), m.group(2), m.group(3)
        rarity_match = RARITY_RE.search(args)
        rarity = rarity_match.group(1) if rarity_match else HARDCODED.get(cls, "COMMON")
        weight, min_base, max_base, anvil = RARITY.get(rarity, RARITY["COMMON"])
        supported, slots, max_level = BY_CLASS.get(cls, ("#minecraft:enchantable/durability", ["any"], 1))
        key = ident.replace("-", "_").replace("/", ".")
        data = {
            "description": {"translate": f"enchantment.mna.{key}"},
            "supported_items": supported,
            "weight": weight,
            "max_level": max_level,
            "min_cost": {"base": min_base, "per_level_above_first": 10},
            "max_cost": {"base": max_base, "per_level_above_first": 10},
            "anvil_cost": anvil,
            "slots": slots,
            "effects": {},
        }
        (OUT / f"{ident}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
        made.append((ident, cls, rarity))
    print(f"{len(made)} enchantment jsons written to {OUT.relative_to(ROOT)}")
    for ident, cls, rarity in made:
        print(f"  mna:{ident:<20} {cls:<18} {rarity}")


if __name__ == "__main__":
    main()
