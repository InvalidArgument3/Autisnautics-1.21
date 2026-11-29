"""Verify each mixin injection target exists on its target class in 1.21.1.

A mixin that targets a renamed/removed method fails at class load (usually a hard crash), so this
resolves every `@Mixin(X.class)` + `method = "..."` pair against the NeoForge jar and prints the ones
whose target cannot be found.
"""
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MIXINS = ROOT / "neoforge" / "src" / "main" / "java" / "com" / "mna" / "mixins"
JAR = ROOT / "neoforge" / "build" / "moddev" / "artifacts" / "neoforge-21.1.265.jar"


def javap(fqcn):
    out = subprocess.run(["javap", "-classpath", str(JAR), "-p", fqcn], capture_output=True, text=True)
    return out.stdout if out.returncode == 0 else ""


def main():
    missing = 0
    for f in sorted(MIXINS.glob("*.java")):
        text = f.read_text(encoding="utf-8")
        target = re.search(r"@Mixin\(([\w.]+)\.class\)", text)
        if not target:
            continue
        simple = target.group(1)
        imports = re.findall(r"^import\s+([\w.]+);", text, re.M)
        fqcn = next((i for i in imports if i.rsplit(".", 1)[-1] == simple), None)
        if not fqcn:
            print(f"{f.name}: cannot resolve {simple}")
            continue
        members = javap(fqcn)
        for m in re.finditer(r'method = "([^"]+)"', text):
            spec = m.group(1)
            name = spec.split("(")[0]
            if name == "<init>":
                continue
            if not re.search(rf"[\s.]{re.escape(name)}\(", members):
                print(f"{f.name}: {fqcn}#{spec} NOT FOUND")
                missing += 1
    print(f"\n{missing} missing mixin targets")


if __name__ == "__main__":
    main()
