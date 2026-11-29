"""Batch 9 of 1.21.1 ports:
1. ItemStack#save(new CompoundTag()) -> saveOptional(RegistryAccess.EMPTY)
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text
        if ".save(new CompoundTag())" in text:
            text = re.sub(
                r"(CompoundTag\s+\w+\s*=\s*)(.+?)\.save\(new CompoundTag\(\)\);",
                r"\1(CompoundTag) \2.saveOptional(net.minecraft.core.RegistryAccess.EMPTY);",
                text,
            )
            text = text.replace(
                ".save(new CompoundTag())",
                ".saveOptional(net.minecraft.core.RegistryAccess.EMPTY)",
            )
        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
