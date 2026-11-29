"""Drop `@EventBusSubscriber` from classes that have no `@SubscribeEvent` methods.

FML auto-registers every annotated class, and NeoForge 1.21.1 throws
"class X has no @SubscribeEvent methods, but register was called anyway" during mod construction,
which aborts the mod load.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

ANNOTATION = re.compile(r"@EventBusSubscriber(\([^)]*\))?\s*\n")


def main():
    fixed = []
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        if "@EventBusSubscriber" not in text or "@SubscribeEvent" in text:
            continue
        new = ANNOTATION.sub("", text)
        new = new.replace("import net.neoforged.fml.common.EventBusSubscriber;\n", "")
        new = new.replace("import net.neoforged.fml.common.EventBusSubscriber.Bus;\n", "")
        if new != text:
            f.write_text(new, encoding="utf-8")
            fixed.append(f.name)
    print(f"{len(fixed)} classes lost @EventBusSubscriber: {', '.join(sorted(fixed))}")


if __name__ == "__main__":
    main()
