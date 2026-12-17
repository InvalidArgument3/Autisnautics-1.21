# llmchat — in-game chat to LLM

Server-side mod (NeoForge 1.21.1) that lets players talk to a language model from chat:
type `@bot <question>`, the reply is broadcast to everyone. Clients can play without the mod. Installing it enables per-report diagnostic sharing.

Source: https://github.com/InvalidArgument3/llmchat (private, MIT; ported from
[Yaetrna/Minecraft-LLM-Chat-Integration](https://github.com/Yaetrna/Minecraft-LLM-Chat-Integration), Forge 1.20.1).

## How it works

1. `ServerChatEvent` fires for every player message. If it contains a trigger name
   (`@bot`, `@ai` — configurable, case-insensitive) the mod takes the rest of the line
   as the prompt. The player's own message is never cancelled. The handler runs at
   `HIGHEST` priority with `receiveCanceled = true` because ChTR ("chatter") cancels
   `ServerChatEvent` at NORMAL to route local/global itself; a trigger right after the
   ChTR/ChatPlus global prefix (`!@bot ...`) also matches.
2. The request runs on a background thread (`llmchat-api-1`), so a slow API never blocks
   a game tick. It posts to any OpenAI-compatible `/chat/completions` endpoint.
3. The reply is parsed, section signs (`§`) are stripped so the model cannot inject
   colour/formatting, and it is capped at `maxReplyChars`. Long answers are split at word
   boundaries into several chat lines, prefixed `<Bot>` then `...`.
4. The exchange is appended to a shared, bounded conversation history, so a follow-up
   question from anyone in the server keeps context (`historySize`, 0 disables).
5. Per-player cooldown (`limits.cooldownSeconds`, 600 = 10 minutes in this pack) stops someone spamming the API.

Endpoint and model are ordinary pack config (`config/llmchat-common.toml`): any
OpenAI-compatible server works — OpenRouter, OpenAI, DeepSeek, or a local llama-server.
The stack currently points at OpenRouter `meta/muse-ember-1.1:free` (all triggers: `@bot`/`@ai`/`@warden`; replies display as `<Warden>`).

## The API key is deliberately not in the config

`config/` is copied into pack exports, git and every backup, so a key there would leak.
`llmchat-common.toml` therefore has **no key field**. The key is resolved at runtime:

1. `LLMCHAT_API_KEY` environment variable on the server process ← what we use
2. `LLMCHAT_KEY_FILE` → path to a file containing the key
3. `connection.keyFile` (a **path** only, default `/etc/llmchat/api-key`)
4. none of the above → no `Authorization` header at all, which is what a local
   llama-server or Ollama wants

On CT109 the key lives in `/etc/llmchat/env` (mode 600, `root:root`) and reaches the
process via a systemd drop-in that sets `EnvironmentFile=-/etc/llmchat/env`. Set or
rotate it with:

```bash
umask 077; printf 'LLMCHAT_API_KEY=your-key-here\n' > /etc/llmchat/env
systemctl restart minecraft
```

The mod warns in the log if the key file is group/world readable or sits inside the
server directory (where a backup or export would swallow it), and it only ever logs the
last four characters. `/llmstatus` prints the source and that masked fingerprint.

## Commands

| Command | Who | What it does |
|---|---|---|
| `/report <message>` | Everyone | Files a GitHub issue to `issues.repo` (quotes optional) with username, dimension, coords, and held item attached; replies with clickable issue URL |
| `/llmstatus` | Ops (2) | model, endpoint, key source + `****1234` fingerprint, GitHub issues repo & token fingerprint |
| `/llmreload` | Ops (2) | re-read API key, GitHub token, and knowledge file without a restart |
| `/llmreset` | Ops (2) | clear the shared conversation memory |
| `/llmtest <text>` | Ops (2) | run a synthetic chat line through the real handler (console/RCON) |

## GitHub issue reporting (`1.2.0`)

Players can file issues to `InvalidArgument3/Autisnautics-1.21` in two ways:
- Direct command: `/report "This item is not working"` (or without quotes).
- Through chat: `@bot can you report that the copper harness isn't climbing?` — when `issues.allowViaChat = true` and a GitHub token is configured, regular players get **only** the `report_issue` tool (never op file/mod/web tools).

Every report automatically attaches the player's username, dimension, coordinates, and held item ID/name, applies `issues.labels` (`["in-game-report"]`), and enforces `issues.cooldownSeconds` (default 60s; ops exempt).

Create a **fine-grained GitHub PAT** scoped strictly to `InvalidArgument3/Autisnautics-1.21` with **Issues: Read and write**, then add it to `/etc/llmchat/env` on CT109:

```bash
printf 'LLMCHAT_GITHUB_TOKEN=github_pat_...\n' >> /etc/llmchat/env
chmod 600 /etc/llmchat/env
systemctl restart minecraft
```

`/llmtest @bot hello` is the fastest check — it exercises trigger parsing, the HTTP call,
the reply parser and the broadcast, and works from the server console or RCON.

## Config knobs worth knowing

| Key | Default | Notes |
|---|---|---|
| `connection.baseUrl` | DeepSeek | any OpenAI-compatible `/chat/completions` |
| `connection.defaultModel` | `deepseek-flash` | model slug for the endpoint |
| `triggers.triggerNames` | `["bot","ai"]` | what players type after `@` |
| `triggers.nameModelMap` | `[]` | `["bot=some/model"]` to give a name its own model |
| `behaviour.knowledgeFile` | `config/llmchat-knowledge.md` | extra system message; missing file is fine |
| `behaviour.historySize` | 24 | shared memory, 0 = off |
| `behaviour.maxTokens` / `maxReplyChars` | 400 / 1200 | keeps answers chat-sized |
| `limits.cooldownSeconds` | 600 | per player (10 minutes) |
| `issues.enabled` / `issues.repo` | `true` / `InvalidArgument3/Autisnautics-1.21` | target GitHub repo (`owner/repo`) |
| `issues.allowViaChat` | `true` | lets `@bot` call `report_issue` for all players |
| `issues.cooldownSeconds` | 60 | per-player report cooldown (ops exempt) |
| `issues.labels` | `["in-game-report"]` | labels applied to new issues |

## Private report diagnostics

Both `/report` and the chat tool `report_issue` save the recent server log and newest available crash report. Players with the client mod see the report title and can approve sharing their own latest log and crash report. Dismissing the prompt, missing the three-second deadline, or using a client without the mod leaves the report server-only. The GitHub issue receives only a staff-only capture note when diagnostics were saved.

| Config key | Default | Purpose |
|---|---|---|
| `issues.saveLogsLocally` | `true` | Enable private diagnostic capture |
| `issues.logsDir` | `/opt/minecraft/llmchat-reports` | Server-owned storage, one unique folder per report |
| `issues.includeClientLog` | `true` | Ask the reporter for client diagnostics |
| `issues.clientLogMaxBytes` | `262144` | Combined client budget, divided between log and crash report |
| `issues.serverLogTailLines` | `200` | Recent lines to include alongside diagnostic and reporter matches |
| `issues.maxLogBytes` | `32768` | Byte limit per server file |

On POSIX filesystems, the server restricts the storage and report directories to mode 0700 and files to 0600. On other filesystems, configure the storage directory ACL for the server account and staff.

## Where it lives

- jar: `.pakku/overrides/mods/llmchat-1.3.1.jar` (hand-shipped, not a registry project)
- config: `config/llmchat-common.toml`
- deployment paths: `mods/llmchat-1.3.1.jar`, `config/llmchat-common.toml`, plus
  `/etc/systemd/system/minecraft.service.d/llmchat.conf` and `/etc/llmchat/env`