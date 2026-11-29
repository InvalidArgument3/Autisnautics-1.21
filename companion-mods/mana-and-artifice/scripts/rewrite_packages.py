"""Bulk rewrite of the 1.20.1 loader namespace (Forge) to NeoForge 1.21.1.

Only touches package/class names that are a pure rename; anything with a changed shape
(EventBusSubscriber's Bus, capabilities, packets) is left for hand fixes.
Operates on neoforge/src/main/java in place.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

# order matters: the specific namespaces first, then the catch-all
RULES = [
    (r"net\.minecraftforge\.eventbus\.api", "net.neoforged.bus.api"),
    (r"net\.minecraftforge\.eventbus", "net.neoforged.bus"),
    (r"net\.minecraftforge\.api\.distmarker", "net.neoforged.api.distmarker"),
    (r"net\.minecraftforge\.fml\.common\.Mod\.EventBusSubscriber", "net.neoforged.fml.common.EventBusSubscriber"),
    (r"net\.minecraftforge\.fml", "net.neoforged.fml"),
    (r"net\.minecraftforge\.common\.MinecraftForge", "net.neoforged.neoforge.common.NeoForge"),
    (r"net\.minecraftforge\.", "net.neoforged.neoforge."),
    # MinecraftForge -> NeoForge now that the import is moved
    (r"\bMinecraftForge\.EVENT_BUS\b", "NeoForge.EVENT_BUS"),
    (r"\bMinecraftForge\.", "NeoForge."),
    # @Mod.EventBusSubscriber no longer exists as a nested annotation in NeoForge
    (r"@Mod\.EventBusSubscriber", "@EventBusSubscriber"),
    (r"\bMod\.EventBusSubscriber\.Bus\b", "EventBusSubscriber.Bus"),
]


def main():
    changed = 0
    files = list(SRC.rglob("*.java"))
    for f in files:
        text = f.read_text(encoding="utf-8")
        new = text
        for pat, rep in RULES:
            new = re.sub(pat, rep, new)
        if new != text:
            f.write_text(new, encoding="utf-8")
            changed += 1
    print(f"rewrote {changed}/{len(files)} files")


if __name__ == "__main__":
    main()
