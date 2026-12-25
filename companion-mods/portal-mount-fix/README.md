# Portal Mount Fix

Install the same Portal Mount Fix version on clients and the server. The Sky Islands overshoot path also needs Autisnautics Rifts 1.5.49 or later on the server. Sable ships keep using their existing ship transfer code.

## Reproduce the crossing tests

Run these commands from this directory with Java 21. Pass `-PpackMods=/path/to/mods` if the pack is outside the default PortableMC and Prism locations. The test loads the Rifts jar in `.pakku/overrides/mods`, so rebuild that jar first if the safety net has changed.

```sh
./gradlew build
./gradlew -PmountTests runGameTestServer
```

The GameTest creates flat test worlds with vertical connectors at Overworld Y800 and Sky Islands Y180. Each of nine transports travels up and down through the ordinary portal handler and the server recovery path. The boat and airship tests let the second passenger cross first, then replay the pilot's late packet. The flight checks follow a party Charizard and four aircraft for 240 ticks in both directions. This catches delayed ejections and gives a falling mount time to hit the test platform at Y288.

For [#516](https://github.com/InvalidArgument3/Autisnautics-1.21/issues/516), a biplane descends into a portal whose destination chunk is unloaded. A test-only mixin runs the aircraft’s client collision calculation and delivers its crash messages directly to the local game server. The plane must stop without damage and still take damage on the next move into stone.

## Multiplayer check

Use two clients with matching builds on a test world. Fly a Charizard up and back down, then repeat with a powered airship carrying a second player. Cross slowly and again at full climb speed. Check that the pilot retains steering, the passenger stays in the same seat, and both clients see one vehicle. Compare aircraft health, cargo and engine power before and after. Dismount deliberately after crossing and confirm the next passenger sync leaves the player off the mount.

The automated test uses simulated connections. It does not exercise rendering or real network latency. The mod leaves normal collision damage enabled.
