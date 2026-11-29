"""Find classes/members on the compile classpath by name fragment.

Usage: py scripts/find_class.py Milk              # classes whose name contains 'Milk'
       py scripts/find_class.py --in NeoForgeMod MILK   # entries of one class's constant pool
"""
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CLASSPATH_FILE = ROOT / "work" / "classpath.txt"


def jars():
    raw = CLASSPATH_FILE.read_text(encoding="utf-8", errors="replace")
    line = max(raw.splitlines(), key=len)
    return [Path(p) for p in line.strip().split(";") if p.strip()]


def main():
    args = sys.argv[1:]
    if not args:
        print(__doc__)
        return
    if args[0] == "--in":
        owner, needle = args[1], args[2]
        for jar in jars():
            if not jar.exists():
                continue
            with zipfile.ZipFile(jar) as z:
                name = owner.replace(".", "/") + ".class"
                if name in z.namelist():
                    data = z.read(name)
                    text = data.decode("latin-1")
                    hits = sorted({w for w in text.split("\x00") if needle in w})
                    print(f"{jar.name}: {owner}")
                    for h in hits:
                        if needle in h and len(h) < 120:
                            print(f"   {h!r}")
                    return
        print(f"{owner} not found on classpath")
        return
    needle = args[0]
    for jar in jars():
        if not jar.exists():
            continue
        with zipfile.ZipFile(jar) as z:
            hits = [n for n in z.namelist() if n.endswith(".class") and needle.lower() in n.lower()]
        for h in hits[:20]:
            print(f"{jar.name}: {h[:-6].replace('/', '.')}")


if __name__ == "__main__":
    main()
