import assert from 'node:assert/strict';
import http from 'node:http';
import test from 'node:test';
import { createSteamHandler, createSteamInjector, RE_MARKER, sanitizeField, steamTellraw } from './bridge.mjs';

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
