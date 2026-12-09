# ChatPlus Fork — Phase 2 Report (FTB Teams channel + dev tools)

Date: 2026-12-09
Built on the Phase 1 fork at `C:\Users\User\orca\workspaces\minecraft\chatplus-src`.
Persistent per-tab auto-prefix from Phase 1 is retained.

## Result
- **Team SEND works**: a tab with `sendToTeam=true` sends its text through FTB Teams
  (`SendMessageMessage` client→server) and **not** through vanilla chat. Verified: sending from the
  Team tab produced exactly one `[TEAM] validpoint: TEAM-hello-1` line and no `[LOCAL]`/`[GLOBAL]` line.
- **Team RECEIVE works**: incoming team chat is captured and shown once, tagged `[TEAM]`, routed by the
  normal ChatPlus tab filters (Team and All).
- **Team tab auto-created** in config (pattern `(?s).*\[TEAM\].*`, `sendToTeam=true`).
- Global→`[GLOBAL]`, Local→`[LOCAL]`, `/gamemode creative` from Global executes unprefixed; all tabs
  (All/Local/Global/System/Team) render; no crash.
- Stock jar restored and game stopped.

## Build
Same toolchain as Phase 1: Zulu JDK 21.0.2 (`JAVA_HOME`), Gradle wrapper 8.12, and the 1.21.1 overrides in
`gradle.properties` (`minecraft_version=1.21.1`, `supported_minecraft_version=1.21.1`,
`neoforge_version=21.1.265`).
- Command: `.\gradlew.bat :neoforge:build --no-daemon --console=plain -x test`
- Jar: `neoforge/build/libs/chatplus-neoforge-2.10.0.jar`
- Copy: `dist/chatplus-neoforge-2.10.0-phase2.jar`
  SHA-256 `830F7E6D903036B95CB8ED9A6913CE90AD9AF03FA64830B075957F368B52325E`
- FTB Teams (`ftb-teams-neoforge-2101.1.12.jar`) and FTB Library (`ftb-library-neoforge-2101.1.39.jar`)
  are copied to `libs/` and referenced as `compileOnly` in `common/build.gradle.kts` (not bundled; the pack supplies them).

## Files changed (Phase 2)
New:
- `common/src/main/kotlin/com/ebicep/chatplus/features/teamchat/TeamChat.kt`
  - `sendToTeam(message)`: checks `FTBTeamsAPI.api().clientManager.selfTeam()` is valid; if not, shows a
    red ChatPlus notice ("You are not in an FTB team."); otherwise sends
    `NetworkManager.sendToServer(new SendMessageMessage(message))`. All FTB calls are guarded by
    `Platform.isModLoaded("ftbteams")` and wrapped in try/catch so ChatPlus still runs without FTB Teams.
  - `rewriteTeamSystemMessage(component)`: detects FTB Teams' team-chat system line
    `"<Player @TeamName> message"` for the player's own team and rewrites it to
    `§b[TEAM] §fPlayer: §rmessage`.
Modified:
- `common/src/main/kotlin/com/ebicep/chatplus/features/chattabs/ServerChatTabSettings.kt`
  - new serialized field `sendToTeam: Boolean = false`, included in `clone()`.
- `common/src/main/kotlin/com/ebicep/chatplus/features/chattabs/ChatTab.kt`
  - new getter `sendToTeam`.
- `common/src/main/kotlin/com/ebicep/chatplus/features/chattabs/ChatTabAutoPrefix.kt`
  - team tabs skip the vanilla auto-prefix.
- `common/src/main/kotlin/com/ebicep/chatplus/hud/ChatPlusScreenAdapter.kt` and `ChatPlusScreen.kt`
  - typed and programmatic sends route to `TeamChat.sendToTeam(...)` when the selected tab has
    `sendToTeam=true`; slash commands still go through `sendCommand` first.
- `common/src/main/java/com/ebicep/chatplus/mixin/MixinChatComponent.java`
  - new `@ModifyVariable` on `ChatComponent.addMessage(Component, MessageSignature, GuiMessageTag)`
    that rewrites the incoming FTB team system line before ChatPlus routes it (so it is tagged once).
- `common/src/main/kotlin/com/ebicep/chatplus/features/chattabs/ChatTabsManager.kt`
  - `ensureTeamTabs()`: after config load, adds a "Team" tab (`(?s).*\[TEAM\].*`, `sendToTeam=true`) to any
    window that has no team-sending tab. Uses `ChatTab(window, settings)` so the settings list is correct
    (the single-arg constructor left a default in the list and lost name/pattern).
- `neoforge` and `fabric` `ConfigScreenImpl.kt`: boolean toggle `sendToTeam` ("Send To FTB Team").
- `common/.../lang/en_us.json`: label + tooltip for the new toggle.
- `common/build.gradle.kts`: compileOnly FTB deps.
- `gradle.properties`: 1.21.1 build overrides (carried from Phase 1).

## How FTB Teams routing actually works (why receive is a rewrite, not a packet hook)
- `dev.ftb.mods.ftbteams.net.SendMessageMessage(String)` is the client→server team-chat payload
  (FTB's own My Team chat box sends it via `NetworkManager.sendToServer`).
- Server `SendMessageMessage.handle` → `TeamManager.getTeamForPlayer(player)` → `Team.sendMessage(uuid, msg)`.
- `AbstractTeam.sendMessage(UUID, Component)` adds to team history, then for each online member:
  `displayClientMessage("<Player @TeamName> message")` **and** a `SendMessageResponseMessage`.
- Client `SendMessageResponseMessage.handle` → `FTBTeamsClient.sendMessage(uuid, component)`, which only
  updates client team history / My Team GUI; it does **not** print to chat.
- Therefore the only chat line is the `<Player @TeamName> message` system message. Rewriting that one
  line in `MixinChatComponent` yields exactly-once tagging and avoids a duplicate. This is why no
  `FTBTeamsClient` mixin is needed.

## Test evidence (THEWORKSTATIONTM, jar swapped in, then restored)
- `chatplusTabs`: All(""), Local(""), Global("!"), System(""), **Team("", sendToTeam=true)**.
- Team send via the real Enter path (`input.setValue` + `keyPressed(KEY_ENTER)`):
  screenshot `fix2_team.png` and `fix2_all.png` show `[TEAM] validpoint: TEAM-hello-1`; no
  `[LOCAL]`/`[GLOBAL]` line for it.
- `logs/latest.log`: `[CHAT] [TEAM] validpoint: TEAM-hello-1` appears **exactly once**
  (`grep -c "TEAM-hello-1"` = 1) and there are no raw `<player @team>` lines.
- Focused chat screenshot `fix2_tabs.png`: tabs `All Local Global System Team`; shows
  `[TEAM] validpoint: TEAM-hello-1`, `[GLOBAL] <validpoint> G2-global`, `[LOCAL] <validpoint> L2-local`,
  and "Set own game mode to Creative Mode".
- Slash command: set survival via server bridge (`creative=false`), then `/gamemode creative` from the
  **Global** tab via the chat path → `creative=true`. Command executed and was not prefixed.
- Config persisted: Team tab pattern `(?s).*\[TEAM\].*`, `sendToTeam=true`, alongside the unchanged
  Local/Global tabs.
- No ChatPlus/FTB crash in `latest.log` (the only errors are pre-existing unrelated MIAPI/Patchouli/EMI ones).

## Dev-bridge client commands (tested on the remote instance; proposed file in `dist/dev_bridge_client.phase2.js`)
Same as Phase 1 plus `sendToTeam` in `chatplusTabs`:
- `chatplusTabs` → `{selectedIndex, tabs:[{index,name,autoPrefix,commandsOverrideAutoPrefix,sendToTeam}]}`
- `chatplusSelectTab {index|name}` → sets `ChatManager.INSTANCE.getSelectedWindow().getTabSettings().setSelectedTabIndex(i)`
- `chatplusTypeEnter {tab?,text}` → opens a real `ChatScreen`, sets the input box, presses Enter (same
  `MixinChatScreen.handleChatInput` → adapter path a player uses). Use this for Local/Global/Team tests.
- `chatplusSend {tab?,text}` → calls `ChatPlusScreenAdapter.INSTANCE.handleChatInput(screen, text)` directly.
- `gameMode` → `{creative, spectator}` for verifying slash-command effects.
Rhino notes: use `var` inside `handle()`; Kotlin objects via `.INSTANCE`; properties via getters.

## Steam bridge / command compatibility
- ChatPlus sends normal chat via `ClientPacketListener.sendChat(String)`, so NeoForge `ServerChatEvent`
  fires and the existing `steam-chat-bridge` `onServerChat` already captures it. No new bridge API needed.
- Team messages do **not** use vanilla chat, so they will not reach `ServerChatEvent` (expected). If the
  steam bridge should mirror team chat, hook `TeamChat.sendToTeam` / `Team.sendMessage` later.
- `/commands` from any tab go through `sendCommand`, are never prefixed, and were verified with `/gamemode`.

## Gaps / notes
- Only the `validpoint` account was online, so **far-player** team delivery (a second member actually
  receiving it) is unverified; the single-player personal team path is verified end-to-end. Server-side
  routing is FTB Teams' own, so a second account should receive it.
- The "not in a team" local notice is implemented but not exercised (single-player always has a personal team).
- Receive relies on FTB Teams' `AbstractTeam.sendMessage` display format `<Player @TeamName> message`.
  If FTB changes that format, update `TeamChat.rewriteTeamSystemMessage`.
- Game config on the workstation now contains the generated Team tab (written by the fork). The pack's
  default config should add it in Phase 3, or the auto-create will do it on first run.
- Working tree changes are uncommitted in the fork; nothing pushed, no PR, pack repo untouched, CT109 untouched.
- GPL-3.0: derivative work; keep attribution and publish modified source with any redistributed jar.
