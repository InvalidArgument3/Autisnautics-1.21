"""Make `@SubscribeEvent` handlers in `@EventBusSubscriber` classes static.

NeoForge 1.21.1 registers `@EventBusSubscriber` classes by class, so every handler must be static;
an instance handler aborts mod construction with "annotated with @SubscribeEvent is not static".
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def main():
    fixed = []
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        if "@EventBusSubscriber" not in text:
            continue
        original = text
        # @SubscribeEvent immediately followed by a non-static method
        text = re.sub(r"(@SubscribeEvent\s*\n\s*)public (?!static)([\w.<>\[\],\s]+\s+\w+\s*\()",
                      r"\1public static \2", text)
        if text != original:
            f.write_text(text, encoding="utf-8")
            fixed.append(f.relative_to(SRC))
    print(f"{len(fixed)} files fixed")
    for f in fixed:
        print("  " + str(f))


if __name__ == "__main__":
    main()
