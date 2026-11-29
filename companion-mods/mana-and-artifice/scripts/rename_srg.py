"""Rename SRG member names (m_12345_ / f_67890_) to Mojang official names across the decompiled tree.

The class files keep official class names and SRG member names, and FART cannot do the
member-only remap (it NPEs when the class lines are identity and the libs are official-named),
so the rename happens on the decompiled source instead. SRG ids are globally unique per member,
so a plain textual pass is correct apart from two known collisions resolved below.
"""
import collections
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRG_RE = re.compile(r"\b([mf]_\d+_)\b")
# SRG ids whose target name genuinely differs per class
COLLISION_CHOICE = {"m_7873_": "getServer", "m_5614_": "create"}


def load_map():
    mapping = collections.defaultdict(collections.Counter)
    for line in (ROOT / "maps" / "srg2official.tsrg").read_text(encoding="utf-8").splitlines():
        if not line.startswith("\t"):
            continue
        parts = line.strip().split(" ")
        srg, target = parts[0], parts[-1]
        if SRG_RE.fullmatch(srg):
            mapping[srg][target] += 1
    return {srg: COLLISION_CHOICE.get(srg) or counter.most_common(1)[0][0]
            for srg, counter in mapping.items()}


def main():
    mapping = load_map()
    src = ROOT / "src"
    files = list(src.rglob("*.java"))
    changed = 0
    leftover = collections.Counter()
    for f in files:
        text = f.read_text(encoding="utf-8")
        if not SRG_RE.search(text):
            continue
        new = SRG_RE.sub(lambda m: mapping.get(m.group(1), m.group(1)), text)
        for m in SRG_RE.finditer(new):
            leftover[m.group(1)] += 1
        f.write_text(new, encoding="utf-8")
        changed += 1
    print(f"rewrote {changed}/{len(files)} files")
    if leftover:
        print(f"unmapped srg names left: {len(leftover)} distinct, {sum(leftover.values())} occurrences")
        for name, n in leftover.most_common(15):
            print(f"  {name} x{n}")


if __name__ == "__main__":
    sys.exit(main())
