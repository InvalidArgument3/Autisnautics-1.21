"""Replace @ObjectHolder fields with registry lookups.

NeoForge 1.21.1 has no @ObjectHolder. Vanilla registries resolve straight from BuiltInRegistries;
M&A's own registries and the data-driven enchantment registry go through com.mna.port.LegacyRegistry,
which is wired up during mod setup.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

ANNOTATION = re.compile(
    r'@ObjectHolder\(\s*registryName\s*=\s*"([\w:]+)"\s*,\s*value\s*=\s*"([\w:./-]+)"\s*\)\s*\n'
    r'\s*(public|private|protected)?\s*(static\s+final\s+[\w.$]+(?:\s*<.*?>)?\s+\w+)\s*=\s*null\s*;'
)

VANILLA = {
    "mob_effect": "MOB_EFFECT",
    "minecraft:mob_effect": "MOB_EFFECT",
    "sound_event": "SOUND_EVENT",
    "minecraft:sound_event": "SOUND_EVENT",
}

MOD_REGISTRIES = {
    "mna:shapes": "mna:shapes",
    "mna:components": "mna:components",
    "mna:modifiers": "mna:modifiers",
}


def split_id(ns_path):
    if ":" in ns_path:
        return ns_path.split(":", 1)
    return "minecraft", ns_path


def main():
    total = 0
    files = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        if "@ObjectHolder" not in text:
            continue

        def repl(m):
            registry, value, vis, decl = m.group(1), m.group(2), m.group(3) or "public", m.group(4)
            ns, path = split_id(value)
            if registry in VANILLA:
                expr = f'BuiltInRegistries.{VANILLA[registry]}.get(ResourceLocation.fromNamespaceAndPath("{ns}", "{path}"))'
            elif registry in MOD_REGISTRIES:
                expr = f'LegacyRegistry.mod("{MOD_REGISTRIES[registry]}", "{ns}:{path}")'
            elif registry.endswith("enchantment"):
                expr = f'LegacyRegistry.enchantment("{ns}:{path}")'
            else:
                expr = f'LegacyRegistry.raw("{registry}", "{ns}:{path}")'
            return f"{vis} {decl} = {expr};"

        nonlocal_total = len(ANNOTATION.findall(text))
        new = ANNOTATION.sub(repl, text)
        if "@ObjectHolder" in new:
            leftover = [l for l in new.splitlines() if "@ObjectHolder" in l]
            print(f"UNHANDLED in {f.name}: {leftover[:2]}")
        if new != text:
            f.write_text(new, encoding="utf-8")
            total += nonlocal_total
            files += 1
    print(f"{files} files, {total} @ObjectHolder fields rewritten")


if __name__ == "__main__":
    main()
