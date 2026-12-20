# Mithril retrogen runtime smoke test

`Smoke.java` is a **test-only** NeoForge mod (`mithrilsmoke`); never ship it with the pack or run it on a real world. It fills test chunks, mines one test ore, saves, and stops the test server automatically.

Run it in a disposable NeoForge 21.1.265 dedicated server with Java 21 and these real installed mods:

- The Undergarden 0.9.6
- Iron's Spells 'n Spellbooks 3.16.3, Iron's Lib 2.3.0
- Curios 9.5.1, GeckoLib 4.9.3, Player Animator 2.0.4

Compile the harness as a separate Java 21 ModDevGradle project (plugin 2.0.141, NeoForge 21.1.265), with mod ID `mithrilsmoke`, version `1.0.0`, javafml loader `[4,)`, and this source under `dev/wyseman/smoke/Smoke.java`. The production retrogen project's wrapper/settings/build setup can be reused with the mod name changed. Keep the harness JAR out of the production overrides directory.

Create a disposable world with seed 917236. Install a vanilla world datapack containing the mithril configured-feature and biome-modifier JSONs and the two Undergarden biome tags from Autisnautics Progression, plus the Undergarden noise settings from Autisnautics Undergarden Floor. Set the server to localhost on an unused port, with view/simulation distance 2. The local validation used 2304 MiB maximum heap and port 25585.

Boot the **same world** three times, supplying the stage as a JVM system property before the NeoForge arguments:

1. `-Dmithril.smoke.stage=prepare`, without the retrogen JAR. Generates a real depths chunk, prepares buried dreadrock and an obsidian control block, verifies no mithril in that fixture, saves and stops.
2. `-Dmithril.smoke.stage=apply`, with the exact production retrogen JAR. Loads the old chunk; generates a fresh chunk and replaces its natural ore with stone. Checks the old chunk receives 1–21 buried ores, both completion markers are set, the fresh chunk receives no extra pass, and obsidian survives. Mines one generated ore and saves expected state in `smoke-state.properties` before stopping.
3. `-Dmithril.smoke.stage=restart`, with retrogen still installed. Checks both markers survived serialization, the mined position is still air, the remaining ore count is unchanged, and the fresh chunk still has no added ore.

Require `SMOKE PASS` in every log and no `SMOKE FAIL`; Minecraft's process exit code alone is not sufficient. The checks use actual server events, registered blocks/biomes, and saved chunks, rather than mocks. The test does not cover every interaction in the full modpack.
