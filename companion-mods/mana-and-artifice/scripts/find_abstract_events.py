"""Find @SubscribeEvent handlers whose event type is abstract (or an interface).

Registering a listener for an abstract event class aborts mod construction, and FML only reports the
first one per class, so this scans every handler up front and resolves the parameter type against the
NeoForge jar with javap.
"""
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "neoforge" / "src" / "main" / "java"
JAR = ROOT / "neoforge" / "build" / "moddev" / "artifacts" / "neoforge-21.1.265.jar"

HANDLER = re.compile(r"@SubscribeEvent\s*\n\s*(?:public|private|protected)\s+static\s+void\s+\w+\((\w+)\s+\w+\)")
IMPORT = re.compile(r"^import\s+([\w.]+);", re.M)
PACKAGE = re.compile(r"^package\s+([\w.]+);", re.M)


def resolve(simple, text):
    for imp in IMPORT.findall(text):
        if imp.rsplit(".", 1)[-1] == simple:
            return imp
    pkg = PACKAGE.search(text)
    if pkg and (SRC / Path(pkg.group(1).replace(".", "/"), simple + ".java")).exists():
        return pkg.group(1) + "." + simple
    return None


def class_decl(fqcn):
    out = subprocess.run(["javap", "-classpath", str(JAR), "-p", fqcn], capture_output=True, text=True)
    if out.returncode != 0:
        return None
    for line in out.stdout.splitlines():
        if " class " in line or line.startswith("public interface") or " interface " in line:
            return line.strip()
    return None


def main():
    seen = {}
    for f in SRC.rglob("*.java"):
        text = f.read_text(encoding="utf-8")
        if "@SubscribeEvent" not in text:
            continue
        for m in HANDLER.finditer(text):
            simple = m.group(1)
            if (f.name, simple) in seen:
                continue
            fqcn = resolve(simple, text)
            if fqcn is None:
                seen[(f.name, simple)] = (None, None)
                continue
            seen[(f.name, simple)] = (fqcn, class_decl(fqcn))

    bad = 0
    for (file, simple), (fqcn, decl) in sorted(seen.items()):
        if decl and ("abstract class" in decl or " interface " in decl):
            print(f"{file}\t{simple}\t{fqcn}")
            bad += 1
    print(f"\n{bad} abstract/interface event types out of {len(seen)} handlers", file=sys.stderr)


if __name__ == "__main__":
    main()
