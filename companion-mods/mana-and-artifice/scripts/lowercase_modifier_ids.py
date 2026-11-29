"""Lower-case the UUID-style AttributeModifier ids.

1.20.1 built modifiers from `UUID.fromString("7107DE5E-...")`; the port turned those into
`ResourceLocation.parse("7107DE5E-...")`, which 1.21.1 rejects because resource-location paths may not
contain upper-case characters (`ResourceLocationException: Non [a-z0-9/._-] character in path`).
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

UUID = r"[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}"
UUID_IN_PARSE = re.compile(r'(ResourceLocation\.(?:parse|tryParse)\(")(' + UUID + r')(")')


def main():
    fixed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        new = UUID_IN_PARSE.sub(lambda m: m.group(1) + m.group(2).lower() + m.group(3), text)
        if new != text:
            f.write_text(new, encoding="utf-8")
            fixed += 1
            print("  " + f.name)
    print(f"{fixed} files lower-cased")


if __name__ == "__main__":
    main()
