import assert from 'node:assert/strict';
import http from 'node:http';
import test from 'node:test';
import { createSteamHandler, createSteamInjector, createDiscordHandler, createDiscordInjector, discordTellraw, RE_MARKER, sanitizeField, steamTellraw } from './bridge.mjs';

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
