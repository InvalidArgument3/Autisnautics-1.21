"""Spawn-data interface, recipe holders, the staff allow-list and the damage event split.

* Forge's IEntityAdditionalSpawnData is NeoForge's IEntityWithComplexSpawn (same two methods).
* RecipeManager#byKey returns RecipeHolder in 1.21.1, so unwrap with RecipeHolder::value.
* Enchantment allow-lists have to hold ResourceKeys now (enchantments are data-driven).
* LivingDamageEvent is abstract in 1.21.1; handlers take LivingDamageEvent.Pre.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

STAFF_OLD = "    protected ArrayList<Enchantment> getAllowedEnchantments() {"
STAFF_NEW = "    protected ArrayList<ResourceKey<Enchantment>> getAllowedEnchantments() {"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text

        text = text.replace("net.neoforged.neoforge.entity.IEntityAdditionalSpawnData",
                            "net.neoforged.neoforge.entity.IEntityWithComplexSpawn")
        text = text.replace("IEntityAdditionalSpawnData", "IEntityWithComplexSpawn")
        # these now really do implement the interface, so the overrides are back
        text = re.sub(r"(\n)(\s*)public void writeSpawnData\(FriendlyByteBuf (\w+)\)",
                      r"\1\2@Override\1\2public void writeSpawnData(FriendlyByteBuf \3)", text)
        text = re.sub(r"(\n)(\s*)public void readSpawnData\(FriendlyByteBuf (\w+)\)",
                      r"\1\2@Override\1\2public void readSpawnData(FriendlyByteBuf \3)", text)

        text = re.sub(r"\.getRecipeManager\(\)\.byKey\((.*)\);",
                      r".getRecipeManager().byKey(\1).map(net.minecraft.world.item.crafting.RecipeHolder::value);", text)

        text = re.sub(r"public static void (\w+)\(LivingDamageEvent (\w+)\)",
                      r"public static void \1(LivingDamageEvent.Pre \2)", text)

        if f.name == "MagicStaff.java":
            text = text.replace(STAFF_OLD, STAFF_NEW)
            text = text.replace("this.allowedEnchantments.add(Enchantments.",
                                "this.allowedEnchantments.add(Enchantments.")
            if "import net.minecraft.resources.ResourceKey;" not in text:
                idx = text.find("\nimport ")
                text = text[:idx + 1] + "import net.minecraft.resources.ResourceKey;\n" + text[idx + 1:]

        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
