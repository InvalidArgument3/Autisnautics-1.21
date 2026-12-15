# Sky Islands dimension (`autisnautics:sky_islands`)

An overworld-like layer of floating islands with **no sea**: open sky under the islands.
Same biomes (Terralith source), same island layers/heights, surface rules and feature
placement as the live Skylands overworld, but the ocean (y 81..205) and the vanilla
ground below it are gone.

Datapack: `config/paxi/datapacks/Autisnautics Sky Islands` (last in `datapack_load_order.json`).
It only adds new ids under the `autisnautics:` namespace, it does not override anything,
so the live overworld is untouched.

## Regenerating

The datapack is generated from the pack's own "Skylands Over the Sea" and "Terralith"
datapacks (their overworld noise_settings, dimension_type, biome source):

    python tools/sky_islands/build.py

Re-run after updating either of those datapacks. The island density functions are
referenced by id (`skylands_over_the_sea:terrain/final`), not copied.

## Getting there

- `/skyislands` (op, KubeJS `sky_islands.js`): teleports to an island near you (or builds a 3x3 platform at y320 if none within 128 blocks), `/skyislands leave` returns to overworld spawn.
- Raw: `/execute in autisnautics:sky_islands run tp @s ~ 300 ~` (nothing below ~y205 except islands, so you may fall - use `/skyislands`).
