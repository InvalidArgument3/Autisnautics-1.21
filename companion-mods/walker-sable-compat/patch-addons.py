#!/usr/bin/env python3
"""Reproducibly admit Sable 2.0.7 in two exact upstream addon builds.

Only neoforge.mods.toml changes; class files and all other entries stay identical.
Use an original jar directory as argv[1], a separate output directory as argv[2].
"""
import hashlib
import pathlib
import sys
import zipfile

SPECS = {
    'walker-convoys-0.1.1.jar': ('7ff29fce23f90ee062ce30f2af871d40d76b7e53aeb637afff1d6e0d7ea8a622', '[2.0.6,2.0.7)'),
    'walker-pistons-0.2.2.jar': ('0a7c3cd83aa70c512376dcc603cad33f0ebfac0b880db48fa3009301c7d3b704', '[2.0.5,2.0.7)'),
}
META = 'META-INF/neoforge.mods.toml'
source, output = map(pathlib.Path, sys.argv[1:3])
output.mkdir(parents=True, exist_ok=True)
for name, (digest, old_range) in SPECS.items():
    src = source / name
    if hashlib.sha256(src.read_bytes()).hexdigest() != digest:
        raise SystemExit(f'Refusing unrecognized original: {src}')
    dest = output / name.replace('.jar', '-sable207.jar')
    with zipfile.ZipFile(src) as original, zipfile.ZipFile(dest, 'w') as patched:
        for info in original.infolist():
            data = original.read(info)
            if info.filename == META:
                assert data.count(old_range.encode()) == 1
                data = data.replace(old_range.encode(), b'[2.0.7]')
            patched.writestr(info, data)
    with zipfile.ZipFile(src) as original, zipfile.ZipFile(dest) as patched:
        assert original.namelist() == patched.namelist()
        assert [n for n in original.namelist() if original.read(n) != patched.read(n)] == [META]
    print(f'{name} -> {dest.name}: metadata only, exact Sable 2.0.7')
