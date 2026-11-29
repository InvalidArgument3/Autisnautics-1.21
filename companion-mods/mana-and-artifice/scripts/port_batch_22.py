"""Batch 22 of 1.21.1 ports:
1. GlassBlock -> TransparentBlock
2. EnchantmentInit.X.get().getKey() -> EnchantmentInit.X.getKey(); Enchantments.MOB_LOOTING -> Enchantments.LOOTING
3. if (!NeoForge.EVENT_BUS.post(ev)) -> NeoForge.EVENT_BUS.post(ev); if (!ev.isCanceled())
4. MACapabilityForgeEventHandlers: remove obsolete AttachCapabilitiesEvent handlers
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if "GlassBlock" in text:
            text = re.sub(r"\bGlassBlock\b", "TransparentBlock", text)

        if "EnchantmentInit." in text or "MOB_LOOTING" in text:
            text = re.sub(r"(EnchantmentInit\.\w+)\.get\(\)\.getKey\(\)", r"\1.getKey()", text)
            text = text.replace("Enchantments.MOB_LOOTING", "Enchantments.LOOTING")

        if "!NeoForge.EVENT_BUS.post(" in text:
            text = re.sub(
                r"if\s*\(\s*!NeoForge\.EVENT_BUS\.post\((\w+)\)\s*\)\s*\{",
                r"NeoForge.EVENT_BUS.post(\1);\n            if (!\1.isCanceled()) {",
                text,
            )

        if f.name == "MACapabilityForgeEventHandlers.java":
            text = re.sub(r"import net\.neoforged\.neoforge\.event\.AttachCapabilitiesEvent;\s*\n", "", text)
            text = re.sub(
                r"\s*@SubscribeEvent\s*public static void attachEntityCapability\(AttachCapabilitiesEvent<Entity> event\) \{.*?\n    \}\s*\n"
                r"\s*@SubscribeEvent\s*public static void attachWorldCapability\(AttachCapabilitiesEvent<Level> event\) \{.*?\n    \}\s*\n"
                r"\s*@SubscribeEvent\s*public static void attachChunkCapability\(AttachCapabilitiesEvent<LevelChunk> event\) \{.*?\n    \}\s*\n",
                "\n",
                text,
                flags=re.DOTALL,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
