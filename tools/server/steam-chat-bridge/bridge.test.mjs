import assert from 'node:assert/strict';
import http from 'node:http';
import test from 'node:test';
import { createCoalescingQueue, createMcHttpHandler, formatMcEvent, validToken } from './bridge.mjs';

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
