"""Apply targeted single-line fixes driven by the javac error log.

Some rewrites cannot be done blind: `.color(...)` exists on both VertexConsumer and on unrelated
types, and `Holder<T>` conversions depend on which argument is meant. javac reports the file, line
and caret column of every such error, so those get fixed from the log instead of by pattern.

Two families of fix:
  * method fixes: rename the offending call on that line
  * wrap fixes: wrap the argument at the caret in a conversion helper

Usage: py scripts/fix_from_log.py work/compile.log
"""
import collections
import re
import sys
from pathlib import Path

ERR_RE = re.compile(r"^(.*?):(\d+): error: (.*)$")

# error message prefix -> (old text, new text) applied to that one line
LINE_FIXES = [
    ("symbol:   method color(", (".color(", ".setColor(")),
    ("symbol:   method normal(", (".normal(", ".setNormal(")),
    ("symbol:   method uv(", (".uv(", ".setUv(")),
    ("symbol:   method uv2(", (".uv2(", ".setLight(")),
    ("symbol:   method overlayCoords(", (".overlayCoords(", ".setOverlay(")),
    ("symbol:   method endVertex(", (".endVertex()", "")),
]

# error message prefix -> (wrapper format, prefix that means "already wrapped")
WRAP_FIXES = {
    "incompatible types: MobEffect cannot be converted to Holder<MobEffect>": ("Effects.holder({})", "Effects.holder("),
    "incompatible types: ResourceLocation cannot be converted to ModelResourceLocation":
        ("new ModelResourceLocation({}, \"\")", "new ModelResourceLocation("),
}


DECL_RE = re.compile(r"^[A-Za-z_$][\w.$]*(?:<[^;]*>)?(?:\[\])*\s+[A-Za-z_$][\w$]*$")


def extract_arg(line, col):
    """Return (start, end) of the argument expression around col.

    javac points the caret at the operand that failed to convert, which for identifiers sits at the
    end of the token, so the enclosing argument is what actually needs wrapping. Walk out to the
    enclosing parentheses, then out to the top-level comma boundaries. Angle brackets count as
    nesting so generic arguments are not mistaken for separate arguments.
    """
    depth = 0
    i = col
    while i > 0:
        i -= 1
        if line[i] in ")>":
            depth += 1
        elif line[i] in "(<":
            if depth == 0:
                break
            depth -= 1
    if i <= 0 or line[i] != "(":
        return None
    open_paren = i
    depth = 0
    angle = 0
    j = open_paren
    while j < len(line):
        ch = line[j]
        if ch in "([{":
            depth += 1
        elif ch in ")]}":
            depth -= 1
            if depth == 0:
                break
        elif ch == "<":
            angle += 1
        elif ch == ">" and angle > 0:
            angle -= 1
        j += 1
    close_paren = j
    seg_start = open_paren + 1
    depth = 0
    angle = 0
    for k in range(open_paren + 1, close_paren + 1):
        ch = line[k] if k < len(line) else ","
        if ch in "([{":
            depth += 1
        elif ch in ")]}":
            if k == close_paren:
                break
            depth -= 1
        elif ch == "<":
            angle += 1
        elif ch == ">" and angle > 0:
            angle -= 1
        elif ch == "," and depth == 0 and angle == 0:
            if seg_start <= col <= k:
                return seg_start, k
            seg_start = k + 1
    return (seg_start, close_paren) if seg_start <= col <= close_paren else None


def main():
    log = Path(sys.argv[1])
    lines = log.read_text(encoding="utf-8", errors="replace").splitlines()

    # path -> line -> (message, caret column)
    pending = collections.defaultdict(dict)
    for i, line in enumerate(lines):
        m = ERR_RE.match(line.strip())
        if not m:
            continue
        msg = m.group(3)
        path, lineno = Path(m.group(1)), int(m.group(2))
        col = None
        for j in range(i + 1, min(i + 6, len(lines))):
            s = lines[j]
            if "^" in s:
                col = s.index("^")
                break
            if ERR_RE.match(s.strip()):
                break
        if col is not None:
            pending[path].setdefault(lineno, (msg, col))

    method_edits = 0
    wrap_edits = 0
    files = 0
    for path, per_line in pending.items():
        if not path.exists():
            continue
        text = path.read_text(encoding="utf-8").splitlines(keepends=True)
        touched = False
        for lineno in sorted(per_line):
            msg, col = per_line[lineno]
            idx = lineno - 1
            if not (0 <= idx < len(text)):
                continue
            line = text[idx]
            already = False
            for prefix, (fmt, guard) in WRAP_FIXES.items():
                if msg == prefix and guard not in line and col < len(line):
                    bounds = extract_arg(line, col)
                    if bounds:
                        start, end = bounds
                        expr = line[start:end].strip()
                        # never wrap a declaration (method parameter, field) - only real arguments
                        if expr and guard not in expr and not DECL_RE.match(expr):
                            lead = line[start:end][:len(line[start:end]) - len(line[start:end].lstrip())]
                            text[idx] = line[:start] + lead + fmt.format(expr) + line[end:]
                            already = True
                            wrap_edits += 1
                            break
            touched = touched or already
        if touched:
            path.write_text("".join(text), encoding="utf-8")
            files += 1

    # symbol-driven method fixes
    hits = []
    for i, line in enumerate(lines):
        m = ERR_RE.match(line.strip())
        if not m or m.group(3) != "cannot find symbol":
            continue
        for j in range(i + 1, min(i + 5, len(lines))):
            s = lines[j].strip()
            if s.startswith("symbol:"):
                hits.append((Path(m.group(1)), int(m.group(2)), s))
                break
            if ERR_RE.match(s):
                break
    edits = collections.defaultdict(set)
    for path, lineno, symbol in hits:
        for prefix, fix in LINE_FIXES:
            if symbol.startswith(prefix):
                edits[path].add((lineno, fix))
    method_files = 0
    for path, changes in edits.items():
        if not path.exists():
            continue
        text = path.read_text(encoding="utf-8").splitlines(keepends=True)
        touched = False
        for lineno, (old, new) in changes:
            idx = lineno - 1
            if 0 <= idx < len(text) and old in text[idx]:
                text[idx] = text[idx].replace(old, new)
                method_edits += 1
                touched = True
        if touched:
            path.write_text("".join(text), encoding="utf-8")
            method_files += 1

    print(f"method fixes: {method_edits} lines in {method_files} files")
    print(f"wrap fixes:   {wrap_edits} lines in {files} files")


if __name__ == "__main__":
    main()
