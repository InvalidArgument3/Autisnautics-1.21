# Autisnautics Chat Tabs

Press **F8** during gameplay to open Chat Tabs. Change the binding under **Options → Controls → Key Binds → Multiplayer**. Press **Esc** or **Done** to close the view and use the normal chat key to send messages.

- **All** shows the live Chat Reworked history, newest first.
- **Players** shows messages classified as player entries by Chat Reworked. **System** shows its system entries, which include messages delivered through the vanilla chat component.
- **Matches** shows messages that contain any configured keyword. Edit `config/autischattabs-client.toml` to change `matchKeywords`. Matching ignores case and uses literal substrings. The defaults are `["[Steam]", "<Bot>"]`. Use `[]` to clear the list and reopen the view after changing the file.

The view reads the same in-memory history as Chat Reworked, so edits and deletions follow that history. It displays plain text with image placeholders and concealed spoilers. Chat Reworked's composer, replies, context menus and rich rendering are available in the regular chat UI.

## Build and test

Use JDK 21 and run `bash ./gradlew clean build`, or `gradlew.bat clean build` on Windows, from this directory. The build compiles against the pack's Chat Reworked 1.3.6 binary and runs the filter tests. The client-only jar is `build/libs/autischattabs-1.0.0.jar`. CI includes it in client exports and uploads it separately as `autisnautics-chat-tabs`.

For a workstation test, install the jar in a Minecraft 1.21.1 NeoForge client with the pack's Chat Reworked 1.3.6 and Balm. Open a world, send a player message and generate a system message with `/say` or a join notice. Check which tabs contain those messages. Verify live updates, then close the view and check normal chat, commands, and reply/edit/delete on a Chat Reworked server. Removing the companion jar uninstalls it.
