"""Strip the bogus capability-interface casts that an earlier rewrite wrapped around accessor receivers.

`ChunkMagicProvider.get((IChunkMagic)levelChunk)` -> `ChunkMagicProvider.get(levelChunk)`
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"

IFACES = ("IPlayerMagic", "IPlayerProgression", "IPlayerRoteSpells", "IChunkMagic", "IWorldMagic",
          "MAPFX", "ParticleAura")
PATTERN = re.compile(r"(\w+Provider\.get\()\((?:%s)\)" % "|".join(IFACES))


def main():
    changed = 0
    hits = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        new, n = PATTERN.subn(r"\1", text)
        if n:
            f.write_text(new, encoding="utf-8")
            changed += 1
            hits += n
    print(f"{hits} casts stripped in {changed} files")


if __name__ == "__main__":
    main()
