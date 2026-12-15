// Owns the Steam login lifecycle for bridge.mjs: exactly one reconnect path.
//
// Why this exists (steam-user 5.3.0, verified against node_modules/steam-user/components):
//
// * client.logOn() defers all work to process.nextTick(async () => {...}). Its
//   "Already attempting to log on" / "Already logged on" errors, and every token
//   validation error, are therefore thrown inside an async function: they become
//   unhandled promise rejections (process crash on Node >= 15), never a throw from
//   logOn() and never an 'error' event. A try/catch around logOn() cannot catch them.
// * With autoRelogin:true the library re-logs-on by itself 1 s after a disconnect
//   (_handleLogOff -> logOn(true), with no _connecting check). A second logOn() from our
//   own timer while that is in flight is exactly the incident crash.
// * Even with autoRelogin:false the library still retries a failed *connect* internally
//   (_enqueueLogonAttempt for Fail/ServiceUnavailable/TryAnotherCM, and
//   _reconnectForCloseDuringAuthTimeout). Those timers are cancelled by logOff() except
//   _logonMsgTimeout, which survives and re-queues logOn(true) on the abandoned client.
// * A login can hang with no event at all (a cancelled backoff promise never resolves, the
//   Steam Guard prompt waits on stdin, ...).
//
// Design: autoRelogin:false, and one *fresh* client per attempt. Each client has logOn()
// called at most once, ever. When an attempt ends (failure, timeout, disconnect, stop) the
// client is retired: all listeners removed, logOn replaced by a no-op (so a stale library
// timer cannot start a second login), logOff() called. Nothing from a retired client can
// reach us again. Retries go through one backoff scheduler.

import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

const MIN = 60 * 1000;
const HOUR = 60 * MIN;

export const DEFAULTS = Object.freeze({
  loginTimeoutMs: 60 * 1000,
  backoffBaseMs: 10 * 1000,
  backoffMaxMs: 5 * MIN,
  rateLimitBaseMs: 30 * MIN,
  rateLimitMaxMs: 2 * HOUR,
  conflictMinMs: 5 * MIN,
  fatalRetryMs: 6 * HOUR,
  tokenWatchMs: 60 * 1000,
  stableLoginMs: 2 * MIN
});

// EResult values from steam-user 5.3.0 (enums/EResult.js). bridge.test.mjs asserts these still
// match the installed library.
export const EResult = Object.freeze({
  Fail: 2,
  NoConnection: 3,
  InvalidPassword: 5,
  LoggedInElsewhere: 6,
  AccessDenied: 15,
  Timeout: 16,
  Banned: 17,
  AccountNotFound: 18,
  InvalidSteamID: 19,
  ServiceUnavailable: 20,
  Revoked: 26,
  Expired: 27,
  LogonSessionReplaced: 34,
  Blocked: 40,
  AccountDisabled: 43,
  TryAnotherCM: 48,
  AlreadyLoggedInElsewhere: 50,
  Suspended: 51,
  AccountLogonDenied: 63,
  InvalidLoginAuthCode: 65,
  AccountLockedDown: 73,
  AccountLogonDeniedVerifiedEmailRequired: 74,
  RateLimitExceeded: 84,
  AccountLoginDeniedNeedTwoFactor: 85,
  AccountLoginDeniedThrottle: 87,
  TwoFactorCodeMismatch: 88,
  IPBanned: 105
});
const EResultName = new Map(Object.entries(EResult).map(([name, code]) => [code, name]));

const RATE_LIMITED = new Set([EResult.RateLimitExceeded, EResult.AccountLoginDeniedThrottle]);
const CONFLICT = new Set([EResult.LoggedInElsewhere, EResult.LogonSessionReplaced, EResult.AlreadyLoggedInElsewhere]);
// The stored refresh token itself is no good (or needs a code a token login can never supply).
const TOKEN_REJECTED = new Set([
  EResult.InvalidPassword, EResult.AccessDenied, EResult.Revoked, EResult.Expired,
  EResult.InvalidSteamID, EResult.AccountNotFound, EResult.AccountLogonDenied,
  EResult.InvalidLoginAuthCode, EResult.AccountLogonDeniedVerifiedEmailRequired,
  EResult.AccountLoginDeniedNeedTwoFactor, EResult.TwoFactorCodeMismatch
]);
// The account or address itself is blocked; no token will help.
const ACCOUNT_BLOCKED = new Set([
  EResult.Banned, EResult.Blocked, EResult.AccountDisabled, EResult.Suspended,
  EResult.AccountLockedDown, EResult.IPBanned
]);

const NEW_TOKEN_HINT = 'Create a new refresh token with "node auth.mjs --out <STEAM_TOKEN_FILE>" (sign in as the bridge account), '
  + 'make sure the file is owned by the service user with mode 0600, then wait up to a minute: the daemon notices the changed file and logs in. '
  + 'No restart needed.';
const ACCOUNT_HINT = 'The Steam account or this server address is blocked or disabled. Check the bridge account at store.steampowered.com / Steam Support. '
  + 'A new token will not help. After it is fixed restart the service.';

// Turn a library error (or our own) into { kind, name, hint }.
// kind: 'fatal' | 'rate_limit' | 'conflict' | 'transient'
export function classifyFailure(err) {
  const code = typeof err?.eresult === 'number' ? err.eresult : null;
  const name = err?.name_ || EResultName.get(code) || (code !== null ? `EResult ${code}` : (err?.message || 'unknown error'));
  if (err?.fatalHint) return { kind: 'fatal', name, hint: err.fatalHint };
  if (code !== null) {
    if (RATE_LIMITED.has(code)) return { kind: 'rate_limit', name };
    if (CONFLICT.has(code)) return { kind: 'conflict', name };
    if (TOKEN_REJECTED.has(code)) return { kind: 'fatal', name, hint: NEW_TOKEN_HINT };
    if (ACCOUNT_BLOCKED.has(code)) return { kind: 'fatal', name, hint: ACCOUNT_HINT };
  }
  return { kind: 'transient', name };
}

export function tokenFingerprint(token) {
  return token ? crypto.createHash('sha256').update(token).digest('hex').slice(0, 16) : null;
}

// steam-user would throw these asynchronously (unhandled rejection); check them up front so a
// bad token is a clear, fatal log line and never a crash.
export function checkRefreshToken(token, nowMs = Date.now()) {
  const bad = why => Object.assign(new Error(why), { fatalHint: NEW_TOKEN_HINT, name_: 'TokenInvalid' });
  if (!token) return bad('refresh token file is empty or unreadable');
  const parts = token.split('.');
  if (parts.length !== 3) return bad('refresh token is not a JWT');
  let payload;
  try {
    payload = JSON.parse(Buffer.from(parts[1], 'base64url').toString('utf8'));
  } catch {
    return bad('refresh token payload cannot be decoded');
  }
  if (payload.iss !== 'steam') return bad('token is not a Steam refresh token (issuer is not steam)');
  if (!Array.isArray(payload.aud) || !payload.aud.includes('client')) {
    return bad('token is not valid for the Steam client (audience lacks "client"); create it with auth.mjs');
  }
  if (typeof payload.exp === 'number' && payload.exp * 1000 <= nowMs) {
    return bad(`refresh token expired at ${new Date(payload.exp * 1000).toISOString()}`);
  }
  return null;
}

export function createFileStateStore(filePath, { maxWaitMs = DEFAULTS.fatalRetryMs, now = () => Date.now() } = {}) {
  return {
    load() {
      try {
        const s = JSON.parse(fs.readFileSync(filePath, 'utf8'));
        if (!s || typeof s !== 'object' || !Number.isFinite(s.notBefore)) return null;
        // A clock jump must never lock us out for longer than the longest delay we ever schedule.
        return { ...s, notBefore: Math.min(s.notBefore, now() + maxWaitMs) };
      } catch {
        return null;
      }
    },
    save(state) {
      try {
        fs.mkdirSync(path.dirname(path.resolve(filePath)), { recursive: true });
        const tmp = `${filePath}.tmp.${process.pid}`;
        fs.writeFileSync(tmp, JSON.stringify(state), { mode: 0o600 });
        fs.renameSync(tmp, filePath);
      } catch (err) {
        console.error('[steam] cannot persist reconnect state (restart would not honour the delay):', err?.message || err);
      }
    },
    clear() {
      try { fs.rmSync(filePath, { force: true }); } catch {}
    }
  };
}

const noop = () => {};

export function createSteamConnection({
  createClient,            // () => fresh steam-user client (autoRelogin:false)
  readToken,               // () => refresh token string (throws if unreadable)
  onSession = noop,        // (client) attach app listeners; called once per fresh client
  onLoggedOn = noop,       // (client) after loggedOn
  onLoggedOut = noop,      // () after a logged-in session ended
  store = { load: () => null, save: noop, clear: noop },
  timers = { setTimeout, clearTimeout, now: () => Date.now() },
  random = Math.random,
  log = console,
  options = {}
}) {
  const cfg = { ...DEFAULTS, ...options };
  let current = null;        // the one live session { client, dead, loggedOn, loginTimer, stableTimer }
  let stopped = false;
  let state = 'idle';        // idle | connecting | online | backoff | rate_limited | fatal | stopped
  let retryTimer = null;
  let watchTimer = null;
  let failures = 0;          // consecutive failed attempts; reset only after a stable login
  let rateLimitStrikes = 0;  // reset only after a stable login (persisted across restarts)
  let lastError = null;
  let nextAttemptAt = null;
  let loggedInSince = null;
  let fatalFp = null;        // fingerprint of the token that was fatally rejected

  const now = () => timers.now();
  const clearT = t => { if (t) timers.clearTimeout(t); };

  function clearRetry() {
    clearT(retryTimer); retryTimer = null;
    clearT(watchTimer); watchTimer = null;
    nextAttemptAt = null;
  }

  // Detach a client for good. After this nothing it does can reach us, and a library-internal
  // `this.logOn(true)` (queued by _enqueueLogonAttempt / _logonMsgTimeout) is a no-op.
  function retire(session, reason) {
    if (session.dead) return;
    session.dead = true;
    clearT(session.loginTimer); session.loginTimer = null;
    clearT(session.stableTimer); session.stableTimer = null;
    const wasLoggedOn = session.loggedOn;
    session.loggedOn = false;
    if (current === session) current = null;
    const c = session.client;
    try { c.removeAllListeners?.(); } catch {}
    try { c.chat?.removeAllListeners?.(); } catch {}
    try { c.on?.('error', noop); } catch {}
    try { c.logOn = noop; } catch {}
    try { c.logOff?.(); } catch {}
    if (wasLoggedOn) {
      loggedInSince = null;
      try { onLoggedOut(reason); } catch (err) { log.error('[steam] onLoggedOut failed:', err?.message || err); }
    }
  }

  function jittered(ms, lo) {          // [lo, 1] * ms
    return Math.round(ms * (lo + random() * (1 - lo)));
  }

  function persist(extra) {
    store.save({ version: 1, notBefore: nextAttemptAt, rateLimitStrikes, ...extra });
  }

  function scheduleRetry(kind, err, info) {
    clearRetry();
    failures += 1;
    lastError = info.name;
    let delay;
    if (kind === 'rate_limit') {
      rateLimitStrikes += 1;
      const exp = Math.min(cfg.rateLimitBaseMs * 2 ** (rateLimitStrikes - 1), cfg.rateLimitMaxMs);
      delay = jittered(exp, 0.8);
      state = 'rate_limited';
    } else if (kind === 'fatal') {
      delay = cfg.fatalRetryMs;
      state = 'fatal';
    } else {
      const exp = Math.min(cfg.backoffBaseMs * 2 ** (failures - 1), cfg.backoffMaxMs);
      delay = jittered(exp, 0.5);
      if (kind === 'conflict') delay = Math.max(delay, cfg.conflictMinMs);
      state = 'backoff';
    }
    nextAttemptAt = now() + delay;
    const when = new Date(nextAttemptAt).toISOString();
    if (kind === 'fatal') {
      fatalFp = safeFingerprint();
      persist({ reason: 'fatal', error: info.name, fatalFp });
      log.error(`[steam] FATAL login failure (${info.name}): ${err?.message || ''}`.trim());
      log.error(`[steam] ACTION REQUIRED: ${info.hint}`);
      log.error(`[steam] Not retrying quickly. Watching the token file; next automatic try ${when}.`);
      watchToken();
    } else if (kind === 'rate_limit') {
      persist({ reason: 'rate_limit', error: info.name });
      log.warn(`[steam] rate limited by Steam (${info.name}); waiting ${Math.round(delay / MIN)} min (until ${when}), strike ${rateLimitStrikes}. The wait survives a service restart.`);
    } else {
      if (kind === 'conflict') {
        log.warn(`[steam] session taken over by another login (${info.name}); is the bridge account signed in elsewhere? Waiting at least ${Math.round(cfg.conflictMinMs / MIN)} min.`);
      }
      log.warn(`[steam] login attempt failed (${info.name}); retry #${failures} in ${(delay / 1000).toFixed(1)} s`);
    }
    retryTimer = timers.setTimeout(() => { retryTimer = null; attempt(); }, delay);
  }

  function safeFingerprint() {
    try { return tokenFingerprint(readToken()); } catch { return null; }
  }

  // Fatal state: cheap local poll of the token file so a new token is used within a minute.
  function watchToken() {
    clearT(watchTimer);
    watchTimer = timers.setTimeout(() => {
      watchTimer = null;
      if (stopped || state !== 'fatal') return;
      const fp = safeFingerprint();
      if (fp && fp !== fatalFp) {
        log.info('[steam] token file changed; trying to log in with it');
        clearRetry();
        attempt();
      } else {
        watchToken();
      }
    }, cfg.tokenWatchMs);
  }

  function fail(session, err, forcedKind) {
    if (session.dead || stopped) return;
    const info = classifyFailure(err);
    const kind = forcedKind || info.kind;
    retire(session, info.name);
    scheduleRetry(kind, err, info);
  }

  function attempt() {
    if (stopped) return;
    if (current) return;                                  // hard guard: never two sessions
    clearRetry();

    let token = '';
    let tokenErr = null;
    try {
      token = readToken();
      tokenErr = checkRefreshToken(token, now());
    } catch (err) {
      tokenErr = Object.assign(new Error(`cannot read refresh token: ${err?.message || err}`), { fatalHint: NEW_TOKEN_HINT, name_: 'TokenUnreadable' });
    }
    if (tokenErr) {
      scheduleRetry('fatal', tokenErr, classifyFailure(tokenErr));
      return;
    }

    let client;
    try {
      client = createClient();
    } catch (err) {
      scheduleRetry('transient', err, classifyFailure(err));
      return;
    }
    const session = { client, dead: false, loggedOn: false, loginTimer: null, stableTimer: null };
    current = session;
    state = 'connecting';
    log.info('[steam] logging in...');

    client.on('loggedOn', () => {
      if (session.dead || session.loggedOn) return;
      session.loggedOn = true;
      clearT(session.loginTimer); session.loginTimer = null;
      state = 'online';
      lastError = null;
      loggedInSince = now();
      session.stableTimer = timers.setTimeout(() => {
        session.stableTimer = null;
        if (session.dead) return;
        failures = 0;
        rateLimitStrikes = 0;
        store.clear();
      }, cfg.stableLoginMs);
      try { onLoggedOn(client); } catch (err) { log.error('[steam] onLoggedOn failed:', err?.message || err); }
    });
    client.on('error', err => {
      log.error('[steam] error:', err?.message || err);
      fail(session, err);
    });
    client.on('disconnected', (eresult, msg) => {
      log.warn(`[steam] disconnected (${eresult}): ${msg || ''}`);
      fail(session, Object.assign(new Error(msg || 'disconnected'), { eresult }));
    });
    // No steamGuard listener would make steam-user prompt on stdin, which hangs forever under systemd.
    client.on('steamGuard', () => {
      fail(session, Object.assign(new Error('Steam asked for a Steam Guard code, which a token login cannot give'), { fatalHint: NEW_TOKEN_HINT, name_: 'SteamGuardRequired' }));
    });
    try { onSession(client); } catch (err) { log.error('[steam] onSession failed:', err?.message || err); }

    session.loginTimer = timers.setTimeout(() => {
      session.loginTimer = null;
      log.warn(`[steam] no loggedOn within ${Math.round(cfg.loginTimeoutMs / 1000)} s; abandoning this attempt`);
      fail(session, Object.assign(new Error('login timeout'), { name_: 'LoginTimeout' }), 'transient');
    }, cfg.loginTimeoutMs);

    try {
      client.logOn({ refreshToken: token });
    } catch (err) {
      fail(session, err);
    }
  }

  function start() {
    if (stopped || current || retryTimer || state !== 'idle') return;
    const saved = store.load();
    if (saved && saved.notBefore > now()) {
      rateLimitStrikes = saved.rateLimitStrikes || 0;
      if (saved.reason === 'fatal') {
        const fp = safeFingerprint();
        if (fp && fp !== saved.fatalFp) {
          log.info('[steam] token changed since the last fatal rejection; logging in');
          store.clear();
          attempt();
          return;
        }
        fatalFp = saved.fatalFp || null;
        state = 'fatal';
        log.error(`[steam] previous run was rejected fatally (${saved.error}); not retrying until ${new Date(saved.notBefore).toISOString()} or until the token file changes. ${NEW_TOKEN_HINT}`);
        watchToken();
      } else {
        state = saved.reason === 'rate_limit' ? 'rate_limited' : 'backoff';
        log.warn(`[steam] honouring saved ${saved.reason} delay across restart; first login at ${new Date(saved.notBefore).toISOString()}`);
      }
      lastError = saved.error || null;
      nextAttemptAt = saved.notBefore;
      retryTimer = timers.setTimeout(() => { retryTimer = null; attempt(); }, saved.notBefore - now());
      return;
    }
    attempt();
  }

  function stop() {
    stopped = true;
    state = 'stopped';
    clearRetry();
    if (current) retire(current, 'stopped');
  }

  // An unhandled rejection from steam-user while we are still connecting (e.g. a throw from the
  // async part of logOn) counts as a failed attempt instead of killing the process.
  function reportUnhandled(err) {
    if (current && !current.loggedOn) fail(current, err);
  }

  return {
    start,
    stop,
    reportUnhandled,
    getClient: () => (current && current.loggedOn ? current.client : null),
    isLoggedIn: () => !!(current && current.loggedOn),
    status: () => ({
      state,
      loggedIn: !!(current && current.loggedOn),
      loggedInSince: loggedInSince ? new Date(loggedInSince).toISOString() : null,
      lastError,
      nextAttemptAt: nextAttemptAt ? new Date(nextAttemptAt).toISOString() : null,
      consecutiveFailures: failures
    })
  };
}
