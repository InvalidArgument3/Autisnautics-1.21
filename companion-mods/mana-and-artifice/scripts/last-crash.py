"""Summarise the newest M&A failure from the pack's logs.

Reads <minecraft>/logs/latest.log and the newest crash-report, prints the exception chain and the
first stack frames inside com.mna so the next fix is obvious without opening the whole log.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]          # ...\minecraft
LOGS = ROOT / "logs"
CRASHES = ROOT / "crash-reports"


def newest_crash():
    files = sorted(CRASHES.glob("*.txt"), key=lambda p: p.stat().st_mtime, reverse=True) if CRASHES.exists() else []
    return files[0] if files else None


def main():
    crash = newest_crash()
    if crash:
        text = crash.read_text(encoding="utf-8", errors="replace")
        desc = re.search(r"Description: (.*)", text)
        if desc:
            print(f"newest crash: {crash.name}\n  Description: {desc.group(1)}")
        lines = text.splitlines()
        for i, line in enumerate(lines):
            if "com.mna" in line and ("Exception" in line or "Error" in line):
                print("\n  " + line.strip())
        frames = [l for l in lines if "com.mna" in l][:12]
        print("\n  mna frames:")
        for f in frames:
            print("   " + f.strip())

    log = LOGS / "latest.log"
    if not log.exists():
        return
    text = log.read_text(encoding="utf-8", errors="replace")
    print("\nlast 30 mna/fatal log lines:")
    interesting = [l for l in text.splitlines()
                   if re.search(r"mna|ManaAndArtifice|FATAL|Exception|Caused by", l)]
    for line in interesting[-30:]:
        print("  " + line)


if __name__ == "__main__":
    sys.exit(main())
