"""Repair the mod's malformed model JSONs.

Several of M&A's shipped `models/item/constructs/*.json` files end with an extra closing brace (`}}`).
1.20.1's resource loader parsed JSON leniently and ignored the trailing garbage; 1.21.1 is strict, so the
model fails to load and the item renders as the pink/black missing-texture square.

Trailing characters are stripped until the document parses; anything that still fails is reported.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "neoforge" / "src" / "main" / "resources" / "assets" / "mna"


def main():
    fixed = []
    broken = []
    for f in RES.rglob("*.json"):
        text = f.read_text(encoding="utf-8")
        try:
            json.loads(text)
            continue
        except json.JSONDecodeError:
            pass
        candidate = text.rstrip()
        while candidate and candidate[-1] in "}]\n\r\t ":
            candidate = candidate[:-1].rstrip()
            try:
                json.loads(candidate)
                break
            except json.JSONDecodeError:
                continue
        else:
            broken.append(f)
            continue
        try:
            json.loads(candidate)
        except json.JSONDecodeError:
            broken.append(f)
            continue
        f.write_text(candidate + "\n", encoding="utf-8")
        fixed.append(f.relative_to(RES))
    print(f"{len(fixed)} model/resource JSONs repaired")
    for f in fixed[:15]:
        print(f"  {f}")
    if broken:
        print(f"{len(broken)} still invalid:")
        for f in broken:
            print(f"  {f.relative_to(RES)}")


if __name__ == "__main__":
    main()
