#!/usr/bin/env python3
"""Compare the actual nested Rapier backend, including its compressed natives."""
import hashlib
import io
import json
import sys
import zipfile

def backend(path):
    with zipfile.ZipFile(path) as outer:
        names = [n for n in outer.namelist() if n.endswith('.jar') and 'sable_rapier' in n]
        if len(names) != 1:
            raise ValueError(f'Expected exactly one Rapier backend in {path}')
        with zipfile.ZipFile(io.BytesIO(outer.read(names[0]))) as inner:
            return {n: inner.read(n) for n in inner.namelist()
                    if not n.endswith('/') and n not in {'fabric.mod.json', 'META-INF/MANIFEST.MF'}}

old, new = map(backend, sys.argv[1:3])
changed = sorted(n for n in old.keys() | new.keys() if old.get(n) != new.get(n))
print(json.dumps({'identical': not changed, 'changed': changed,
                 'files': {n: hashlib.sha256(data).hexdigest() for n, data in sorted(new.items())}}, indent=2))
sys.exit(bool(changed))
