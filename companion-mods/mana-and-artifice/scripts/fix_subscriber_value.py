import re
from pathlib import Path

SRC = Path("neoforge/src/main/java")
n = 0
for f in SRC.rglob("*.java"):
    t = f.read_text(encoding="utf-8")
    new = t.replace("@EventBusSubscriber(Dist.CLIENT, value = Dist.CLIENT)",
                    "@EventBusSubscriber(value = Dist.CLIENT)")
    if new != t:
        f.write_text(new, encoding="utf-8")
        n += 1
print("collapsed duplicate value in", n, "files")
