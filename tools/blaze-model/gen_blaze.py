"""Generates BlazeHarnessModel cube layer (Java), hand-painted textures (+glow, variants) and arm/item art.
Run: python tools/blaze-model/gen_blaze.py   (needs Pillow, numpy)"""
import math, random, re, sys, os
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import spec
from spec import PARTS, ORDER

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
MOD = ROOT + "/companion-mods/adventurers-harness-portals/src/main/"
TEX = MOD + "resources/assets/adventurers_harness_portals/textures/"
JAVA = MOD + "java/dev/wyseman/harnessportals/client/BlazeHarnessModel.java"
GW, GH, PX = 128, 64, 4  # logical grid, px per unit

def pack():
    global GH
    placed, used = spec.pack()
    return placed

PLACED = None

def rects_of(u, v, w, h, d):
    f = lambda a: int(round(a * PX))
    return {
        "top": (f(u + d), f(v), f(w), f(d)), "bottom": (f(u + d + w), f(v), f(w), f(d)),
        "left": (f(u), f(v + d), f(d), f(h)), "front": (f(u + d), f(v + d), f(w), f(h)),
        "right": (f(u + d + w), f(v + d), f(d), f(h)), "back": (f(u + 2 * d + w), f(v + d), f(w), f(h)),
    }

# ---------- palettes ----------
def C(r, g, b): return np.array([r, g, b], float)
PAL = {
    "brass": dict(base=C(184, 134, 52), hi=C(238, 192, 88), lo=C(112, 74, 28), edge=C(70, 46, 20)),
    "andesite": dict(base=C(128, 130, 124), hi=C(160, 162, 154), lo=C(88, 90, 86), edge=C(60, 62, 60)),
    "iron": dict(base=C(54, 52, 58), hi=C(96, 92, 100), lo=C(30, 28, 32), edge=C(16, 14, 18)),
    "copper": dict(base=C(184, 98, 58), hi=C(236, 150, 96), lo=C(110, 52, 30), edge=C(66, 30, 18)),
    "leather": dict(base=C(104, 66, 40), hi=C(142, 98, 60), lo=C(64, 38, 22), edge=C(40, 24, 14)),
    "cog": dict(base=C(196, 146, 60), hi=C(246, 206, 104), lo=C(120, 80, 30), edge=C(76, 50, 22)),
    "cogtooth": dict(base=C(236, 190, 90), hi=C(255, 236, 150), lo=C(150, 104, 40), edge=C(96, 64, 26)),
    "cogdark": dict(base=C(128, 84, 34), hi=C(176, 124, 54), lo=C(78, 48, 20), edge=C(44, 28, 12)),
    "smoke": dict(base=C(84, 82, 86), hi=C(132, 130, 136), lo=C(48, 46, 50), edge=C(36, 34, 38)),
}
VARIANTS = {  # hot-part palettes
    "flame": dict(head=C(244, 190, 52), headhi=C(255, 232, 120), headlo=C(206, 112, 18), rod=C(232, 150, 28),
                  rodhi=C(255, 214, 80), rodlo=C(160, 80, 12), eye=C(255, 246, 180), socket=C(88, 28, 0),
                  fl=C(255, 132, 18), flhi=C(255, 226, 110), em=C(255, 150, 30)),
    "seething": dict(head=C(96, 176, 236), headhi=C(214, 244, 255), headlo=C(34, 92, 190), rod=C(70, 150, 230),
                     rodhi=C(190, 232, 255), rodlo=C(28, 70, 160), eye=C(255, 255, 255), socket=C(8, 30, 84),
                     fl=C(60, 140, 255), flhi=C(210, 244, 255), em=C(130, 200, 255)),
    "ash": dict(head=C(60, 54, 52), headhi=C(88, 80, 76), headlo=C(32, 28, 28), rod=C(70, 60, 54),
                rodhi=C(96, 86, 78), rodlo=C(36, 30, 28), eye=C(150, 50, 24), socket=C(20, 16, 16),
                fl=C(60, 54, 52), flhi=C(88, 80, 76), em=C(70, 60, 54)),
}

rng = random.Random(11)

def fill_rect(img, rect, base, noise=10, hi=None, lo=None, edge=None, vgrad=0.0, speck=None):
    x, y, w, h = rect
    if w <= 0 or h <= 0: return
    a = np.zeros((h, w, 3)); a[:] = base
    if vgrad:
        t = np.linspace(1, -1, h)[:, None, None]
        a = a + t * vgrad * (hi - lo) / 2 if hi is not None else a
    if noise:
        a += np.random.RandomState(rng.randint(0, 1 << 30)).randint(-noise, noise + 1, (h, w, 1))
    if speck is not None:
        rs = np.random.RandomState(rng.randint(0, 1 << 30))
        m = rs.rand(h, w) < 0.18
        a[m] = a[m] * 0.78
        m2 = rs.rand(h, w) < 0.10
        a[m2] = np.minimum(255, a[m2] * 1.18)
    if hi is not None and h > 2 and w > 2:   # bevel: light top/left, dark bottom/right
        a[0, :] = hi; a[:, 0] = hi
        a[-1, :] = lo; a[:, -1] = lo
    if edge is not None and h > 4 and w > 4:
        a[0, :] = a[0, :] * .6 + edge * .4; a[-1, :] = a[-1, :] * .6 + edge * .4
        a[:, 0] = a[:, 0] * .6 + edge * .4; a[:, -1] = a[:, -1] * .6 + edge * .4
    a = np.clip(a, 0, 255).astype(np.uint8)
    arr = np.array(img)
    arr[y:y + h, x:x + w, :3] = a; arr[y:y + h, x:x + w, 3] = 255
    img.paste(Image.fromarray(arr))

def paint_cube(img, gimg, u, v, w, h, d, mat, gspec, var):
    R = rects_of(u, v, w, h, d)
    P = VARIANTS[var]
    for face, rect in R.items():
        x, y, rw, rh = rect
        d_ = ImageDraw.Draw(img); g_ = ImageDraw.Draw(gimg)
        if mat in PAL:
            p = PAL[mat]
            if mat in ("cog", "cogtooth", "cogdark"):
                fill_rect(img, rect, p["base"], 8, p["hi"], p["lo"], p["edge"])
            elif mat == "smoke":
                fill_rect(img, rect, p["base"], 14, None, None, None, speck=True)
            else:
                fill_rect(img, rect, p["base"], 7 if mat != "andesite" else 12, p["hi"], p["lo"], p["edge"],
                          speck=True if mat == "andesite" else None)
            # rivets on big brass/iron faces
            if mat in ("brass", "copper", "iron") and rw >= 14 and rh >= 8 and face in ("front", "back", "top"):
                for rx in (x + 2, x + rw - 3):
                    for ry in (y + 2, y + rh - 3):
                        d_.point((rx, ry), fill=tuple(int(c) for c in p["lo"]))
                        d_.point((rx + 1, ry - 1) if False else (rx, ry - 1), fill=tuple(int(c) for c in p["hi"]))
            if mat == "leather" and rw >= 6 and rh >= 6:   # stitching
                for sx in range(x + 2, x + rw - 2, 3):
                    d_.point((sx, y + 1), fill=tuple(int(c) for c in PAL["leather"]["hi"]))
                    d_.point((sx, y + rh - 2), fill=tuple(int(c) for c in PAL["leather"]["hi"]))
            if mat == "andesite" and face in ("front", "back") and rw > 20:   # brick seams
                d_.line([(x, y + rh // 2), (x + rw - 1, y + rh // 2)], fill=tuple(int(c) for c in p["lo"]))
        elif mat == "blazehead":
            fill_rect(img, rect, P["head"], 8, P["headhi"], P["headlo"], P["headlo"], vgrad=0.5)
            if face == "back":
                # blaze face: 13x13 px
                w_, h_ = rw, rh
                sc = tuple(int(c) for c in P["socket"]); ec = tuple(int(c) for c in P["eye"])
                for ex in (x + 2, x + w_ - 6):
                    d_.rectangle([ex, y + 4, ex + 3, y + 6], fill=sc)
                    d_.rectangle([ex + 1, y + 5, ex + 2, y + 5], fill=ec)
                    g_.rectangle([ex, y + 4, ex + 3, y + 6], fill=(255, 255, 255, 255))
                for mx in range(x + 3, x + w_ - 3, 2):
                    d_.rectangle([mx, y + 9, mx, y + 10], fill=sc)
                g_.rectangle([x + 3, y + 9, x + w_ - 4, y + 10], fill=(255, 190, 120, 140))
                d_.rectangle([x, y, x + w_ - 1, y], fill=tuple(int(c) for c in P["headhi"]))
            else:
                # side "hair" streaks
                for k in range(4):
                    d_.line([(x + 1 + k * 3, y + 1), (x + 1 + k * 3, y + rh - 2)], fill=tuple(int(c) for c in P["headlo"]))
                g_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(255, 180, 90, 70))
        elif mat == "rod":
            fill_rect(img, rect, P["rod"], 8, P["rodhi"], P["rodlo"], P["rodlo"])
            for k in range(y + 3, y + rh, 6):
                d_.line([(x, k), (x + rw - 1, k)], fill=tuple(int(c) for c in P["rodlo"]))
            g_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(255, 190, 110, 120))
        elif mat == "flame":
            fill_rect(img, rect, P["fl"], 10, P["flhi"], P["fl"], None)
            g_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(255, 210, 150, 200))
        elif mat == "ember":
            fill_rect(img, rect, P["em"], 6, None, None, None)
            g_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(255, 220, 160, 255))
        # glow specs on static parts
        if gspec == "slit" and face == "back":
            d_.rectangle([x + 3, y + 2, x + rw - 4, y + rh - 3], fill=(40, 12, 4))
            for k in range(x + 4, x + rw - 4, 4):
                d_.line([(k, y + 3), (k, y + rh - 4)], fill=(120, 40, 10))
                g_.line([(k, y + 3), (k, y + rh - 4)], fill=(255, 150, 70, 255))
        if gspec == "vein" and face in ("front", "back", "left", "right") and rw >= 3:
            g_.line([(x + rw // 2, y + 2), (x + rw // 2, y + rh - 3)], fill=(255, 140, 60, 170))
        if gspec == "dial" and face == "front":
            d_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(26, 22, 24))
            d_.ellipse([x + 1, y + 1, x + rw - 2, y + rh - 2], outline=(200, 150, 60), fill=(48, 40, 38))
            for k in range(7):
                a = math.radians(200 + k * 23)
                px_, py_ = x + rw / 2 + math.cos(a) * rw * .34, y + rh / 2 + math.sin(a) * rh * .34
                g_.point((int(px_), int(py_)), fill=(255, 180, 90, 255))
        if gspec == "bulb" and face in ("front",):
            d_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(190, 60, 20))
            g_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(255, 200, 140, 255))
        if gspec == "full" and mat in PAL:
            g_.rectangle([x, y, x + rw - 1, y + rh - 1], fill=(255, 180, 100, 120))

def build_textures():
    placed = spec.pack()[0]
    W, H = GW * PX, GH * PX
    outs = {}
    for var, name in (("flame", "blaze_extras"), ("ash", "blaze_extras_cold"), ("seething", "blaze_extras_seething")):
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0)); gimg = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        global rng
        rng = random.Random(11)
        for n in ORDER:
            for i, c in enumerate(PARTS[n]["cubes"]):
                mat, x, y, z, w, h, d, g = c
                if mat == "smoke": continue
                u, v = placed[(n, i)]
                paint_cube(img, gimg, u, v, w, h, d, mat, g, var)
        img.save(TEX + f"models/harness/{name}.png")
        if var == "flame":
            gimg.save(TEX + "models/harness/blaze_extras_glow.png")
    paint_smoke(placed)
    return placed

def paint_smoke(placed):
    """Soft translucent grey puffs: alpha-faded blobs, lighter at the core, no hard edges."""
    img = Image.new("RGBA", (GW * PX, GH * PX), (0, 0, 0, 0))
    rs = np.random.RandomState(5)
    for n in ORDER:
        for i, c in enumerate(PARTS[n]["cubes"]):
            mat, x, y, z, w, h, d, g = c
            if mat != "smoke": continue
            u, v = placed[(n, i)]
            for face, (rx, ry, rw, rh) in rects_of(u, v, w, h, d).items():
                yy, xx = np.mgrid[0:rh, 0:rw]
                dist = np.sqrt(((xx - (rw - 1) / 2) / (rw / 2)) ** 2 + ((yy - (rh - 1) / 2) / (rh / 2)) ** 2)
                a = np.clip(1.15 - dist, 0, 1) * 0.9 + rs.rand(rh, rw) * 0.12
                a = np.clip(a, 0, 1)
                lum = 150 + 70 * np.clip(1 - dist, 0, 1) + rs.randint(-10, 11, (rh, rw))
                arr = np.zeros((rh, rw, 4), np.uint8)
                arr[..., 0] = np.clip(lum, 0, 255); arr[..., 1] = np.clip(lum - 2, 0, 255); arr[..., 2] = np.clip(lum + 4, 0, 255)
                arr[..., 3] = (a * 255).astype(np.uint8)
                img.paste(Image.fromarray(arr), (rx, ry))
    img.save(TEX + "models/harness/blaze_smoke.png")

def extents():
    """World-space (model px) bounds of the scaled unit + hot parts + unscaled rig, for the clearance box."""
    import itertools
    px, py, pz = spec.UNIT_PIVOT; S = spec.UNIT_SCALE
    lo = [1e9] * 3; hi = [-1e9] * 3
    for n in ORDER:
        P = spec.PARTS[n]
        if P["group"] not in ("unit", "hot"): continue
        ox, oy, oz = P["pose"][:3]
        for mat, x, y, z, w, h, d, g in P["cubes"]:
            for cx, cy, cz in itertools.product((x, x + w), (y, y + h), (z, z + d)):
                p = (ox + cx, oy + cy, oz + cz)
                for k, (v, pv) in enumerate(zip(p, (px, py, pz))):
                    w_ = pv + S * (v - pv)
                    lo[k] = min(lo[k], w_); hi[k] = max(hi[k], w_)
    return lo, hi

# ---------- Java ----------
def f(v):
    s = ("%.2f" % v).rstrip("0").rstrip(".")
    return (s if "." in s else s + ".0") + "F"

def java_layer(placed):
    out = []
    for n in ORDER:
        P = PARTS[n]
        px, py, pz, rx, ry, rz = P["pose"]
        if (px, py, pz, rx, ry, rz) == (0, 0, 0, 0, 0, 0):
            pose = "PartPose.ZERO"
        elif (rx, ry, rz) == (0, 0, 0):
            pose = f"PartPose.offset({f(px)}, {f(py)}, {f(pz)})"
        else:
            pose = f"PartPose.offsetAndRotation({f(px)}, {f(py)}, {f(pz)}, {f(rx)}, {f(ry)}, {f(rz)})"
        parent = P.get("parent") or {"base": "baseGroup", "unit": "unitInner", "hot": "hotInner", "smoke": "smokeGroup"}[P["group"]]
        has_children = any(PARTS[m].get("parent") == n for m in ORDER)
        cubes = []
        for i, c in enumerate(P["cubes"]):
            mat, x, y, z, w, h, d, g = c
            u, v = placed[(n, i)]
            cubes.append(f"                        .texOffs({u}, {v}).addBox({f(x)}, {f(y)}, {f(z)}, {f(w)}, {f(h)}, {f(d)})")
        body = "CubeListBuilder.create()" + ("\n" + "\n".join(cubes) if cubes else "")
        lhs = f"PartDefinition {n} = " if has_children else ""
        out.append(f'        {lhs}{parent}.addOrReplaceChild(\n                "{n}",\n                {body},\n                {pose}\n        );\n')
    return "\n".join(out)

TEMPLATE = open(os.path.join(os.path.dirname(__file__), "BlazeHarnessModel.java.tpl"), encoding="utf-8").read()

def main():
    placed = build_textures()
    java = TEMPLATE.replace("//@@LAYER@@", java_layer(placed))
    open(JAVA, "w", encoding="utf-8", newline="\n").write(java)
    lo, hi = extents(); print("unit extents (cog-rotation worst case +-1.4r not included)", [round(v, 2) for v in lo], [round(v, 2) for v in hi])
    print("textures + java written; cubes:", sum(len(PARTS[n]['cubes']) for n in ORDER))

if __name__ == "__main__":
    main()
