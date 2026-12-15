import assert from 'node:assert/strict';
import http from 'node:http';
import test from 'node:test';
import {
  createCoalescingQueue, createDropTracker, createMcHttpHandler, formatMcEvent, formatPresenceGameName, isBlockedSender, validToken
} from './bridge.mjs';

test('formatMcEvent handles chat/join/leave/death/status', () => {
  assert.equal(formatMcEvent({ type: 'chat', player: 'Steve', message: 'hi' }), '<Steve> hi');
  assert.equal(formatMcEvent({ type: 'join', player: 'Steve' }), '[+] Steve joined');
  assert.equal(formatMcEvent({ type: 'leave', player: 'Steve' }), '[-] Steve left');
  assert.equal(formatMcEvent({ type: 'death', player: 'Steve', message: 'Steve fell' }), '[x] Steve fell');
  assert.equal(formatMcEvent({ type: 'status', message: 'Server started' }), '[MC] Server started');
  assert.equal(formatMcEvent({ type: 'chat', player: 'Steve', message: '   ' }), null);
});

test('validToken checks constant-time equality', () => {
  assert.equal(validToken('abc123', 'abc123'), true);
  assert.equal(validToken('abc123', 'abc124'), false);
  assert.equal(validToken('abc123', undefined), false);
  assert.equal(validToken('', ''), false);
});

test('coalescing queue batches burst messages', async () => {
  const sent = [];
  const q = createCoalescingQueue(async msg => { sent.push(msg); }, { coalesceMs: 30, minIntervalMs: 50 });
  q.push('<A> one');
  q.push('<B> two');
  await new Promise(r => setTimeout(r, 80));
  assert.deepEqual(sent, ['<A> one\n<B> two']);
  q.stop();
});

test('HTTP handler enforces token and forwards valid JSON', async () => {
  const received = [];
  const srv = http.createServer(createMcHttpHandler({
    token: 'tok-xyz',
    onEvent: evt => received.push(evt)
  }));
  await new Promise(r => srv.listen(0, '127.0.0.1', r));
  const { port } = srv.address();

  try {
    const unauth = await fetch(`http://127.0.0.1:${port}/mc`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: '{"type":"join","player":"Alex"}'
    });
    assert.equal(unauth.status, 401);

    const ok = await fetch(`http://127.0.0.1:${port}/mc`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Bridge-Token': 'tok-xyz' },
      body: '{"type":"join","player":"Alex"}'
    });
    assert.equal(ok.status, 200);
    assert.deepEqual(received, [{ type: 'join', player: 'Alex' }]);
  } finally {
    srv.close();
  }
});

test('formatMcEvent passes system lines through (live behaviour)', () => {
  assert.equal(formatMcEvent({ type: 'system', message: ' Server restarting ' }), 'Server restarting');
  assert.equal(formatMcEvent({ type: 'system' }), null);
});

test('formatPresenceGameName appends online/max when known', () => {
  assert.equal(formatPresenceGameName('Autisnautics 1.21', { online: 3, max: 20 }), 'Autisnautics 1.21 (3/20)');
  assert.equal(formatPresenceGameName('Autisnautics 1.21', {}), 'Autisnautics 1.21');
});

test('coalescing queue tells the sender how many lines a batch holds', async () => {
  const counts = [];
  const q = createCoalescingQueue(async (_msg, n) => { counts.push(n); }, { coalesceMs: 10, minIntervalMs: 10 });
  q.push('a'); q.push('b'); q.push('c');
  await new Promise(r => setTimeout(r, 60));
  assert.deepEqual(counts, [3]);
  q.stop();
});

test('/health keeps {"ok":true} and adds steam status when provided', async () => {
  const plain = http.createServer(createMcHttpHandler({ token: 't', onEvent() {} }));
  const rich = http.createServer(createMcHttpHandler({
    token: 't',
    onEvent() {},
    getHealth: () => ({ steam: { loggedIn: true, loggedInSince: '2026-12-15T23:05:30.000Z', droppedWhileLoggedOut: 2 } })
  }));
  await Promise.all([plain, rich].map(s => new Promise(r => s.listen(0, '127.0.0.1', r))));
  try {
    const a = await fetch(`http://127.0.0.1:${plain.address().port}/health`);
    assert.equal(a.status, 200);
    assert.equal(await a.text(), '{"ok":true}');
    const b = await fetch(`http://127.0.0.1:${rich.address().port}/health`);
    assert.equal(b.status, 200);
    const body = await b.json();
    assert.equal(body.ok, true);
    assert.equal(body.steam.loggedIn, true);
    assert.equal(body.steam.loggedInSince, '2026-12-15T23:05:30.000Z');
  } finally {
    plain.close();
    rich.close();
  }
});

test('/health still answers ok if the status callback throws', async () => {
  const srv = http.createServer(createMcHttpHandler({ token: 't', onEvent() {}, getHealth() { throw new Error('boom'); } }));
  await new Promise(r => srv.listen(0, '127.0.0.1', r));
  try {
    const res = await fetch(`http://127.0.0.1:${srv.address().port}/health`);
    assert.equal(res.status, 200);
    assert.deepEqual(await res.json(), { ok: true });
  } finally {
    srv.close();
  }
});

test('drop tracker logs counts only, once per outage, never message text', () => {
  const lines = [];
  const log = { warn: (...a) => lines.push(a.join(' ')) };
  const d = createDropTracker(log);
  d.drop(2); d.drop(1); d.drop(4);
  assert.equal(lines.length, 1, 'one notice per outage, not per message');
  assert.equal(d.total(), 7);
  d.summarize();
  assert.match(lines[1], /dropped 7 MC->Steam message\(s\)/);
  d.summarize();
  assert.equal(lines.length, 2, 'nothing to report after a clean summary');
  d.drop(1);
  assert.equal(lines.length, 3, 'a new outage announces itself again');
  assert.equal(d.total(), 8);
});

test('isBlockedSender: block-file ids and optional name regex', () => {
  assert.equal(isBlockedSender({ blockedText: '111\n222\n', sid: '222', sender: 'x', nameRegex: null }), true);
  assert.equal(isBlockedSender({ blockedText: '111\n', sid: '333', sender: 'x', nameRegex: null }), false);
  assert.equal(isBlockedSender({ blockedText: '', sid: '333', sender: 'Some Name', nameRegex: /some/i }), true);
  assert.equal(isBlockedSender({ blockedText: '', sid: '333', sender: 'other', nameRegex: /^some$/i }), false);
});
