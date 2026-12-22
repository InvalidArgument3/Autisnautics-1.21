# Steam Chat Bridge

Server-side bridge between **Autisnautics 1.21** (NeoForge `21.1.265`) and modern **Steam Group Chat** (or DMs) using a dummy Steam account. Clients install nothing, and since 0.1.138 **no Minecraft mod is involved** — both directions run in Node daemons on CT109.

## Architecture

Two local Node processes on CT109 talking JSON over loopback HTTP (`127.0.0.1`) with a shared `X-Bridge-Token`:

1. **Steam daemon** (`tools/server/steam-chat-bridge/`, `steam-chat-bridge.service`):
   - Node 20+ ESM, 2 deps (`steam-user` v5 + `steam-session`).
   - Uses modern `SteamChatRoomClient` (`client.chat`) + JWT `refreshToken` auth (auto-saves rotated tokens).
   - Coalesces MC bursts (`750ms` window, `1.2s` min send interval) to avoid Steam flood mutes.
   - **MC → Steam:** receives `POST /mc` (`GET /health`) from `mc-chat-bridge`.
   - **Steam → MC:** `POST`s each incoming message to `STEAMBRIDGE_MC_URL` (`http://127.0.0.1:25582/steam`).
   - Steam commands: `!players` / `!online` queries MC `/health`.
2. **MC chat bridge** (`tools/server/mc-chat-bridge/`, `mc-chat-bridge.service`):
   - Tails live + build (`mc2`) logs, relays GLOBAL player chat between them, and posts MC chat to the Steam daemon at `http://127.0.0.1:25581/mc`.
   - Listens on `127.0.0.1:25582` and serves `POST /steam` (`GET /health`). A `{who,msg}` (or `{sender,message}`) body is injected as `tellraw @a [Steam] who: msg` into **both** live and build via the same `screen ... stuff` path it uses for chat relaying.
   - Replaces the old `steamchatbridge` mod, which used to bind `127.0.0.1:25580` inside the Minecraft JVM.

## CT109 Deploy

### 1. Install the Steam daemon
Requires Node.js 20+ on CT109:
```bash
mkdir -p /opt/steam-chat-bridge /etc/steam-chat-bridge /var/lib/steam-chat-bridge
cp tools/server/steam-chat-bridge/{package.json,package-lock.json,bridge.mjs,steam-connection.mjs,auth.mjs} /opt/steam-chat-bridge/
cd /opt/steam-chat-bridge && npm install --omit=dev
chown -R minecraft:minecraft /opt/steam-chat-bridge /var/lib/steam-chat-bridge
chmod 700 /var/lib/steam-chat-bridge
```

### 2. One-time dummy Steam login + get group chat IDs
First, invite the dummy Steam account to your Steam Group Chat from a normal account (limited accounts with <$5 spent cannot initiate invites/groups, so invite them in).

```bash
sudo -u minecraft node /opt/steam-chat-bridge/auth.mjs --out /var/lib/steam-chat-bridge/refresh_token
# (or add --qr to approve via Steam Mobile app)
```
Copy the printed `STEAM_CHAT_GROUP_ID` and `STEAM_CHAT_ID`.

### 3. Configure secrets + systemd
```bash
umask 077
cp tools/server/steam-chat-bridge/env.example /etc/steam-chat-bridge/env
# Set STEAMBRIDGE_TOKEN=$(openssl rand -hex 32), STEAM_CHAT_GROUP_ID, STEAM_CHAT_ID,
# and STEAMBRIDGE_MC_URL=http://127.0.0.1:25582/steam
$EDITOR /etc/steam-chat-bridge/env

cp tools/server/steam-chat-bridge/steam-chat-bridge.service /etc/systemd/system/

systemctl daemon-reload
systemctl enable --now steam-chat-bridge
```

### 4. Deploy the MC chat bridge (Steam → MC + cross-server)
`mc-chat-bridge` is hand-infra and is **not** shipped in the pack:
```bash
scp tools/server/mc-chat-bridge/bridge.mjs root@ct109:/opt/mcchatbridge/bridge.mjs
ssh root@ct109 systemctl restart mc-chat-bridge    # ONLY this unit; do not restart Minecraft
```

No mod jar is built or copied anymore. Remove any leftover
`/opt/minecraft/local-mods/steamchatbridge-*.jar` and the old
`/etc/systemd/system/minecraft.service.d/minecraft-steambridge.conf` drop-in on CT109, then
`systemctl daemon-reload`.

### 5. Verify
- `curl -s http://127.0.0.1:25581/health` — `{"ok":true,"steam":{"state":"online","loggedIn":true,"loggedInSince":"...",...}}`. `ok` is always true while the daemon runs; check `steam.loggedIn`.
- `journalctl -u steam-chat-bridge -f` — should show `logged in as ...`, `active group chat ...`, and `-> MC http://127.0.0.1:25582/steam`.
- `journalctl -u mc-chat-bridge -f` — should show `steam endpoint listening on http://127.0.0.1:25582/steam`.
- In Steam Group Chat: type `!players`.
- Send a Steam message: it appears to players on **both** live and build as `[Steam] who: msg`.
- Send GLOBAL in-game chat: it appears on the other server and in Steam.

## Reconnect behaviour (`steam-connection.mjs`)

One reconnect path owns the Steam login (steam-user runs with `autoRelogin: false`; one fresh client per attempt, retired when the attempt ends).

- **Login timeout:** no `loggedOn` within 60 s (first login or reconnect) abandons the attempt and goes through the normal backoff.
- **Backoff:** 10 s doubling to a 5 min cap, with jitter; the counter resets only after a login that lasts 2 min.
- **`RateLimitExceeded` / `AccountLoginDeniedThrottle`:** wait about 30 min, doubling to a 2 h cap. The deadline is saved in `reconnect-state.json` next to the token file (override: `STEAM_STATE_FILE`), so a service restart does not bypass it.
- **Fatal auth errors** (invalid/expired/revoked token, disabled/banned account, Steam Guard demanded): no fast retry. The log says `ACTION REQUIRED`. For a bad token run `node auth.mjs --out /var/lib/steam-chat-bridge/refresh_token` again; the daemon notices the changed token file within a minute (no restart). Otherwise it retries every 6 h.
- **Session replaced elsewhere** (`LoggedInElsewhere`, `LogonSessionReplaced`): waits at least 5 min so two logins do not kick each other.
- **MC → Steam while logged out:** lines are dropped, not replayed. The log shows one notice per outage and a count (`dropped N MC->Steam message(s)`) on reconnect; `/health` has `steam.droppedWhileLoggedOut`. No message text is logged.
- Inbound Steam moderation (kept from the live copy): `STEAM_BLOCK_FILE`, `STEAM_INBOUND_LOG`, `STEAM_BLOCK_NAME_REGEX` (see `env.example`).

