"""Find model JSONs in the port that reference textures which do not exist.

A missing texture shows up in game as the pink/black checkerboard. Every `mna:<path>` texture reference
in `assets/mna/models/**/*.json` is resolved to `assets/mna/textures/<path>.png` and reported when absent.
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "neoforge" / "src" / "main" / "resources" / "assets" / "mna"
MODELS = ASSETS / "models"
TEXTURES = ASSETS / "textures"
REF = re.compile(r"^(?:mna:)?(.+)$")


def main():
    missing = {}
    total = 0
    for f in MODELS.rglob("*.json"):
        try:
            data = json.loads(f.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            print(f"BAD JSON: {f.relative_to(MODELS)}")
            continue
        textures = data.get("textures")
        if not isinstance(textures, dict):
            continue
        for key, value in textures.items():
            if not isinstance(value, str):
                continue
            total += 1
            m = REF.match(value)
            path = m.group(1) if m else value
            if path.startswith(("minecraft:", "block/", "item/")) and not value.startswith("mna:"):
                continue
            target = TEXTURES / (path + ".png")
            if not target.exists():
                missing.setdefault(value, []).append(str(f.relative_to(MODELS)))

    print(f"{total} texture references checked, {len(missing)} missing")
    for value, files in sorted(missing.items()):
        print(f"  {value:<50} {files[0]}" + (f" (+{len(files) - 1})" if len(files) > 1 else ""))


if __name__ == "__main__":
    main()
