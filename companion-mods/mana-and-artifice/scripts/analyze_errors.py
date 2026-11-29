"""Group javac errors from a Gradle build log into actionable buckets.

For 'cannot find symbol' the bucket is the missing symbol itself (javac prints it on the
following lines), which is what actually tells you what to port next.

Usage: py scripts/analyze_errors.py <log> [--top N] [--examples N] [--symbols-only]
"""
import collections
import re
import sys
from pathlib import Path

ERR_RE = re.compile(r"^(.*?):(\d+): error: (.*)$")


def norm(msg):
    for pattern, label in (
        (r"package (\S+) does not exist", "package {} does not exist"),
        (r"incompatible types: (.*)", "incompatible {}"),
        (r"no suitable (method|constructor) found", "no suitable {}"),
        (r"constructor (\S+) in (?:class|enum) (\S+) cannot be applied", "constructor {} cannot be applied"),
        (r"method (\S+) in (?:class|interface) (\S+) cannot be applied", "method {} cannot be applied"),
        (r"cannot access (\S+)", "cannot access {}"),
        (r"ResourceLocation\(String,String\) has private access", "ResourceLocation ctor is private"),
        (r"(?:non-static|static) (?:method|variable) (\S+) cannot be referenced", "static mismatch"),
        (r"unreported exception (.*)", "unreported exception"),
        (r"method does not override or implement a method from a supertype", "bad @Override"),
        (r"type argument \S+ is not within bounds of type-variable (\S+)", "generic bound"),
    ):
        m = re.match(pattern, msg)
        if m:
            return label.format(*m.groups()) if "{}" in label else label
    return msg[:100]


def main():
    log = Path(sys.argv[1])
    top = int(sys.argv[sys.argv.index("--top") + 1]) if "--top" in sys.argv else 30
    nex = int(sys.argv[sys.argv.index("--examples") + 1]) if "--examples" in sys.argv else 2
    lines = log.read_text(encoding="utf-8", errors="replace").splitlines()

    buckets = collections.Counter()
    examples = collections.defaultdict(list)
    total = 0
    for i, line in enumerate(lines):
        m = ERR_RE.match(line.strip())
        if not m:
            continue
        total += 1
        msg = m.group(3)
        key = norm(msg)
        if msg == "cannot find symbol":
            symbol = location = ""
            for j in range(i + 1, min(i + 6, len(lines))):
                s = lines[j].strip()
                if s.startswith("symbol:"):
                    symbol = s[len("symbol:"):].strip()
                elif s.startswith("location:"):
                    location = s[len("location:"):].strip()
                elif ERR_RE.match(s):
                    break
            key = f"symbol {symbol}" if symbol else "symbol ???"
        buckets[key] += 1
        if len(examples[key]) < nex:
            examples[key].append(f"{Path(m.group(1)).name}:{m.group(2)}")
    print(f"{total} errors\n")
    for key, n in buckets.most_common(top):
        print(f"{n:>6}  {key:<70} {', '.join(examples[key])}")


if __name__ == "__main__":
    main()
