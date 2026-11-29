"""Batch 10 of 1.21.1 ports:
1. Copy updated RegistryObject.java shim
2. ItemPredicate#matches -> test in advancements/triggers
3. AttributeInit.*.get() -> AttributeInit.*.asHolder() where passed to getAttribute/add
"""
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"


def main():
    shutil.copy2(
        ROOT / "shim" / "com" / "mna" / "port" / "RegistryObject.java",
        SRC / "com" / "mna" / "port" / "RegistryObject.java",
    )
    changed = 0
    for f in (SRC / "com" / "mna" / "advancements" / "triggers").rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text
        text = re.sub(r"this\.(item|itemPredicate)\.matches\(", r"this.\1.test(", text)
        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1

    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text
        if "AttributeInit." in text:
            text = re.sub(
                r"(getAttribute\(|getAttributeValue\(|getBaseValue\(|add\()(AttributeInit\.\w+)\.get\(\)",
                r"\1\2.asHolder()",
                text,
            )
        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
