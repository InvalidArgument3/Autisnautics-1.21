'use strict';
// Pure, testable core for the Discord -> MC daemon (no gateway/socket code here).
// Display name: author.username (stable, unique-ish, not server nickname which
// admins/users can change to impersonate or inject formatting). Nickname is
// guild-local cosmetic state; username is the account identity.

export function sanitizeDiscordMessage(raw, max = 500) {
  let s = String(raw == null ? '' : raw);
  s = s.replace(/<@[!&]?[^>]*>/g, '@user');        // user/role mentions
  s = s.replace(/@everyone\b/g, 'everyone').replace(/@here\b/g, 'here');
  s = s.replace(/[\u0000-\u001f\u007f\u00a7]/g, ' '); // CR/LF/control/section
  s = s.replace(/\s+/g, ' ').trim().slice(0, max);
  return s;
}
export function sanitizeName(raw) {
  return sanitizeDiscordMessage(raw, 64).replace(/:/g, '');
}

export class LRU {
  constructor(cap = 512) { this.cap = cap; this.map = new Map(); }
  has(k) { return this.map.has(k); }
  add(k) {
    this.map.delete(k); this.map.set(k, 1);
    while (this.map.size > this.cap) this.map.delete(this.map.keys().next().value);
  }
}

export function parseAllowList(v) {
  if (!v) return [];
  return String(v).split(/[,\s]+/).map(x => x.trim()).filter(Boolean);
}

// Fail closed: no allowlist and no explicit channel-only flag => reject all.
export function isAuthorized({ userId, roleIds = [], cfg }) {
  const roles = parseAllowList(cfg.allowedRoleIds);
  if (roles.length) return roles.some(r => roleIds.includes(r));
  const users = parseAllowList(cfg.allowedUserIds);
  if (users.length) return users.includes(userId);
  return cfg.allowAnyInChannel === '1';
}

// Returns {who,msg} or null. msgObj is a raw gateway MESSAGE_CREATE payload
// (d) shape: {id, channel_id, guild_id, author:{id,username,bot}, webhook_id, content, member?{roles}}
// memberRoles may be passed via cfg-independent second arg for tests/cached members.
export function evaluateMessage(msgObj, cfg, memberRoleIds) {
  if (!msgObj || msgObj.channel_id !== cfg.channelId) return null;
  if (cfg.guildId && msgObj.guild_id !== cfg.guildId) return null;
  if (!msgObj.guild_id) return null; // DM / no guild
  const a = msgObj.author || {};
  if (!a.id || a.bot) return null;
  if (msgObj.webhook_id) return null;         // includes our own webhook posts
  if (cfg.botUserId && a.id === cfg.botUserId) return null;
  const content = sanitizeDiscordMessage(msgObj.content);
  if (!content) return null;
  const roleIds = memberRoleIds || (msgObj.member && msgObj.member.roles) || [];
  if (!isAuthorized({ userId: a.id, roleIds, cfg })) return null;
  return { who: sanitizeName(a.username || a.id), msg: content };
}

export class RateLimiter {
  constructor(windowMs = 2000) { this.windowMs = windowMs; this.last = new Map(); }
  allow(userId, now = Date.now()) {
    const prev = this.last.get(userId) || 0;
    if (now - prev < this.windowMs) return false;
    this.last.set(userId, now);
    if (this.last.size > 1024) this.last.clear();
    return true;
  }
}

// Stateful processor: dedupe -> rate-limit -> evaluate -> build POST body.
export function createProcessor(cfg, { now = () => Date.now() } = {}) {
  const seen = new LRU(512);
  const limiter = new RateLimiter(2000);
  return function process(msgObj, memberRoleIds) {
    if (!msgObj || !msgObj.id) return null;
    if (seen.has(msgObj.id)) return null;
    seen.add(msgObj.id);
    const out = evaluateMessage(msgObj, cfg, memberRoleIds);
    if (!out) return null;
    if (!limiter.allow(msgObj.author.id, now())) return null;
    return out;
  };
}

export async function postToBridge(payload, { url, token, fetchFn = fetch }) {
  const r = await fetchFn(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-Bridge-Token': token },
    body: JSON.stringify(payload)
  });
  return r.status;
}

export function cfgFromEnv(env = process.env) {
  return {
    token: env.DISCORD_BOT_TOKEN || '',
    botUserId: env.DISCORD_BOT_USER_ID || '',
    guildId: env.DISCORD_GUILD_ID || '',
    channelId: env.DISCORD_CHANNEL_ID || '',
    allowedRoleIds: env.DISCORD_ALLOWED_ROLE_IDS || '',
    allowedUserIds: env.DISCORD_ALLOWED_USER_IDS || '',
    allowAnyInChannel: env.DISCORD_ALLOW_ANY_IN_CHANNEL || '',
    bridgeToken: env.DISCORD_BRIDGE_TOKEN || '',
    bridgeUrl: env.DISCORD_MC_URL || 'http://127.0.0.1:25582/discord'
  };
}
export function validateCfg(cfg) {
  const missing = [];
  if (!cfg.token) missing.push('DISCORD_BOT_TOKEN');
  if (!cfg.channelId) missing.push('DISCORD_CHANNEL_ID');
  if (!cfg.bridgeToken) missing.push('DISCORD_BRIDGE_TOKEN');
  if (!parseAllowList(cfg.allowedRoleIds).length && !parseAllowList(cfg.allowedUserIds).length && cfg.allowAnyInChannel !== '1')
    missing.push('(authorization: set DISCORD_ALLOWED_ROLE_IDS, DISCORD_ALLOWED_USER_IDS, or DISCORD_ALLOW_ANY_IN_CHANNEL=1)');
  return missing;
}
