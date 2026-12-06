# Steam Chat Bridge

Server-side bridge between **Autisnautics 1.21** (NeoForge `21.1.265`) and modern **Steam Group Chat** (or DMs) using a dummy Steam account. Clients install nothing.

## Architecture

Two local processes on CT109 talking JSON over loopback HTTP (`127.0.0.1`) with a shared `X-Bridge-Token`:

1. **MC mod** (`companion-mods/steam-chat-bridge/`):
   - Zero external Maven deps (JDK 21 `HttpServer` + `HttpClient` + Gson).
   - Dormant when `STEAMBRIDGE_TOKEN` is unset (safe if ever loaded on client/singleplayer).
   - Outbound (`POST 127.0.0.1:25581/mc`): `ServerChatEvent`, player join/leave, player death, server start/stop.
   - Inbound (`POST 127.0.0.1:25580/steam`, `GET /health`): strips `§`/control chars, caps 4 lines / 500 chars, broadcasts `[Steam] <name>: msg`.
   - Op command (level 2): `/steambridge status`.
2. **Steam daemon** (`tools/server/steam-chat-bridge/`):
   - Node 20+ ESM, 2 deps (`steam-user` v5 + `steam-session`).
   - Uses modern `SteamChatRoomClient` (`client.chat`) + JWT `refreshToken` auth (auto-saves rotated tokens).
   - Coalesces MC bursts (`750ms` window, `1.2s` min send interval) to avoid Steam flood mutes.
   - Steam commands: `!players` / `!online` queries MC `/health`.

## CT109 Deploy

### 1. Build mod jar
```bash
cd companion-mods/steam-chat-bridge
./gradlew build
# -> build/libs/steamchatbridge-1.0.0.jar
```
Copy jar to `/opt/minecraft/local-mods/steamchatbridge-1.0.0.jar` on CT109.

### 2. Install daemon on CT109
Requires Node.js 20+ on CT109:
```bash
mkdir -p /opt/steam-chat-bridge /etc/steam-chat-bridge /var/lib/steam-chat-bridge
cp tools/server/steam-chat-bridge/{package.json,bridge.mjs,auth.mjs} /opt/steam-chat-bridge/
cd /opt/steam-chat-bridge && npm install --omit=dev
chown -R minecraft:minecraft /opt/steam-chat-bridge /var/lib/steam-chat-bridge
chmod 700 /var/lib/steam-chat-bridge
```

### 3. One-time dummy Steam login + get group chat IDs
First, invite the dummy Steam account to your Steam Group Chat from a normal account (limited accounts with <$5 spent cannot initiate invites/groups, so invite them in).

```bash
sudo -u minecraft node /opt/steam-chat-bridge/auth.mjs --out /var/lib/steam-chat-bridge/refresh_token
# (or add --qr to approve via Steam Mobile app)
```
Copy the printed `STEAM_CHAT_GROUP_ID` and `STEAM_CHAT_ID`.

### 4. Configure secrets + systemd
```bash
umask 077
cp tools/server/steam-chat-bridge/env.example /etc/steam-chat-bridge/env
# Set STEAMBRIDGE_TOKEN=$(openssl rand -hex 32), STEAM_CHAT_GROUP_ID, STEAM_CHAT_ID
$EDITOR /etc/steam-chat-bridge/env

cp tools/server/steam-chat-bridge/steam-chat-bridge.service /etc/systemd/system/
mkdir -p /etc/systemd/system/minecraft.service.d
cp tools/server/steam-chat-bridge/minecraft-steambridge.conf /etc/systemd/system/minecraft.service.d/

systemctl daemon-reload
systemctl enable --now steam-chat-bridge
systemctl restart minecraft
```

### 5. Verify
- `journalctl -u steam-chat-bridge -f` — should show `logged in as ...` and `active group chat ...`
- In-game / console: `/steambridge status`
- In Steam Group Chat: type `!players`
