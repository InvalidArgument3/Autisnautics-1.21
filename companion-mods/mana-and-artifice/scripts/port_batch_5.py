"""Batch 5 of 1.21.1 ports:
1. IForgeShearable -> IShearable
2. ForgeEventFactory -> EventHooks
3. ForgeHooks -> CommonHooks
4. PotionUtils -> PotionContents / DataComponents.POTION_CONTENTS
5. DyeableLeatherItem -> DyedItemColor / DataComponents.DYED_COLOR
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

        # 1. IForgeShearable -> IShearable
        if "IForgeShearable" in text:
            text = re.sub(r"\bIForgeShearable\b", "IShearable", text)

        # 2. ForgeEventFactory -> EventHooks
        if "ForgeEventFactory" in text:
            text = text.replace("net.neoforged.neoforge.event.ForgeEventFactory", "net.neoforged.neoforge.event.EventHooks")
            text = re.sub(r"\bForgeEventFactory\b", "EventHooks", text)

        # 3. ForgeHooks -> CommonHooks
        if "ForgeHooks" in text:
            text = text.replace("net.neoforged.neoforge.common.ForgeHooks", "net.neoforged.neoforge.common.CommonHooks")
            text = re.sub(r"\bForgeHooks\b", "CommonHooks", text)

        # 4. PotionUtils -> PotionContents
        if "PotionUtils" in text:
            text = text.replace(
                "import net.minecraft.world.item.alchemy.PotionUtils;",
                "import net.minecraft.world.item.alchemy.PotionContents;\nimport net.minecraft.core.component.DataComponents;",
            )
            # PotionUtils.setPotion(new ItemStack(Items.POTION), X.get()) -> PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.wrapAsHolder(X.get()))
            text = re.sub(
                r"PotionUtils\.setPotion\(\s*new ItemStack\(\s*(Items\.\w+)\s*\)\s*,\s*(\w+_MANA_POTION\.get\(\))\s*\)",
                r"PotionContents.createItemStack(\1, BuiltInRegistries.POTION.wrapAsHolder(\2))",
                text,
            )
            # PotionUtils.setPotion(new ItemStack(Items.POTION / SPLASH_POTION), Potions.X)
            text = re.sub(
                r"PotionUtils\.setPotion\(\s*new ItemStack\(\s*(Items\.\w+)\s*\)\s*,\s*(Potions\.\w+)\s*\)",
                r"PotionContents.createItemStack(\1, \2)",
                text,
            )
            # stack = PotionUtils.setPotion(stack, Potions.WATER);
            text = re.sub(
                r"(\w+)\s*=\s*PotionUtils\.setPotion\(\s*\1\s*,\s*(Potions\.\w+)\s*\);",
                r"\1.set(DataComponents.POTION_CONTENTS, new PotionContents(\2));",
                text,
            )

        # 5. DyeableLeatherItem -> DyedItemColor
        if "DyeableLeatherItem" in text:
            text = re.sub(r"import net\.minecraft\.world\.item\.DyeableLeatherItem;\s*\n", "", text)
            text = re.sub(r",\s*DyeableLeatherItem\b", "", text)
            text = re.sub(r"\bimplements\s+DyeableLeatherItem\s*,", "implements ", text)
            text = re.sub(r"\s*\bimplements\s+DyeableLeatherItem\b", "", text)
            if f.name == "ItemClientInit.java":
                text = text.replace(
                    "((DyeableLeatherItem)stack.getItem()).getColor(stack)",
                    "net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, -1)",
                )
            elif f.name == "BookshelfTile.java":
                text = add_import(text, "net.minecraft.core.component.DataComponents")
                text = add_import(text, "net.minecraft.world.item.component.DyedItemColor")
                text = text.replace(
                    "if (color > -1 && item instanceof DyeableLeatherItem) {\r\n                    ((DyeableLeatherItem)item).setColor(this.displayItems[i], color);\r\n                }",
                    "if (color > -1) {\n                    this.displayItems[i].set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));\n                }",
                )
                text = text.replace(
                    "if (color > -1 && item instanceof DyeableLeatherItem) {\n                    ((DyeableLeatherItem)item).setColor(this.displayItems[i], color);\n                }",
                    "if (color > -1) {\n                    this.displayItems[i].set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));\n                }",
                )
                text = text.replace(
                    "ItemInit.SPELL_BOOK.get().setColor(this.displayItems[i], color > -1 ? color : this.resourceLocationToColor(items.get(i)));",
                    "this.displayItems[i].set(DataComponents.DYED_COLOR, new DyedItemColor(color > -1 ? color : this.resourceLocationToColor(items.get(i)), true));",
                )
                text = text.replace(
                    "int color = -1;\r\n            if (this.getItem(i).getItem() instanceof DyeableLeatherItem) {\r\n                color = ((DyeableLeatherItem)this.getItem(i).getItem()).getColor(this.getItem(i));\r\n            }",
                    "int color = DyedItemColor.getOrDefault(this.getItem(i), -1);",
                )
                text = text.replace(
                    "int color = -1;\n            if (this.getItem(i).getItem() instanceof DyeableLeatherItem) {\n                color = ((DyeableLeatherItem)this.getItem(i).getItem()).getColor(this.getItem(i));\n            }",
                    "int color = DyedItemColor.getOrDefault(this.getItem(i), -1);",
                )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
