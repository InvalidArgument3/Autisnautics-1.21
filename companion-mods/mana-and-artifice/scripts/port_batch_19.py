"""Batch 19 of 1.21.1 ports:
1. isAddedToWorld -> isAddedToLevel
2. NeoForgeMod.WATER_TYPE / LAVA_TYPE -> .value() when not already .value()
3. .getEffect().isBeneficial() -> .getEffect().value().isBeneficial()
4. Remove unused net.neoforged.neoforge.common.capabilities.* imports
5. ContainerMagiciansWorkbench RecipeBookMenu<CraftingInput, CraftingRecipe>
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if "isAddedToWorld" in text:
            text = re.sub(r"\bisAddedToWorld\b", "isAddedToLevel", text)

        if "NeoForgeMod." in text:
            text = re.sub(r"\b(NeoForgeMod\.(?:WATER|LAVA)_TYPE)\b(?!\s*\.\s*value\(\))", r"\1.value()", text)

        if ".getEffect().isBeneficial()" in text:
            text = text.replace(".getEffect().isBeneficial()", ".getEffect().value().isBeneficial()")

        if "net.neoforged.neoforge.common.capabilities." in text:
            body = re.sub(r"^import\s+net\.neoforged\.neoforge\.common\.capabilities\.\w+;\s*\n", "", text, flags=re.MULTILINE)
            if "ForgeCapabilities" not in body and not re.search(r"\bCapability<", body):
                text = body

        if f.name == "ContainerMagiciansWorkbench.java":
            text = text.replace(
                "extends RecipeBookMenu<CraftingContainer>",
                "extends RecipeBookMenu<net.minecraft.world.item.crafting.CraftingInput, CraftingRecipe>",
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
