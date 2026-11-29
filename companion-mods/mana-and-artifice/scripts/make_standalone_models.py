"""Create the `*_standalone` model files NeoForge 1.21.1 expects for side-loaded models.

`ModelEvent.RegisterAdditional` in NeoForge 1.21.1 only accepts `ModelResourceLocation`s with the
`standalone` variant, and that variant resolves to `assets/<ns>/models/<path>_standalone.json`. The port
registers M&A's ordinary block/item models there (they were plain `ModelResourceLocation(id, "")` in
1.20.1), so each one needs a companion `_standalone.json` file or the model bake logs
`FileNotFoundException: mna:models/block/...._standalone.json` and the client aborts.

For every `new ModelResourceLocation(RLoc.create("<path>"), "standalone")` in the port, this copies
`models/<path>.json` to `models/<path>_standalone.json`.
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "neoforge" / "src" / "main" / "java"
RES = ROOT / "neoforge" / "src" / "main" / "resources" / "assets" / "mna" / "models"

PATTERN = re.compile(r'new ModelResourceLocation\(\s*RLoc\.create\("([^"]+)"\)\s*,\s*"standalone"\)')
PATTERN2 = re.compile(r'new ModelResourceLocation\(\s*"mna:([^"]+)"\s*,\s*"standalone"\)')


def main():
    ids = set()
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        ids.update(PATTERN.findall(text))
        ids.update(PATTERN2.findall(text))

    made, missing = 0, []
    for model_id in sorted(ids):
        src = RES / (model_id + ".json")
        dst = RES / (model_id + "_standalone.json")
        if not src.exists():
            missing.append(model_id)
            continue
        if dst.exists():
            continue
        dst.write_text(src.read_text(encoding="utf-8"), encoding="utf-8")
        made += 1
    print(f"{made} standalone model copies created from {len(ids)} registered ids")
    if missing:
        print("no source model for: " + ", ".join(missing))


if __name__ == "__main__":
    main()
