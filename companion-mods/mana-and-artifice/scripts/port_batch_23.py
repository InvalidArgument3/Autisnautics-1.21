"""Batch 23 of 1.21.1 ports:
1. ProjectileUtil.getMobArrow(living, stack, dist) -> ProjectileUtil.getMobArrow(living, stack, dist, null)
2. Opt<IFluidHandler*> = FluidUtil.getFluidHandler(...) -> java.util.Optional<IFluidHandler*> + .resolve().get() -> .get()
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if "ProjectileUtil.getMobArrow(" in text:
            text = re.sub(
                r"ProjectileUtil\.getMobArrow\(\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*([^,)]+?)\s*\)",
                r"ProjectileUtil.getMobArrow(\1, \2, \3, null)",
                text,
            )

        if "FluidUtil.getFluidHandler(" in text:
            for m in re.finditer(r"Opt<(IFluidHandler(?:Item)?)>\s+(\w+)\s*=\s*FluidUtil\.getFluidHandler\(", text):
                var = m.group(2)
                text = text.replace(f"{var}.resolve().get()", f"{var}.get()")
                text = text.replace(f"{var}.resolve()", var)
            text = re.sub(
                r"\bOpt<(IFluidHandler(?:Item)?)>(\s+\w+\s*=\s*FluidUtil\.getFluidHandler\()",
                r"java.util.Optional<\1>\2",
                text,
            )

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
