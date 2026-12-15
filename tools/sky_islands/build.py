#!/usr/bin/env python3
"""Regenerate the "Autisnautics Sky Islands" Paxi datapack.

The dimension `autisnautics:sky_islands` is derived from two datapacks that are
already in the pack, so it follows them when they are updated:

  * "Skylands Over the Sea" (MIT, Klinbee): the 6 island layers, island noise,
    overworld-like continents/erosion/depth/ridges routers, surface rules and the
    overworld dimension_type. We clip island bodies to crossings and drop the sea layer.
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
# All the web terms are 2D (flat_cache/cache_2d over noises with y_scale 0); only the Skylands
# island density is 3D. Islands are clipped to a window around the web height so that every
# island top meets a filament top without a cliff, and islands in other layers are dropped.
WEB_HW = 10       # half width in blocks before L1 gradient widening
WEB_NODE_RADIUS = 58  # maximum summed distance from two crossing lines
WEB_D = 24        # offset in blocks of the finite-difference gradient estimate
WEB_Y0 = 330      # mean height of the web, inside the island band
WEB_Y_AMP = 60    # +-height swing over ~1000 blocks => slopes well below 1:3
WEB_SLOPE = 500   # density units per unit of the signed distance above (steep edge)
WEB_TOP = 4       # flat walkable top, blocks above the local centre height
WEB_RISE = 8     # top rises by this many blocks per noise unit away from a line (a gentle ramp)
WEB_RELIEF = 0    # island tops may stand this far above the ramp
WEB_FLOOR = 14    # islands keep only the part up to this far below the web height
WEB_KEEL_K = 20   # keel thickness grows with this times the signed distance (reaches full near the centre)
WEB_PAD = 6      # thickness of the flat pad under a node (the island body hangs below it)
WEB_KEEL = 14     # extra thickness under the middle of a filament
WEB_YMAX = 480    # nothing above this: the clipped islands never reach it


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
    dump("worldgen/noise/sky_web_a.json", {"firstOctave": -9, "amplitudes": [1.0, 0.5]})
    dump("worldgen/noise/sky_web_b.json", {"firstOctave": -9, "amplitudes": [1.0, 0.5]})
    dump("worldgen/noise/sky_web_c.json", {"firstOctave": -9, "amplitudes": [1.0, 0.5]})
    dump("worldgen/noise/sky_web_y.json", {"firstOctave": -10, "amplitudes": [1.0, 0.5]})
    D = "worldgen/density_function/sky_web/"
    ref = lambda n: f"{NS}:sky_web/{n}"

    # The lines are the zero sets of three noises (ridges, abs(noise) ~ 0). A plain threshold on
    # abs(noise) gives wildly varying widths and pools into floating blobs around flat spots of
    # the noise that never reach zero. So the threshold is normalised by the local gradient, taken
    # from two shifted samples and the centre: |noise| < halfwidth * |grad| is a strip of constant width in blocks
    # that vanishes where the noise is flat.
    fc = lambda e: {"type": "minecraft:flat_cache", "argument": e}  # evaluate once per 4x4 column cell, not per 3D point

    def shifted(n, dx, dz):
        return {
            "type": "minecraft:flat_cache",
            "argument": {
                "type": "minecraft:cache_2d",
                "argument": {
                    "type": "minecraft:shifted_noise",
                    "noise": f"{NS}:{n}",
                    "xz_scale": 1.0,
                    "y_scale": 0.0,
                    "shift_x": float(dx),
                    "shift_y": 0.0,
                    "shift_z": float(dz),
                },
            },
        }

    def diff(n, dx, dz):  # forward difference: the centre sample is the cached noise itself
        return {"type": "minecraft:abs", "argument": add(shifted(n, dx, dz), mul(-1.0, noise2d(n)))}

    for n in ("a", "b", "c"):
        dump(D + f"abs_{n}.json", {"type": "minecraft:abs", "argument": noise2d(f"sky_web_{n}")})
        dump(D + f"grad_{n}.json", add(diff(f"sky_web_{n}", WEB_D, 0), diff(f"sky_web_{n}", 0, WEB_D)))  # ~ D * |grad|
    # signed distance-like values, >0 inside: halfwidth*|grad| - |noise|
    sd = lambda n, hw: add(mul(hw / WEB_D, ref(f"grad_{n}")), mul(-1.0, ref(f"abs_{n}")))
    mx = lambda *xs: xs[0] if len(xs) == 1 else {"type": "minecraft:max", "argument1": xs[0], "argument2": mx(*xs[1:])}
    mn2 = lambda p, q: {"type": "minecraft:min", "argument1": p, "argument2": q}
    u_df = mn2(mn2(ref("abs_a"), ref("abs_b")), ref("abs_c"))
    dump(D + "u.json", fc(u_df))
    line_df = mul(WEB_SLOPE, mx(sd("a", WEB_HW), sd("b", WEB_HW), sd("c", WEB_HW)))
    dump(D + "line.json", fc(line_df))  # >0 on a filament, scaled so it is ~1 at the centre
    # Taper nodes toward both centre lines. A rectangular gate can leave detached
    # corners near a bend. Compare |a|/ga + |b|/gb < radius by cross multiplication
    # because the density codec has no division. Gradients include the sample offset.
    def crossing(a, b):
        ga, gb = ref("grad_" + a), ref("grad_" + b)
        return add(mul(sd(a, WEB_NODE_RADIUS), gb), mul(-1.0, mul(ref("abs_" + b), ga)))

    nodes = mx(crossing("a", "b"), crossing("b", "c"), crossing("a", "c"))
    dump(D + "gate.json", fc(mul(1000.0, nodes)))
    # Keep the mask on the quart grid, but sample height per column. Flat-caching
    # the height creates four-block terraces exactly where vehicles cross a join.
    height_noise = noise2d("sky_web_y")["argument"]
    dump(D + "height.json", add(WEB_Y0, mul(WEB_Y_AMP, height_noise)))
    dump(D + "surface.json", add(ref("height"), WEB_TOP, mul(float(WEB_RISE), ref("u"))))
    y = {"type": "minecraft:y_clamped_gradient", "from_y": -64, "to_y": 656, "from_value": -64, "to_value": 656}
    top = add(ref("surface"), mul(-1.0, y))  # >0 below the surface
    clampline = {"type": "minecraft:clamp", "input": mul(WEB_KEEL_K, mx(sd("a", WEB_HW), sd("b", WEB_HW), sd("c", WEB_HW))), "min": 0, "max": 1}
    bottom = add(y, mul(-1.0, add(ref("height"), mul(-1.0, add(2.0, mul(float(WEB_KEEL), clampline))))))
    mn = lambda p, q: {"type": "minecraft:min", "argument1": p, "argument2": q}
    strip = mn(mn(top, bottom), ref("line"))
    pad_bottom = add(y, mul(-1.0, add(ref("height"), float(-WEB_PAD))))
    pad = mn(mn(top, pad_bottom), mul(WEB_SLOPE / 100.0, ref("gate")))  # a flat plaza at every node
    dump(D + "final.json", mul(0.2, {"type": "minecraft:max", "argument1": strip, "argument2": pad}))
    # island window: up to the surface plus some relief, down to WEB_FLOOR under the web height
    dump(D + "cap.json", add(ref("surface"), WEB_RELIEF))
    dump(D + "floor.json", add(ref("height"), float(-WEB_FLOOR)))
    win_top = add(ref("cap"), mul(-1.0, y))
    win_bot = add(y, mul(-1.0, ref("floor")))
    dump(D + "window.json", mul(0.2, mn(win_top, win_bot)))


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
