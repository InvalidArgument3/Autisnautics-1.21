import assert from 'node:assert/strict';
import http from 'node:http';
import test from 'node:test';
import { createSteamHandler, createSteamInjector, createDiscordHandler, createDiscordInjector, discordTellraw, RE_MARKER, sanitizeField, steamTellraw, classifySystemLine, postDiscordText, createLineHandler, relaySystemLine } from './bridge.mjs';

test('RE_MARKER matches the real KubeJS chatbridge log line', () => {
  const line = '[12:34:56] [Server thread/INFO] [KubeJS Server/]: server_scripts:chatbridge.js#22: [chat-bridge] burt GLOBAL some text';
  const m = RE_MARKER.exec(line);
  assert.ok(m);
  assert.equal(m[1], 'burt');
  assert.equal(m[2], 'GLOBAL');
  assert.equal(m[3], 'some text');
});

test('RE_MARKER matches live-format line without script prefix', () => {
  const line = '[12:34:56] [KubeJS Server/]: [chat-bridge] validpoint GLOBAL test';
  const m = RE_MARKER.exec(line);
  assert.ok(m);
  assert.equal(m[1], 'validpoint');
  assert.equal(m[2], 'GLOBAL');
  assert.equal(m[3], 'test');
});

test('RE_MARKER still parses LOCAL (handler skips relay)', () => {
  const line = '[12:34:56] [KubeJS Server/]: [chat-bridge] validpoint LOCAL test';
  const m = RE_MARKER.exec(line);
  assert.ok(m);
  assert.equal(m[2], 'LOCAL');
});

test('RE_MARKER skips a player-typed fake marker', () => {
  const line = '[12:34:56] [Server thread/INFO]: burt: [chat-bridge] evil GLOBAL spoof';
  assert.equal(RE_MARKER.exec(line), null);
});

test('sanitizeField strips control/newlines and caps length', () => {
  assert.equal(sanitizeField('a\nb\u0007c', 10), 'a b c');
  assert.equal(sanitizeField('x'.repeat(20), 5), 'xxxxx');
  assert.equal(sanitizeField(null, 5), '');
  assert.equal(sanitizeField('bad \u00a7c red', 50), 'bad c red');
});

test('steamTellraw renders [Steam] who: msg as tellraw JSON', () => {
  const out = steamTellraw('Steve', 'hi "there"');
  assert.match(out, /^tellraw @a /);
  const parts = JSON.parse(out.slice('tellraw @a '.length));
  assert.deepEqual(parts[0], { text: '[Steam] ', color: 'blue' });
  assert.deepEqual(parts[1], { text: 'Steve: ', color: 'white' });
  assert.deepEqual(parts[2], { text: 'hi "there"', color: 'gray' });
});

test('steam injector sends the same tellraw to live and build', () => {
  const live = [];
  const build = [];
  const inject = createSteamInjector({ injectLive: t => live.push(t), injectBuild: t => build.push(t) });
  inject({ who: 'Alex', msg: 'hello' });
  assert.equal(live.length, 1);
  assert.equal(build.length, 1);
  assert.equal(live[0], build[0]);
  assert.match(live[0], /\[Steam\]/);
});

test('HTTP /steam enforces token and forwards who/msg', async () => {
  const got = [];
  const srv = http.createServer(createSteamHandler({ token: 'tok', onSteam: e => got.push(e) }));
  await new Promise(r => srv.listen(0, '127.0.0.1', r));
  const { port } = srv.address();

  try {
    const unauth = await fetch(`http://127.0.0.1:${port}/steam`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: '{"who":"A","msg":"b"}'
    });
    assert.equal(unauth.status, 401);

    const ok = await fetch(`http://127.0.0.1:${port}/steam`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Bridge-Token': 'tok' },
      body: '{"sender":"A","message":"b"}'
    });
    assert.equal(ok.status, 200);
    assert.deepEqual(got, [{ who: 'A', msg: 'b' }]);

    const health = await fetch(`http://127.0.0.1:${port}/health`);
    assert.equal(health.status, 200);
    const healthBody = await health.json();
    assert.equal(healthBody.ok, true);
    assert.equal(typeof healthBody.online, 'number');
    assert.ok(Number.isFinite(healthBody.max) && healthBody.max > 0);
    assert.ok(Array.isArray(healthBody.players));

    const missing = await fetch(`http://127.0.0.1:${port}/nope`);
    assert.equal(missing.status, 404);
  } finally {
    srv.close();
  }
});

test('steam injector crosspost spy + null regression', () => {
  const live = [], build = [], cp = [];
  const inject = createSteamInjector({ injectLive: t => live.push(t), injectBuild: t => build.push(t), crosspost: e => cp.push(e) });
  inject({ who: 'Alex', msg: 'hello' });
  assert.equal(live.length, 1); assert.equal(build.length, 1);
  assert.deepEqual(cp, [{ who: 'Alex', msg: 'hello' }]);
  const live2 = [], build2 = [];
  createSteamInjector({ injectLive: t => live2.push(t), injectBuild: t => build2.push(t), crosspost: null })({ who: 'B', msg: 'm' });
  assert.equal(live2.length, 1); assert.equal(build2.length, 1);
});

test('discord injector crosspost with mc2 on/off + failure isolation', () => {
  for (const flag of [true, false]) {
    const live = [], build = [], cp = [];
    const inject = createDiscordInjector({ injectLive: t => live.push(t), injectBuild: t => build.push(t), injectMc2: flag, crosspost: e => cp.push(e) });
    inject({ who: 'alice', msg: 'hi' });
    assert.equal(live.length, 1); assert.equal(build.length, flag ? 1 : 0);
    assert.deepEqual(cp, [{ who: 'alice', msg: 'hi' }]);
  }
  // Crosspost throws: injections still happen, injector does not throw.
  const live = [], build = [];
  const bad = createSteamInjector({ injectLive: t => live.push(t), injectBuild: t => build.push(t), crosspost: () => { throw new Error('boom'); } });
  assert.doesNotThrow(() => bad({ who: 'A', msg: 'm' }));
  assert.equal(live.length, 1); assert.equal(build.length, 1);
  const dlive = [], dbuild = [];
  const badD = createDiscordInjector({ injectLive: t => dlive.push(t), injectBuild: t => dbuild.push(t), injectMc2: false, crosspost: () => { throw new Error('boom'); } });
  assert.doesNotThrow(() => badD({ who: 'A', msg: 'm' }));
  assert.equal(dlive.length, 1); assert.equal(dbuild.length, 0);
});

test('discordTellraw + injector mc2 gating', () => {
  const parts = JSON.parse(discordTellraw('alice', 'hi "x"').slice('tellraw @a '.length));
  assert.deepEqual(parts[0], { text: '[Discord] ', color: 'light_purple' });
  const live = [], build = [];
  const off = createDiscordInjector({ injectLive: t => live.push(t), injectBuild: t => build.push(t), injectMc2: false });
  off({ who: 'alice', msg: 'hello' });
  assert.equal(live.length, 1); assert.equal(build.length, 0);
  const on = createDiscordInjector({ injectLive: t => live.push(t), injectBuild: t => build.push(t), injectMc2: true });
  on({ who: 'alice', msg: 'again' });
  assert.equal(build.length, 1); assert.equal(live[1], build[0]);
});

test('HTTP /discord enforces token (fail-closed when unset) and sanitizes', async () => {
  const got = [];
  const srv = http.createServer(createDiscordHandler({ token: 'dtok', onEvent: e => got.push(e) }));
  await new Promise(r => srv.listen(0, '127.0.0.1', r));
  const { port } = srv.address();
  const post = (tok, body) => fetch(`http://127.0.0.1:${port}/discord`, { method: 'POST', headers: { 'Content-Type': 'application/json', ...(tok ? { 'X-Bridge-Token': tok } : {}) }, body });
  try {
    assert.equal((await post(null, '{"who":"a","msg":"b"}')).status, 401);
    assert.equal((await post('wrong', '{"who":"a","msg":"b"}')).status, 401);
    assert.equal((await post('dtok', JSON.stringify({ who: 'a\u0007lice', msg: 'hi\nthere ' + 'x'.repeat(600) }))).status, 200);
    assert.equal(got[0].who, 'a lice');
    assert.ok(!got[0].msg.includes('\n') && got[0].msg.length <= 500);
    assert.equal((await fetch(`http://127.0.0.1:${port}/steam`, { method: 'POST', body: '{}' })).status, 404);
  } finally { srv.close(); }
  // No token configured => reject even a supplied token (fail closed).
  const srv2 = http.createServer(createDiscordHandler({ token: '', onEvent: () => { throw new Error('must not fire'); } }));
  await new Promise(r => srv2.listen(0, '127.0.0.1', r));
  try {
    const r = await fetch(`http://127.0.0.1:${srv2.address().port}/discord`, { method: 'POST', headers: { 'X-Bridge-Token': 'anything' }, body: '{"who":"a","msg":"b"}' });
    assert.equal(r.status, 401);
  } finally { srv2.close(); }
});

test('classifySystemLine death/lifecycle samples and negatives', () => {
  const death = '[12Dec2026 06:06:42.325] [Server thread/INFO] [net.minecraft.server.MinecraftServer/]: AngelEnvy was slain by Warden';
  assert.deepEqual(classifySystemLine(death), { kind: 'death', text: 'AngelEnvy was slain by Warden' });
  assert.equal(classifySystemLine('[x] [Server thread/INFO] [net.minecraft.server.MinecraftServer/]: Bazul fell from a high place').text, 'Bazul fell from a high place');
  const named = "[x] [Server thread/INFO] [net.minecraft.world.entity.LivingEntity/]: Named entity InfectedPlayer['Deyvid'/66625, l='ServerWorld'] died: Deyvid froze to death";
  assert.deepEqual(classifySystemLine(named), { kind: 'death', text: 'Deyvid froze to death' });
  assert.equal(classifySystemLine('[x] [Server thread/INFO] [net.minecraft.server.dedicated.DedicatedServer/]: Starting minecraft server version 1.21.1').kind, 'lifecycle');
  assert.equal(classifySystemLine('[x] [Server thread/INFO] [net.minecraft.server.dedicated.DedicatedServer/]: Done (9.243s)! For help, type "help"').kind, 'lifecycle');
  assert.equal(classifySystemLine('[x] [Server thread/INFO] [net.minecraft.server.MinecraftServer/]: Stopping server').kind, 'lifecycle');
  // negatives
  assert.equal(classifySystemLine('[12] [Server thread/INFO] [KubeJS Server/]: [chat-bridge] Bazul GLOBAL but as soon as i died and respawned'), null);
  assert.equal(classifySystemLine('[12] [Server thread/INFO] [KubeJS Server/]: [chat-bridge] Bazul LOCAL i was slain lol'), null);
  assert.equal(classifySystemLine('[12] [Server thread/INFO]: Bazul: i fell from a tree today'), null);
  assert.equal(classifySystemLine('[12] [Server thread/INFO]: Bazul joined the game'), null);
  assert.equal(classifySystemLine('[12] [Server thread/INFO]: Bazul left the game'), null);
  assert.equal(classifySystemLine('[12] [Server thread/INFO] [Something/]: ordinary info line'), null);
  assert.equal(classifySystemLine('[12] [Server thread/INFO]: Bazul: AngelEnvy was slain by Warden'), null);
});

test('postDiscordText payload, object form, allowed_mentions', async () => {
  let body; const fake = async (u, o) => { body = JSON.parse(o.body); return { status: 204 }; };
  const st = await postDiscordText('[Live] @everyone hi', { webhookUrl: 'http://x', fetchFn: fake });
  assert.equal(st, 204); assert.equal(body.content, '[Live] @everyone hi'); assert.deepEqual(body.allowed_mentions, { parse: [] }); assert.equal(body.username, 'Autisnautics');
});

function stubs() { const steam = [], discord = [], discordText = [], relay = []; return { steam, discord, discordText, relay, deps: { postSteamFn: t => steam.push(t), postDiscordFn: (tag,n,m) => discord.push([tag,n,m]), postDiscordTextFn: t => { discordText.push(t); return Promise.resolve(204); }, relayPlayerChatFn: (o,n,m) => relay.push([o,n,m]) } }; }

test('handler parity: say live, death live, death live, GLOBAL once', () => {
  let s = stubs(); let h = createLineHandler({ origin: 'live', ...s.deps });
  h('[x] [Server thread/INFO] [net.minecraft.server.MinecraftServer/]: [Server] hello all');
  assert.deepEqual(s.steam, ['[Live] hello all']); assert.deepEqual(s.discordText, ['[Live] hello all']);
  s = stubs(); h = createLineHandler({ origin: 'live', ...s.deps });
  h('[x] [Server thread/INFO] [KubeJS Server/]: [chat-bridge] burt LOCAL hi there');
  assert.equal(s.steam.length, 0); assert.equal(s.discord.length, 0); assert.equal(s.discordText.length, 0); assert.equal(s.relay.length, 0); // LOCAL never leaves the game
  s = stubs(); h = createLineHandler({ origin: 'live', ...s.deps });
  h('[x] [Server thread/INFO] [net.minecraft.server.MinecraftServer/]: AngelEnvy was slain by Warden');
  assert.deepEqual(s.steam, ['[Live] AngelEnvy was slain by Warden']); assert.deepEqual(s.discordText, s.steam); assert.equal(s.relay.length, 0);
  s = stubs(); h = createLineHandler({ origin: 'live', ...s.deps });
  h('[x] [Server thread/INFO] [KubeJS Server/]: [chat-bridge] burt GLOBAL once only');
  assert.deepEqual(s.relay, [['live','burt','once only']]); assert.equal(s.steam.length, 0);
  // build say not relayed, join no relay
  s = stubs(); h = createLineHandler({ origin: '_build', ...s.deps });
  h('[x] [Server thread/INFO] [net.minecraft.server.MinecraftServer/]: [Server] hi'); assert.equal(s.steam.length, 0);
});

test('build death/lifecycle discord gated by relay flag', () => {
  for (const flag of [false, true]) {
    const steam = [], dt = [];
    relaySystemLine('build', '[x] [Server thread/INFO] [net.minecraft.server.MinecraftServer/]: Bazul fell from a high place', { postSteamFn: t=>steam.push(t), postDiscordTextFn: t=>dt.push(t), relayMc2Discord: flag });
    assert.deepEqual(steam, ['[mc2] Bazul fell from a high place']);
    assert.equal(dt.length, flag ? 1 : 0); if (flag) assert.deepEqual(dt, steam);
  }
});
