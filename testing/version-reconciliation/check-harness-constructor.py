#!/usr/bin/env python3
"""Check the real constructor targeted by the companion's menu mixin.

Usage: python check-harness-constructor.py /path/to/adventurers_harness.jar
Requires javap on PATH (or JAVAP=/path/to/javap).
"""
import os
from pathlib import Path
import re
import subprocess
import sys

repo = Path(__file__).resolve().parents[2]
source = repo / "companion-mods/adventurers-harness-portals/src/main/java/dev/wyseman/harnessportals/mixin/HarnessMenuMixin.java"
target = re.search(r'method\s*=\s*"<init>([^"]+)"', source.read_text()).group(1)
output = subprocess.check_output(
    [os.environ.get("JAVAP", "javap"), "-p", "-s", "-classpath", sys.argv[1],
     "com.kompot.adventurersharness.menu.HarnessMenu"], text=True
)
constructors = re.findall(
    r"(?:public|private|protected) com\.kompot\.adventurersharness\.menu\.HarnessMenu\([^\n]*\);\s+descriptor: (\S+)",
    output,
)
if target not in constructors:
    sys.exit(f"FAIL: mixin targets {target}; installed constructors: {constructors}")
print(f"PASS: HarnessMenu constructor {target}")
