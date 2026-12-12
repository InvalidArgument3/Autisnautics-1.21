# MC cross-server chat bridge (`mc-chat-bridge`)

CT109 service that relays **GLOBAL** player chat between the live server and the
build (`mc2`) server, plus the existing Steam relays. It runs as one Node process
(`/opt/mcchatbridge/bridge.mjs`, unit `mc-chat-bridge.service`, `Type=simple`,
`User=root`) and does not talk to the game's RCON.

## Why this exists

On 0.1.137 ChatReworked was removed and **ChTR** (`chatter`) took over player
chat server-side. ChTR cancels `ServerChatEvent` and broadcasts through
`sendSystemMessage`, so player chat never reaches `logs/latest.log`. The old
bridge matched `[ChatReworked/]: <name>: <msg>` / vanilla `<name>: <msg>` and so
relayed nothing.

ChTR also breaks the obvious KubeJS hook: `PlayerEvents.chat` is bound at LOW
priority with `receiveCanceled=false`, while ChTR cancels at NORMAL, so the
KubeJS chat event is skipped. The pack publishes the marker from
`PlayerEvents.decorateChat` (HIGHEST, runs before ChTR) in
`kubejs/server_scripts/chatbridge.js`.

## Marker contract

`kubejs/server_scripts/chatbridge.js` writes one line per player chat message:

```
[chat-bridge] <NAME> <GLOBAL|LOCAL> <message>
```

It appears in `latest.log` as, for example:

```
[12:34:56] [Server thread/INFO] [KubeJS Server/]: server_scripts:chatbridge.js#22: [chat-bridge] Steve GLOBAL hello
```

GLOBAL is detected by the ChTR/global prefix (`!`, from
`config/chatter-common.toml`). The bridge relays **GLOBAL** only; **LOCAL** is
dropped.

## Behaviour (unchanged except player chat)

| Source | Action |
| --- | --- |
| live GLOBAL player chat | `tellraw @a [main] name: msg` into mc2, and `[main] name: msg` to Steam |
| mc2 GLOBAL player chat | `tellraw @a [mc2] name: msg` into live, and `[mc2] name: msg` to Steam |
| live `[Server]` (/say) | posted to Steam as `[Live] msg` |
| Steam daemon `POST /steam` | `tellraw @a [Steam] who: msg` into **live and mc2** |
| `[Steam] ...` seen on live (fallback) | `tellraw @a [Steam] ...` into mc2 |
| LOCAL player chat | stays on its server; live LOCAL is still posted to Steam as `[main] name: msg` |

Injection is via `runuser -u minecraft -- screen -S mc -X stuff` on live and the
same through `ssh root@192.168.1.111` → `pct exec 102` on the build container.
Steam posts go to the local Steam daemon at `http://127.0.0.1:25581/mc` with the
`STEAMBRIDGE_TOKEN` read from `/etc/steam-chat-bridge/env`.

## Steam → MC ingest (replaces the steamchatbridge mod)

Since 0.1.138 no `steamchatbridge` mod is loaded. Instead this process listens on
`127.0.0.1:25582` and serves `POST /steam`. The Steam daemon POSTs
`{sender,message}` (a `{who,msg}` body also works) with the shared `X-Bridge-Token`;
the bridge sanitises both fields, then injects `tellraw @a [Steam] who: msg` into
**live and build**. `GET /health` returns `{"ok":true}`.

Point the daemon's `/etc/steam-chat-bridge/env` at the endpoint:

```
STEAMBRIDGE_MC_URL=http://127.0.0.1:25582/steam
```

The old `[Steam] ...` log-line parsing is kept as a harmless fallback.

## Discord -> MC ingest (item 175)

`POST /discord` on the same 25582 server mirrors `/steam`: the separate
`discord-chat-bridge` daemon (repo `tools/server/discord-chat-bridge/`) POSTs
`{who,msg}` with `DISCORD_BRIDGE_TOKEN` (from `/etc/discord-chat-bridge/env`,
loaded via the unit drop-in; endpoint fails closed with 401 if unset/wrong).
Injects `tellraw @a [Discord] who: msg` into live always, and into mc2 only
when `DISCORD_MC_INJECT_MC2=1`. Dormant until the daemon runs with a bot token.

## Deploy

The bridge is hand-infra on CT109 (not shipped in the pack):

```bash
# 1. Update the bridge only; do NOT restart the Minecraft server.
scp tools/server/mc-chat-bridge/bridge.mjs root@ct109:/opt/mcchatbridge/bridge.mjs
ssh root@ct109 systemctl restart mc-chat-bridge    # ONLY this unit
ssh root@ct109 systemctl --no-pager status mc-chat-bridge
```

The marker script itself ships in the pack (**0.1.138**), so chat relaying starts
after the pack update and the next normal world load. To verify without touching
the live server, the warden can drop `kubejs/server_scripts/chatbridge.js` onto
both servers and run `kubejs reload server_scripts` in the live console (no
restart), then restart only `mc-chat-bridge`.

## Verify

1. `journalctl -u mc-chat-bridge -f` — on a GLOBAL message expect
   `relay live->build [name]` / `relay build->live [name]`; LOCAL produces no line.
2. Send `!hello` on live: build players see `[main] <name>: hello`.
3. Send `!hi` on build: live players see `[mc2] <name>: hi`; Steam sees `[mc2] <name>: hi`.
4. Send a message without `!`: it stays on the sending server.
5. `/say test` on live: Steam sees `[Live] test`; Steam chat appears on build.
6. Send a message in Steam: both live and build show `[Steam] who: msg`.
7. `grep '\[chat-bridge\]' /opt/minecraft/server/logs/latest.log` — GLOBAL and LOCAL both present.

## Rollback

Restore the previous `/opt/mcchatbridge/bridge.mjs` (it ignores the marker and
relays no player chat) and `systemctl restart mc-chat-bridge`. The KubeJS script
is harmless if left in place.
