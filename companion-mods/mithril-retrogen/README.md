# Mithril retrogen

Pack-specific server-side logic (also works in an integrated server). Requires the mithril worldgen datapack fix in this branch. No custom network packets.

Existing Undergarden chunks are queued on load, processed one per server tick, and marked with a serialized NeoForge chunk attachment `mithrilretrogen:done_v1`. Newly generated chunks are marked without a second ore pass. Unloaded chunks are discarded from the queue and can retry when loaded. No chunks are force-loaded. Remove the mod to disable further processing; do not remove/reset its saved markers while using it.

The deterministic repair tries seven clusters of up to three positions per chunk at Y -63 through -38. This is a bounded repair distribution, not an exact replay of vanilla OreFeature's ellipsoid algorithm. All positions and air checks stay within the chunk. Only the configured mithril biomes and depthrock, shiverstone, or dreadrock are eligible; adjacent air prevents placement. Bedrock, obsidian, containers and other blocks are untouched. Player-placed eligible stone cannot be distinguished from natural stone.

The marker and block changes dirty the same chunk for normal saving. Repeated loads do not replenish mined ore after that save. Ordinary unsaved-world rollback remains possible after a crash.

Validation: Gradle build and deterministic candidate tests over 4,000 chunks, including negative coordinates. A three-boot disposable NeoForge server smoke test also passed: 20 ore blocks added to an old chunk, fresh chunks skipped, protected obsidian unchanged, and saved completion markers preserved across restart without replenishing a mined ore. See `testing/mithril-retrogen/` for the harness and procedure. This has not been deployed to the live server.
