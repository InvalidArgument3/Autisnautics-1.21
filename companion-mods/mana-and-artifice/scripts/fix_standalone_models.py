"""NeoForge 1.21.1 requires side-loaded models to use the `standalone` variant.

The ported `ModelEvent.RegisterAdditional` handlers pass `new ModelResourceLocation(id, "")`, which
throws `IllegalArgumentException: Side-loaded models must use the 'standalone' variant`. That error also
aborts the model bake, and the client then retries its resource reload - re-firing the registration
events, which is what produced the misleading "Duplicate cauldron registration" crash afterwards.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "neoforge" / "src" / "main" / "java"

PATTERN = re.compile(r'new ModelResourceLocation\(([^,)]+),\s*""\)')


def main():
    files = 0
    total = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        new, n = PATTERN.subn(lambda m: f'new ModelResourceLocation({m.group(1)}, "standalone")', text)
        if n:
            f.write_text(new, encoding="utf-8")
            files += 1
            total += n
            print(f"  {f.name}: {n}")
    print(f"{total} model locations switched to 'standalone' in {files} files")


if __name__ == "__main__":
    main()
