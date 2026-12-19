# Autisnautics Ship Claims 0.1.1

Test build for Minecraft 1.21.1, NeoForge 21.1.265, Create 6.0.10, Aeronautics bundled 1.3.2, Sable 2.0.6 and Open Parties and Claims 0.33.0-0.34.x (0.34.1 verified by compile). Install the jar on the server and each client. Use a disposable world first. Leave OPAC claims and protection enabled. This build targets individual ownership and anchorBasedClaiming=false.

Craft with a compass in the center, iron ingots above, left and right, and a Create brass casing below. Or use `/give @s shipclaims:console`. Place on an assembled ship. Empty-hand right-click opens the menu. Left-click the shield to claim. Private admits the owner and operators, Allies also admits the owner's OPAC party and allied parties, Public admits all players. Only the owner or an operator can manage or normally break the console. Alliance buttons change the owner's entire OPAC party when used by its leader. OPAC controls automation, including kinetic breakers.

Both shipclaims-server.toml settings default to false. Enable allow_plot_chunk_force_load for OPAC forceload flags, subject to OPAC limits and pause settings. Enable allow_physics_force_load as well for a Sable ticket. This ticket can keep simulation running even if OPAC pauses loading. Check server performance. Unclaim before disassembly, dimension transfer, or removing this addon.

## Acceptance checks before deployment

1. Connect two non-operator accounts. Try placing a second console and a ground console. Both should fail. Claim a ship spanning multiple plot chunks. Verify the OPAC count and the spyglass button.
2. From the second account try breaking, placing, opening containers, a wrench, a glue selection crossing the hull, and a mechanical drill from outside. Verify protection while moving and after crossing claimed ground. Confirm ground ownership never changes.
3. Test party membership, alliance removal and all three access settings. Verify menu buttons cannot be taken. Check OPAC exceptions and fake player behavior.
4. Exhaust the claim quota and test a new claim, then expand an existing ship. Initial failure should roll back. Existing ships can have uncovered extensions. Check chat and the spyglass. The console polls every 20 ticks and after reload. Claims can lapse during this interval. Unloaded plots release their OPAC chunks. Reacquisition can fail if quota was consumed elsewhere.
5. With both settings enabled, test each toggle, leave the area, disconnect, restart, and check a moving contraption. Break the console and check for remaining claims and tickets. Test splitting and reassembly separately. A new ship UUID may require replacing the console.

## Build and test

Extract the source into a shipclaims folder at the Prism instance root. Run `bash build.sh test` from there. Uses Prism's Java 21, local mod jars and a populated NeoForm Gradle cache matching this pack. Test.java verifies saved state serialization only. No server test has been performed.
