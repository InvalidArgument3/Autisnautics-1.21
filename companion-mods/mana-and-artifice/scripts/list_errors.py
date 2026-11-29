import collections
import re
import sys
from pathlib import Path

log = Path(sys.argv[1])
seen = collections.OrderedDict()
for line in log.read_text(encoding="utf-8", errors="replace").splitlines():
    m = re.match(r"^(.*?):(\d+): error: (.*)$", line.strip())
    if not m:
        continue
    name = Path(m.group(1).strip()).name
    key = (name, int(m.group(2)), m.group(3)[:100])
    seen.setdefault(key, 0)
for name, ln, msg in seen:
    print(f"{name}:{ln}  {msg}")
