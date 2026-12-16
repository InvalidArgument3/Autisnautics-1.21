"""Inspect saved sky-islands region files after save-all flush (requires nbtlib, numpy, scipy)."""
import argparse
import io
import zlib
from collections import Counter
from pathlib import Path

import nbtlib
import numpy as np
from scipy.ndimage import label


def chunks(region):
    for path in region.glob("r.*.mca"):
        with path.open("rb") as src:
            header = src.read(4096)
            for i in range(0, len(header), 4):
                offset = int.from_bytes(header[i:i + 3], "big") * 4096
                if offset == 0:
                    continue
                src.seek(offset)
                size = int.from_bytes(src.read(4), "big")
                if src.read(1) != b"\x02":
                    raise ValueError(f"Expected zlib region data in {path} at {offset}")
                chunk = nbtlib.File.parse(io.BytesIO(zlib.decompress(src.read(size - 1))))
                if chunk["Status"] == "minecraft:full":
                    yield chunk


def unpack(data, bits, count):
    # Minecraft packs whole entries into longs, leaving any spare high bits empty.
    words = np.asarray(data, dtype=np.int64).view(np.uint64)
    shifts = np.arange(64 // bits, dtype=np.uint64) * bits
    values = (words[:, None] >> shifts) & ((1 << bits) - 1)
    return values.ravel()[:count].astype(int)


def inspect(region, bounds, margin):
    x0, z0, size = bounds
    width = size + 2 * margin
    heights = np.full((width, width), -999, dtype=np.int16)
    biomes, ores, structures = Counter(), Counter(), Counter()
    water = 0
    lava = 0
    low_blocks = 0
    for chunk in chunks(region):
        x = 16 * int(chunk["xPos"]) - x0 + margin
        z = 16 * int(chunk["zPos"]) - z0 + margin
        if not (0 <= x < width and 0 <= z < width):
            continue
        # Sky dimension min_y = -64, so the heightmap uses ten bits per column.
        top = unpack(chunk["Heightmaps"]["OCEAN_FLOOR"], 10, 256).reshape(16, 16) - 64
        heights[z:z + 16, x:x + 16] = top
        for key, start in chunk["structures"]["starts"].items():
            if start["id"] != "INVALID":
                structures[key] += 1
        for section in chunk["sections"]:
            if "block_states" not in section:
                continue
            blocks = section["block_states"]
            names = [str(block["Name"]) for block in blocks["palette"]]
            if names == ["minecraft:air"]:
                continue
            biomes.update(map(str, section["biomes"]["palette"]))
            bits = max(4, (len(names) - 1).bit_length())
            for index, name in enumerate(names):
                if name in ("minecraft:air", "minecraft:cave_air", "minecraft:void_air"):
                    continue
                if len(names) == 1:
                    positions = np.arange(4096)
                else:
                    positions = np.flatnonzero(unpack(blocks["data"], bits, 4096) == index)
                ys = 16 * int(section["Y"]) + positions // 256
                low_blocks += int(np.sum(ys < 205))
                if name == "minecraft:water":
                    water += int(np.sum(ys < 205))
                elif name == "minecraft:lava":
                    lava += int(np.sum(ys < 205))
                elif "_ore" in name and len(positions):
                    ores[name] += len(positions)

    missing = int(np.sum(heights == -999)) // 256
    if missing:
        raise ValueError(f"{missing} missing full chunks in the requested square including margin")
    interior = np.s_[margin:margin + size, margin:margin + size]
    land = heights >= 205
    print(f"Land in {size} x {size} interior: {land[interior].mean():.3%}")
    for name, cells in [("Clipped", land[interior]), ("Including margin", land)]:
        labels, _ = label(cells)
        if name == "Including margin":
            labels = labels[interior]
        sizes = np.bincount(labels.ravel())[1:]
        if not sizes.size:
            raise ValueError("No land in sample")
        print(f"{name}: {np.count_nonzero(sizes)} components, {sizes.max()/sizes.sum():.4%} in largest")
    print(f"Non-air blocks below Y205: {low_blocks} (water: {water}, lava: {lava})")
    print("Biome IDs in occupied sections:", sorted(biomes))
    print("Ore blocks:", dict(ores))
    print("Structure starts:", dict(structures))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("region", type=Path)
    parser.add_argument("bounds", type=int, nargs=3, metavar="BLOCK", help="minimum X, minimum Z, side length")
    parser.add_argument("--margin", type=int, default=0, help="extra blocks on all sides")
    args = parser.parse_args()
    if args.bounds[2] <= 0 or args.margin < 0 or any(v % 16 for v in [*args.bounds, args.margin]):
        parser.error("Use chunk-aligned bounds, positive size and nonnegative margin")
    inspect(args.region, args.bounds, args.margin)
