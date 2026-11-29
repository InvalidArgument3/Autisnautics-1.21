"""Resolve imports that 1.21.1 moved, by matching simple class names against the compile classpath.

Many of the mod's imports point at classes that still exist in 1.21.1 but live in another package
(GeckoLib's core.* -> animation.*, JEI's recipe categories, NeoForge's registry moves). For every
import in the port tree whose FQCN is not on the classpath, look for a class with the same simple
name and rewrite the import if the match is unambiguous.

Usage:
  py scripts/fix_imports.py                     # rewrite
  py scripts/fix_imports.py --dry-run           # report only
"""
import collections
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"
CLASSPATH_FILE = ROOT / "work" / "classpath.txt"
REPORT = ROOT / "work" / "import_fixes.txt"

IMPORT_RE = re.compile(r"^[ \t]*import[ \t]+(static[ \t]+)?([\w.]+)[ \t]*;", re.M)


def classpath():
    raw = CLASSPATH_FILE.read_text(encoding="utf-8", errors="replace")
    line = max(raw.splitlines(), key=len)  # gradle prints other noise; the path list is the long line
    return [Path(p) for p in line.strip().split(";") if p.strip()]


def index_jars(jars):
    by_simple = collections.defaultdict(set)
    known = set()
    for jar in jars:
        if not jar.exists() or jar.suffix != ".jar":
            continue
        try:
            with zipfile.ZipFile(jar) as z:
                for name in z.namelist():
                    if not name.endswith(".class") or name.startswith("META-INF/"):
                        continue
                    fqcn = name[:-6].replace("/", ".")
                    if fqcn.endswith("module-info") or fqcn.endswith("package-info"):
                        continue
                    if "$" in fqcn:
                        # nested class: known so nested imports are not "fixed" into something wrong,
                        # but not indexed by simple name (too ambiguous)
                        inner = fqcn.split("$")[-1]
                        if not inner[:1].isdigit():
                            known.add(fqcn.replace("$", "."))
                        continue
                    known.add(fqcn)
                    by_simple[fqcn.rsplit(".", 1)[-1]].add(fqcn)
        except zipfile.BadZipFile:
            print(f"skipping unreadable jar {jar}")
    return by_simple, known


def common_prefix_len(a, b):
    n = 0
    for x, y in zip(a.split("."), b.split(".")):
        if x != y:
            break
        n += 1
    return n


def main():
    dry = "--dry-run" in sys.argv
    by_simple, known = index_jars(classpath())
    own = set()
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        m = re.search(r"^package\s+([\w.]+);", text, re.M)
        if m:
            own.add(f"{m.group(1)}.{f.stem}")
    known |= own

    rewrites = collections.Counter()
    unresolved = collections.Counter()
    ambiguous = []
    files_changed = 0
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")

        def repl(m):
            static, fqcn = m.group(1) or "", m.group(2)
            parts = fqcn.split(".")
            if parts[0] in ("java", "javax", "jdk", "sun", "com.sun"):
                return m.group(0)
            # try the import as a class, then progressively as member of a class
            for cut in range(len(parts), 0, -1):
                cls = ".".join(parts[:cut])
                if cls in known:
                    return m.group(0)
                simple = parts[cut - 1]
                cands = by_simple.get(simple)
                if not cands:
                    continue
                if len(cands) > 1:
                    ranked = sorted(cands, key=lambda c: -common_prefix_len(c, cls))
                    if common_prefix_len(ranked[0], cls) == common_prefix_len(ranked[1], cls):
                        ambiguous.append((f.name, cls, ranked[:4]))
                        return m.group(0)
                    cands = [ranked[0]]
                new = ".".join(list(cands) + parts[cut:])
                rewrites[f"{cls} -> {new}"] += 1
                return f"import {'static ' if static else ''}{new};"
            unresolved[fqcn] += 1
            return m.group(0)

        new_text = IMPORT_RE.sub(repl, text)
        if new_text != text:
            files_changed += 1
            if not dry:
                f.write_text(new_text, encoding="utf-8")
        for m in IMPORT_RE.finditer(new_text):
            fqcn = m.group(2)
            parts = fqcn.split(".")
            if not any(".".join(parts[:cut]) in known for cut in range(len(parts), 0, -1)):
                unresolved[parts[0] + "." + parts[1] if len(parts) > 1 else parts[0]] += 1

    lines = [f"{n:>5}  {k}" for k, n in rewrites.most_common()]
    lines.append("")
    lines.append("ambiguous (left alone, needs a hand):")
    lines += [f"  {a[0]}: {a[1]} in {a[2]}" for a in ambiguous]
    lines.append("")
    lines.append("still unresolved imports, by root package:")
    lines += [f"{n:>5}  {k}" for k, n in unresolved.most_common()]
    REPORT.write_text("\n".join(lines), encoding="utf-8")
    print(f"{files_changed} files touched, {sum(rewrites.values())} imports rewritten, "
          f"{len(ambiguous)} ambiguous, report: {REPORT}")


if __name__ == "__main__":
    main()
