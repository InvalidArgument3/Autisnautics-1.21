#!/usr/bin/env python3
"""Adapt the pinned Walker Swim Fix artifact to the Pocket-capable IP build."""
import hashlib, json, sys, zipfile
from pathlib import Path
source, overlay, output = map(Path, sys.argv[1:])
if hashlib.sha256(source.read_bytes()).hexdigest() != '6f76e306887869e6a173177f43d17651eb62381571ca6d233914ede795c6e2ab':
    raise SystemExit('Not the audited Walker Swim Fix 1.3.4 artifact')
with zipfile.ZipFile(overlay) as z:
    replacements = {n:z.read(n) for n in z.namelist() if n.endswith('.class')}
assert set(replacements) == {'dev/wyseman/walkerswimfix/mixin/'+n+'.class' for n in ['IPShipPortalTraversalImplMixin','IPStraddleControllerMixin']}
with zipfile.ZipFile(source) as src:
    mixins = json.loads(src.read('walkerswimfix.mixins.json'))
    mixins['mixins'].remove('IPShipJointsMixin')  # Upstream IPWalkerCompat now remaps these coordinates.
    replacements['walkerswimfix.mixins.json'] = (json.dumps(mixins, indent=2)+'\n').encode()
    metadata = src.read('META-INF/neoforge.mods.toml').decode()
    assert 'version="1.3.4"' in metadata
    metadata = metadata.replace('version="1.3.4"','version="1.3.5"') + '''\n[[dependencies.walkerswimfix]]
modId="ip_aeronautics"
type="required"
versionRange="[2.10.7-autis.1]"
ordering="AFTER"
side="BOTH"
'''
    replacements['META-INF/neoforge.mods.toml'] = metadata.encode()
    with zipfile.ZipFile(output,'w') as dst:
        for info in src.infolist():dst.writestr(info,replacements.get(info.filename,src.read(info.filename)))
with zipfile.ZipFile(source) as src, zipfile.ZipFile(output) as dst:
    assert {n for n in src.namelist() if src.read(n)!=dst.read(n)} == set(replacements)
print(output,hashlib.sha256(output.read_bytes()).hexdigest())
