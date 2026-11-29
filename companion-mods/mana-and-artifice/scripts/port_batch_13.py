"""Batch 13 of 1.21.1 ports:
1. BlockInit.java: new PotionPylonBlock(..., EffectInit.X.get(), ...) -> EffectInit.X.asHolder()
2. 2-arg ResourceLocation.parse(a, b) -> ResourceLocation.fromNamespaceAndPath(a, b)
3. .getRegistryKey() -> .key()
4. ReagentList / AbstractSelectionList: this.getX() = expr -> this.setX(expr); remove this.getRight() = ...
"""
import re
from pathlib import Path

SRC = Path(__file__).resolve().parent.parent / "neoforge" / "src" / "main" / "java"


def fix_rloc_parse_2arg(text: str) -> str:
    # Replace ResourceLocation.parse(arg1, arg2) where there is a top-level comma inside parens
    out = []
    i = 0
    needle = "ResourceLocation.parse("
    while True:
        idx = text.find(needle, i)
        if idx == -1:
            out.append(text[i:])
            break
        out.append(text[i:idx])
        j = idx + len(needle)
        depth = 1
        has_top_comma = False
        while j < len(text) and depth > 0:
            ch = text[j]
            if ch == "(":
                depth += 1
            elif ch == ")":
                depth -= 1
            elif ch == "," and depth == 1:
                has_top_comma = True
            j += 1
        if has_top_comma:
            out.append("ResourceLocation.fromNamespaceAndPath(")
        else:
            out.append(needle)
        i = idx + len(needle)
    return "".join(out)


def main():
    changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        orig = text

        if f.name == "BlockInit.java":
            text = re.sub(
                r"(new PotionPylonBlock\([^,]+,\s*\(\)\s*->\s*EffectInit\.\w+)\.get\(\)",
                r"\1.asHolder()",
                text,
            )

        if "ResourceLocation.parse(" in text:
            text = fix_rloc_parse_2arg(text)

        if ".getRegistryKey()" in text:
            text = text.replace(".getRegistryKey()", ".key()")

        if ".getX() =" in text or ".getRight() =" in text:
            text = re.sub(r"this\.getX\(\)\s*=\s*([^;]+);", r"this.setX(\1);", text)
            text = re.sub(r"\s*this\.getRight\(\)\s*=\s*[^;]+;\s*\n", "\n", text)

        if text != orig:
            f.write_text(text, encoding="utf-8")
            changed += 1
    print(f"{changed} files changed")


if __name__ == "__main__":
    main()
