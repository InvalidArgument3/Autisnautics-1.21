#!/usr/bin/env python3
"""Build the experimental Pocket-capable custom IP jar from a pinned upstream release.
Usage: patch-ip-pocket.py upstream.jar compiled-overlay.jar output.jar
The overlay source retains upstream's license; all unchanged entry bytes are preserved.
"""
import hashlib, sys, zipfile
from pathlib import Path
source, overlay, output = map(Path, sys.argv[1:])
expected = '1e8dc894a243b2802ac1ccd94ebcc31d3826cd60e3c878b241bf9e1b2be1c139'
if hashlib.sha256(source.read_bytes()).hexdigest() != expected:
    raise SystemExit('Not the audited upstream IP 2.10.7 artifact')
name = 'qouteall/imm_ptl/core/compat/sable_physics/IPSableBackendVersion.class'
with zipfile.ZipFile(overlay) as compiled:
    replacements = {n: compiled.read(n) for n in compiled.namelist() if n.endswith('.class')}
    assert set(replacements) == {name, 'qouteall/imm_ptl/core/compat/mixin_voxy/MixinVoxyRenderSystem_OwnHeightRange.class'}
with zipfile.ZipFile(source) as src:
    metadata = src.read('META-INF/neoforge.mods.toml').decode()
    assert metadata.count('version="2.10.7"') == 1
    metadata = metadata.replace('version="2.10.7"', 'version="2.10.7-autis.1"')
    assert 'versionRange="(,2.0.6),(2.0.6,)"' in metadata
    metadata = metadata.replace('versionRange="(,2.0.6),(2.0.6,)"', 'versionRange="(,2.0.6),(2.0.6,2.0.7),(2.0.7,)"')
    metadata = metadata.replace('Ships straddle portals only on Sable 2.0.6.', 'This custom build supports portal straddling on Sable 2.0.6 and 2.0.7.')
    metadata += '''\n[[dependencies.ip_aeronautics]]
modId="ip_sable_compat"
type="required"
versionRange="[1.1.0]"
ordering="NONE"
side="BOTH"

[[dependencies.ip_aeronautics]]
modId="walkerswimfix"
type="optional"
versionRange="[1.3.5]"
ordering="NONE"
side="BOTH"

[[dependencies.ip_aeronautics]]
modId="pym"
type="optional"
versionRange="[0.8.6]"
ordering="NONE"
side="BOTH"
'''
    with zipfile.ZipFile(output, 'w') as dst:
        for info in src.infolist():
            data = replacements[info.filename] if info.filename in replacements else metadata.encode() if info.filename == 'META-INF/neoforge.mods.toml' else src.read(info.filename)
            dst.writestr(info, data)
with zipfile.ZipFile(source) as src, zipfile.ZipFile(output) as dst:
    changed = [n for n in src.namelist() if src.read(n) != dst.read(n)]
    assert sorted(changed) == sorted([*replacements, 'META-INF/neoforge.mods.toml']), changed
print(output, hashlib.sha256(output.read_bytes()).hexdigest(), 'changed entries:', changed)
