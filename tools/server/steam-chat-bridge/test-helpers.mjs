// Fakes for steam-connection tests. Nothing here touches the network or a real Steam token.
import { EventEmitter } from 'node:events';

export const settle = () => new Promise(resolve => setImmediate(resolve));

// 2026-12-15T23:05:00Z, the incident time.
export const START_MS = Date.UTC(2026, 11, 15, 23, 5, 0);

export function createFakeTimers(start = START_MS) {
  let t = start;
  let seq = 0;
  const queue = new Map();
  return {
    setTimeout(fn, ms) {
      const id = ++seq;
      queue.set(id, { id, at: t + Math.max(0, ms), fn });
      return id;
    },
    clearTimeout(id) { queue.delete(id); },
    now: () => t,
    pending: () => queue.size,
    // Run every timer due within the next `ms`, in order, letting microtasks settle between.
    async advance(ms) {
      const end = t + ms;
      for (;;) {
        const next = [...queue.values()].filter(x => x.at <= end).sort((a, b) => a.at - b.at || a.id - b.id)[0];
        if (!next) break;
        queue.delete(next.id);
        t = Math.max(t, next.at);
        next.fn();
        await settle();
      }
      t = end;
      await settle();
    }
  };
}

export function b64url(obj) {
  return Buffer.from(JSON.stringify(obj)).toString('base64url');
}

// A syntactically valid Steam refresh token (fake: random signature, no real account).
export function makeToken(extra = {}) {
  const payload = { iss: 'steam', sub: '76561190000000000', aud: ['client', 'web'], exp: 2_000_000_000, ...extra };
  return `${b64url({ alg: 'EdDSA', typ: 'JWT' })}.${b64url(payload)}.fakesignature`;
}

export function createLog() {
  const lines = [];
  const mk = level => (...args) => lines.push({ level, text: args.map(String).join(' ') });
  return { info: mk('info'), warn: mk('warn'), error: mk('error'), lines, text: () => lines.map(l => l.text).join('\n') };
}

export function createMemoryStore() {
  let saved = null;
  return {
    load: () => (saved ? { ...saved } : null),
    save: s => { saved = JSON.parse(JSON.stringify(s)); },
    clear: () => { saved = null; },
    peek: () => saved
  };
}

// Models the parts of steam-user 5.3.0 that matter for reconnects (see steam-connection.mjs header):
// - logOn() works in a later tick and fails asynchronously (recorded in world.uncaught, which on
//   real Node is an unhandled rejection = process crash).
// - autoRelogin:true: a non-fatal disconnect emits 'disconnected' and the library itself calls
//   logOn(true) after 1 s. autoRelogin:false: the same disconnect surfaces as an 'error' event.
// - failures surface as 'error' with .eresult.
export class FakeWorld {
  constructor(timers) {
    this.timers = timers;
    this.clients = [];
    this.uncaught = [];
    this.createClient = this.createClient.bind(this);
  }

  createClient(options = {}) {
    const c = new FakeSteamUser(this, options);
    this.clients.push(c);
    return c;
  }

  latest() { return this.clients[this.clients.length - 1]; }

  // Number of clients that are mid-login or logged in.
  active() { return this.clients.filter(c => c._connecting || c.steamID).length; }
}

export class FakeSteamUser extends EventEmitter {
  constructor(world, options) {
    super();
    this.world = world;
    this.options = options;
    this.chat = new EventEmitter();
    this.steamID = null;
    this._connecting = false;
    this.logOnCalls = 0;
    this.logOffCalls = 0;
  }

  logOn(details) {
    this.logOnCalls += 1;
    void details;
    queueMicrotask(() => {
      if (this.steamID) this.world.uncaught.push(new Error('Already logged on, cannot log on again'));
      else if (this._connecting) this.world.uncaught.push(new Error('Already attempting to log on, cannot log on again'));
      else this._connecting = true;
    });
  }

  logOff() {
    this.logOffCalls += 1;
    this._connecting = false;
    this.steamID = null;
  }

  // --- script helpers: what Steam / the library does to this client ---
  loggedOnNow() {
    this._connecting = false;
    this.steamID = { getSteamID64: () => 'fake-steamid' };
    this.emit('loggedOn', {}, null);
  }

  failLogon(eresult, message = `EResult ${eresult}`) {
    this._connecting = false;
    this.emit('error', Object.assign(new Error(message), { eresult }));
  }

  // Steam drops the connection of a logged-in client (the incident: NoConnection).
  dropConnection(eresult = 3, message = 'NoConnection') {
    this.steamID = null;
    if (this.options.autoRelogin) {
      this.emit('disconnected', eresult, message);
      this.world.timers.setTimeout(() => this.logOn(true), 1000);   // library's own relog
    } else {
      this.emit('error', Object.assign(new Error(message), { eresult }));
    }
  }
}

// The reconnect logic that ran live before this fix (bridge.mjs lines ~331-356 of the live copy):
// autoRelogin:true plus our own fixed 8 s timer that calls client.logOn() again.
export function startLegacyReconnect({ createClient, readToken, timers }) {
  const client = createClient({ autoRelogin: true });
  let steamReady = false;
  let reconnectTimer = null;
  const shuttingDown = false;
  function scheduleReconnect() {
    if (shuttingDown || reconnectTimer || steamReady) return;
    reconnectTimer = timers.setTimeout(() => {
      reconnectTimer = null;
      if (shuttingDown || steamReady) return;
      let rt = '';
      try { rt = readToken(); } catch {}
      if (!rt) return;
      try { client.logOn({ refreshToken: rt }); } catch { scheduleReconnect(); }
    }, 8000);
  }
  client.on('loggedOn', () => { steamReady = true; });
  client.on('disconnected', () => { steamReady = false; scheduleReconnect(); });
  client.on('error', () => { steamReady = false; scheduleReconnect(); });
  client.logOn({ refreshToken: readToken() });
  return client;
}
