#!/usr/bin/env python3
"""Run a fresh-world lifecycle/portal regression: ROOT LABEL JAVA. ROOT needs .autis-disposable."""
import json, pathlib, re, subprocess, time, sys, shutil
root=pathlib.Path(sys.argv[1]).resolve(); server=root/'server'; label=sys.argv[2]; world='version-'+label
assert (root/'.autis-disposable').is_file(), 'Refusing an unmarked server; use a disposable test directory'
assert re.fullmatch(r'[a-zA-Z0-9_-]+', label), 'Invalid test label'
assert not (server/world).exists(), 'fresh world required'
props='server-ip=127.0.0.1\nserver-port=25598\nonline-mode=false\nenable-rcon=false\nenable-query=false\nlevel-name='+world+'\nlevel-seed=910407\nview-distance=4\nsimulation-distance=4\nmax-players=1\nmax-tick-time=120000\n'
(server/'server.properties').write_text(props);(server/'eula.txt').write_text('eula=true\n')
logpath=server/'logs/latest.log'
if logpath.exists():shutil.move(str(logpath), str(root/(label+'-previous.log')))
out=open(root/(label+'-console.log'),'w')
p=subprocess.Popen([sys.argv[3],'-Dautis.lifecycleSmoke=true','-Xms1G','-Xmx6G','-XX:ActiveProcessorCount=4','@libraries/net/neoforged/neoforge/21.1.265/unix_args.txt','nogui','--world',world],cwd=server,stdin=subprocess.PIPE,stdout=out,stderr=subprocess.STDOUT,text=True)
ready=False;reason='timeout';start=time.monotonic()
while time.monotonic()-start<900:
 text=logpath.read_text(errors='replace') if logpath.exists() else ''
 if re.search(r'Done \([0-9.]+s\)! For help',text):ready=True;reason='ready';break
 if p.poll() is not None:reason='process exited';break
 if re.search(r'Fatal errors were detected|Failed to start the minecraft server|Crash report saved|Encountered an unexpected exception',text):reason='fatal startup error';break
 time.sleep(3)
if ready:
 deadline=time.monotonic()+480
 while time.monotonic()<deadline and p.poll() is None:
  probe=logpath.read_text(errors='replace')
  if 'LIFECYCLE_SMOKE PASS:' in probe: break
  if 'SMOKE FAIL:' in probe or 'Encountered an unexpected exception' in probe: break
  time.sleep(2)
 for command in ['list','neoforge tps','save-all flush']:
  if p.poll() is None:p.stdin.write(command+'\n');p.stdin.flush();time.sleep(3)
if p.poll() is None:
 try:p.stdin.write('stop\n');p.stdin.flush();p.wait(timeout=120)
 except (BrokenPipeError,subprocess.TimeoutExpired):
  p.terminate()
  try:p.wait(timeout=30)
  except subprocess.TimeoutExpired:p.kill();p.wait(timeout=10)
out.close()
text=logpath.read_text(errors='replace') if logpath.exists() else (root/(label+'-console.log')).read_text(errors='replace')
(root/(label+'-latest.log')).write_text(text)
patterns=[r'Fatal errors were detected|Crash report saved|Exception in thread "main"|Failed to start the minecraft server|Encountered an unexpected exception|Failed to load registries',r'RegistryDataLoader|Failed to parse (data file|worldgen|configured_feature|placed_feature|biome_modifier)|Failed to load (configured_)?feature|Failed to load worldgen|Unknown block',r'Mixin apply failed|InvalidMixinException|MixinApplyError|MixinTransformerError|MixinPreProcessorException|Critical injection failure|InjectionError',r'(ERROR|FATAL)\] \[KubeJS']
failures=[]
for line in text.splitlines():
 if "Couldn't load tag" in line and 'missing following references' in line:continue
 if any(re.search(pat,line) for pat in patterns) or ("Couldn't parse element" in line and 'LootDataType' not in line):failures.append(line)
 if 'KubeJS' in line and 'Loaded ' in line:
  m=re.search(r'Loaded (\d+)/(\d+).*with (\d+) errors',line)
  if m and (m[1]!=m[2] or int(m[3])):failures.append(line)
for f in [server/'logs/kubejs/startup.log',server/'logs/kubejs/server.log']:
 if f.exists():failures.extend(line for line in f.read_text(errors='replace').splitlines() if '[ERROR]' in line)
level=(server/world/'level.dat').is_file();result={'ready':ready,'reason':reason,'exit_code':p.returncode,'fresh_level_dat':level,'elapsed_seconds':round(time.monotonic()-start),'errors':list(dict.fromkeys(failures))}
result['sable_fixture_pass']='SABLE_SMOKE PASS:' in text
result['walker_fixture_pass']='WALKER_SMOKE PASS:' in text
result['lifecycle_fixture_pass']='LIFECYCLE_SMOKE PASS:' in text
result['pass']=result['lifecycle_fixture_pass'] and result['sable_fixture_pass'] and ready and level and p.returncode==0 and not failures
(root/(label+'-result.json')).write_text(json.dumps(result,indent=2));print(json.dumps(result,indent=2));sys.exit(0 if result['pass'] else 1)
