import re
from pathlib import Path

SRC = Path("neoforge/src/main/java")
n = 0
for f in SRC.rglob("*.java"):
    t = f.read_text(encoding="utf-8")
    new = re.sub(r'@EventBusSubscriber\(\s*"([\w]+)"\s*,', r'@EventBusSubscriber(modid = "\1",', t)
    if new != t:
        f.write_text(new, encoding="utf-8")
        n += 1
print("fixed positional modid in", n, "files")
