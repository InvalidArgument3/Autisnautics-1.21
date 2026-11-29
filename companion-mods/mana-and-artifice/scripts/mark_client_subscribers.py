"""Mark client-only `@EventBusSubscriber` classes with `value = Dist.CLIENT`.

On a dedicated server NeoForge's runtime dist cleaner strips `@OnlyIn(Dist.CLIENT)` methods, so a
subscriber class whose handlers are all client-only ends up with no handlers and FML aborts with
"class X has no @SubscribeEvent methods, but register was called anyway".
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

ANNOTATION = re.compile(r"@EventBusSubscriber\(([^)]*)\)")


def is_client_only(text):
    if "net.minecraft.client." in text or "net.neoforged.neoforge.client." in text:
        return True
    handlers = re.findall(r"@SubscribeEvent[^\n]*\n(?:\s*@\w+[^\n]*\n)*\s*public static", text)
    return False


def main():
    changed = []
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        if "@EventBusSubscriber" not in text or "value = Dist." in text:
            continue
        if not is_client_only(text):
            continue
        new = ANNOTATION.sub(lambda m: f"@EventBusSubscriber({m.group(1)}, value = Dist.CLIENT)"
                             if "value" not in m.group(1) else m.group(0), text, count=1)
        if new != text:
            if "import net.neoforged.api.distmarker.Dist;" not in new:
                idx = new.find("\nimport ")
                new = new[:idx + 1] + "import net.neoforged.api.distmarker.Dist;\n" + new[idx + 1:]
            f.write_text(new, encoding="utf-8")
            changed.append(f.name)
    print(f"{len(changed)} client-only subscribers marked: {', '.join(sorted(changed))}")


if __name__ == "__main__":
    main()
