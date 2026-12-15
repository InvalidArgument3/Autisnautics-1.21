#!/usr/bin/env python3
"""Regenerate the "Autisnautics Sky Islands" Paxi datapack.

The dimension `autisnautics:sky_islands` is derived from two datapacks that are
already in the pack, so it follows them when they are updated:

  * "Skylands Over the Sea" (MIT, Klinbee): the 6 island layers, island noise,
    overworld-like continents/erosion/depth/ridges routers, surface rules and the
    overworld dimension_type. We keep all of it and only drop the sea layer.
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


# --- connecting web ("cosmic web": nodes = islands, filaments = land bridges) ------------------
WEB_W = 0.045  # half width of a filament in noise units (about 8-12 blocks per side)
WEB_Y0 = 330   # mean height of the web, inside the island band
WEB_Y_AMP = 90  # +-height swing over ~1000 blocks => slopes well below 1:3
WEB_GATE = 0.22  # islands only survive within this many noise units of a web line (opens the voids)
WEB_TOP = 4     # flat walkable top, blocks above the local centre height
WEB_KEEL = 14   # extra thickness under the middle of a filament


def noise2d(name, scale=1.0):
    return {
        "type": "minecraft:flat_cache",
        "argument": {
            "type": "minecraft:cache_2d",
            "argument": {"type": "minecraft:noise", "noise": f"{NS}:{name}", "xz_scale": scale, "y_scale": 0},
        },
    }


def add(*a):
    r = a[0]
    for x in a[1:]:
        r = {"type": "minecraft:add", "argument1": r, "argument2": x}
    return r


def mul(a, b):
    return {"type": "minecraft:mul", "argument1": a, "argument2": b}


def write_web():
    dump("worldgen/noise/sky_web_a.json", {"firstOctave": -9, "amplitudes": [1.0, 1.0, 0.5]})
    dump("worldgen/noise/sky_web_b.json", {"firstOctave": -9, "amplitudes": [1.0, 1.0, 0.5]})
    dump("worldgen/noise/sky_web_y.json", {"firstOctave": -10, "amplitudes": [1.0, 0.5]})
    D = "worldgen/density_function/sky_web/"
    ref = lambda n: f"{NS}:sky_web/{n}"

    def line(noise):  # 1 on the filament centre line, 0 at +-WEB_W, negative outside
        return add(1.0, mul(-1.0 / WEB_W, {"type": "minecraft:abs", "argument": noise}))

    line_df = {"type": "minecraft:max", "argument1": line(noise2d("sky_web_a")), "argument2": line(noise2d("sky_web_b"))}
    dump(D + "line.json", line_df)
    def gate(noise):
        return add(1.0, mul(-1.0 / WEB_GATE, {"type": "minecraft:abs", "argument": noise}))
    dump(D + "gate.json", {"type": "minecraft:max", "argument1": gate(noise2d("sky_web_a")), "argument2": gate(noise2d("sky_web_b"))})
    # centre height of the web: smooth, gently rolling, same everywhere a filament is
    dump(D + "height.json", add(WEB_Y0, mul(WEB_Y_AMP, noise2d("sky_web_y"))))
    y = {"type": "minecraft:y_clamped_gradient", "from_y": -64, "to_y": 656, "from_value": -64, "to_value": 656}
    top = add(add(ref("height"), WEB_TOP), mul(-1.0, y))  # >0 below the flat top
    # clamp/abs only take inline functions (DIRECT_CODEC), not references
    clampline = {"type": "minecraft:clamp", "input": line_df, "min": 0, "max": 1}
    bottom = add(y, mul(-1.0, add(ref("height"), mul(-1.0, add(2.0, mul(float(WEB_KEEL), clampline))))))  # >0 above the keel
    dump(
        D + "final.json",
        mul(
            0.2,
            {
                "type": "minecraft:min",
                "argument1": {"type": "minecraft:min", "argument1": top, "argument2": bottom},
                "argument2": mul(25.0, ref("line")),
            },
        ),
    )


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
    # The islands are the nodes of a cosmic-web-like membrane: max() with sky_web/final, see write_web().
    ns["noise_router"]["final_density"] = {
        "type": "minecraft:range_choice",
        "input": "minecraft:y",
        "min_inclusive": dtype["min_y"],
        "max_exclusive": 205,
        "when_in_range": -1,
        "when_out_of_range": {
            "type": "minecraft:max",
            "argument1": {
                "type": "minecraft:min",
                "argument1": "skylands_over_the_sea:terrain/final",
                "argument2": mul(4.0, f"{NS}:sky_web/gate"),
            },
            "argument2": f"{NS}:sky_web/final",
        },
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
