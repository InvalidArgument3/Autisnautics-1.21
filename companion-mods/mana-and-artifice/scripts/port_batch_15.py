"""Batch 15 of 1.21.1 ports:
1. x.getCapability(ManaAndArtificeMod.get*Capability()) -> Opt.of(x.getData(ManaAndArtificeMod.get*Capability()))
2. NeoForgeMod.*_TYPE.get() -> NeoForgeMod.*_TYPE.value()
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if "getCapability(ManaAndArtificeMod." in text or re.search(r"getCapability\(\s*ManaAndArtificeMod\.", text):
            # Single-line or multiline receiver before .getCapability(ManaAndArtificeMod.get*Capability())
            text = re.sub(
                r"(\(\([A-Za-z_]\w*\)[A-Za-z_][\w.()]*\)|[A-Za-z_][\w.]*(?:\([^()\n]*\))?(?:\.[A-Za-z_]\w*(?:\([^()\n]*\))?)*)\s*\.\s*getCapability\(\s*(ManaAndArtificeMod\.get\w+Capability\(\))\s*\)",
                r"com.mna.port.capabilities.Opt.of(\1.getData(\2))",
                text,
            )

        if "NeoForgeMod." in text and "_TYPE.get()" in text:
            text = re.sub(r"(NeoForgeMod\.\w+_TYPE)\.get\(\)", r"\1.value()", text)

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
