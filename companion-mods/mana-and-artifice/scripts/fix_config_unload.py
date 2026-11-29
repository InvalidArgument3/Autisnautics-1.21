"""Don't bake configs on `ModConfigEvent.Unloading`.

NeoForge unloads a config on shutdown and fires the event with values no longer readable:
`ModConfigSpec$ConfigValue.getRaw` throws "Cannot get config value before config is loaded", which the
mod's `bakeConfig()` triggered on every server stop.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

HANDLER = re.compile(r"(    public static void onModConfigEvent\(ModConfigEvent (\w+)\) \{\n)")


def main():
    fixed = []
    for f in SRC.rglob("*Config.java"):
        text = f.read_text(encoding="utf-8")
        if "ModConfigEvent" not in text:
            continue
        new, n = HANDLER.subn(
            r"\1        if (\2 instanceof ModConfigEvent.Unloading) {\n            return;\n        }\n", text)
        if n:
            f.write_text(new, encoding="utf-8")
            fixed.append(f.name)
    print(f"{len(fixed)} config classes guarded: {', '.join(sorted(fixed))}")


if __name__ == "__main__":
    main()
