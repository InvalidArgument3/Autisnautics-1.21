# Portal Linker

Survival players build two frames and link them into a pair of breakable Immersive Portals. The pack jar is not modified. This mod calls `PortalAPI`, `PortalManipulation`, `PortalExtension`, and `NetherPortalGeneration` on `GeneralBreakablePortal`.

Minecraft 1.21.1, NeoForge 21.1.265. Gradle wrapper 8.10.2, ModDevGradle 2.0.141. The pack requires Sable 2.0.7 and IP Sable Compat 1.0.1. Compile against the pack jar `.pakku/overrides/mods/ip_aeronautics-2.8.17.jar` (Git LFS). Tested with Immersive Portals core `6.0.7+ipa.2.8.17`.

## Build

From this directory, with Java 21, after `git lfs pull` so the Immersive Portals jar is the real archive. The build looks for Sable 2.0.7 in the local portablemc client. For another installation, pass `-PsableJar=/path/to/sable-neoforge-1.21.1-2.0.7.jar` to both commands.

```
./gradlew build
./gradlew runGameTestServer
```

`build` writes `build/libs/portallinker-1.3.1.jar` and runs the size unit tests. `runGameTestServer` boots a headless server with Immersive Portals, Sable and IP Sable Compat. Tests cover exit orientation, moving frames, assembly and disassembly, saved ship and entity data, breaking either end, and a ship carrying a link into the Nether and back. The crossing test sends items in both directions. The jar copied into `.pakku/overrides/mods/` is the one the pack loads. `build/` and `.gradle/` are not part of the pack.

## What a player does

1. Build a rectangle. The four corners are diamond blocks. The other frame blocks are crying obsidian. The inside is empty air, at least 1 by 2 blocks and at most 32 by 32. The long edge can run east-west, north-south, or flat on the ground. One frame is 4 diamond blocks at every size, plus 10 crying obsidian at 2×3, 20 at 5×5, and 128 at 32×32.
2. Craft a Portal Linker in a column with crying obsidian, a Create precision mechanism and an eye of ender.
3. Right-click one frame. Right-click the other. They can be in different dimensions, and one can be turned relative to the other. A new link uses the exit shown on the linker.
4. Walk through. The default exit is upright and out the front of the other frame: you turn around, and east-west frames do not roll you. Break any frame block and both openings, including the far one, close. If that chunk is not loaded, the close is finished when the chunk loads.
5. Sneak and scroll to choose the exit for the next link. Scroll up is the next mode, scroll down is the previous one, and the hotbar does not move. The action bar says which one, and the tooltip shows the same line. The modes, in order, are: out the front, upright; out the back, upright; rolled 90°; rolled 180°; rolled 270°; flipped. Roll and flip are about the destination opening. Back turns you out the other face of that opening.
6. Sneak-use a block of a linked frame to cycle that link's exit. The action bar names the new exit. Sneak-use in the air, or on a block that is not part of a link, forgets the stored frame and keeps the exit mode on the item. Right-click a frame that is already linked, without sneaking, still says it is already linked.

A 3×5 opening links to a 5×3. It does not link to a 3×6. The portal does not scale the player. Scaling would change collision and turn off Voxy's portal LODs.

## Config

`config/portal_linker-server.toml`

- `frames.maxInterior` — default 32, range 2 to 64. Either interior edge above this is refused.
- `frames.frameBlock` — a block id that counts as a frame edge, default `minecraft:crying_obsidian`. The tag `portal_linker:portal_frames` counts as well. Add ids with a datapack.
- `frames.cornerBlock` — a block id the four corners must be, default `minecraft:diamond_block`. The tag `portal_linker:portal_corners` counts as well. Set this equal to `frameBlock` to use one block for the whole ring. A link saved before 1.2.0 keeps a crying-obsidian frame until a frame block is broken.
- `catalyst.enabled` — default false. When true, a successful link consumes `catalyst.count` of `catalyst.item` (default one ender pearl). The linker is not consumed.

## Claims and ships

Build each complete frame on land or on a single Sable ship. Both ships must be loaded when you finish linking or change the exit. Either end can move and rotate independently. You can also assemble or disassemble an already linked frame. Move the whole ring, including the diamond corners. Breaking the ring closes both ends.

A linked ship can pass through another portal to a different dimension. The existing link follows it and keeps the selected exit mode. Starting a crossing and then backing out leaves the link intact. For ship-mounted Linker pairs, the server places dropped items and other non-player entities at least 0.05 blocks beyond the exit plane to prevent an immediate return trip.

The server's Immersive Portals setting `shipPortalMode` must be enabled. Each ship end stores its carrier UUID and frame blocks in Sable plot coordinates. The portal entities use world coordinates. The IP animation holder drives both ends and persists their local poses. When Sable moves the blocks during assembly or disassembly, Portal Linker updates its saved shape and block index from IP's transformed shape.

After Immersive Portals loads a transferred ship, Portal Linker shifts the saved frame coordinates and rebuilds all four portal entities under the same link ID. The arriving ship drives the pair. If the other ship is unloaded, its last known position is used until it returns. If neither the ship nor its position is available, the link waits for both ships to load. The server rejects obsolete portal entities when their chunks load.

When linking or changing the exit, the player must have access to both ships through Ship Claims and to both the storage plots and the current world locations through Open Parties and Claims. The cross-claim check uses the real locations of the openings. A failed lookup refuses the action.

## What is stored

Pending selections (the first frame, remembered by the item) and finished links live in the overworld saved data `portal_linker`. Each link stores its exit mode. A link saved before 1.1.0 has no mode and comes back as "out the front, upright" the next time its portals are loaded. Saved data is version 4. Earlier ground links and pending selections remain readable. A link from 1.1.0 or earlier has no `legacyFrames` flag and is treated as a grandfathered frame: crying obsidian still holds it, corners included, until a frame block is broken or replaced. A new link requires diamond-block corners. The linker item remembers the mode separately, including after the stored frame is cleared. A link that crashes after the glass is placed and before the entities spawn is deleted on the next load, so a restart does not leave a one-sided opening. Breaking a frame while the other chunk is unloaded keeps a pending break until that chunk loads.
