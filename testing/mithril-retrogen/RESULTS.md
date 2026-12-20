# Runtime results

Tested the exact packaged `mithrilretrogen-1.0.0.jar` at commit `83ff3349` on a disposable local server. No production server or client world changes.

```
SMOKE stage=prepare biome=Optional[ResourceKey[minecraft:worldgen/biome / undergarden:depths]]
SMOKE PASS prepare: legacy chunk saved without retrogen mod
SMOKE PASS apply: 20 ore blocks, old marked, fresh skipped, protected block intact, one ore mined
SMOKE PASS restart: both markers persist, mined ore remains absent, counts unchanged
```

Before installing retrogen, an additional read-only scan of the prepared world's region files found mithril in 12 of 621 saved chunk palettes, confirming the datapack also enables natural generation. The main prepared fixture had been cleared of ore deliberately.

All three server processes shut down cleanly after saving. The original Gradle build and both candidate-placement unit tests passed. Full-pack compatibility beyond the relevant real mods was not exercised.
