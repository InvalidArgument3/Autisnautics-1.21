"""Find bus registrations of objects that have no @SubscribeEvent methods.

`NeoForge.EVENT_BUS.register(this)` throws in NeoForge 1.21.1 unless the class declares at least one
`@SubscribeEvent` method, so instance registrations need checking too (not just class registrations).
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

REGISTER = re.compile(r"(?:NeoForge|MinecraftForge)\.EVENT_BUS\.(?:register|addListener)\(([^)]+)\)")


def main():
    problems = []
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        for m in REGISTER.finditer(text):
            arg = m.group(1).strip()
            if arg.endswith(".class"):
                target = SRC / arg  # unused
                name = arg[:-6].rsplit(".", 1)[-1]
                files = list(SRC.rglob(name + ".java"))
                body = files[0].read_text(encoding="utf-8") if files else ""
                if "@SubscribeEvent" not in body:
                    problems.append((f.name, arg, "class has no handlers"))
            elif arg == "this" or re.fullmatch(r"\w+", arg):
                if "@SubscribeEvent" not in text:
                    problems.append((f.name, arg, "enclosing class has no handlers"))
    for name, arg, why in problems:
        print(f"{name}: register({arg})  {why}")
    print(f"\n{len(problems)} suspicious registrations")


if __name__ == "__main__":
    main()
