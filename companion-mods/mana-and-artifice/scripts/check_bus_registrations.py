"""Find bus registrations for classes that have no @SubscribeEvent method.

NeoForge 1.21.1 throws `IllegalArgumentException: class X has no @SubscribeEvent methods, but register
was called anyway` during mod construction, which aborts loading. Either the class lost its handlers in
the port or it should not be registered at all.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

REGISTER_RE = re.compile(r"(?:NeoForge|net\.neoforged\.neoforge\.common\.NeoForge)\.EVENT_BUS\.register\((\w+)\.class\)"
                         r"|(?:this\.)?modEventBus\.register\((\w+)\.class\)")


def resolve_class(simple):
    hits = list(SRC.rglob(simple + ".java"))
    return hits[0] if len(hits) == 1 else None


def main():
    problems = []
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        for m in REGISTER_RE.finditer(text):
            simple = m.group(1) or m.group(2)
            target = resolve_class(simple)
            if target is None:
                problems.append((f, simple, "not found"))
                continue
            body = target.read_text(encoding="utf-8")
            if "@SubscribeEvent" not in body:
                problems.append((f, simple, target))
    for f, simple, target in problems:
        print(f"{f.relative_to(SRC)}: register({simple}.class) -> {target if isinstance(target, str) else 'no @SubscribeEvent'}")


if __name__ == "__main__":
    main()
