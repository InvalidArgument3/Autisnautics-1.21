#!/usr/bin/env python3
"""Regenerate the "Autisnautics Sky Islands" Paxi datapack.

The dimension `autisnautics:sky_islands` is derived from two datapacks that are
already in the pack, so it follows them when they are updated:

  * "Skylands Over the Sea" (MIT, Klinbee): the 6 island layers, island noise,
    overworld-like continents/erosion/depth/ridges routers, surface rules and the
    overworld dimension_type. We clip island bodies to widened edges and drop the sea layer.
  * "Terralith": the 1700+ entry multi_noise biome source of the overworld.

Run from the pack root:  python tools/sky_islands/build.py
"""
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DP = os.path.join(ROOT, "config", "paxi", "datapacks")
SKY = os.path.join(DP, "Skylands Over the Sea", "data", "minecraft")
SKY_OVERLAY = os.path.join(DP, "Skylands Over the Sea", "overlay_1_20_5", "data", "minecraft")
TERRA = os.path.join(DP, "Terralith", "data", "minecraft")
OUT_NAME = "Autisnautics Sky Islands"
OUT = os.path.join(DP, OUT_NAME)
NS = "autisnautics"
ID = "sky_islands"


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def dump(rel, data, pretty=False):
    path = os.path.join(OUT, "data", NS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        if pretty:
            json.dump(data, f, indent=2)
        else:
            json.dump(data, f, separators=(",", ":"))
        f.write("\n")


# Lithostitched returns the distance to the second nearest site minus that to
# the nearest. The gap vanishes along every shared edge, including junctions.
WEB_GRID = 288
WEB_GAP = 55
WEB_PAD_GAP = 130
WEB_PAD_FALLOFF = 360
WEB_WARP = 150
WEB_Y0 = 330
WEB_Y_AMP = 60
WEB_TOP = 4
WEB_FLOOR = 14
WEB_PAD = 6
WEB_KEEL = 14
WEB_YMAX = 480


def noise2d(name):
    return {
        "type": "minecraft:cache_2d",
        "argument": {"type": "minecraft:noise", "noise": f"{NS}:{name}", "xz_scale": 1.0, "y_scale": 0},
    }


def add(*a):
    r = a[0]
    for x in a[1:]:
        r = {"type": "minecraft:add", "argument1": r, "argument2": x}
    return r


def mul(a, b):
    return {"type": "minecraft:mul", "argument1": a, "argument2": b}


def write_web():
    for key in ("a", "b", "c", "y"):
        dump(f"worldgen/noise/sky_web_{key}.json", {"firstOctave": -10 if key == "y" else -9, "amplitudes": [1.0, 0.5]})
    D = "worldgen/density_function/sky_web/"
    ref = lambda n: f"{NS}:sky_web/{n}"
    fc = lambda e: {"type": "minecraft:flat_cache", "argument": e}

    # Use the same warped coordinate system for every cell. Unlike independent
    # zero contours, the boundary of one cell always joins neighboring edges.
    dump(D + "cells.json", {
        "type": "lithostitched:cellular",
        "grid_dimensions": {"horizontal": WEB_GRID, "vertical": 0},
        "jitter": 0.65,
        "return_type": "distance_2_sub",
        "salt": 273125,
    })
    dump(D + "gap.json", fc({
        "type": "lithostitched:shift", "input": ref("cells"),
        "shift_x": mul(WEB_WARP, noise2d("sky_web_a")),
        "shift_y": 0, "shift_z": mul(WEB_WARP, noise2d("sky_web_b")),
    }))
    # Widen the web into islands without ever narrowing the through route.
    dump(D + "line.json", fc(add(WEB_GAP, mul(-1, ref("gap")))))
    taper = mul(-WEB_PAD_FALLOFF, {"type": "minecraft:abs", "argument": noise2d("sky_web_c")})
    dump(D + "gate.json", fc(add(WEB_PAD_GAP, taper, mul(-1, ref("gap")))))
    # Keep the mask on the quart grid, but sample height per block to avoid terraces.
    dump(D + "height.json", add(WEB_Y0, mul(WEB_Y_AMP, noise2d("sky_web_y"))))
    dump(D + "surface.json", add(ref("height"), WEB_TOP))
    y = {"type": "minecraft:y_clamped_gradient", "from_y": -64, "to_y": 656, "from_value": -64, "to_value": 656}
    top = add(ref("surface"), mul(-1.0, y))  # >0 below the surface
    clampline = {"type": "minecraft:clamp", "input": mul(1.0 / WEB_GAP, ref("line")), "min": 0, "max": 1}
    bottom = add(y, mul(-1.0, add(ref("height"), mul(-1.0, add(2.0, mul(float(WEB_KEEL), clampline))))))
    mn = lambda p, q: {"type": "minecraft:min", "argument1": p, "argument2": q}
    strip = mn(mn(top, bottom), ref("line"))
    pad_bottom = add(y, mul(-1.0, add(ref("height"), float(-WEB_PAD))))
    pad = mn(mn(top, pad_bottom), ref("gate"))
    dump(D + "final.json", mul(0.2, {"type": "minecraft:max", "argument1": strip, "argument2": pad}))
    # island window: up to the surface, down to WEB_FLOOR under the web height
    dump(D + "floor.json", add(ref("height"), float(-WEB_FLOOR)))
    win_bot = add(y, mul(-1.0, ref("floor")))
    dump(D + "window.json", mul(0.2, mn(top, win_bot)))


def main():
    # 1. dimension_type: same as the skylands overworld (min_y -64, height 720).
    # (the overlay_1_20_5 copy is the one in 1.21 format, the base copy is pre-1.20.5)
    dtype = load(os.path.join(SKY_OVERLAY, "dimension_type", "overworld.json"))
    dump(f"dimension_type/{ID}.json", dtype, pretty=True)

    # 2. noise_settings: skylands overworld settings minus the sea.
    ns = load(os.path.join(SKY, "worldgen", "noise_settings", "overworld.json"))
    ns["sea_level"] = dtype["min_y"]  # nothing is below it: no water table at all
    # Aquifers have to stay ON: Better Caves casts the aquifer to its own mixin type and
    # throws when aquifers are disabled. So make them inert instead: the global fluid is
    # air and the lava noise is 0 (lava needs |noise| > 0.3), so no water/lava can appear.
    ns["aquifers_enabled"] = True
    ns["default_fluid"] = {"Name": "minecraft:air"}
    ns["noise_router"]["lava"] = 0
    ns["ore_veins_enabled"] = False  # big copper/iron veins only exist at y<51
    # Skylands' terrain/combined = vanilla ground (y<81) + ocean (81..205) + islands.
    # Keep only the islands: everything under the lowest island layer is open sky.
    # Routes and island pads share the same surface.
    ns["noise_router"]["final_density"] = {
        "type": "minecraft:range_choice",
        "input": "minecraft:y",
        "min_inclusive": 205,
        "max_exclusive": WEB_YMAX,
        "when_in_range": {
            "type": "minecraft:max",
            "argument1": {
                # Skip expensive 3D terrain outside node footprints. The pad already
                # supplies the top, so the original islands only add underside detail.
                "type": "minecraft:range_choice",
                "input": f"{NS}:sky_web/gate",
                "min_inclusive": 0,
                "max_exclusive": 1000000,
                "when_in_range": {
                    "type": "minecraft:min",
                    "argument1": "skylands_over_the_sea:terrain/final",
                    "argument2": f"{NS}:sky_web/window",
                },
                "when_out_of_range": -1,
            },
            "argument2": f"{NS}:sky_web/final",
        },
        "when_out_of_range": -1,
    }
    write_web()
    dump(f"worldgen/noise_settings/{ID}.json", ns)

    # 3. dimension: Terralith's overworld biome source + the settings above.
    terra = load(os.path.join(TERRA, "dimension", "overworld.json"))
    dump(
        f"dimension/{ID}.json",
        {
            "type": f"{NS}:{ID}",
            "generator": {
                "type": "minecraft:noise",
                "settings": f"{NS}:{ID}",
                "biome_source": terra["generator"]["biome_source"],
            },
        },
    )

    with open(os.path.join(OUT, "pack.mcmeta"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(
            {
                "pack": {
                    "pack_format": 48,
                    "supported_formats": {"min_inclusive": 15, "max_inclusive": 99},
                    "description": "Overworld-like floating islands, no sea. Dimension autisnautics:sky_islands. Generated by tools/sky_islands/build.py.",
                }
            },
            f,
            indent=2,
        )
        f.write("\n")


if __name__ == "__main__":
    main()
