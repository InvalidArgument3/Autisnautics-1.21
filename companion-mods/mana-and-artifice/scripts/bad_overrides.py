"""List methods javac reports as 'does not override', grouped by method name.

Usage: py scripts/bad_overrides.py work/compile43.log [--show N]
"""
import collections
import re
import sys
from pathlib import Path

ERR_RE = re.compile(r"^(.*?):(\d+): error: method does not override.*$")


def main():
    log = Path(sys.argv[1])
    show = int(sys.argv[sys.argv.index("--show") + 1]) if "--show" in sys.argv else 3
    hits = collections.Counter()
    examples = collections.defaultdict(list)
    for line in log.read_text(encoding="utf-8", errors="replace").splitlines():
        m = ERR_RE.match(line.strip())
        if not m:
            continue
        path = Path(m.group(1).strip())
        lineno = int(m.group(2))
        if not path.exists():
            continue
        src = path.read_text(encoding="utf-8", errors="replace").splitlines()
        # javac points at the @Override line; the declaration is usually the next one
        cand = ""
        for offset in (1, 2, 3):
            if lineno + offset - 1 < len(src):
                cand = src[lineno + offset - 1].strip()
                if "(" in cand:
                    break
        name = re.sub(r"\(.*", "", cand).split()[-1] if "(" in cand else cand
        hits[name] += 1
        if len(examples[name]) < show:
            examples[name].append(f"{path.name}:{lineno}  {cand}")
    for name, n in hits.most_common():
        print(f"{n:>4}  {name}")
        for ex in examples[name]:
            print(f"        {ex}")


if __name__ == "__main__":
    main()
