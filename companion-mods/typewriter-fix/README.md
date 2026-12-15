# Typewriter Fix

Build with Java 21 and `./gradlew build` (`gradlew.bat build` on Windows). The jar is `build/libs/typewriterfix-1.0.1.jar`. The pack uses the copy in `.pakku/overrides/mods/`. Install the same jar on the client and the dedicated server.

All patching of the Simulated Linked Typewriter / `createaeronauticscurios` 2.3 (`aeronautics_curios_compat`) remote-use flow lives here (issue #214). Every mixin targets by string name, uses `require = 0` and is reflective, so a missing or changed target only logs one warning. The mod has no dependency on any other mod and no ordering constraint, so it does not depend on load order.

Common (both sides, but the dedicated-server ones are no-ops in singleplayer):

- `TypewriterServerFirstUseMixin` (dedicated server only): on a dedicated server the compat mod's first `checkAndStartUsing` returns early because the server's own block entity never got the client's `acc$clientCheck`. The mixin consumes the one-shot `isRunOnServer` flag right after the virtual block entity is created, so the normal connect runs.
- `TypewriterDisconnectVirtualMixin` (dedicated server only): Simulated's `TypewriterDisconnectUser` (ESC, out of range) only looks in the real world. The mixin also disconnects the player's virtual block entity and clears the stale `currentUser` from the equipped stack.
- `TypewriterDummyLevelMixin`: `DummyLevel.getBlockEntity` falls back to any virtual typewriter.
- `TypewriterCuriosFallbackMixin`: scans every curio/accessory slot for the typewriter.
- `TypewriterRemoteRangeMixin` (#285): `LinkedTypewriterBlockEntity.playerInRange` reports "in range" for the player's own virtual (remote) typewriter. The virtual block entity is parked at the player's position at activation and never moves, so on a moving Sable/Aeronautics ship Simulated's client tick saw the player "leave range" and kicked them out of typewriter mode. Real typewriter blocks keep the normal range check.

Client:

- `TypewriterHotkeyGuardMixin`: `isAnyOtherKeyDown` no longer blocks the hotkey while W/A/S/D/Shift/Ctrl are held.
- `TypewriterClientDisconnectSyncMixin` (multiplayer only): when Simulated drops its typewriter reference (ESC / out of range) the client's virtual block entity is disconnected too.

The pack ships the remote-use key unbound; bind `Aeronautics Curios Compat: remote use` in Controls (the mod default, Y, collides with Xaero's minimap settings).
