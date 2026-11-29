"""Batch 7 of 1.21.1 ports:
1. m_278653_() -> reloadableRegistries() + ResourceKey<LootTable>
2. RenderGuiOverlayEvent -> RenderGuiLayerEvent
3. DamageEventHandler.java: LivingDamageEvent.Pre setNewDamage(0.0F) / getNewDamage() > 0.0F
4. GlobalLootModifiers + AddChimeriteModifier + BeheadingModifier + Random*.java -> MapCodec & List<LootItemCondition>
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

        # 1. m_278653_() -> reloadableRegistries()
        if "m_278653_" in text:
            text = re.sub(
                r"\.m_278653_\(\)\.getLootTable\(([^)]+)\)",
                r".reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, \1))",
                text,
            )
            text = text.replace(".m_278653_()", ".reloadableRegistries()")

        # 2. RenderGuiOverlayEvent -> RenderGuiLayerEvent
        if "RenderGuiOverlayEvent" in text:
            text = text.replace("RenderGuiOverlayEvent", "RenderGuiLayerEvent")

        # 3. DamageEventHandler
        if f.name == "DamageEventHandler.java":
            text = text.replace(
                "                event.getEntity().setHealth(1.0F);\r\n                event.setCanceled(true);",
                "                event.getEntity().setHealth(1.0F);\n                event.setNewDamage(0.0F);",
            )
            text = text.replace(
                "                event.getEntity().setHealth(1.0F);\n                event.setCanceled(true);",
                "                event.getEntity().setHealth(1.0F);\n                event.setNewDamage(0.0F);",
            )
            text = text.replace(
                "if (event.getEntity() instanceof ServerPlayer player && !event.isCanceled()) {",
                "if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0.0F) {",
            )

        # 4. Loot modifiers & functions
        if f.name == "GlobalLootModifiers.java":
            text = add_import(text, "com.mojang.serialization.MapCodec")
            text = text.replace("Codec<? extends IGlobalLootModifier>", "MapCodec<? extends IGlobalLootModifier>")
            text = text.replace("Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS", "NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS")
            text = re.sub(r"new LootItemFunctionType\(new (\w+)\.Serializer\(\)\)", r"new LootItemFunctionType<>(\1.CODEC)", text)

        if f.parent.name == "modifiers" and "LootModifier" in text:
            text = add_import(text, "com.mojang.serialization.MapCodec")
            text = text.replace("Supplier<Codec<", "Supplier<MapCodec<")
            text = text.replace("RecordCodecBuilder.create(", "RecordCodecBuilder.mapCodec(")
            text = text.replace("public Codec<? extends IGlobalLootModifier> codec()", "public MapCodec<? extends IGlobalLootModifier> codec()")
            text = text.replace(".getCodec()", ".byNameCodec()")

        if f.parent.name == "loot" and f.name.startswith("Random") and "LootItemConditionalFunction" in text:
            text = add_import(text, "com.mojang.serialization.MapCodec")
            text = add_import(text, "java.util.List")
            text = re.sub(
                r"protected (\w+)\(LootItemCondition\[\] (\w+)\)",
                r"protected \1(List<LootItemCondition> \2)",
                text,
            )
            text = re.sub(
                r"public static class Serializer extends net\.minecraft\.world\.level\.storage\.loot\.functions\.LootItemConditionalFunction\.Serializer<(\w+)> \{[^}]*\{[^}]*\}[^}]*\}",
                r"public static final MapCodec<\1> CODEC = simpleCodec(\1::new);",
                text,
                flags=re.DOTALL,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
