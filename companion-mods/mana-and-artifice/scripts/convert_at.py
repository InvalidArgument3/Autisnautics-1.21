"""Rewrite the mod's 1.20.1 accesstransformer.cfg from SRG member names to Mojang official names.

NeoForge 1.21.1 ATs are written against official names, which is also what the decompiled
source uses, so the same SRG->official map applied to the source works here.
"""
import re
from pathlib import Path

from rename_srg import COLLISION_CHOICE, load_map

ROOT = Path(__file__).resolve().parent.parent
SRG_RE = re.compile(r"\b([mf]_\d+_)\b")


def main():
    mapping = load_map()
    src = ROOT / "mna-forge-1.20.1-3.1.11-all.jar"
    import zipfile
    with zipfile.ZipFile(src) as z:
        text = z.read("META-INF/accesstransformer.cfg").decode("utf-8")
    out = SRG_RE.sub(lambda m: mapping.get(m.group(1), m.group(1)), text)
    dest = ROOT / "neoforge" / "src" / "main" / "resources" / "META-INF" / "accesstransformer.cfg"
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_text(out, encoding="utf-8")
    left = {m.group(1) for m in SRG_RE.finditer(out)}
    print(f"wrote {dest} ({len(out.splitlines())} lines), unmapped: {sorted(left)}")


if __name__ == "__main__":
    main()
