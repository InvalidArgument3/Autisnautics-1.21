'use strict';
// Discord -> MC daemon: raw gateway over `ws` (single pinned dep, no compression
// requested so no zlib-stream handling; heartbeat + resume implemented here).
// Choice rationale: discord.js pulls a large tree for what is MESSAGE_CREATE
// filtering + one POST; raw gateway keeps the surface auditable. v1 never posts
// to Discord.
import WebSocket from 'ws';
import { cfgFromEnv, validateCfg, createProcessor, postToBridge } from './lib.mjs';

const cfg = cfgFromEnv();
const missing = validateCfg(cfg);
if (missing.length) { console.error('discord-chat-bridge: refusing to start, missing: ' + missing.join(', ')); process.exit(2); }

const processMsg = createProcessor(cfg);
let seq = null, sessionId = '', botUserId = cfg.botUserId, heartbeatMs = 41250, hbTimer = null, ws = null;
const memberCache = new Map(); // userId -> roleIds, from GUILD_MEMBER_ADD/UPDATE + interaction-less best effort

function log(s) { console.log(new Date().toISOString() + ' ' + s); }
function send(op, d) { if (ws && ws.readyState === WebSocket.OPEN) ws.send(JSON.stringify({ op, d })); }
function heartbeat() { send(1, seq); }

function connect() {
  ws = new WebSocket('wss://gateway.discord.gg/?v=10&encoding=json');
  ws.on('open', () => log('gateway open'));
  ws.on('message', async data => {
    let p; try { p = JSON.parse(data.toString()); } catch { return; }
    if (p.s !== undefined && p.s !== null) seq = p.s;
    switch (p.op) {
      case 10: // Hello
        heartbeatMs = p.d.heartbeat_interval;
        hbTimer = setInterval(heartbeat, heartbeatMs);
        if (sessionId) send(6, { token: cfg.token, session_id: sessionId, seq });
        else send(2, { token: cfg.token, intents: (1 << 0) | (1 << 9) | (1 << 15), properties: { os: 'linux', browser: 'mcchatbridge', device: 'mcchatbridge' } });
        break;
      case 0:
        if (p.t === 'READY') { sessionId = p.d.session_id; botUserId = p.d.user.id; cfg.botUserId = botUserId; log('ready bot=' + p.d.user.username + ' guilds=' + (p.d.guilds || []).length); }
        else if (p.t === 'MESSAGE_CREATE') {
          const out = processMsg(p.d, memberCache.get(p.d.author && p.d.author.id));
          if (!out) break;
          try { const st = await postToBridge(out, { url: cfg.bridgeUrl, token: cfg.bridgeToken }); if (st !== 200) log('bridge post HTTP ' + st); }
          catch (e) { log('bridge post error ' + e.message); }
        } else if (p.t === 'GUILD_MEMBER_ADD' || p.t === 'GUILD_MEMBER_UPDATE') {
          if (p.d.user) memberCache.set(p.d.user.id, p.d.roles || []);
        }
        break;
      case 1: heartbeat(); break;
      case 7: log('gateway reconnect requested'); cleanup(); setTimeout(connect, 1000); break;
      case 9: sessionId = ''; seq = null; cleanup(); setTimeout(connect, 2000); break;
      case 11: break;
    }
  });
  ws.on('close', (code) => { log('gateway closed ' + code); cleanup(); setTimeout(connect, 5000); });
  ws.on('error', e => log('gateway error ' + e.message));
}
function cleanup() { if (hbTimer) { clearInterval(hbTimer); hbTimer = null; } try { ws && ws.close(); } catch {} }
connect();
