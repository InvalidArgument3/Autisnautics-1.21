# ChatPlus Fork — Phase 1 Report (persistent per-tab auto-prefix + R&D)

Date: 2026-12-09
Author: dispatched worker (autonomous)

## TL;DR
- The mod in the pack is **ebicep/ChatPlus** (`com.ebicep.chatplus`, GPL-3.0), NOT `CPTProgrammer/ChatPlus`
  (that repo is a different Fabric mod, v1.1.1, MC 26.1). The shipped jar's `META-INF/neoforge.mods.toml`
  points at `https://github.com/ebicep/ChatPlus/issues`, author `ebicep`.
- Fork built and runs on THEWORKSTATIONTM. Verified: Global tab → `[GLOBAL]`, Local tab → `[LOCAL]`,
  fresh chat open on Global → `[GLOBAL]`, `/gamemode` from Global executes and is **not** prefixed,
  All/Local/Global/System tabs render and work, no crash.
- **Important build gotcha:** the `version/1.21` branch tip declares 2.10.0 but compiles against
  Minecraft **1.21.0** (NeoForge 21.0.143). That jar crashes on the pack's NeoForge **21.1.265 / MC 1.21.1**
  runtime because `MixinChatComponent` targets the 1.21.0 `ChatComponent.addMessageToDisplayQueue(Component,MessageSignature,GuiMessageTag)`
  which was refactored to `addMessageToDisplayQueue(GuiMessage)` in 1.21.1. Fixed by building for 1.21.1 and
  updating that one `@At target` (this makes `MixinChatComponent.class` byte-identical to the shipped jar).
- Stock jar was restored on the workstation after testing (see "State left behind").

## Fork location / source
- Scratch clone (outside the pack repo): `C:\Users\User\orca\workspaces\minecraft\chatplus-src`
- Upstream: `https://github.com/ebicep/ChatPlus`, branch `version/1.21` (HEAD merge `31722037`), `mod_version=2.10.0`.
- Verify: the shipped jar's sampled classes (`ChatTabs`, `ChatPlusScreenAdapter`, `ChatPlusScreen`, `ChatTab`)
  are byte-identical to this branch, confirming source match.

## Build instructions (reproducible)
- JDK: Zulu **21.0.2** (`JAVA_HOME=C:\Program Files\Zulu\zulu-21`). JDK 25 on PATH is not used by Gradle.
- Gradle: wrapper `gradle-8.12`.
- Required `gradle.properties` overrides for the 1.21.1 runtime (branch default is 1.21.0):
  - `minecraft_version=1.21.1`
  - `supported_minecraft_version=1.21.1`
  - `neoforge_version=21.1.265`
- Command:
  `.\gradlew.bat :neoforge:build --no-daemon --console=plain -x test`
- Output: `neoforge/build/libs/chatplus-neoforge-2.10.0.jar`
- Copy kept at: `dist/chatplus-neoforge-2.10.0-autoprefix.jar`
  SHA-256 `ABA72CD4E7D2FED70D5BC7AD74E5B5CC1850325AE1E6B2362570A7D977A83114`
- (The `[ERROR] [MIXIN] Cannot resolve class com/mojang/brigadier/suggestion/Suggestions` line in the build log
  is a pre-existing warning emitted by the shipped build too; it does not fail the build.)

## Implementation — persistent per-tab auto-prefix
Problem: ChatPlus applied the tab's `autoPrefix` only through one client-side event
(`ChatScreenSendMessagePreEvent`) registered in `ChatTabsManager`. That makes the prefix dependent on a
particular UI path firing, and it never covers programmatic sends (auto-send, speech-to-text, translations).
Fix: move the decision to a single helper applied at the actual send points.

Files changed:
- `common/src/main/kotlin/com/ebicep/chatplus/features/chattabs/ChatTabAutoPrefix.kt` (new)
  - `ChatTabAutoPrefix.apply(message)`: uses `ChatManager.globalSelectedTab.autoPrefix`; returns unchanged
    for empty messages, for `/commands` when `commandsOverrideAutoPrefix` is true, and if the prefix is already present.
- `common/src/main/kotlin/com/ebicep/chatplus/hud/ChatPlusScreenAdapter.kt`
  - typed send path: `val newMessage = ChatTabAutoPrefix.apply(sendMessageEvent.message)`.
- `common/src/main/kotlin/com/ebicep/chatplus/hud/ChatPlusScreen.kt`
  - programmatic send path (`sendChatMessageOnClient`): apply the helper to `messageToSend`.
- `common/src/main/kotlin/com/ebicep/chatplus/features/chattabs/ChatTabsManager.kt`
  - removed the old `ChatScreenSendMessagePreEvent` prefix handler (now centralized; avoids double prefix).
- `common/src/main/java/com/ebicep/chatplus/mixin/MixinChatComponent.java`
  - 1.21.1 fix: `@At target = "...ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V"`.
- `gradle.properties`
  - build version overrides (1.21.1 / NeoForge 21.1.265).

Slash commands are never prefixed: `handleChatInput` routes `/...` through `connection.sendCommand(...)`,
and `ChatTabAutoPrefix.apply` skips `/` while `commandsOverrideAutoPrefix` is true (config value = true).

## Test results on THEWORKSTATIONTM (jar swapped in, then restored)
Method: remote `autis-test launch --show-window --world AutisTest`, KubeJS dev bridge commands injected
into `kubejs/client_scripts/dev_bridge_client.js` **on the remote instance only** (pack repo untouched),
real Enter path simulated by setting `ChatScreen.input` and calling `keyPressed(KEY_ENTER)`, screenshots read visually.

- `chatplusTabs`: All(prefix ""), Local(""), Global("!"), System(""); selectedIndex=2.
- Real Enter on **Global** → chat shows `[GLOBAL] <validpoint> FIXED-global-1` (screenshot `fix_global.png`).
- Select Global, close chat, reopen and type without specifying tab → `[GLOBAL] <validpoint> FIXED-global-fresh`
  (screenshot `fix_global_fresh.png`). Persistence across close/reopen confirmed.
- Real Enter on **Local** → `[LOCAL] <validpoint> FIXED-local-1` (screenshot `fix_local.png`).
- `/gamemode creative` sent from **Global** tab: set survival via server bridge, confirmed `creative=false`,
  then sent the command through the chat path, confirmed `creative=true` — command ran, so it was not prefixed.
  Chat history also shows "Set own game mode to Creative Mode" and "Server: CMD_CREATIVE_OK"
  (screenshot `fix_chat_open.png`).
- All tabs render (`All Local Global System`) and filtering works; window shows the configured layout;
  no crash after repeated sends/switches; config persisted.
- Far-player routing could NOT be verified: `validpoint` is the only account online. Routing was verified by
  the server-side Chatter mod producing the `[LOCAL]`/`[GLOBAL]` tags (it only tags global when the raw text
  started with `!`). The lone account means "nearby player sees/hears" cases are untested.

Note on root cause: with the stock 2.10.0 jar and the pack config, the typed path **already** produced
`[GLOBAL]`/`[LOCAL]` correctly in this environment (verified before building). The reported
"doesn't auto-affix" was not reproducible through the standard ChatScreen → adapter path. The fork change
makes the behavior explicit and guarantees it for every ChatPlus send path (typed + programmatic) and removes
reliance on event ordering. If the owner still sees failures, the likely cause is a different send path
(e.g. a custom chat screen that bypasses `ChatScreen.handleChatInput`); see R&D below.

## R&D for Phase 2 (not implemented)

### 1) Steam bridge hook (what ChTR needed vs what ChatPlus needs)
- Current `companion-mods/steam-chat-bridge` HEAD has only `BridgeUtil.java` and `SteamChatBridgeMod.java`.
  `ChatReworkedMessageMixin.java` / `SteamBridgeMixinPlugin.java` are **not** at HEAD; they existed in commit
  `ca544452` ("forward ChatReworked messages via optional mixin") and were later removed.
- That mixin hooked `net.le0nia.chatreworked.server.chat.ServerCustomPlayerMessageManager.acceptNewMessage(
  ServerPlayer,String,Optional<Integer>,int,UUID)` at HEAD, because **ChatReworked replaces vanilla send with a
  custom C2S payload**, so NeoForge `ServerChatEvent` never fires. `SteamBridgeMixinPlugin.shouldApplyMixin`
  gated it on mod id `chatreworked` via `FMLLoader.getLoadingModList().getModFileById(...)`.
- **ChatPlus does NOT need a mixin.** ChatPlus ultimately calls vanilla
  `net.minecraft.client.multiplayer.ClientPacketListener.sendChat(String)`, which becomes a normal chat packet,
  so the existing server-side `ServerChatEvent` handler `SteamChatBridgeMod.onServerChat` already captures
  ChatPlus messages (it will see the client-applied prefix, e.g. `!text`).
- If a client-side hook is wanted later (e.g. for other integrations or a custom ChatPlus send), the cleanest
  place is right where we now resolve the outgoing text: `ChatTabAutoPrefix.apply(...)` /
  `ChatPlusScreenAdapter.handleChatInput` / `ChatPlusScreen.sendChatMessageOnClient` — emit a
  `ChatPlusOutgoingMessageEvent(message)` there. Alternatively a `@ModifyVariable(method="sendChat",
  argsOnly=true)` mixin on `ClientPacketListener.sendChat(String)` (use the full descriptor
  `sendChat(Ljava/lang/String;)V` and beware other mods, e.g. NoChatReports, also target this class).

### 2) FTB Teams `[TEAM]` channel (server-side), feasibility
Confirmed API in `ftb-teams-neoforge-2101.1.12.jar`:
- `dev.ftb.mods.ftbteams.api.FTBTeamsAPI.getManager()` → `TeamManager`
  - `Optional<Team> getTeamForPlayer(ServerPlayer)` / `getPlayerTeamForPlayerID(UUID)` / `getTeamForPlayerID(UUID)`
- `dev.ftb.mods.ftbteams.api.Team`
  - `void sendMessage(UUID sender, String message)` and `void sendMessage(UUID sender, Component message)`
  - `Set<UUID> getMembers()`, `boolean isPlayerTeam()`, `boolean isPartyTeam()`, `Component getName()`
- `dev.ftb.mods.ftbteams.net.SendMessageMessage(String msg)` is the client→server payload used by FTB Teams'
  own team-chat key; its `handle()` resolves the sender's team server-side. Prefer calling
  `team.sendMessage(senderUuid, taggedComponent)` directly from a server-side router for control.
Proposed design (mirror Chatter, which is server-side):
- Add a server-side handler (extend Chatter if its source is obtained, or a new companion mod) that, for
  messages on a team channel, builds `[TEAM] <player> message` (same legacy `&` colour codes / `Component`
  path as Chatter) and calls `team.sendMessage(player.getUUID(), component)`.
- ChatPlus side is only a receive filter: add a Team tab with pattern `(?s).*\[TEAM\].*` (analogous to the
  Local/Global tabs). No client send changes needed beyond a way to choose the channel.
Pitfalls:
- Team membership: `getTeamForPlayer` is empty when the player has no team; FTB Teams also auto-creates a
  personal "player team"/party, so decide explicitly between `getTeamForPlayer` (party/server team) vs
  `getPlayerTeamForPlayerID` (personal). Test on a real multiplayer team, not singleplayer.
- Echo: verify whether `Team.sendMessage` echoes to the sender; if not, send to the sender explicitly.
- Spoofing/security: team routing must be server-side (never trust a client tag), and permission/`TeamRank`
  checks should gate it if team chat can include non-members.
- The `[TEAM]` tag must not be produced by a client that isn't in the channel; keep the tag server-generated.
- FTB Teams chat has its own toggle semantics (team vs global); our channel should not fight it.

### 3) Dev-bridge client commands (proposed, tested on remote only)
Added to `dev_bridge_client.js` (see `dist/dev_bridge_client.proposed.js`):
- `chatplusTabs` — returns selected index + each tab `{index,name,autoPrefix,commandsOverrideAutoPrefix}`.
- `chatplusSelectTab {index|name}` — sets `ChatManager.INSTANCE.getSelectedWindow().getTabSettings().setSelectedTabIndex(i)`.
- `chatplusTypeEnter {tab?,text}` — opens a real `ChatScreen`, sets `input.setValue(text)`, `setFocused(true)`,
  then `keyPressed(257,0,0)` so Enter flows through the same `MixinChatScreen.handleChatInput` → adapter path
  a player uses (best fidelity).
- `chatplusSend {tab?,text}` — calls `ChatPlusScreenAdapter.INSTANCE.handleChatInput(screen, text)` directly.
- `gameMode` — returns `player.isCreative()/isSpectator()` to verify slash-command effects.
Rhino gotchas: use `var` inside `handle()` (Kotlin/Rhino hoists `const`/`let` and errors on redeclaration);
Kotlin objects via `.INSTANCE`; Kotlin properties via getters (`getName()`, `getSelectedTabIndex()`, ...).
These are runtime-only on the workstation instance; the pack repo was NOT modified. Port them into
`kubejs/client_scripts/dev_bridge_client.js` in Phase 2.

### 4) Command compatibility
- ChatPlus intercepts the vanilla `ChatScreen.handleChatInput`; for `/...` it calls
  `ClientPacketListener.sendCommand(...)` (not `sendChat`). Both the original PreEvent handler and the new
  `ChatTabAutoPrefix.apply` skip `/` when `commandsOverrideAutoPrefix` is true (config = true).
- Verified: `/gamemode creative` from the Global tab (autoPrefix `!`) executed and was not turned into chat.
- `/swapserver` (and any other command) goes through the same `sendCommand` path and is untouched by the
  prefix logic. No ChatPlus change affects command dispatch. Recommend a Phase-2 regression check for
  `/swapserver` because it is not in the test instance.

## State left behind
- THEWORKSTATIONTM: game stopped (`autis-test status` → `not running`).
- Stock `chatplus-neoforge-2.10.0.jar` restored (`.bak` kept as `chatplus-neoforge-2.10.0.jar.bak`).
- `NotEnoughCrashes` was temporarily disabled for diagnostics and has been restored.
- Remote dev-bridge script still contains the test commands (`chatplus*`, `gameMode`); harmless, used by Phase 2.
- Pack repo (`Autisnautics-1.21`) untouched; no PR opened; CT109 untouched.

## GPL note
ChatPlus is GPL-3.0-or-later. This fork is a derivative; keep the upstream license/attribution and, when the
jar is redistributed in the pack or a companion-mod repo, publish the modified source alongside it (same GPL).
