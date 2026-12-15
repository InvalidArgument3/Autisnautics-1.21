# Sky Islands dimension (`autisnautics:sky_islands`)

An overworld-like layer of floating islands with **no sea**: open sky under the islands.
Three noise contours form land routes with wider pads where they cross. The pads
and routes share a rolling surface. Skylands terrain adds depth below the pads.
The mask uses four-block cells, while height is sampled per block. Closed contours
can still form isolated loops. The Terralith biome source and Skylands surface
rules remain in place. The ocean and underlying vanilla ground are removed.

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

## Structures

Villages (vanilla + Terralith fortified), trial chambers, pillager outposts, woodland mansions, desert and jungle temples and igloos generate in the sky layer and NOT in the overworld.
- `config/structurify.json`: those structures/sets are re-enabled with vanilla spacing (the global x5 spacing would put them thousands of blocks apart).
- `autisnautics-rifts` 1.5.38 `SkyIslandsStructuresMixin`: rejects them in every dimension except `autisnautics:sky_islands` (it gates `Structure.findValidGenerationPoint`, so /locate and generation both skip the overworld). In the sky layer a start also needs ground at its centre and 24 blocks out on each side.
- Datapack override `minecraft:trial_chambers`: projected to the island surface (-24) instead of the void at y -40..-20.
- Known limit: villages are bigger than most islands, so edge pieces can hang off the island.
Screenshots: `docs/sky_islands/`.
