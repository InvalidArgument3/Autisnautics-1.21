# Sky Islands dimension (`autisnautics:sky_islands`)

An overworld-like layer of floating islands with **no sea**: open sky under the islands.
Routes follow the shared edges of jittered Voronoi cells. Lithostitched supplies
the distance gap between the nearest two sites. A gap below 55 blocks keeps the
route open, so strands are broad rather than hairlines. Two low-frequency noises
bend the network and a third widens stretches into islands, with heavier warping
(150 blocks) so edges read as blobs and paddles instead of straight lines. Pads
open up to a 130-block gap and blend over 360 blocks. All routes and pads use the
same rolling surface, sampled per block.
The footprint is cached in four-block cells. Each column forms a single continuous
membrane layer of floating islands with organic tapered undersides, inert aquifers
(no bottom lava or aquifer barrier shells), surface land biomes at every Y, and the
original surface rules and Terralith biome source.

## Dimension stack

Stacked directly **above** `minecraft:overworld` in `config/immersive_portals.json`
(`autisnautics:sky_islands` `bottomY: 180` ↔ `minecraft:overworld` `topY: 800`) with
no barrier and no rift gating (`autisnautics-rifts` 1.5.40 exempts the Overworld ceiling
↔ Sky Islands floor boundary from horizontal rift gating while keeping vertical range gating).

A clipped map can show disconnected land where the path leaves the frame.
For connectivity checks, label the full sample with four-neighbor adjacency,
then count labels in the interior after excluding a 512-block border. Compare
that with labeling just the interior. Generated heightmaps can also contain
isolated trees, structures and feature blocks. Check routes for actual surface
steps and obstructions before treating them as drivable.

Datapack: `config/paxi/datapacks/Autisnautics Sky Islands` (last in `datapack_load_order.json`).
It only adds new ids under the `autisnautics:` namespace, it does not override anything,
so the live overworld is untouched.

## Regenerating

The datapack is generated from the pack's own "Skylands Over the Sea" and "Terralith"
datapacks (their overworld noise_settings, dimension_type, biome source):

    python tools/sky_islands/build.py

Re-run after updating either of those datapacks. The island density functions are
referenced by id (`skylands_over_the_sea:terrain/final`), not copied.

## Checking generated terrain

Use a fresh world for each generator revision. With the server stopped or after
`save-all flush`, inspect a fully generated square. The script requires Python,
nbtlib, NumPy and SciPy. Its positional arguments are the region directory,
minimum X, minimum Z and side length in blocks. The optional margin must also
have full chunks. For the test tile centered near X -768, Z 848, use

    python tools/sky_islands/check_region.py world/dimensions/autisnautics/sky_islands/region -864 752 208 --margin 32

Land means an OCEAN_FLOOR height of at least 205. This counts solid features
such as logs and buildings. Biome IDs come from occupied sections. Ore and
water counts include the margin. The water check covers the removed sea layer
below Y205, while features such as ponds can still place water on the islands.

## Top-down terrain view

`render_topdown.py` reads the same region files as `check_region.py` and writes
block-resolution top-down PNGs (land = OCEAN_FLOOR surface >= Y205, void black;
biome from the 4x4x4 container of the section holding the surface block):

    python tools/sky_islands/render_topdown.py <regiondir> -256 -256 512 --out docs/sky_islands/visualizer

Requires nbtlib, NumPy and Pillow. Outputs: `topdown_height.png`,
`topdown_biomes.png` (with legend) and `legend.txt`. The committed view covers
X -256..255, Z -256..255 (1024/1024 chunks, 36.96% land) of the SkyViz test
world (seed 7867479633346551577, Chunky radius 256 around 0,0).

## Getting there

Fly up through the Overworld ceiling at Y 800 to enter the islands at Y 180. Descend through Y 180 to return. Bring a way to stay airborne until you find land.

For existing stacks missing this link, an operator can run `autisnautics_rift link_sky` from the server console after backing up the world. It uses the loaded dimension stack preset and skips occupied faces. Fresh dedicated worlds get the link from the preset.

## Structures

Villages (vanilla + Terralith fortified), trial chambers, pillager outposts, woodland mansions, desert and jungle temples and igloos generate in the sky layer and NOT in the overworld.
- `config/structurify.json`: those structures/sets are re-enabled with vanilla spacing (the global x5 spacing would put them thousands of blocks apart).
- `autisnautics-rifts` 1.5.39 uses a shared list of 14 structures. `SkyIslandsStructuresMixin` checks placement in `Structure.findValidGenerationPoint`. In the sky layer a start also needs ground at its centre and 24 blocks out on each side.
- `SkyStructureSearchMixin` skips region reads for impossible map and locate requests outside the sky layer. Mixed structure tags still follow the normal search path.
- Datapack override `minecraft:trial_chambers`: projected to the island surface (-24) instead of the void at y -40..-20.
- Known limit: villages are bigger than most islands, so edge pieces can hang off the island.
Fresh terrain screenshots are in `docs/sky_islands/round2/`; the wider-web pass is in `docs/sky_islands/round3/`.

Biomes band by latitude, like the overworld: the sky dimension copies Terralith's
`multi_noise` biome source verbatim, so a column gets the same biome the overworld
would at the same X/Z facing (e.g. badlands to the north down to forest and taiga
to the south along X 576). Sampling in game confirms the bands, and a 232-block
run of route at X 812 is solid land with a smooth rolling surface and no gaps.

## Dedicated server maintenance (autisnauticsrifts 1.5.46)

The mod bundles the pack preset at build time. It checks all ten pairs after
startup, after applying the GUI preset, and every 1,200 ticks. It moves the
original Y656 pair to Y800 in place. A conflicting or duplicate portal on
either face skips the pair and produces a warning.

Removing the stack through the Immersive Portals GUI pauses repairs across
restarts using the world's `autisnautics-stack-disabled` marker. Applying the
stack again clears the marker and resumes checks. Both actions log the
administrator's name and UUID. Removing an individual portal while checks
are active allows the next check to recreate it.
