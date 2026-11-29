"""Batch 3 of 1.21.1 ports:
1. BlockEntity#handleUpdateTag(CompoundTag) -> handleUpdateTag(CompoundTag, HolderLookup.Provider registries)
2. MobType.UNDEAD -> EntityTypeTags.UNDEAD, remove getMobType() overrides, EnchantmentHelper.getDamageBonus -> modifyDamage
3. LivingRenderEvents / PlayerRenderEvents: drop redundant Event.Result.DENY
4. TooltipContext -> .level() on the 15 known Level-expecting calls inside appendHoverText
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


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

        # 1. handleUpdateTag(CompoundTag tag)
        if re.search(r"public\s+void\s+handleUpdateTag\(\s*CompoundTag\s+\w+\s*\)", text):
            text = re.sub(
                r"public\s+void\s+handleUpdateTag\(\s*(CompoundTag\s+\w+)\s*\)",
                r"public void handleUpdateTag(\1, HolderLookup.Provider registries)",
                text,
            )
            text = add_import(text, "net.minecraft.core.HolderLookup")

        # 2. MobType.UNDEAD
        if "MobType" in text or "getMobType()" in text:
            text = re.sub(
                r"([\w.()]+(?:\([^)]*\))?)\.getMobType\(\)\s*==\s*MobType\.UNDEAD",
                r"\1.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)",
                text,
            )
            text = re.sub(
                r"([\w.()]+(?:\([^)]*\))?)\.getMobType\(\)\s*!=\s*MobType\.UNDEAD",
                r"!\1.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)",
                text,
            )
            text = re.sub(
                r"\s*public MobType getMobType\(\)\s*\{\s*return MobType\.UNDEAD;\s*\}\s*\n",
                "\n",
                text,
            )
            text = re.sub(
                r"f\s*\+=\s*EnchantmentHelper\.getDamageBonus\(this\.getMainHandItem\(\),\s*\(\(LivingEntity\)entityIn\)\.getMobType\(\)\);",
                r"if (this.level() instanceof net.minecraft.server.level.ServerLevel _sl) { f = EnchantmentHelper.modifyDamage(_sl, this.getMainHandItem(), entityIn, this.damageSources().mobAttack(this), f); }",
                text,
            )
            text = re.sub(r"import net\.minecraft\.world\.entity\.MobType;\s*\n", "", text)

        # 3. LivingRenderEvents / PlayerRenderEvents
        if f.name in ("LivingRenderEvents.java", "PlayerRenderEvents.java"):
            text = re.sub(r"\s*event\.setResult\(net\.neoforged\.bus\.api\.Event\.Result\.DENY\);\s*\n", "\n", text)
            text = re.sub(r"import net\.neoforged\.bus\.api\.Event\.Result;\s*\n", "", text)

        # 4. TooltipContext -> .level() in appendHoverText
        if "Item.TooltipContext" in text:
            text = re.sub(
                r"(\.addItemTooltip\([^,]+,\s*)(pLevel|worldIn|world)(\s*,)",
                r"\1\2.level()\3",
                text,
            )
            text = re.sub(
                r"(this\.addContentsDescription\(\w+,\s*)world(\s*,)",
                r"\1world.level()\2",
                text,
            )
            text = re.sub(
                r"(IPhylacteryItem\.super\.appendTooltip\(\w+,\s*)worldIn(\s*,)",
                r"\1worldIn.level()\2",
                text,
            )
            text = re.sub(
                r"(getStoredPattern\()worldIn(\s*,)",
                r"\1worldIn.level()\2",
                text,
            )
            text = re.sub(
                r"(this\.getRecipe\(\w+,\s*)worldIn(\s*\))",
                r"\1worldIn.level()\2",
                text,
            )
            text = re.sub(
                r"(getRitual\()worldIn(\s*,)",
                r"\1worldIn.level()\2",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
