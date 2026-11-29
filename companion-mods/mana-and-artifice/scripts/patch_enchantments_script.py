"""Add the upstream hardcoded-rarity fallback to port_enchantments.py."""
from pathlib import Path

P = Path("scripts/port_enchantments.py")
text = P.read_text(encoding="utf-8")

HELPER = '''def class_rarities():
    """Rarity hardcoded in the upstream subclass constructor (super(Rarity.X, ...))."""
    out = {}
    src = ROOT / "src" / "com" / "mna" / "enchantments"
    if not src.exists():
        return out
    for f in src.rglob("*.java"):
        m = re.search(r"super\\(Rarity\\.(\\w+)", f.read_text(encoding="utf-8", errors="replace"))
        if m:
            out[f.stem] = m.group(1)
    return out


def main():'''

if "def class_rarities" not in text:
    text = text.replace("def main():", HELPER, 1)
text = text.replace(
    '        rarity = rarity_match.group(1) if rarity_match else "COMMON"',
    '        rarity = rarity_match.group(1) if rarity_match else HARDCODED.get(cls, "COMMON")')
text = text.replace(
    '    text = INIT.read_text(encoding="utf-8")\n    OUT.mkdir',
    '    text = INIT.read_text(encoding="utf-8")\n    HARDCODED = class_rarities()\n    OUT.mkdir')
P.write_text(text, encoding="utf-8")
print("rarity fallback wired")
