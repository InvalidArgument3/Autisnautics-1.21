#!/usr/bin/env node
// Headless Steam Chat <-> Minecraft (NeoForge loopback HTTP) bridge daemon.

import crypto from 'node:crypto';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import SteamUser from 'steam-user';
import { createFileStateStore, createSteamConnection } from './steam-connection.mjs';

const MAX_BODY_BYTES = 4096;
const MAX_STEAM_CHUNK = 1800;
const COALESCE_MS = 750;
const MIN_SEND_INTERVAL_MS = 1200;
const PERSONA_TTL_MS = 10 * 60 * 1000;
export const PRESENCE_REFRESH_MS = 30000;
export const NONSTEAM_GAME_ID = '15190414816125648896';

// Format the Steam "playing" label, e.g. "Autisnautics 1.21 (3/20)".
export function formatPresenceGameName(baseName, stats) {
  const base = String(baseName || '').trim() || 'Autisnautics 1.21';
  const online = Number(stats?.online);
  const max = Number(stats?.max);
  if (Number.isFinite(online) && Number.isFinite(max) && max > 0) {
    return `${base} (${Math.max(0, Math.floor(online))}/${Math.floor(max)})`;
  }
  return base;
}

export function validToken(expected, supplied) {
  if (!expected || typeof supplied !== 'string') return false;
  const a = Buffer.from(expected, 'utf8');
  const b = Buffer.from(supplied, 'utf8');
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

export function formatMcEvent(evt) {
  if (!evt || typeof evt.type !== 'string') return null;
  const player = typeof evt.player === 'string' ? evt.player.trim() : '';
  const message = typeof evt.message === 'string' ? evt.message.trim() : '';
  switch (evt.type) {
    case 'chat':
      return player && message ? `<${player}> ${message}` : null;
    case 'join':
      return player ? `[+] ${player} joined` : null;
    case 'leave':
      return player ? `[-] ${player} left` : null;
    case 'death':
      return message ? `[x] ${message}` : (player ? `[x] ${player} died` : null);
    case 'status':
      return message ? `[MC] ${message}` : null;
    case 'system':
      return message || null;
    default:
      return null;
  }
}

export function createCoalescingQueue(sendFn, { coalesceMs = COALESCE_MS, minIntervalMs = MIN_SEND_INTERVAL_MS } = {}) {
  const pending = [];
  let timer = null;
  let sending = false;
  let lastSentAt = 0;

  async function flush() {
    if (sending || pending.length === 0) return;
    const wait = minIntervalMs - (Date.now() - lastSentAt);
    if (wait > 0) {
      timer = setTimeout(flush, wait);
      return;
    }

    sending = true;
    timer = null;

    // Pack as many queued lines as fit under MAX_STEAM_CHUNK
    const batch = [];
    let len = 0;
    while (pending.length > 0) {
      const next = pending[0];
      const added = batch.length === 0 ? next.length : next.length + 1;
      if (batch.length > 0 && len + added > MAX_STEAM_CHUNK) break;
      batch.push(pending.shift());
      len += added;
    }

    const payload = batch.join('\n').slice(0, MAX_STEAM_CHUNK);
    try {
      await sendFn(payload, batch.length);
      lastSentAt = Date.now();
    } catch (err) {
      console.error('[steam] send failed:', err?.message || err);
    } finally {
      sending = false;
      if (pending.length > 0) {
        timer = setTimeout(flush, minIntervalMs);
      }
    }
  }

  return {
    push(line) {
      if (!line) return;
      if (pending.length >= 64) pending.shift();
      pending.push(line);
      if (!sending && !timer) {
        timer = setTimeout(flush, coalesceMs);
      }
    },
    size: () => pending.length,
    stop() {
      if (timer) clearTimeout(timer);
      timer = null;
      pending.length = 0;
    }
  };
}

export function createMcHttpHandler({ token, onEvent, getHealth }) {
  return (req, res) => {
    if (req.url === '/health' && req.method === 'GET') {
      // Existing callers only look at the status code / `ok`; `steam` is additive.
      let body = { ok: true };
      try { if (getHealth) body = { ok: true, ...getHealth() }; } catch {}
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify(body));
      return;
    }
    if (req.url !== '/mc' || req.method !== 'POST') {
      res.writeHead(404, { 'Content-Type': 'application/json' });
      res.end('{"error":"not_found"}');
      return;
    }
    if (!validToken(token, req.headers['x-bridge-token'])) {
      res.writeHead(401, { 'Content-Type': 'application/json' });
      res.end('{"error":"unauthorized"}');
      return;
    }

    let size = 0;
    const chunks = [];
    req.on('data', chunk => {
      size += chunk.length;
      if (size > MAX_BODY_BYTES) {
        res.writeHead(413, { 'Content-Type': 'application/json' });
        res.end('{"error":"payload_too_large"}');
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (res.writableEnded) return;
      try {
        const evt = JSON.parse(Buffer.concat(chunks).toString('utf8'));
        onEvent(evt);
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end('{"ok":true}');
      } catch {
        res.writeHead(400, { 'Content-Type': 'application/json' });
        res.end('{"error":"invalid_json"}');
      }
    });
  };
}

function saveTokenAtomic(filePath, token) {
  fs.mkdirSync(path.dirname(path.resolve(filePath)), { recursive: true });
  const tmp = `${filePath}.tmp.${process.pid}`;
  fs.writeFileSync(tmp, `${token.trim()}\n`, { mode: 0o600 });
  fs.renameSync(tmp, filePath);
  try { fs.chmodSync(filePath, 0o600); } catch {}
}

// Counts MC->Steam lines dropped while Steam is logged out. Only counts: no per-line logging and
// never any message text. Lines are not replayed after login.
export function createDropTracker(log = console) {
  let total = 0;
  let outage = 0;
  return {
    drop(count = 1) {
      total += count;
      if (outage === 0) log.warn('[steam] logged out: dropping MC->Steam messages; the count is logged on reconnect');
      outage += count;
    },
    // Call after (re)login; logs the summary once and starts a fresh outage count.
    summarize() {
      if (outage > 0) log.warn(`[steam] dropped ${outage} MC->Steam message(s) while logged out (not replayed)`);
      outage = 0;
    },
    total: () => total
  };
}

// True when a Steam sender must be ignored: listed in the block file, or persona name matches
// the optional STEAM_BLOCK_NAME_REGEX (case-insensitive). Plain substring match on the block
// file, same as before.
export function isBlockedSender({ blockedText, sid, sender, nameRegex }) {
  if (sid && String(blockedText || '').indexOf(sid) >= 0) return true;
  return !!(nameRegex && nameRegex.test(String(sender)));
}

function startDaemon() {
  const token = (process.env.STEAMBRIDGE_TOKEN || '').trim();
  if (!token) {
    console.error('STEAMBRIDGE_TOKEN is required.');
    process.exit(1);
  }

  const tokenFile = process.env.STEAM_TOKEN_FILE || '/var/lib/steam-chat-bridge/refresh_token';
  if (!fs.existsSync(tokenFile)) {
    console.error(`Missing Steam refresh token at ${tokenFile}. Run: node auth.mjs --out ${tokenFile}`);
    process.exit(1);
  }
  if (!fs.readFileSync(tokenFile, 'utf8').trim()) {
    console.error(`Empty Steam refresh token file: ${tokenFile}`);
    process.exit(1);
  }
  // Survives restarts so a rate-limit (or fatal-auth) wait is not bypassed by systemd restarting us.
  const stateFile = process.env.STEAM_STATE_FILE || path.join(path.dirname(path.resolve(tokenFile)), 'reconnect-state.json');

  const groupId = (process.env.STEAM_CHAT_GROUP_ID || '').trim();
  const chatId = (process.env.STEAM_CHAT_ID || '').trim();
  const dmAllowlist = new Set(
    (process.env.STEAM_DM_ALLOWLIST || '')
      .split(',')
      .map(s => s.trim())
      .filter(Boolean)
  );
  if ((!groupId || !chatId) && dmAllowlist.size === 0) {
    console.error('Set STEAM_CHAT_GROUP_ID + STEAM_CHAT_ID (or STEAM_DM_ALLOWLIST).');
    process.exit(1);
  }

  const listenPort = Number(process.env.STEAMBRIDGE_LISTEN_PORT || 25581);
  // Accept a bare base URL (http://127.0.0.1:25580) or the full /steam endpoint.
  const mcUrl = (process.env.STEAMBRIDGE_MC_URL || 'http://127.0.0.1:25580').replace(/\/+$/, '');
  const mcEndpoint = /\/steam$/.test(mcUrl) ? mcUrl : mcUrl + '/steam';
  const mcHealthUrl = new URL('/health', mcEndpoint).href;
  const gameName = (process.env.STEAM_GAME_NAME ?? 'Autisnautics 1.21').trim();
  const autoAcceptFriends = process.env.STEAM_AUTO_ACCEPT_FRIENDS === 'true';

  // Moderation of inbound Steam chat. Values come from the service env, never from the repo.
  const blockFile = process.env.STEAM_BLOCK_FILE ?? '/opt/steam-chat-bridge/block_ids.txt';
  const inboundLogFile = process.env.STEAM_INBOUND_LOG ?? '/opt/minecraft/steam_in.log';
  let blockNameRegex = null;
  if ((process.env.STEAM_BLOCK_NAME_REGEX || '').trim()) {
    try {
      blockNameRegex = new RegExp(process.env.STEAM_BLOCK_NAME_REGEX.trim(), 'i');
    } catch (err) {
      console.error('Invalid STEAM_BLOCK_NAME_REGEX:', err.message);
      process.exit(1);
    }
  }

  const personaCache = new Map();
  const drops = createDropTracker();

  async function resolveName(steamIdObj, client) {
    const sid64 = typeof steamIdObj === 'string' ? steamIdObj : steamIdObj.getSteamID64();
    const cached = personaCache.get(sid64);
    if (cached && cached.exp > Date.now()) return cached.name;

    const existing = client.users?.[sid64]?.player_name;
    if (existing) {
      personaCache.set(sid64, { name: existing, exp: Date.now() + PERSONA_TTL_MS });
      return existing;
    }

    try {
      const res = await client.getPersonas([sid64]);
      const name = res?.personas?.[sid64]?.player_name || sid64;
      personaCache.set(sid64, { name, exp: Date.now() + PERSONA_TTL_MS });
      return name;
    } catch {
      return sid64;
    }
  }

  async function postToMc(sender, message) {
    try {
      const res = await fetch(mcEndpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-Bridge-Token': token },
        body: JSON.stringify({ sender, message }),
        signal: AbortSignal.timeout(3000)
      });
      if (!res.ok) console.warn(`[mc] POST /steam -> HTTP ${res.status}`);
    } catch (err) {
      console.warn('[mc] POST /steam failed:', err?.message || err);
    }
  }

  async function fetchHealth() {
    const res = await fetch(mcHealthUrl, {
      headers: { 'X-Bridge-Token': token },
      signal: AbortSignal.timeout(2000)
    });
    if (!res.ok) throw new Error('HTTP ' + res.status);
    return res.json();
  }

  async function fetchOnlineSummary() {
    try {
      const data = await fetchHealth();
      const list = Array.isArray(data.players) && data.players.length > 0
        ? data.players.join(', ')
        : 'nobody';
      return `[MC] Online (${data.online}/${data.max}): ${list}`;
    } catch {
      return '[MC] Server offline';
    }
  }

  // Receives the number of queued lines per batch. While logged out the batch is dropped (no
  // replay, by design) and only counted: never log per line or message text.
  async function sendToSteam(text, count = 1) {
    const client = conn.getClient();
    if (!client) {
      drops.drop(count);
      return;
    }
    if (groupId && chatId) {
      await client.chat.sendChatMessage(groupId, chatId, text);
    }
    for (const sid of dmAllowlist) {
      await client.chat.sendFriendMessage(sid, text, { containsBbCode: false });
    }
  }

  const queue = createCoalescingQueue(sendToSteam);
  let presenceTimer = null;
  let lastPresenceLabel = null;
  async function updatePresence(force = false) {
    const client = conn.getClient();
    if (!client || !gameName) return;
    let label = gameName;
    try {
      const stats = await fetchHealth();
      label = formatPresenceGameName(gameName, stats);
    } catch (e) {
      console.warn('[presence] health check failed:', e?.message || e);
    }
    if (conn.getClient() !== client) return; // logged out while the health check was running
    if (!force && label === lastPresenceLabel) return;
    lastPresenceLabel = label;
    client.gamesPlayed([{ game_id: NONSTEAM_GAME_ID, game_extra_info: label }]);
    console.log('[steam] presence:', label);
  }
  function startPresenceUpdates() {
    if (presenceTimer) return;
    updatePresence(true).catch(() => {});
    presenceTimer = setInterval(() => { updatePresence().catch(() => {}); }, PRESENCE_REFRESH_MS);
    presenceTimer.unref?.();
  }
  function stopPresenceUpdates() {
    if (presenceTimer) { clearInterval(presenceTimer); presenceTimer = null; }
    lastPresenceLabel = null;
  }

  async function handleIncomingSteam(client, senderSteamId, rawText, replyFn) {
    const text = (rawText || '').trim();
    if (!text) return;
    if (text === '!players' || text === '!online') {
      const summary = await fetchOnlineSummary();
      await replyFn(summary);
      return;
    }
    const sender = await resolveName(senderSteamId, client);
    const sid = (senderSteamId && senderSteamId.getSteamID64) ? senderSteamId.getSteamID64() : String(senderSteamId);
    if (inboundLogFile) {
      try { fs.appendFileSync(inboundLogFile, new Date().toISOString() + ' ' + sid + ' | ' + sender + ' | ' + text + '\n'); } catch {}
    }
    let blockedText = '';
    if (blockFile) {
      try { blockedText = fs.readFileSync(blockFile, 'utf8'); } catch {}
    }
    if (isBlockedSender({ blockedText, sid, sender, nameRegex: blockNameRegex })) {
      if (blockFile && blockedText.indexOf(sid) < 0) {
        try { fs.appendFileSync(blockFile, sid + '\n'); } catch {}
      }
      console.log('[gag] blocked Steam ' + sid + ' (' + sender + ')');
      return;
    }
    await postToMc(sender, text);
  }

  // Attach app listeners to one fresh client. The connection manager removes them again when
  // the attempt ends, so a retired client can never deliver a late event here.
  function wireClient(client) {
    client.on('refreshToken', newToken => {
      try {
        saveTokenAtomic(tokenFile, newToken);
        console.log('[steam] rotated refreshToken saved');
      } catch (err) {
        console.error('[steam] failed saving rotated refreshToken:', err?.message || err);
      }
    });

    if (autoAcceptFriends) {
      client.on('friendRelationship', (sid, rel) => {
        if (rel === SteamUser.EFriendRelationship.RequestRecipient) {
          client.addFriend(sid).catch(err => console.warn('[steam] addFriend failed:', err?.message || err));
        }
      });
    }

    if (groupId && chatId) {
      client.chat.on('chatMessage', async msg => {
        if (msg.server_message) return;
        if (String(msg.chat_group_id) !== groupId || String(msg.chat_id) !== chatId) return;
        const sid64 = msg.steamid_sender?.getSteamID64?.();
        if (!sid64 || sid64 === client.steamID?.getSteamID64?.()) return;
        await handleIncomingSteam(
          client,
          msg.steamid_sender,
          msg.message_no_bbcode || msg.message,
          txt => client.chat.sendChatMessage(groupId, chatId, txt).catch(() => {})
        );
      });
    }

    if (dmAllowlist.size > 0) {
      client.chat.on('friendMessage', async msg => {
        const sid64 = msg.steamid_friend?.getSteamID64?.();
        if (!sid64 || !dmAllowlist.has(sid64)) return;
        await handleIncomingSteam(
          client,
          msg.steamid_friend,
          msg.message_no_bbcode || msg.message,
          txt => client.chat.sendFriendMessage(sid64, txt, { containsBbCode: false }).catch(() => {})
        );
      });
    }
  }

  async function onLoggedOn(client) {
    console.log(`[steam] logged in as ${client.steamID.getSteamID64()}`);
    drops.summarize();
    client.setPersona(SteamUser.EPersonaState.Online);
    if (gameName) startPresenceUpdates();

    if (groupId) {
      try {
        await client.chat.setSessionActiveGroups([groupId]);
        console.log(`[steam] active group chat ${groupId}/${chatId}`);
      } catch (err) {
        console.error('[steam] setSessionActiveGroups failed:', err?.message || err);
      }
    }
  }

  const conn = createSteamConnection({
    // autoRelogin:false: steam-connection.mjs is the only reconnect path (see its header).
    createClient: () => new SteamUser({ autoRelogin: false }),
    readToken: () => fs.readFileSync(tokenFile, 'utf8').trim(),
    onSession: wireClient,
    onLoggedOn,
    onLoggedOut: () => stopPresenceUpdates(),
    store: createFileStateStore(stateFile)
  });

  const server = http.createServer(createMcHttpHandler({
    token,
    onEvent: evt => {
      const line = formatMcEvent(evt);
      if (line) queue.push(line);
    },
    getHealth: () => ({ steam: { ...conn.status(), droppedWhileLoggedOut: drops.total() } })
  }));

  server.listen(listenPort, '127.0.0.1', () => {
    console.log(`[http] listening on 127.0.0.1:${listenPort} -> MC ${mcEndpoint}`);
  });

  // steam-user throws from the async part of logOn(); never let that kill the process.
  process.on('unhandledRejection', err => {
    console.error('[steam] unhandled rejection:', err?.stack || err);
    conn.reportUnhandled(err);
  });

  conn.start();

  const shutdown = () => {
    conn.stop();
    stopPresenceUpdates();
    queue.stop();
    server.close();
    process.exit(0);
  };
  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  startDaemon();
}
