# Discord -> Minecraft bridge daemon (`discord-chat-bridge`)

Separate daemon mirroring `steam-chat-bridge`: listens on the Discord gateway,
filters messages, POSTs `{who,msg}` to `mc-chat-bridge` `POST /discord`
(token header `X-Bridge-Token`), which injects `tellraw @a [Discord] who: msg`
into live, and into mc2 only if `DISCORD_MC_INJECT_MC2=1` is set in the
mc-chat-bridge environment. v1 never posts to Discord.

## Why raw gateway + `ws` (not discord.js, not REST polling)

Only `MESSAGE_CREATE` filtering is needed. discord.js would pull a large tree;
REST polling misses messages and needs history endpoints. Raw gateway with
`ws` pinned exact (`8.23.2`), no compression requested, heartbeat + resume
(op 6) implemented in `daemon.mjs`. Pure logic lives in `lib.mjs` (unit-tested).

## Env keys (names only; values live in `/etc/discord-chat-bridge/env`, root:root 600)

Existing (Phase 1 webhook): `DISCORD_WEBHOOK_URL`, `DISCORD_GUILD_ID`,
`DISCORD_CHANNEL_ID`, `DISCORD_RELAY_MC2`.
New for this daemon: `DISCORD_BOT_TOKEN`, `DISCORD_BRIDGE_TOKEN` (shared with
mc-chat-bridge's `/discord` endpoint, loaded there via its existing
EnvironmentFile drop-in), plus authorization (one required, fail-closed):
`DISCORD_ALLOWED_ROLE_IDS` or `DISCORD_ALLOWED_USER_IDS` or
`DISCORD_ALLOW_ANY_IN_CHANNEL=1`. Optional: `DISCORD_MC_URL`
(default `http://127.0.0.1:25582/discord`), `DISCORD_MC_INJECT_MC2=1`
(mc-chat-bridge side only).

## Portal / permissions

Intents: Guilds, GuildMessages, MessageContent (privileged — enable in the
Discord developer portal). Bot needs ViewChannel + ReadMessageHistory in the
configured channel. SendMessages NOT needed in v1.

## Filtering

Accepts only non-empty `MESSAGE_CREATE` in configured guild+channel from a
non-bot, non-webhook, non-self author who passes the allowlist (role > user >
explicit channel-only; otherwise fail-closed). Display name is
`author.username` (stable account identity, not the mutable guild nickname).
Content: mentions/`@everyone`/`@here` stripped, CR/LF/control stripped,
capped 500 chars. Dedupe by message ID (bounded LRU 512, survives reconnect
replay since processor state is in-process), per-user rate limit 1/2s.

## Deploy (only when a bot token is present)

```bash
install -d -o minecraft -g minecraft /opt/discord-chat-bridge
cp daemon.mjs lib.mjs package.json /opt/discord-chat-bridge/
cd /opt/discord-chat-bridge && npm ci --omit=dev   # from pinned package + lockfile
cp discord-chat-bridge.service /etc/systemd/system/
systemctl daemon-reload && systemctl enable --now discord-chat-bridge
```

Generation of a lockfile: `npm install --package-lock-only` once, commit it.
