"""Batch 11 of 1.21.1 ports:
1. Remaining .getCapability(WorldMagicProvider.MAGIC / PlayerProgressionProvider.PROGRESSION / PlayerMagicProvider.MAGIC)
2. Optional<SlotResult> = Curios.findFirstCurio -> Opt<SlotResult>
3. RegistryFriendlyByteBuf#readItem() / writeItemStack(..., true) -> ItemStack.OPTIONAL_STREAM_CODEC
4. PlayerProgression AttributeModifier ResourceLocation + .id()
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        # 1. Remaining getCapability(*Provider.*)
        text = re.sub(
            r"([\w.()]+(?:\([^)]*\))?)\s*\.\s*getCapability\(\s*WorldMagicProvider\.MAGIC\s*\)",
            r"com.mna.port.capabilities.Opt.of(WorldMagicProvider.get(\1))",
            text,
        )
        text = re.sub(
            r"([\w.()]+(?:\([^)]*\))?)\s*\.\s*getCapability\(\s*PlayerProgressionProvider\.PROGRESSION\s*\)",
            r"com.mna.port.capabilities.Opt.of(PlayerProgressionProvider.get(\1))",
            text,
        )
        text = re.sub(
            r"([\w.()]+(?:\([^)]*\))?)\s*\.\s*getCapability\(\s*PlayerMagicProvider\.MAGIC\s*\)",
            r"com.mna.port.capabilities.Opt.of(PlayerMagicProvider.get(\1))",
            text,
        )

        # 2. Optional<SlotResult> = Curios.findFirstCurio
        text = re.sub(
            r"\bOptional<SlotResult>(\s+\w+\s*=\s*Curios\.findFirstCurio\()",
            r"com.mna.port.capabilities.Opt<SlotResult>\1",
            text,
        )

        # 3. RegistryFriendlyByteBuf readItem() / writeItemStack()
        if "RegistryFriendlyByteBuf" in text:
            text = re.sub(
                r"(\w+)\.readItem\(\)",
                r"net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(\1)",
                text,
            )
            text = re.sub(
                r"(\w+)\.writeItemStack\(([^,]+),\s*(?:true|false)\)",
                r"net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(\1, \2)",
                text,
            )
            text = re.sub(
                r"(\w+)\.writeItem\(([^)]+)\)",
                r"net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(\1, \2)",
                text,
            )

        # 4. PlayerProgression AttributeModifier
        if f.name == "PlayerProgression.java":
            text = text.replace(
                'UUID.fromString(Tier_Health_Boost_IDs[index]), "Tier Health Boost " + t, modifierAmount, Operation.ADD_VALUE',
                'net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mna", "tier_health_boost_" + t), modifierAmount, Operation.ADD_VALUE',
            )
            text = text.replace("inst.hasModifier(modifier)", "inst.hasModifier(modifier.id())")
            text = text.replace("inst.removeModifier(modifier.getId())", "inst.removeModifier(modifier.id())")

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
