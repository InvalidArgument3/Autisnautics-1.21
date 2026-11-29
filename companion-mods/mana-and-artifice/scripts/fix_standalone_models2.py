"""Retarget every side-loaded model to NeoForge's `standalone` variant (corrected pattern).

The earlier pass used a pattern that could not match arguments containing their own parentheses
(`new ModelResourceLocation(RLoc.create("block/x"), "")`), so `BlockClientInit`'s ~100 registrations were
left with the empty variant, which NeoForge 1.21.1 rejects:
`IllegalArgumentException: Side-loaded models must use the 'standalone' variant`.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "neoforge" / "src" / "main" / "java"

LINE = re.compile(r'(new ModelResourceLocation\(.*?),\s*""\s*\)')


def main():
    files = total = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        if 'new ModelResourceLocation(' not in text:
            continue
        new, n = LINE.subn(lambda m: f'{m.group(1)}, "standalone")', text)
        if n:
            f.write_text(new, encoding="utf-8")
            files += 1
            total += n
            print(f"  {f.name}: {n}")
    print(f"{total} model locations switched to 'standalone' in {files} files")


if __name__ == "__main__":
    main()
