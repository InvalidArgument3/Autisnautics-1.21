#!/usr/bin/env python3
"""Patch the exact packaged IP core: input.jar output.jar. No classes change."""
import hashlib, sys, zipfile, tomllib
from pathlib import Path
source, output = map(Path, sys.argv[1:])
assert source.resolve() != output.resolve()
assert hashlib.sha256(source.read_bytes()).hexdigest() == 'cc1b420f0f637d93e6f5e31b7d3a347619dad5ade2fa0ebe68497b1591ba8c12'
name = 'META-INF/neoforge.mods.toml'
with zipfile.ZipFile(source) as original:
    text = original.read(name).decode()
    old = 'versionRange="(,2.0.6),(2.0.6,)"'
    assert text.count(old) == 1
    text = text.replace(old, 'versionRange="(,2.0.6),(2.0.6,2.0.7),(2.0.7,)"')
    text = text.replace('Ships straddle portals only on Sable 2.0.6. On this version ships cross portals in one step instead.', 'This pack verifies Sable 2.0.6 and 2.0.7 with IP Sable Compatibility. Other versions are unverified.')
    # Pack policy: acknowledge the remaining ropes/joints coverage limitation in
    # the README instead of prompting every player on every startup.
    old_simulated = 'versionRange="(1.3.2,)"'
    assert text.count(old_simulated) == 1
    text = text.replace(old_simulated, 'versionRange="(1.3.2,1.3.3),(1.3.3,)"')
    text += '''
# This pack-local warning exemption requires the tested runtime fixes.
[[dependencies.ip_aeronautics]]
modId="ip_sable_compat"
type="required"
versionRange="[1.0.0]"
ordering="NONE"
side="BOTH"
'''
    tomllib.loads(text)
    with zipfile.ZipFile(output, 'w') as patched:
        for info in original.infolist():
            patched.writestr(info, text.encode() if info.filename == name else original.read(info.filename))
with zipfile.ZipFile(source) as a, zipfile.ZipFile(output) as b:
    assert a.namelist() == b.namelist()
    assert [n for n in a.namelist() if a.read(n) != b.read(n)] == [name]
print('PASS: only IP dependency metadata changed; all classes/resources preserved.')
