"""Render a top-down view of saved sky-islands terrain from region files.

Reads OCEAN_FLOOR heightmaps (10-bit packing, min_y -64; land = surface >= 205)
and the 4x4x4 biome container of the section holding each surface block.
Requires nbtlib, numpy and Pillow.

    python tools/sky_islands/render_topdown.py <regiondir> -256 -256 512 \
        --out docs/sky_islands/visualizer
"""
import argparse
import hashlib
import io
import zlib
from collections import Counter
from pathlib import Path

import nbtlib
import numpy as np
from PIL import Image, ImageDraw

LAND_Y = 205
MIN_Y = -64

# Readable category colors for the biomes this dimension generates.
BIOME_COLORS = {
    "minecraft:plains": (120, 200, 90), "minecraft:forest": (50, 140, 60),
    "minecraft:birch_forest": (90, 170, 100), "minecraft:dark_forest": (30, 90, 40),
    "minecraft:taiga": (70, 130, 110), "minecraft:snowy_taiga": (200, 230, 240),
    "minecraft:savanna": (200, 190, 110), "minecraft:jungle": (40, 110, 50),
    "minecraft:sparse_jungle": (80, 150, 70), "minecraft:swamp": (90, 120, 80),
    "minecraft:mangrove_swamp": (70, 110, 90), "minecraft:desert": (235, 200, 110),
    "terralith:lush_desert": (230, 185, 95), "minecraft:badlands": (200, 120, 70),
    "minecraft:wooded_badlands": (170, 95, 60), "minecraft:eroded_badlands": (215, 140, 85),
    "terralith:bryce_canyon": (225, 160, 90), "minecraft:mountain_meadow": (140, 190, 140),
    "minecraft:grove": (120, 170, 130), "minecraft:snowy_slopes": (220, 235, 245),
    "minecraft:jagged_peaks": (170, 175, 185), "minecraft:frozen_peaks": (200, 215, 230),
    "minecraft:stony_peaks": (150, 150, 150), "minecraft:meadow": (130, 205, 120),
    "minecraft:cherry_grove": (240, 170, 200), "minecraft:river": (70, 120, 220),
    "terralith:warm_river": (80, 140, 230), "minecraft:beach": (240, 220, 160),
    "minecraft:stony_shore": (140, 140, 140), "minecraft:snowy_beach": (235, 240, 245),
    "minecraft:windswept_hills": (150, 180, 130), "minecraft:windswept_forest": (100, 150, 110),
    "minecraft:old_growth_pine_taiga": (55, 120, 85), "minecraft:old_growth_spruce_taiga": (60, 125, 90),
    "minecraft:snowy_plain": (230, 240, 248), "minecraft:ice_spikes": (190, 220, 240),
    "minecraft:frozen_river": (160, 200, 235), "minecraft:sunflower_plains": (150, 210, 80),
    "minecraft:flower_forest": (110, 190, 100),
}


def biome_color(name):
    if name in BIOME_COLORS:
        return BIOME_COLORS[name]
    low = name.lower()
    if "ocean" in low or "river" in low:
        return (70, 130, 225)
    if "cave" in low or "deep" in low or "mantle" in low:
        return (120, 100, 90)
    if "snow" in low or "ice" in low or "frozen" in low:
        return (210, 230, 245)
    if "desert" in low or "badlands" in low or "canyon" in low:
        return (230, 170, 90)
    if "jungle" in low or "forest" in low or "swamp" in low:
        return (50, 140, 70)
    if "peak" in low or "mountain" in low or "slope" in low:
        return (160, 160, 160)
    digest = hashlib.md5(name.encode()).digest()  # stable fallback color
    return (80 + digest[0] % 150, 80 + digest[1] % 150, 80 + digest[2] % 150)


def chunks(region):
    for path in sorted(region.glob("r.*.mca")):
        if path.stat().st_size == 0:
            continue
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
    words = np.asarray(data, dtype=np.int64).view(np.uint64)
    per_long = 64 // bits
    shifts = np.arange(per_long, dtype=np.uint64) * bits
    values = (words[:, None] >> shifts) & ((1 << bits) - 1)
    return values.ravel()[:count].astype(int)


def biome_grid(section, chunk_x, chunk_z):
    """Return (16,16) biome names sampled at surface Y by caller via section Y."""
    biomes = section["biomes"]
    palette = [str(p) for p in biomes["palette"]]
    if len(palette) == 1:
        return palette[0], None
    bits = max(1, (len(palette) - 1).bit_length())
    idx = unpack(biomes["data"], bits, 64).reshape(4, 4, 4)  # [y_cell][z_cell][x_cell]
    return palette, idx


def render(region, x0, z0, size, out_dir):
    heights = np.full((size, size), -999, dtype=np.int16)
    biome_names = np.empty((size, size), dtype=object)
    covered = np.zeros((size // 16, size // 16), dtype=bool)
    for chunk in chunks(region):
        cx, cz = int(chunk["xPos"]), int(chunk["zPos"])
        bx, bz = 16 * cx - x0, 16 * cz - z0
        if not (0 <= bx < size and 0 <= bz < size):
            continue
        if bx + 16 > size or bz + 16 > size:
            continue
        top = unpack(chunk["Heightmaps"]["OCEAN_FLOOR"], 10, 256).reshape(16, 16) + MIN_Y
        heights[bz:bz + 16, bx:bx + 16] = top
        covered[bz // 16, bx // 16] = True

        sections = {}
        for section in chunk["sections"]:
            if "biomes" not in section:
                continue
            sections[int(section["Y"])] = section
        for lz in range(16):
            for lx in range(16):
                surf = int(top[lz, lx])
                if surf < LAND_Y:
                    continue
                # Heightmap Y is the first empty block above the surface;
                # fall back to the voxel at surf if surf-1's section is absent.
                for y in (surf - 1, surf, surf - 2):
                    sec_y = y // 16
                    if sec_y not in sections:
                        continue
                    palette, idx = biome_grid(sections[sec_y], cx, cz)
                    if idx is None:
                        biome_names[bz + lz, bx + lx] = palette
                    else:
                        cell = idx[(y % 16) // 4, lz // 4, lx // 4]
                        biome_names[bz + lz, bx + lx] = palette[cell]
                    break
    missing = int(np.count_nonzero(~covered))
    total_chunks = covered.size
    land = heights >= LAND_Y
    # Columns in uncovered chunks stay -999 (void black); report them distinctly.
    land &= heights != -999
    counts = Counter(b for b in biome_names[land] if b)
    land_pct = 100.0 * int(np.count_nonzero(land)) / (size * size)
    print(f"Bounds: X {x0}..{x0 + size - 1}, Z {z0}..{z0 + size - 1} ({size}x{size})")
    print(f"Chunk coverage: {total_chunks - missing}/{total_chunks} chunks ({missing} missing)")
    print(f"Land (>=Y{LAND_Y}): {land_pct:.2f}%")
    if counts:
        print("Biomes at surface (land columns):")
        for name, n in counts.most_common():
            print(f"  {name}: {n} ({100.0 * n / int(np.count_nonzero(land)):.1f}% of land)")

    out_dir.mkdir(parents=True, exist_ok=True)
    scale = max(1, 1024 // size)

    # Height image
    himg = Image.new("RGB", (size, size), (0, 0, 0))
    land_heights = heights[land]
    lo, hi = LAND_Y, int(land_heights.max()) if land_heights.size else LAND_Y
    px = himg.load()
    for z in range(size):
        for x in range(size):
            if land[z, x]:
                t = 0 if hi == lo else (int(heights[z, x]) - lo) / (hi - lo)
                px[x, z] = (int(60 + 170 * t), int(90 + 140 * t), int(180 - 80 * t))
    # Biome image
    bimg = Image.new("RGB", (size, size), (0, 0, 0))
    bpx = bimg.load()
    for z in range(size):
        for x in range(size):
            if land[z, x]:
                name = biome_names[z, x] or "minecraft:plains"
                bpx[x, z] = biome_color(str(name))
    return himg, bimg, counts, land, heights, covered, (missing, total_chunks), scale


def add_panel(img, title, legend, scale):
    """Upscale block-resolution image, add title bar + legend strip below."""
    tile = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
    bar = 34
    legend_h = 22 * max(1, (len(legend) + 1) // 2) + 12 if legend else 0
    canvas = Image.new("RGB", (tile.width, tile.height + bar + legend_h), (18, 18, 22))
    canvas.paste(tile, (0, bar))
    draw = ImageDraw.Draw(canvas)
    draw.text((10, 10), title, fill=(255, 255, 255))
    y = bar + tile.height + 8
    for i, (name, n, color) in enumerate(legend):
        col_x = 10 + (i % 2) * (tile.width // 2)
        row_y = y + (i // 2) * 22
        draw.rectangle([col_x, row_y, col_x + 14, row_y + 14], fill=color, outline=(200, 200, 200))
        draw.text((col_x + 20, row_y + 2), f"{name} ({n})", fill=(255, 255, 255))
    return canvas


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("region", type=Path)
    p.add_argument("bounds", type=int, nargs=3, metavar="BLOCK", help="minimum X, minimum Z, side length")
    p.add_argument("--out", type=Path, default=Path("docs/sky_islands/visualizer"))
    args = p.parse_args()
    x0, z0, size = args.bounds
    if size <= 0 or any(v % 16 for v in args.bounds):
        p.error("Use chunk-aligned bounds and a positive size")
    himg, bimg, counts, land, heights, covered, (missing, total_chunks), scale = render(
        args.region, x0, z0, size, args.out)
    legend = [(name, n, biome_color(name)) for name, n in counts.most_common()]
    title_b = (f"Sky Islands biomes  X {x0}..{x0+size-1}  Z {z0}..{z0+size-1}  "
               f"land {100.0*np.count_nonzero(land)/(size*size):.1f}%  chunks {total_chunks-missing}/{total_chunks}")
    title_h = (f"Sky Islands surface height (>=Y{LAND_Y})  X {x0}..{x0+size-1}  Z {z0}..{z0+size-1}  "
               f"land {100.0*np.count_nonzero(land)/(size*size):.1f}%")
    add_panel(bimg, title_b, legend, scale).save(args.out / "topdown_biomes.png")
    add_panel(himg, title_h, [(f"height Y{LAND_Y}..{int(heights[land].max()) if np.any(land) else LAND_Y}", "", (150, 160, 170))], scale).save(args.out / "topdown_height.png")
    legend_path = args.out / "legend.txt"
    with legend_path.open("w", encoding="utf-8") as f:
        f.write(f"{title_b}\nBounds: X {x0}..{x0+size-1}, Z {z0}..{z0+size-1}\n")
        for name, n in counts.most_common():
            f.write(f"{name}: {n} columns, color #{''.join(f'{c:02x}' for c in biome_color(name))}\n")
    print(f"Wrote {args.out / 'topdown_biomes.png'} and {args.out / 'topdown_height.png'} (legend: {legend_path})")


if __name__ == "__main__":
    main()
