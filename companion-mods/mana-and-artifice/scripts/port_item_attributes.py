"""Port Item attribute modifiers to 1.21.1 ItemAttributeModifiers."""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"

STATIC_ATTR_FILES = [
    "MnADebugStick.java",
    "AstroBlade.java",
    "RunicMalus.java",
    "HellfireTrident.java",
    "MagicStaff.java",
    "ConstructPartBladeArmRight.java",
    "ConstructPartBladeArmLeft.java",
    "ConstructPartAxeArmRight.java",
    "ConstructPartAxeArmLeft.java",
    "ConstructPartHammerArmRight.java",
    "ConstructPartHammerArmLeft.java",
    "ConstructPartGrabberArmRight.java",
    "ConstructPartGrabberArmLeft.java",
]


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
        if f.name not in STATIC_ATTR_FILES:
            continue
        text = f.read_text(encoding="utf-8")
        orig = text

        text = text.replace("Multimap<Attribute, AttributeModifier>", "ItemAttributeModifiers")
        text = text.replace("Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();", "ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();")
        text = text.replace("BASE_ATTACK_DAMAGE_UUID", "BASE_ATTACK_DAMAGE_ID")
        text = text.replace("BASE_ATTACK_SPEED_UUID", "BASE_ATTACK_SPEED_ID")

        # builder.put(attr, new AttributeModifier(id, "name", val, op));
        text = re.sub(
            r"builder\.put\(\s*([^,]+?)\s*,\s*new AttributeModifier\(\s*([^,]+?)\s*,\s*\"[^\"]*\"\s*,\s*([^,]+?)\s*,\s*([^)]+?)\s*\)\s*\);",
            r"builder.add(\1, new AttributeModifier(\2, \3, \4), EquipmentSlotGroup.MAINHAND);",
            text,
        )

        # getDefaultAttributeModifiers(EquipmentSlot x) { return x == EquipmentSlot.MAINHAND ? this.Y : super.getDefaultAttributeModifiers(x); }
        text = re.sub(
            r"public\s+ItemAttributeModifiers\s+getDefaultAttributeModifiers\(\s*EquipmentSlot\s+\w+\s*\)\s*\{\s*return\s+\w+\s*==\s*EquipmentSlot\.MAINHAND\s*\?\s*(this\.\w+)\s*:\s*super\.getDefaultAttributeModifiers\(\w+\);\s*\}",
            r"public ItemAttributeModifiers getDefaultAttributeModifiers() {\n        return \1;\n    }",
            text,
        )
        # MagicStaff: getAttributeModifiers(EquipmentSlot slot, ItemStack stack)
        text = re.sub(
            r"public\s+ItemAttributeModifiers\s+getAttributeModifiers\(\s*EquipmentSlot\s+\w+\s*,\s*ItemStack\s+\w+\s*\)\s*\{\s*return\s+\w+\s*==\s*EquipmentSlot\.MAINHAND\s*\?\s*(this\.\w+)\s*:\s*super\.getAttributeModifiers\(\w+,\s*\w+\);\s*\}",
            r"public ItemAttributeModifiers getDefaultAttributeModifiers() {\n        return \1;\n    }",
            text,
        )
        # GrabberArm: lazy init inside getDefaultAttributeModifiers(EquipmentSlot slot)
        text = re.sub(
            r"public\s+ItemAttributeModifiers\s+getDefaultAttributeModifiers\(\s*EquipmentSlot\s+\w+\s*\)\s*\{",
            r"public ItemAttributeModifiers getDefaultAttributeModifiers() {",
            text,
        )
        text = re.sub(
            r"return\s+slot\s*==\s*EquipmentSlot\.MAINHAND\s*\?\s*this\.defaultModifiers\s*:\s*super\.getDefaultAttributeModifiers\(slot\);",
            r"return this.defaultModifiers;",
            text,
        )

        text = add_import(text, "net.minecraft.world.item.component.ItemAttributeModifiers")
        text = add_import(text, "net.minecraft.world.entity.EquipmentSlotGroup")

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
