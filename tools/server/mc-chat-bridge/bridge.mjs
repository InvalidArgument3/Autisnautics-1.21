'use strict';
import { spawn } from 'node:child_process';
import crypto from 'node:crypto';
import fs from 'node:fs';
import http from 'node:http';
import { pathToFileURL } from 'node:url';

// Tails the live and build (mc2) server logs and relays GLOBAL player chat between
// them. Player chat is published to latest.log by kubejs/server_scripts/chatbridge.js
// as:  [chat-bridge] <NAME> <GLOBAL|LOCAL> <message>
// Only GLOBAL is relayed; LOCAL is skipped. ChTR ("chatter") handles chat server-side
// and never logs it, which is why the marker exists.
//
// Preserved from the pre-ChTR bridge:
//   - live /say -> Steam as "[Live] <msg>"
//   - Steam chat POSTed to /steam here -> injected into live AND mc2 (replaces the
//     steamchatbridge mod's 25580 listener)
//   - live player chat -> build (tagged [main]) and -> Steam as "[main] <name>: <msg>"
//   - build player chat -> live (tagged [mc2]) and -> Steam as "[mc2] <name>: <msg>"

const LIVE_LOG = '/opt/minecraft/server/logs/latest.log';
const REMOTE_HOST = 'root@192.168.1.111';
const SSH_KEY = '/root/.ssh/id_ed25519_bridge';
const REMOTE_LOG = '/opt/minecraft/server/logs/latest.log';

// Steam daemon (single Steam account) on localhost; post MC chat/system here to relay to Steam.
const STEAM_ENV = '/etc/steam-chat-bridge/env';
const STEAM_URL = 'http://127.0.0.1:25581/mc';

// Steam -> MC ingest endpoint (replaces the mod's 25580 listener). The Steam daemon
// POSTs {who,msg} here; this process injects "[Steam] who: msg" into both servers.
const STEAM_INJECT_HOST = '127.0.0.1';
const STEAM_INJECT_PORT = Number(process.env.MCCHAT_STEAM_PORT || 25582);
const MAX_STEAM_BODY = 8192;

// Published by kubejs/server_scripts/chatbridge.js. KubeJS prepends the script
// path and line to the console line, so the real log line looks like:
// "... [KubeJS Server/]: server_scripts:chatbridge.js#22: [chat-bridge] <NAME> <GLOBAL|LOCAL> <message>".
// Requiring "]: " before the script path (the log4j logger delimiter) stops a
// player spoofing a relay by typing "[chat-bridge] ..." inside a normal message.
export const RE_MARKER = /(?:\]: |^)(?:[^\s:]+:)*?(?:chatbridge\.js#\d+: )?\[chat-bridge\] (\S+) (GLOBAL|LOCAL) (.*)$/;
// Legacy fallbacks: ChatReworked (removed in 0.1.137) and vanilla. Under ChTR these
// do not fire for player chat (ChTR cancels ServerChatEvent), but they keep the bridge
// working if ChTR/KubeJS is ever removed. The marker and a vanilla line for the same
// event arrive within the same tick, so a short dedupe window stops a double relay.
const RE_CR = /\[ChatReworked\/\]: ([A-Za-z0-9_]{3,16}): (.*)$/;
const RE_VAN = /\[Server thread\/INFO\]: ([A-Za-z0-9_]{3,16}): (.*)$/;
// Steam messages as injected into live MC by the steam mod: "[Steam] <who>: <msg>"
const RE_STEAM = /\[Server thread\/INFO\]: \[Steam\] (.*)$/;
// Server /say broadcasts: "[Server] <msg>"
const RE_SAY = /\[net\.minecraft\.server\.MinecraftServer\/\]: \[Server\] (.*)$/;

// Live player-pop tracking (for the Steam presence label via /health).
const RE_JOINED = /: (\S+) joined the game$/;
const RE_LEFT = /: (\S+) left the game$/;
const RE_LIST = /There are (\d+) of a max of (\d+) players online(?:: (.*))?$/;
const liveOnline = new Set();
function readServerMaxPlayers() {
  try {
    const t = fs.readFileSync('/opt/minecraft/server/server.properties', 'utf8');
    const m = t.match(/^max-players=(\d+)/m);
    if (m) return parseInt(m[1], 10);
  } catch (e) {}
  return 20;
}
let liveMaxPlayers = Number(process.env.MC_MAX_PLAYERS || 0) || readServerMaxPlayers();
function playerStats() {
  return { online: liveOnline.size, max: liveMaxPlayers, players: [...liveOnline] };
}
function requestLivePlayerList() {
  const p = spawn('runuser', ['-u', 'minecraft', '--', 'screen', '-S', 'mc', '-X', 'stuff', 'list\n'], { stdio: 'ignore' });
  p.on('error', e => log('player list request error ' + e.message));
}

const DEDUPE_MS = 1000;
const recent = new Map(); // "name\u0000msg" -> expiry

function markRelayed(name, msg) {
  const now = Date.now();
  if (recent.size > 256) {
    for (const [k, exp] of recent) if (exp <= now) recent.delete(k);
  }
  recent.set(name + '\u0000' + msg, now + DEDUPE_MS);
}

function wasRelayed(name, msg) {
  const exp = recent.get(name + '\u0000' + msg);
  return exp !== undefined && exp > Date.now();
}

let STEAM_TOKEN = '';
try {
  const e = fs.readFileSync(STEAM_ENV, 'utf8');
  const m = e.match(/^\s*STEAMBRIDGE_TOKEN\s*=\s*(.*)$/m);
  STEAM_TOKEN = m ? m[1].trim().replace(/^["']|["']$/g, '') : '';
} catch (e) {}

function log(s) { try { console.log(new Date().toISOString() + ' ' + s); } catch (e) {} }

export function validToken(expected, supplied) {
  if (!expected || typeof supplied !== 'string') return false;
  const a = Buffer.from(expected, 'utf8');
  const b = Buffer.from(supplied, 'utf8');
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

function postSteam(message) {
  if (!STEAM_TOKEN || !message) return;
  fetch(STEAM_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-Bridge-Token': STEAM_TOKEN },
    body: JSON.stringify({ type: 'system', message: message })
  }).then(r => { if (!r.ok) log('steam post HTTP ' + r.status); }).catch(e => log('steam post error ' + e.message));
}

function comp(tag, color, name, msg) {
  return JSON.stringify([
    { text: tag + ' ', color },
    { text: name + ': ', color: 'white' },
    { text: msg, color: 'gray' }
  ]);
}

// Strip control chars / section signs and collapse whitespace so a Steam message
// cannot break out of the tellraw JSON or the `screen ... stuff` command line.
export function sanitizeField(value, max) {
  return String(value == null ? '' : value)
    .replace(/[\u0000-\u001f\u007f\u00a7]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, max);
}

// Discord webhook relay (one-way MC -> Discord, env-gated, failure-isolated).
const DISCORD_WEBHOOK_URL = process.env.DISCORD_WEBHOOK_URL || '';
const DISCORD_RELAY_MC2 = process.env.DISCORD_RELAY_MC2 === '1';
export function buildDiscordPayload(tag, name, msg) {
  let content = '[' + tag + '] ' + sanitizeField(name, 64) + ': ' + sanitizeField(msg, 10000);
  if (content.length > 1900) content = content.slice(0, 1900);
  return { username: 'Autisnautics', content, allowed_mentions: { parse: [] } };
}
async function postDiscordPayload(payload, webhookUrl, fetchFn) {
  if (!webhookUrl) return null;
  try {
    const ctrl = new AbortController();
    const t = setTimeout(() => ctrl.abort(), 5000);
    try {
      const r = await fetchFn(webhookUrl, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload), signal: ctrl.signal });
      log('discord post HTTP ' + r.status);
      return r.status;
    } finally { clearTimeout(t); }
  } catch (e) { log('discord post error ' + e.message); return null; }
}
export async function postDiscordText(text, webhookUrl = DISCORD_WEBHOOK_URL, fetchFn = fetch) {
  if (webhookUrl && typeof webhookUrl === 'object') { fetchFn = webhookUrl.fetchFn || fetch; webhookUrl = webhookUrl.webhookUrl || DISCORD_WEBHOOK_URL; }
  let content = sanitizeField(text, 10000);
  if (content.length > 1900) content = content.slice(0, 1900);
  if (!content) return null;
  return postDiscordPayload({ username: 'Autisnautics', content, allowed_mentions: { parse: [] } }, webhookUrl, fetchFn);
}
export async function postDiscord(tag, name, msg, webhookUrl = DISCORD_WEBHOOK_URL, fetchFn = fetch) {
  return postDiscordPayload(buildDiscordPayload(tag, name, msg), webhookUrl, fetchFn);
}

// System lines (death / lifecycle) relayed to Steam+Discord. Anchored to the
// log4j message after the logger delimiter so player chat mentioning death
// words mid-sentence never classifies. Real samples (2026-12-12 live log):
//   [MinecraftServer/]: AngelEnvy was slain by Warden
//   [MinecraftServer/]: Bazul fell from a high place
//   [LivingEntity/]: Named entity InfectedPlayer[...] died: NAME froze to death
//   [DedicatedServer/]: Starting minecraft server version 1.21.1 / Done (9.243s)! ...
const RE_MSG = /\]: (.*)$/;
const RE_DEATH_SUFFIX = '(?:was slain by .+|was killed by .+|was killed|was shot by .+|was skewered by .+|was impaled by .+|was pummeled by .+|was fireballed by .+|was stung to death|was blown up by .+|blew up|fell from a high place|fell off a ladder|hit the ground too hard|drowned|burned to death|went up in flames|was scorched to death|froze to death|starved to death|suffocated in a wall|was squished to death|experienced kinetic energy|died|was swept away by a wave|walked into danger intentionally|turned to goo by .+|was turned to goo by .+|suffocated)';
const RE_DEATH = new RegExp('^([A-Za-z0-9_]{3,16} ' + RE_DEATH_SUFFIX + ')$');
const RE_DEATH_NAMED = new RegExp('^Named entity .* died: ([A-Za-z0-9_]{3,16} ' + RE_DEATH_SUFFIX + ')$');
const RE_LIFECYCLE = /^(Starting minecraft server\b.*|Done \([^)]*\)!.*|Stopping server)$/;
export function classifySystemLine(line) {
  const mm = RE_MSG.exec(String(line));
  if (!mm) return null;
  const msg = mm[1].trim();
  const named = RE_DEATH_NAMED.exec(msg);
  if (named) return { kind: 'death', text: named[1] };
  if (RE_DEATH.test(msg)) return { kind: 'death', text: msg };
  if (RE_LIFECYCLE.test(msg)) return { kind: 'lifecycle', text: msg };
  return null;
}
export function systemLineText(origin, line) {
  const c = classifySystemLine(line);
  if (!c) return null;
  return { ...c, text: (origin === 'live' ? '[Live] ' : '[mc2] ') + sanitizeField(c.text, 1900) };
}
export function relaySystemLine(origin, line, { postSteamFn = postSteam, postDiscordTextFn = postDiscordText, relayMc2Discord = DISCORD_RELAY_MC2 } = {}) {
  const c = systemLineText(origin, line);
  if (!c) return null;
  try { postSteamFn(c.text); } catch (e) { log('steam post error ' + e.message); }
  if (origin === 'live' || relayMc2Discord) {
    try { const r = postDiscordTextFn(c.text); if (r && r.catch) r.catch(e => log('discord post error ' + e.message)); } catch (e) { log('discord post error ' + e.message); }
  }
  log(c.kind + '->steam+discord: ' + c.text.slice(0, 80));
  return c;
}

export function steamTellraw(who, msg) {
  return 'tellraw @a ' + comp('[Steam]', 'blue', who, msg);
}

// Discord -> MC ingest (item 175). Token comes from DISCORD_BRIDGE_TOKEN in
// /etc/discord-chat-bridge/env, loaded into this process via the unit drop-in
// EnvironmentFile (same file the webhook config already lives in). mc2 injection
// is opt-in via DISCORD_MC_INJECT_MC2=1 (default OFF).
const DISCORD_BRIDGE_TOKEN = process.env.DISCORD_BRIDGE_TOKEN || '';
const DISCORD_MC_INJECT_MC2 = process.env.DISCORD_MC_INJECT_MC2 === '1';
// Cross-relay ingest between Discord and Steam (default ON; set to 0 to disable).
const CROSSPOST_ENABLED = process.env.DISCORD_STEAM_CROSSPOST !== '0';

export function discordTellraw(who, msg) {
  return 'tellraw @a ' + comp('[Discord]', 'light_purple', who, msg);
}

export function createDiscordInjector({ injectLive, injectBuild, injectMc2 = DISCORD_MC_INJECT_MC2, crosspost = null }) {
  return function injectDiscord({ who, msg }) {
    const tellraw = discordTellraw(who, msg);
    injectLive(tellraw);
    if (injectMc2) injectBuild(tellraw);
    log('discord->live' + (injectMc2 ? '+mc2' : '') + ' [' + who + ']');
    if (crosspost) {
      try { crosspost({ who, msg }); log('discord->steam [' + who + ']'); }
      catch (e) { log('discord->steam crosspost error ' + e.message); }
    }
  };
}

// Steam -> MC injection targets both servers. Injected for tests; bound to the
// real local/remote injectors in startSteamServer().
export function createSteamInjector({ injectLive, injectBuild, crosspost = null }) {
  return function injectSteam({ who, msg }) {
    const tellraw = steamTellraw(who, msg);
    injectLive(tellraw);
    injectBuild(tellraw);
    log('steam->live+build [' + who + ']');
    if (crosspost) {
      try { crosspost({ who, msg }); log('steam->discord [' + who + ']'); }
      catch (e) { log('steam->discord crosspost error ' + e.message); }
    }
  };
}

export function createSteamHandler({ token, onSteam, maxBodyBytes = MAX_STEAM_BODY, getPlayerStats = playerStats, path = '/steam', onEvent = null, requireToken = false } = {}) {
  const emit = onEvent || onSteam;
  return (req, res) => {
    const url = (req.url || '').split('?')[0];
    if (url === '/health' && req.method === 'GET') {
      let stats;
      try { stats = getPlayerStats(); } catch (e) { stats = { online: 0, max: liveMaxPlayers, players: [] }; }
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ ok: true, online: stats.online, max: stats.max, players: stats.players }));
      return;
    }
    if (url !== path || req.method !== 'POST') {
      res.writeHead(404, { 'Content-Type': 'application/json' });
      res.end('{"error":"not_found"}');
      return;
    }
    if ((requireToken || token) && (!token || !validToken(token, req.headers['x-bridge-token']))) {
      res.writeHead(401, { 'Content-Type': 'application/json' });
      res.end('{"error":"unauthorized"}');
      return;
    }

    let size = 0;
    const chunks = [];
    req.on('data', chunk => {
      size += chunk.length;
      if (size > maxBodyBytes) {
        res.writeHead(413, { 'Content-Type': 'application/json' });
        res.end('{"error":"payload_too_large"}');
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (res.writableEnded) return;
      let evt;
      try {
        evt = JSON.parse(Buffer.concat(chunks).toString('utf8'));
      } catch {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end('{"error":"invalid_json"}');
        return;
      }
      // The daemon sends {sender,message}; accept {who,msg} too.
      const who = sanitizeField(evt.who ?? evt.sender, 64);
      const msg = sanitizeField(evt.msg ?? evt.message, 500);
      if (who && msg) {
        try { emit({ who, msg }); } catch (e) { log(path + ' handler error ' + e.message); }
      }
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end('{"ok":true}');
    });
  };
}

function injectLocal(tellraw) {
  const p = spawn('runuser', ['-u', 'minecraft', '--', 'screen', '-S', 'mc', '-X', 'stuff', tellraw + '\n'], { stdio: 'ignore' });
  p.on('error', e => log('injectLocal error ' + e.message));
}

function injectRemote(tellraw) {
  const b64 = Buffer.from(tellraw, 'utf8').toString('base64');
  const remoteCmd = 'pct exec 102 -- runuser -u minecraft -- screen -S mc -X stuff "$(echo ' + b64 + ' | base64 -d)"$' + "'\\n'";
  const p = spawn('ssh', ['-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', '-i', SSH_KEY, REMOTE_HOST, remoteCmd], { stdio: ['ignore', 'pipe', 'pipe'] });
  let se = '';
  p.stderr.on('data', d => { se += d.toString(); });
  p.on('exit', code => { if (code !== 0) log('injectRemote exit ' + code + ' stderr=' + se.trim()); });
  p.on('error', e => log('injectRemote error ' + e.message));
}

// Relay one player-chat line from its origin server to the other one and Steam.
function relayPlayerChat(origin, name, msg) {
  if (!msg) return;
  if (/^\[(main|mc2)\]/.test(msg)) return;   // loop guard
  if (wasRelayed(name, msg)) return;
  markRelayed(name, msg);

  if (origin === 'live') {
    log('relay live->build [' + name + ']');
    injectRemote('tellraw @a ' + comp('[main]', 'gold', name, msg));
    postSteam('[main] ' + name + ': ' + msg);   // live chat -> Steam, tagged [main]
    postDiscord('main', name, msg);
  } else {
    log('relay build->live [' + name + ']');
    injectLocal('tellraw @a ' + comp('[mc2]', 'aqua', name, msg));
    postSteam('[mc2] ' + name + ': ' + msg);   // mc2 chat -> Steam, tagged [mc2]
    if (DISCORD_RELAY_MC2) postDiscord('mc2', name, msg); // disabled pending owner decision
  }
}

export function createLineHandler({ origin, postSteamFn = postSteam, postDiscordFn = postDiscord, postDiscordTextFn = postDiscordText, relayPlayerChatFn = null, relayMc2Discord = DISCORD_RELAY_MC2 } = {}) {
  const relay = relayPlayerChatFn || ((o,n,m) => relayPlayerChat(o,n,m));
  return function (line) {
    if (origin === 'live') {
      const joined = RE_JOINED.exec(line);
      if (joined) { liveOnline.add(joined[1]); return; }
      const left = RE_LEFT.exec(line);
      if (left) { liveOnline.delete(left[1]); return; }
      const list = RE_LIST.exec(line);
      if (list) {
        liveOnline.clear();
        if (list[3]) for (const n of list[3].split(', ')) if (n.trim()) liveOnline.add(n.trim());
        const mx = parseInt(list[2], 10);
        if (Number.isFinite(mx) && mx > 0) liveMaxPlayers = mx;
        return;
      }
    }
    const mk = RE_MARKER.exec(line);
    if (mk) {
      if (mk[2] === 'GLOBAL') relay(origin, mk[1], mk[3]);
      else if (origin === 'live') {
        try { postSteamFn('[main] ' + mk[1] + ': ' + mk[3]); } catch (e) { log('steam post error ' + e.message); }
        try { const r = postDiscordFn('main', mk[1], mk[3]); if (r && r.catch) r.catch(e => log('discord post error ' + e.message)); } catch (e) { log('discord post error ' + e.message); }
      }
      return;
    }
    const say = RE_SAY.exec(line);
    if (say) {
      if (origin === 'live') {
        log('say->steam: ' + say[1].slice(0, 80)); log('say->discord: ' + say[1].slice(0, 80));
        try { postSteamFn('[Live] ' + say[1]); } catch (e) { log('steam post error ' + e.message); }
        try { const r = postDiscordTextFn('[Live] ' + say[1]); if (r && r.catch) r.catch(e => log('discord post error ' + e.message)); } catch (e) { log('discord post error ' + e.message); }
      }
      return;
    }
    // System (death/lifecycle) before legacy fallbacks so death lines never hit player path.
    if (relaySystemLine(origin, line, { postSteamFn, postDiscordTextFn, relayMc2Discord })) return;
    const s = RE_STEAM.exec(line);
    if (s) {
      if (origin === 'live') {
        const payload = JSON.stringify([{ text: '[Steam] ', color: 'blue' }, { text: s[1], color: 'white' }]);
        injectRemote('tellraw @a ' + payload);
      }
      return;
    }
    const m = RE_CR.exec(line) || RE_VAN.exec(line);
    if (!m) return;
    relay(origin, m[1], m[2]);
  };
}
function handler(origin) { return createLineHandler({ origin }); }

const buf = { live: '', build: '' };
function feed(which, chunk, h) {
  buf[which] += chunk;
  let i;
  while ((i = buf[which].indexOf('\n')) >= 0) {
    const line = buf[which].slice(0, i);
    buf[which] = buf[which].slice(i + 1);
    try { h(line); } catch (e) { log('handler error ' + e.message); }
  }
}

function startLocal() {
  const h = handler('live');
  const t = spawn('tail', ['-n', '0', '-F', LIVE_LOG]);
  t.stdout.on('data', d => feed('live', d.toString(), h));
  t.stderr.on('data', () => {});
  t.on('exit', () => { log('local tail exited, restart'); setTimeout(startLocal, 3000); });
  log('local tail started (live)');
}

function startRemote() {
  const h = handler('build');
  const t = spawn('ssh', ['-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=no', '-o', 'ServerAliveInterval=30', '-i', SSH_KEY, REMOTE_HOST, 'pct exec 102 -- tail -n 0 -F ' + REMOTE_LOG]);
  t.stdout.on('data', d => feed('build', d.toString(), h));
  t.stderr.on('data', d => { const s = d.toString().trim(); if (s) log('remote stderr: ' + s); });
  t.on('exit', () => { log('remote tail exited, restart'); setTimeout(startRemote, 5000); });
  log('remote tail started (build)');
}

export function createDiscordHandler(opts = {}) {
  return createSteamHandler({ ...opts, path: '/discord', requireToken: true });
}

function startSteamServer() {
  // Loop-safe: injected tellraw never emits [chat-bridge] lines; Discord daemon drops
  // webhook/bot messages and Steam daemon drops its own SteamID messages.
  const injectSteam = createSteamInjector({ injectLive: injectLocal, injectBuild: injectRemote, crosspost: CROSSPOST_ENABLED ? (evt => postDiscord('Steam', evt.who, evt.msg)) : null });
  const injectDiscord = createDiscordInjector({ injectLive: injectLocal, injectBuild: injectRemote, crosspost: CROSSPOST_ENABLED ? (evt => postSteam('[Discord] ' + evt.who + ': ' + evt.msg)) : null });
  const steamHandler = createSteamHandler({ token: STEAM_TOKEN, onSteam: evt => injectSteam(evt) });
  const discordHandler = createDiscordHandler({ token: DISCORD_BRIDGE_TOKEN, onEvent: evt => injectDiscord(evt) });
  const server = http.createServer((req, res) => {
    const url = (req.url || '').split('?')[0];
    if (url === '/discord') return discordHandler(req, res);
    return steamHandler(req, res);
  });
  server.on('error', e => log('steam endpoint error ' + e.message));
  server.listen(STEAM_INJECT_PORT, STEAM_INJECT_HOST, () => {
    log('steam endpoint listening on http://' + STEAM_INJECT_HOST + ':' + STEAM_INJECT_PORT + '/steam');
  });
  return server;
}

function main() {
  process.on('uncaughtException', e => log('uncaught ' + e.stack));
  startLocal();
  startRemote();
  startSteamServer();
  requestLivePlayerList();
  setInterval(requestLivePlayerList, 60000).unref?.();
  log('mc chat bridge up (GLOBAL live<->build via [chat-bridge], LOCAL skipped; say->steam, steam->live+build)');
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  if (process.argv.includes('--selftest-discord')) {
    const st = await postDiscord('main', 'BridgeTest', 'discord bridge test (item 173 phase 1)');
    console.log('discord selftest status=' + (st === null ? 'none' : st));
    process.exit(st === null ? 1 : 0);
  }
  main();
}
