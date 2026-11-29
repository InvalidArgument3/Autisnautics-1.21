"""Move MenuScreens.register(...) calls onto NeoForge's RegisterMenuScreensEvent.

In 1.21.1 the vanilla MenuScreens.register is private; NeoForge provides
RegisterMenuScreensEvent (mod bus, client) whose #register is the documented replacement
(docs/neoforge-1.21.1/gui-screens.md).

Usage: py scripts/rewrite_screens.py [--dry-run]
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

CALL_RE = re.compile(r"^[ \t]*MenuScreens\.register\((.*)\);[ \t]*$", re.M)
IMPORT = "import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;"


def main():
    dry = "--dry-run" in sys.argv
    touched = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        calls = CALL_RE.findall(text)
        if not calls:
            continue
        body = "\n".join(f"        event.register({args});" for args in calls)
        text = CALL_RE.sub("", text)
        method = (
            "\n    @SubscribeEvent\n"
            "    public static void registerScreens(RegisterMenuScreensEvent event) {\n"
            f"{body}\n"
            "    }\n"
        )
        # insert before the last closing brace of the file
        idx = text.rstrip().rfind("}")
        text = text[:idx] + method + text[idx:]
        if IMPORT not in text:
            text = text.replace("import net.neoforged.bus.api.SubscribeEvent;",
                                "import net.neoforged.bus.api.SubscribeEvent;\n" + IMPORT, 1)
        if not dry:
            f.write_text(text, encoding="utf-8")
        touched += 1
        print(f"{f.name}: {len(calls)} registrations moved")
    print(f"{touched} files rewritten")


if __name__ == "__main__":
    main()
