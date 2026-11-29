"""1.21.1 tick events are abstract base classes: listeners must target Pre/Post.

`@SubscribeEvent` methods taking `ClientTickEvent` abort mod construction with
"Cannot register listeners for abstract class". Same for the other tick bases.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

# abstract base -> concrete subclass that keeps the old "end of tick" semantics
SUBCLASS = {
    "ClientTickEvent": "ClientTickEvent.Post",
    "LevelTickEvent": "LevelTickEvent.Post",
    "ServerTickEvent": "ServerTickEvent.Post",
    "RenderTickEvent": "RenderTickEvent.Post",
}


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        original = text
        for base, concrete in SUBCLASS.items():
            if base not in text:
                continue
            # only handler parameters, not already-qualified usages
            text = re.sub(rf"\({base} (\w+)\)", rf"({concrete} \1)", text)
            text = re.sub(rf"\({base}\.(\w+) (\w+)\)", rf"({base}.\1 \2)", text)
        if text != original:
            f.write_text(text, encoding="utf-8")
            changed += 1
            print(f"  {f.relative_to(SRC)}")
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
