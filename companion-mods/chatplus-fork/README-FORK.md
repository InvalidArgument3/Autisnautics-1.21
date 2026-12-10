# ChatPlus fork (Autisnautics)

This directory contains the **source** for the ChatPlus fork shipped in this pack as
`.pakku/client-overrides/mods/chatplus-neoforge-2.10.0.jar` (client-only).

- Upstream: <https://github.com/ebicep/ChatPlus> (GPL-3.0-or-later), branch `version/1.21`,
  `mod_version = 2.10.0`, mod id `chatplus`.
- This fork is a derivative of that source and remains **GPL-3.0-or-later**. The upstream
  `LICENSE` is kept in this directory. Anyone redistributing the jar must also be able to get
  this source; that is why it lives here.
- Shipped jar SHA-256:
  `2352FDA01B16A3CADE6065C9F022D3216AB84A63E6030644BB9194F48D7F3AC5`

## What changed vs upstream 2.10.0

1. **Persistent per-tab auto-prefix** (`ChatTabAutoPrefix.kt`): the selected tab's `autoPrefix`
   is applied at both ChatPlus send points (typed input and programmatic sends), not only via an
   event that could be skipped. `/commands` are never prefixed when `commandsOverrideAutoPrefix`
   is true. The old one-shot event handler in `ChatTabsManager` was removed.
2. **FTB Teams channel** (`features/teamchat/TeamChat.kt`, tab setting `sendToTeam`):
   - SEND: a tab with `sendToTeam=true` sends via FTB Teams
     (`NetworkManager.sendToServer(new SendMessageMessage(text))`), not vanilla chat.
   - RECEIVE: FTB Teams broadcasts team chat as `"<Player @TeamName> message"`; ChatPlus rewrites
     that system line to `[TEAM] Player: message` in `MixinChatComponent` so it is tagged and
     routed by the normal tab filters (Team / All) exactly once.
   - A default **Team** tab (`(?s).*\[TEAM\].*`, `sendToTeam=true`) is auto-created if missing.
3. **NeoForge 1.21.1 build**: `gradle.properties` builds against 1.21.1 / NeoForge 21.1.265, and
   `MixinChatComponent` targets the 1.21.1 `ChatComponent.addMessageToDisplayQueue(GuiMessage)`
   signature (the 1.21.0 target crashes on 1.21.1).
4. Dev-only KubeJS bridge helpers used while testing were kept out of this source tree; they are
   documented in the pack repo's fork/phase reports, not shipped.
5. **Dedicated-server guard**: `@Mod` construction calls the client init only when
   `FMLEnvironment.dist == Dist.CLIENT`, and the client command subscriber is
   `@EventBusSubscriber(..., value = [Dist.CLIENT])`. On a dedicated server the mod loads as a
   harmless no-op and loads no client classes (no `InputConstants` crash).
6. **MMO-style sending channel** (`features/chatchannel/SendChannel.kt`): the outgoing channel is
   chosen with a clickable selector drawn to the **left of the chat input box** (`⇄ Auto/Local/
   Global/Team`, coloured per channel) or with the **Left Alt** keybind while chat is open.
   Left-click cycles Auto -> Local -> Global -> Team, right-click cycles back. The send channel is
   independent of the viewed tab and wins at send time: Local sends plain text (ChTR local), Global
   prefixes `!`, Team goes through FTB Teams. `Auto` follows the active tab (Local -> Local,
   Global -> Global, Team -> Team, and the All tab -> Global), shown as e.g. `⇄ Auto (Global)`;
   explicit Local/Global/Team choices override the tab. Default: `AUTO`. Config keys:
   `sendChannel`, `keyCycleSendChannel` (default `key.keyboard.left.alt`).
7. **Steam tab + default tabs in code** (`features/chattabs/ChatTabsManager.kt`): the shipped
   default tab set is All / Local / Global / System / Team / Steam, including the Steam tab
   (`(?s).*\[Steam\].*`). All shows `[Server]`, `[Steam]` and normal chat; System handles
   join/leave/death/advancement lines. These defaults are now also built by `createDefaultWindow`,
   so a fresh config matches the shipped `chatplus-v2.7.0.json`.
8. **`/chatplus config reset`** (client command, also `/cp config reset`): rebuilds this player's
   local config from the shipped defaults (tabs, `sendChannel`, Steam tab, keybinds) and re-saves
   it. Client-only and self-serve: it never touches a server or another player. Players can run it
   after a pack update to reclaim the default tabs / Steam tab / send channel.

### Commands

- `/chatplus` (or `/cp`): open the ChatPlus config screen.
- `/chatplus clear`: clear the currently selected tab's messages.
- `/chatplus hide`: toggle the hide-chat feature.
- `/chatplus tab clone` / `/chatplus tab delete`: clone/delete the selected tab.
- `/chatplus debug`: toggle debug logging.
- `/chatplus config reset`: reset **your** ChatPlus config to the shipped defaults.

The Team channel requires the pack's FTB Teams + FTB Library mods at runtime. They are only
`compileOnly` build dependencies (bundled under `libs/` for convenience) and are **not** shaded
into the jar.

## Build

Requirements: JDK 21 (e.g. Zulu 21), the Gradle wrapper in this directory.

`gradle.properties` in this fork already targets the shipped runtime:

```
minecraft_version=1.21.1
supported_minecraft_version=1.21.1
neoforge_version=21.1.265
mod_version=2.10.0
```

Build (NeoForge):

```
gradlew.bat :neoforge:build --no-daemon --console=plain -x test
# or on Linux: ./gradlew :neoforge:build --no-daemon --console=plain -x test
```

Output: `neoforge/build/libs/chatplus-neoforge-2.10.0.jar`.

`libs/` contains the compileOnly FTB jars needed by the team channel:
`ftb-teams-neoforge-2101.1.12.jar` and `ftb-library-neoforge-2101.1.39.jar`.

## License

GPL-3.0-or-later. See `LICENSE`. Original authors: ebicep and ChatPlus contributors.
Fork changes by Autisnautics (InvalidArgument3).
