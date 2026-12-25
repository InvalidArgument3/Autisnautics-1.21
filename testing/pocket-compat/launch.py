#!/usr/bin/env python3
"""Run an offline, disposable full-pack client with the compatibility fixture.
Requires existing Prism libraries/assets and a prebuilt, isolated game directory.
"""
import argparse
import json
import os
from pathlib import Path
import shlex
import subprocess

p = argparse.ArgumentParser(description=__doc__)
p.add_argument('--prism-root', type=Path, required=True)
p.add_argument('--game-dir', type=Path, required=True)
p.add_argument('--java', type=Path, required=True)
p.add_argument('--world', required=True)
p.add_argument('--log', type=Path, required=True)
p.add_argument('--pocket', action='store_true')
a = p.parse_args()
base, game = a.prism_root.resolve(), a.game_dir.resolve()
if not (game / '.autis-disposable').is_file():
    p.error('game directory must carry the .autis-disposable marker')
if not (game / 'saves' / a.world / 'level.dat').is_file():
    p.error('prepare the disposable world before launching')

def allowed(lib):
    result = not lib.get('rules')
    for rule in lib.get('rules', []):
        cond = rule.get('os', {})
        if (cond.get('name', 'linux') == 'linux'
                and cond.get('arch', 'x86_64') in ('x86_64', 'amd64')
                and not rule.get('features')):
            result = rule['action'] == 'allow'
    return result

def jar(lib):
    parts = lib['name'].split(':')
    group, name, version = parts[:3]
    suffix = '-' + parts[3] if len(parts) > 3 else ''
    return base / 'libraries' / group.replace('.', '/') / name / version / (name + '-' + version + suffix + '.jar')

components = [json.loads((base / 'meta' / name / (version + '.json')).read_text())
              for name, version in [('org.lwjgl3', '3.3.3'), ('net.minecraft', '1.21.1'), ('net.neoforged', '21.1.265')]]
libs = {}
for component in components:
    for lib in component.get('libraries', []):
        if allowed(lib):
            parts = lib['name'].split(':')
            libs[tuple(parts[:2] + parts[3:])] = jar(lib)
vanilla = jar(components[1]['mainJar'])
installer = jar(components[2]['mavenFiles'][0])
libs['minecraft'] = vanilla
for path in [*libs.values(), installer]:
    if not path.is_file():
        raise SystemExit(f'Missing cached library: {path}')
params = {'auth_player_name': 'AutisHeadless', 'version_name': '1.21.1',
          'game_directory': str(game), 'assets_root': str(base / 'assets'),
          'assets_index_name': components[1]['assetIndex']['id'],
          'auth_uuid': 'f88529abe40c3e66a65fba8cdaefad14', 'auth_access_token': '0',
          'user_type': 'msa', 'version_type': 'release'}
arguments = components[2]['minecraftArguments']
for key, value in params.items():
    arguments = arguments.replace('${' + key + '}', shlex.quote(value))
cmd = [str(a.java.resolve()), '-Xms1G', '-Xmx12G', '-XX:ActiveProcessorCount=4', '-Dautis.shrinkSmoke=true']
if a.pocket:
    cmd.append('-Dautis.pocketSmoke=true')
cmd += ['-Dforgewrapper.librariesDir=' + str(base / 'libraries'),
        '-Dforgewrapper.installer=' + str(installer), '-Dforgewrapper.minecraft=' + str(vanilla),
        '-cp', ':'.join(map(str, libs.values())), components[2]['mainClass']]
cmd += shlex.split(arguments) + ['--width', '640', '--height', '360', '--quickPlaySingleplayer', a.world]
env = dict(os.environ)
env.pop('LIBGL_ALWAYS_SOFTWARE', None)
a.log.parent.mkdir(parents=True, exist_ok=True)
with a.log.open('w') as log:
    result = subprocess.run(cmd, cwd=game, env=env, stdin=subprocess.DEVNULL, stdout=log, stderr=log, timeout=1800)
text = a.log.read_text(errors='replace')
required = ['SHRINK_SMOKE PASS:', 'SHRINK_CLIENT PASS:']
if a.pocket:
    required += ['POCKET_SMOKE PASS:', 'POCKET_CLIENT PASS:', 'POCKET_REGRESSIONS PASS:', 'RESIZE_SMOKE PASS:']
missing = [marker for marker in required if marker not in text]
failures = [line for line in text.splitlines() if any(marker in line for marker in
            ['SHRINK_SMOKE FAIL:', 'SHRINK_CLIENT FAIL:', 'POCKET_SMOKE FAIL:',
             'POCKET_CLIENT FAIL:', 'MECHANICS_SMOKE FAIL:', 'JOINT_SMOKE FAIL:', 'RESIZE_SMOKE FAIL:',
             'Mixin apply for mod ip_aeronautics failed', 'Mixin apply for mod pym failed',
             'Mixin apply for mod walkerswimfix failed'])]
print(json.dumps({'exit_code': result.returncode, 'missing_pass_markers': missing,
                  'failures': failures, 'log': str(a.log)}, indent=2))
raise SystemExit(0 if result.returncode == 0 and not missing and not failures else 1)
