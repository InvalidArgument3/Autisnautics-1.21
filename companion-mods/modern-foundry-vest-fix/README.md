# Modern Foundry Vest Fix

Build with Java 21 and `./gradlew build` (`gradlew.bat build` on Windows). The jar is `build/libs/modernfoundryvestfix-1.0.0.jar`. The pack uses the copy in `.pakku/overrides/mods/`. Install the same jar on the client and dedicated server.

Modern Foundry's empty-hand chestplate handler cancels NeoForge's regular block interaction and calls `useWithoutItem` directly. Create's Depot and Toolbox use `useItemOn` for their empty-hand behavior. The mixin restores that dispatch inside Foundry's before/after modifier sequence for `modernfoundry:travelers_chestplate`, whose variants include the Iron Traveler's Vest.

Run `./gradlew runGameTestServer -PhiltJar=/absolute/path/to/Hilt-1.21.1-1.14.jar` to test against the pack's Foundry jar. Use `-PfoundryJar=/absolute/path/to/ModernFoundry.jar` to select another build. The regression test uses a lit candle cake, which also needs `useItemOn` to receive the empty hand. It exercises the server's normal block-use entry point with both a vanilla chestplate and the vest. Run without the jar properties to check startup and the vanilla control with Modern Foundry absent.
