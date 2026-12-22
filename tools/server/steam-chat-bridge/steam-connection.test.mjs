import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import SteamUser from 'steam-user';
import {
  DEFAULTS, EResult, checkRefreshToken, classifyFailure, createFileStateStore, createSteamConnection, tokenFingerprint
} from './steam-connection.mjs';
import {
  FakeWorld, START_MS, createFakeTimers, createLog, createMemoryStore, makeToken, settle, startLegacyReconnect
} from './test-helpers.mjs';

const SEC = 1000;
const MIN = 60 * SEC;

function setup({ token = makeToken(), store = createMemoryStore(), timers = createFakeTimers(), random = () => 0.5, log = createLog() } = {}) {
  const world = new FakeWorld(timers);
  const tokenRef = { value: token };
  const callbacks = { loggedOn: 0, loggedOut: 0, sessions: 0 };
  const conn = createSteamConnection({
    createClient: () => world.createClient({ autoRelogin: false }),
    readToken: () => {
      if (tokenRef.value instanceof Error) throw tokenRef.value;
      return tokenRef.value;
    },
    onSession: () => { callbacks.sessions += 1; },
    onLoggedOn: () => { callbacks.loggedOn += 1; },
    onLoggedOut: () => { callbacks.loggedOut += 1; },
    store, timers, random, log
  });
  return { timers, world, tokenRef, conn, log, store, callbacks };
}

async function login(env) {
  env.conn.start();
  await settle();
  env.world.latest().loggedOnNow();
  await settle();
}

// ---- the incident ----------------------------------------------------------------------------
// 23:05:16 NoConnection; the library starts its own relogin; Steam is slow to answer.
// Old code: our 8 s timer calls logOn() again -> "Already attempting to log on" -> crash.
async function runIncident(start) {
  const timers = createFakeTimers();
  const world = new FakeWorld(timers);
  const stop = start(world, timers);
  await settle();
  world.latest().loggedOnNow();
  await timers.advance(60 * MIN);                 // healthy for an hour
  assert.equal(world.uncaught.length, 0);
  world.latest().dropConnection(3, 'NoConnection');
  await timers.advance(25 * SEC);                 // login is slow: nothing yet after 25 s
  world.latest().loggedOnNow();                   // Steam finally answers
  await timers.advance(5 * MIN);
  return { world, timers, stop };
}

function assertHealthyRecovery({ world }) {
  assert.deepEqual(world.uncaught.map(e => e.message), [], 'no uncaught throw (would crash the process)');
  for (const c of world.clients) assert.ok(c.logOnCalls <= 1, 'a client is never asked to log on twice');
  assert.ok(world.latest().steamID, 'ends up logged in');
  assert.equal(world.active(), 1, 'exactly one live session');
}

test('incident: NoConnection then slow login recovers with one session and no crash', async () => {
  const run = await runIncident((world, timers) => {
    const conn = createSteamConnection({
      createClient: () => world.createClient({ autoRelogin: false }),
      readToken: () => makeToken(), timers, random: () => 0.5, log: createLog(), store: createMemoryStore()
    });
    conn.start();
    return () => conn.stop();
  });
  assertHealthyRecovery(run);
  assert.equal(run.world.clients.length, 2, 'one client for the first login, one for the single reconnect');
  run.stop();
});

test('incident replay on the OLD live reconnect logic reproduces the crash (this is why the test exists)', async () => {
  const run = await runIncident((world, timers) => {
    startLegacyReconnect({ createClient: o => world.createClient(o), readToken: () => makeToken(), timers });
    return () => {};
  });
  assert.throws(() => assertHealthyRecovery(run), /no uncaught throw/);
  assert.ok(run.world.uncaught.some(e => /Already attempting to log on/.test(e.message)));
});

// ---- hung login (first login and reconnect) --------------------------------------------------
test('hung first login: torn down at the timeout, retried with backoff, then succeeds', async () => {
  const env = setup();
  env.conn.start();
  await settle();
  assert.equal(env.world.clients.length, 1);
  assert.equal(env.conn.status().state, 'connecting');

  await env.timers.advance(59 * SEC);
  assert.equal(env.world.clients.length, 1, 'not abandoned before the timeout');
  await env.timers.advance(2 * SEC);

  const first = env.world.clients[0];
  assert.equal(first.logOffCalls, 1, 'abandoned attempt is logged off');
  assert.equal(first.listenerCount('loggedOn'), 0);
  assert.equal(first.listenerCount('error') > 0, true, 'keeps a no-op error listener so late errors cannot throw');
  assert.equal(env.conn.status().state, 'backoff');
  assert.match(env.log.text(), /no loggedOn within 60 s/);

  await env.timers.advance(6 * SEC);              // first retry delay is 7.5 s with random=0.5; 1 s already elapsed
  assert.equal(env.world.clients.length, 1);
  await env.timers.advance(1 * SEC);
  assert.equal(env.world.clients.length, 2, 'new attempt started on a fresh client');
  assert.equal(env.world.active(), 1);

  env.world.latest().loggedOnNow();
  await settle();
  assert.equal(env.conn.status().loggedIn, true);
  assert.equal(env.callbacks.loggedOn, 1);
  assert.deepEqual(env.world.uncaught, []);
});

test('hung reconnect after a drop uses the same timeout and backoff', async () => {
  const env = setup();
  await login(env);
  env.world.latest().dropConnection();
  await settle();
  assert.equal(env.callbacks.loggedOut, 1);
  await env.timers.advance(8 * SEC);              // reconnect starts (7.5 s)
  assert.equal(env.world.clients.length, 2);
  await env.timers.advance(61 * SEC);             // hangs: no events
  assert.equal(env.world.clients[1].logOffCalls, 1);
  assert.equal(env.conn.status().state, 'backoff');
  await env.timers.advance(16 * SEC);             // second delay doubles (15 s)
  assert.equal(env.world.clients.length, 3);
  env.world.latest().loggedOnNow();
  await settle();
  assert.equal(env.conn.status().loggedIn, true);
});

test('backoff doubles with jitter, is capped, and resets only after a stable login', async () => {
  const delays = [];
  const env = setup({ random: () => 1 });          // top of the jitter range = the exponential value
  env.conn.start();
  await settle();
  for (let i = 0; i < 9; i++) {
    const before = env.timers.now();
    env.world.latest().failLogon(EResult.ServiceUnavailable);
    await settle();
    delays.push(new Date(env.conn.status().nextAttemptAt).getTime() - before);
    await env.timers.advance(delays[delays.length - 1]);
  }
  assert.deepEqual(delays.slice(0, 5), [10 * SEC, 20 * SEC, 40 * SEC, 80 * SEC, 160 * SEC]);
  assert.ok(delays.slice(5).every(d => d === DEFAULTS.backoffMaxMs), 'capped');

  // jitter lower bound is half the exponential value
  const low = setup({ random: () => 0 });
  low.conn.start();
  await settle();
  low.world.latest().failLogon(EResult.ServiceUnavailable);
  await settle();
  assert.equal(new Date(low.conn.status().nextAttemptAt).getTime() - low.timers.now(), 5 * SEC);

  // a login that does not last does not reset the counter
  env.world.latest().loggedOnNow();
  await env.timers.advance(30 * SEC);
  assert.equal(env.conn.status().consecutiveFailures, 9);
  env.world.latest().dropConnection();
  await settle();
  assert.equal(new Date(env.conn.status().nextAttemptAt).getTime() - env.timers.now(), DEFAULTS.backoffMaxMs, 'still at the cap after a short-lived login');
  await env.timers.advance(DEFAULTS.backoffMaxMs);
  env.world.latest().loggedOnNow();
  await env.timers.advance(DEFAULTS.stableLoginMs + 1);   // now stable
  assert.equal(env.conn.status().consecutiveFailures, 0);
  env.world.latest().dropConnection();
  await settle();
  assert.equal(new Date(env.conn.status().nextAttemptAt).getTime() - env.timers.now(), 10 * SEC, 'backoff restarted from the base');
});

// ---- RateLimitExceeded -----------------------------------------------------------------------
test('RateLimitExceeded waits tens of minutes, grows, and survives a process restart', async () => {
  const store = createMemoryStore();
  const env = setup({ store });
  env.conn.start();
  await settle();
  env.world.latest().failLogon(EResult.RateLimitExceeded, 'RateLimitExceeded');
  await settle();
  const st = env.conn.status();
  assert.equal(st.state, 'rate_limited');
  const wait1 = new Date(st.nextAttemptAt).getTime() - env.timers.now();
  assert.ok(wait1 >= 24 * MIN && wait1 <= 30 * MIN, `first wait ${wait1 / MIN} min`);

  await env.timers.advance(wait1 - 1 * SEC);
  assert.equal(env.world.clients.length, 1, 'no retry while rate limited (old code retried every 8 s)');
  await env.timers.advance(2 * SEC);
  assert.equal(env.world.clients.length, 2);

  env.world.latest().failLogon(EResult.RateLimitExceeded);
  await settle();
  const wait2 = new Date(env.conn.status().nextAttemptAt).getTime() - env.timers.now();
  assert.ok(wait2 >= 48 * MIN && wait2 <= 60 * MIN, `second wait ${wait2 / MIN} min`);
  assert.ok(store.peek().notBefore > env.timers.now());

  // The service restarts (systemd RestartSec=5): new process, same state file, 5 s later.
  const timers2 = createFakeTimers(env.timers.now() + 5 * SEC);
  const env2 = setup({ store, timers: timers2 });
  env2.conn.start();
  await settle();
  assert.equal(env2.world.clients.length, 0, 'restart does not bypass the rate-limit delay');
  assert.equal(env2.conn.status().state, 'rate_limited');
  assert.match(env2.log.text(), /honouring saved rate_limit delay/);
  await timers2.advance(wait2 - 10 * SEC);
  assert.equal(env2.world.clients.length, 0);
  await timers2.advance(10 * SEC);
  assert.equal(env2.world.clients.length, 1, 'tries again once the saved time has passed');

  // Stable login clears the saved delay and the strikes.
  env2.world.latest().loggedOnNow();
  await timers2.advance(DEFAULTS.stableLoginMs + 1);
  assert.equal(store.peek(), null);
});

test('AccountLoginDeniedThrottle is treated like a rate limit', () => {
  assert.equal(classifyFailure({ eresult: EResult.AccountLoginDeniedThrottle }).kind, 'rate_limit');
});

test('a clock jump cannot lock the saved delay beyond the longest wait', () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'scb-'));
  try {
    const file = path.join(dir, 'state.json');
    const nowMs = START_MS;
    const store = createFileStateStore(file, { now: () => nowMs });
    store.save({ version: 1, notBefore: nowMs + 365 * 24 * 60 * MIN, reason: 'rate_limit' });
    assert.equal(store.load().notBefore, nowMs + DEFAULTS.fatalRetryMs);
    fs.writeFileSync(file, '{not json');
    assert.equal(store.load(), null);
    store.save({ version: 1, notBefore: nowMs + 1000, reason: 'rate_limit' });
    assert.equal(fs.existsSync(file), true);
    store.clear();
    assert.equal(fs.existsSync(file), false);
    assert.equal(store.load(), null);
  } finally {
    fs.rmSync(dir, { recursive: true, force: true });
  }
});

// ---- fatal auth errors -----------------------------------------------------------------------
test('fatal auth error: no fast retry, clear instructions, new token file is picked up, restart does not retry', async () => {
  const store = createMemoryStore();
  const token = makeToken({ sub: '76561190000000001' });
  const env = setup({ store, token });
  env.conn.start();
  await settle();
  env.world.latest().failLogon(EResult.Expired, 'Expired');
  await settle();
  assert.equal(env.conn.status().state, 'fatal');
  assert.match(env.log.text(), /FATAL login failure \(Expired\)/);
  assert.match(env.log.text(), /ACTION REQUIRED: .*node auth\.mjs/);
  assert.ok(!env.log.text().includes(token), 'token never logged');

  await env.timers.advance(5 * MIN);
  assert.equal(env.world.clients.length, 1, 'no fast retry');

  // restart with the same token: still no login
  const timers2 = createFakeTimers(env.timers.now() + 5 * SEC);
  const env2 = setup({ store, timers: timers2, token });
  env2.conn.start();
  await settle();
  assert.equal(env2.world.clients.length, 0);
  await timers2.advance(30 * MIN);
  assert.equal(env2.world.clients.length, 0);

  // operator installs a new token: noticed within a minute, no restart
  env.tokenRef.value = makeToken({ sub: '76561190000000002' });
  await env.timers.advance(61 * SEC);
  assert.equal(env.world.clients.length, 2);

  // a restart after the token changed also logs in right away
  env2.tokenRef.value = makeToken({ sub: '76561190000000002' });
  const env3 = setup({ store, timers: createFakeTimers(timers2.now()), token: env2.tokenRef.value });
  env3.conn.start();
  await settle();
  assert.equal(env3.world.clients.length, 1);
});

test('fatal state still retries slowly (account may have been fixed) at fatalRetryMs', async () => {
  const env = setup();
  env.conn.start();
  await settle();
  env.world.latest().failLogon(EResult.AccountDisabled);
  await settle();
  assert.match(env.log.text(), /blocked or disabled/);
  await env.timers.advance(DEFAULTS.fatalRetryMs - 1000);
  assert.equal(env.world.clients.length, 1);
  await env.timers.advance(2000);
  assert.equal(env.world.clients.length, 2);
});

test('invalid token is rejected locally, before steam-user could throw asynchronously', async () => {
  for (const bad of ['', 'garbage', makeToken({ iss: 'someone' }), makeToken({ aud: ['web'] }), makeToken({ exp: 1_000_000_000 })]) {
    const env = setup({ token: bad });
    env.conn.start();
    await settle();
    assert.equal(env.world.clients.length, 0, `no client for ${bad.slice(0, 12)}`);
    assert.equal(env.conn.status().state, 'fatal');
    assert.match(env.log.text(), /ACTION REQUIRED/);
  }
  const unreadable = setup({ token: new Error('ENOENT') });
  unreadable.conn.start();
  await settle();
  assert.equal(unreadable.conn.status().state, 'fatal');
});

test('Steam Guard prompt (would hang on stdin under systemd) fails the attempt as fatal', async () => {
  const env = setup();
  env.conn.start();
  await settle();
  env.world.latest().emit('steamGuard', 'example.com', () => {}, false);
  await settle();
  assert.equal(env.conn.status().state, 'fatal');
  assert.match(env.log.text(), /Steam Guard/);
});

test('session replaced elsewhere backs off at least conflictMinMs', async () => {
  const env = setup({ random: () => 0 });
  await login(env);
  env.world.latest().dropConnection(EResult.LogonSessionReplaced, 'LogonSessionReplaced');
  await settle();
  const wait = new Date(env.conn.status().nextAttemptAt).getTime() - env.timers.now();
  assert.ok(wait >= DEFAULTS.conflictMinMs);
});

// ---- late events from abandoned attempts -----------------------------------------------------
test('late events and library-internal relogins from an abandoned attempt cannot start another login', async () => {
  const env = setup();
  env.conn.start();
  await settle();
  const old = env.world.clients[0];
  await env.timers.advance(61 * SEC);              // timed out and torn down
  assert.equal(env.conn.status().state, 'backoff');

  // What the library may still do on the abandoned client: its leftover timers call logOn(true),
  // and Steam answers late.
  old.logOn(true);
  old.emit('loggedOn', {}, null);
  old.emit('disconnected', 3, 'NoConnection');
  old.chat.emit('chatMessage', {});
  old.emit('error', new Error('late'));            // must not throw (no-op error listener remains)
  await settle();
  assert.equal(old.logOnCalls, 1, 'the real logOn was never called a second time');
  assert.equal(env.world.clients.length, 1, 'no second attempt started early');
  assert.equal(env.conn.status().state, 'backoff');
  assert.equal(env.conn.status().loggedIn, false);
  assert.equal(env.callbacks.loggedOn, 0);

  // Same, after the next attempt has begun: stale events must not disturb it.
  await env.timers.advance(8 * SEC);
  const next = env.world.latest();
  assert.notEqual(next, old);
  old.emit('loggedOn', {}, null);
  old.emit('error', Object.assign(new Error('x'), { eresult: EResult.RateLimitExceeded }));
  await settle();
  assert.equal(env.conn.status().state, 'connecting');
  next.loggedOnNow();
  await settle();
  assert.equal(env.conn.status().loggedIn, true);
  assert.equal(env.conn.getClient(), next);
  assert.equal(env.world.clients.length, 2);
  assert.deepEqual(env.world.uncaught, []);
});

test('loggedOn arriving after the timeout fired is ignored (races the timer)', async () => {
  const env = setup();
  env.conn.start();
  await settle();
  const first = env.world.clients[0];
  await env.timers.advance(60 * SEC);              // timeout fires exactly now
  first.loggedOnNow();
  await settle();
  assert.equal(env.conn.status().loggedIn, false);
  assert.equal(env.callbacks.loggedOn, 0);
});

test('an unhandled rejection while connecting is a failed attempt, not a crash; while online it is ignored', async () => {
  const env = setup();
  env.conn.start();
  await settle();
  env.conn.reportUnhandled(new Error('async logOn throw'));
  assert.equal(env.conn.status().state, 'backoff');
  await env.timers.advance(8 * SEC);
  env.world.latest().loggedOnNow();
  await settle();
  env.conn.reportUnhandled(new Error('unrelated'));
  assert.equal(env.conn.status().loggedIn, true);
});

// ---- shutdown --------------------------------------------------------------------------------
test('shutdown during backoff: no timer left, no later login', async () => {
  const env = setup();
  env.conn.start();
  await settle();
  env.world.latest().failLogon(EResult.ServiceUnavailable);
  await settle();
  assert.equal(env.conn.status().state, 'backoff');
  env.conn.stop();
  assert.equal(env.timers.pending(), 0);
  await env.timers.advance(24 * 60 * MIN);
  assert.equal(env.world.clients.length, 1);
  assert.equal(env.conn.status().state, 'stopped');
});

test('shutdown while connecting or online logs the client off and clears every timer', async () => {
  const a = setup();
  a.conn.start();
  await settle();
  a.conn.stop();
  assert.equal(a.world.clients[0].logOffCalls, 1);
  assert.equal(a.timers.pending(), 0);

  const b = setup();
  await login(b);
  b.conn.stop();
  assert.equal(b.world.clients[0].logOffCalls, 1);
  assert.equal(b.timers.pending(), 0);
  assert.equal(b.callbacks.loggedOut, 1);
  b.conn.start();                                   // start after stop is inert
  await settle();
  assert.equal(b.world.clients.length, 1);
});

// ---- status ----------------------------------------------------------------------------------
test('status reports login state and since', async () => {
  const env = setup();
  assert.equal(env.conn.status().loggedIn, false);
  await login(env);
  const st = env.conn.status();
  assert.equal(st.loggedIn, true);
  assert.equal(st.state, 'online');
  assert.equal(st.loggedInSince, new Date(START_MS).toISOString());
  env.world.latest().dropConnection();
  await settle();
  assert.equal(env.conn.status().loggedIn, false);
  assert.equal(env.conn.status().loggedInSince, null);
  assert.equal(env.conn.status().lastError, 'NoConnection');
  assert.equal(env.conn.getClient(), null);
});

// ---- helpers / library drift -----------------------------------------------------------------
test('EResult table matches the installed steam-user', () => {
  for (const [name, code] of Object.entries(EResult)) {
    assert.equal(SteamUser.EResult[name], code, name);
  }
});

test('classifyFailure', () => {
  assert.equal(classifyFailure({ eresult: EResult.NoConnection }).kind, 'transient');
  assert.equal(classifyFailure(new Error('No Steam servers available')).kind, 'transient');
  assert.equal(classifyFailure({ eresult: EResult.RateLimitExceeded }).kind, 'rate_limit');
  assert.equal(classifyFailure({ eresult: EResult.InvalidPassword }).kind, 'fatal');
  assert.equal(classifyFailure({ eresult: EResult.AccountDisabled }).kind, 'fatal');
  assert.equal(classifyFailure({ eresult: EResult.LoggedInElsewhere }).kind, 'conflict');
});

test('checkRefreshToken and tokenFingerprint', () => {
  assert.equal(checkRefreshToken(makeToken(), START_MS), null);
  assert.match(checkRefreshToken('a.b.c', START_MS).message, /cannot be decoded/);
  assert.match(checkRefreshToken(makeToken({ exp: 1 }), START_MS).message, /expired/);
  assert.equal(tokenFingerprint(''), null);
  assert.notEqual(tokenFingerprint('a'), tokenFingerprint('b'));
  assert.equal(tokenFingerprint('a').length, 16);
});
