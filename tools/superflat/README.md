# Superflat test-world datapack

This directory holds an inert Paxi datapack, **Autisnautics Flat Test**, used to
test the pack on a flat plains world instead of the normal overworld.

## What it does

The datapack contains a single file,
`data/minecraft/dimension/overworld.json`, which sets the overworld generator to
`minecraft:flat` (bedrock 1 / dirt 3 / grass_block 1, biome `minecraft:plains`).

Because it ships **only** the overworld dimension file, it overrides **only the
overworld generator**. The nether, the end, `oceanworld:deepsea`,
`autisnautics:wafer` and every mod dimension are untouched.

## Proof

Verified working on THEWORKSTATIONTM on Minecraft 1.21.1 / NeoForge 21.1.265
with the pack's Paxi datapacks loaded: the overworld came up as flat plains with
the expected layers and biome, and no worldgen crash. On that setup the pack's
own Paxi datapacks ("Terralith", then "Skylands Over the Sea") replace the
overworld generator, so this pack must be loaded **last** to win.

## Why it lives outside `config/paxi/datapacks`

The live server (CT109) auto-updates from `main`. If this datapack were placed
under `config/paxi/datapacks/` or added to
`config/paxi/datapack_load_order.json`, the live overworld would become flat.

It is therefore kept under `tools/superflat/`, which Paxi never loads, so it is
**inert** on live and on every normal server. It is enabled per-server only by
copying it into place with the script below.

## Enabling it on the superflat test server

Run this **on the superflat test server only**:

```sh
./tools/superflat/enable-superflat.sh --yes
```

The script requires `--yes`; without it, it prints a warning and exits non-zero.
It copies the datapack into `config/paxi/datapacks/` and makes it the last entry
of `config/paxi/datapack_load_order.json` (idempotently), then prints what it
changed. Restart the server afterwards.

## Warning

**NEVER enable this on the live server CT109. It auto-updates from `main`, so
enabling it there would flatten the shared live overworld for everyone.**
