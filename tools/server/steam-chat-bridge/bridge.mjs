#!/usr/bin/env node
// Headless Steam Chat <-> Minecraft (NeoForge loopback HTTP) bridge daemon.

import crypto from 'node:crypto';
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import SteamUser from 'steam-user';

const MAX_BODY_BYTES = 4096;
const MAX_STEAM_CHUNK = 1800;
const COALESCE_MS = 750;
const MIN_SEND_INTERVAL_MS = 1200;
const PERSONA_TTL_MS = 10 * 60 * 1000;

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
      await sendFn(payload);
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

export function createMcHttpHandler({ token, onEvent }) {
  return (req, res) => {
    if (req.url === '/health' && req.method === 'GET') {
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end('{"ok":true}');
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
  const initialRefreshToken = fs.readFileSync(tokenFile, 'utf8').trim();
  if (!initialRefreshToken) {
    console.error(`Empty Steam refresh token file: ${tokenFile}`);
    process.exit(1);
  }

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
  // Steam -> MC now goes to mc-chat-bridge (no steamchatbridge mod). Accept the
  // full endpoint (…/steam) or a bare base URL; derive /health from the origin.
  const mcUrl = (process.env.STEAMBRIDGE_MC_URL || 'http://127.0.0.1:25582/steam').replace(/\/+$/, '');
  const mcEndpoint = /\/steam$/.test(mcUrl) ? mcUrl : mcUrl + '/steam';
  const mcHealthUrl = new URL('/health', mcEndpoint).href;
  const gameName = (process.env.STEAM_GAME_NAME ?? 'Autisnautics 1.21').trim();
  const autoAcceptFriends = process.env.STEAM_AUTO_ACCEPT_FRIENDS === 'true';

  const client = new SteamUser({ autoRelogin: true });
  const personaCache = new Map();
  let steamReady = false;

  async function resolveName(steamIdObj) {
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

  async function fetchOnlineSummary() {
    try {
      const res = await fetch(mcHealthUrl, {
        headers: { 'X-Bridge-Token': token },
        signal: AbortSignal.timeout(2000)
      });
      if (!res.ok) return '[MC] Server unreachable';
      const data = await res.json();
      if (typeof data.online !== 'number' || typeof data.max !== 'number') {
        return '[MC] Server online';
      }
      const list = Array.isArray(data.players) && data.players.length > 0
        ? data.players.join(', ')
        : 'nobody';
      return `[MC] Online (${data.online}/${data.max}): ${list}`;
    } catch {
      return '[MC] Server offline';
    }
  }

  async function sendToSteam(text) {
    if (!steamReady) return;
    if (groupId && chatId) {
      await client.chat.sendChatMessage(groupId, chatId, text);
    }
    for (const sid of dmAllowlist) {
      await client.chat.sendFriendMessage(sid, text, { containsBbCode: false });
    }
  }

  const queue = createCoalescingQueue(sendToSteam);

  client.on('refreshToken', newToken => {
    try {
      saveTokenAtomic(tokenFile, newToken);
      console.log('[steam] rotated refreshToken saved');
    } catch (err) {
      console.error('[steam] failed saving rotated refreshToken:', err?.message || err);
    }
  });

  client.on('loggedOn', async () => {
    steamReady = true;
    console.log(`[steam] logged in as ${client.steamID.getSteamID64()}`);
    client.setPersona(SteamUser.EPersonaState.Online);
    if (gameName) client.gamesPlayed(gameName);

    if (groupId) {
      try {
        await client.chat.setSessionActiveGroups([groupId]);
        console.log(`[steam] active group chat ${groupId}/${chatId}`);
      } catch (err) {
        console.error('[steam] setSessionActiveGroups failed:', err?.message || err);
      }
    }
  });

  client.on('disconnected', (eresult, msg) => {
    steamReady = false;
    console.warn(`[steam] disconnected (${eresult}): ${msg || ''}`);
  });

  client.on('error', err => {
    steamReady = false;
    console.error('[steam] error:', err?.message || err);
  });

  if (autoAcceptFriends) {
    client.on('friendRelationship', (sid, rel) => {
      if (rel === SteamUser.EFriendRelationship.RequestRecipient) {
        client.addFriend(sid).catch(err => console.warn('[steam] addFriend failed:', err?.message || err));
      }
    });
  }

  async function handleIncomingSteam(senderSteamId, rawText, replyFn) {
    const text = (rawText || '').trim();
    if (!text) return;
    if (text === '!players' || text === '!online') {
      const summary = await fetchOnlineSummary();
      await replyFn(summary);
      return;
    }
    const sender = await resolveName(senderSteamId);
    await postToMc(sender, text);
  }

  if (groupId && chatId) {
    client.chat.on('chatMessage', async msg => {
      if (msg.server_message) return;
      if (String(msg.chat_group_id) !== groupId || String(msg.chat_id) !== chatId) return;
      const sid64 = msg.steamid_sender?.getSteamID64?.();
      if (!sid64 || sid64 === client.steamID?.getSteamID64?.()) return;
      await handleIncomingSteam(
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
        msg.steamid_friend,
        msg.message_no_bbcode || msg.message,
        txt => client.chat.sendFriendMessage(sid64, txt, { containsBbCode: false }).catch(() => {})
      );
    });
  }

  const server = http.createServer(createMcHttpHandler({
    token,
    onEvent: evt => {
      const line = formatMcEvent(evt);
      if (line) queue.push(line);
    }
  }));

  server.listen(listenPort, '127.0.0.1', () => {
    console.log(`[http] listening on 127.0.0.1:${listenPort} -> MC ${mcEndpoint}`);
  });

  client.logOn({ refreshToken: initialRefreshToken });

  const shutdown = () => {
    queue.stop();
    server.close();
    try { client.logOff(); } catch {}
    process.exit(0);
  };
  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  startDaemon();
}
