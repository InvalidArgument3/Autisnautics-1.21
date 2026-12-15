"""Arm atlas (brass/copper Create style, repainted from the AH panel layout), body-frame texture, item icon."""
import os, sys, math
import numpy as np
from PIL import Image, ImageDraw
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TEX = ROOT + "/companion-mods/adventurers-harness-portals/src/main/resources/assets/adventurers_harness_portals/textures/"
BANDS = [  # (max luminance, color)
    (0.10, (30, 26, 28)), (0.26, (74, 48, 32)), (0.40, (140, 78, 48)), (0.56, (170, 118, 44)),
    (0.72, (206, 156, 62)), (0.86, (232, 188, 84)), (1.01, (250, 224, 140))]

def band(l):
    for m, c in BANDS:
        if l < m: return c
    return BANDS[-1][1]

def recolor_atlas(src, dst, dither=True):
    im = Image.open(TEX + src).convert("RGBA"); a = np.array(im)
    out = a.copy()
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            r, g, b, al = (int(v) for v in a[y, x])
            if al == 0: continue
            l = (0.3 * r + 0.59 * g + 0.11 * b) / 255
            # ordered dither between neighbouring bands for a hand-hammered metal look
            l += ((x * 3 + y * 5) % 4 - 1.5) * 0.012
            blue = b > r + 25 and l < 0.55   # saturated panel inserts -> copper
            c = band(l)
            if blue: c = tuple(int(v * s) for v, s in zip(c, (1.0, .72, .55)))
            out[y, x, :3] = c
    img = Image.fromarray(out)
    # rivets: darken 1px at each panel corner pattern already present; add copper studs on large panels
    img.save(TEX + dst)

def body_frame():
    recolor_atlas("models/harness/psimetal.png", "models/harness/blaze.png")

def item_icon():
    S = 16
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    dk, br, hi, cu = (60, 40, 24), (190, 138, 52), (244, 206, 100), (176, 92, 54)
    # harness chassis: shoulders + brass plate
    d.rectangle([2, 3, 13, 12], fill=dk)
    d.rectangle([3, 4, 12, 11], fill=br)
    d.rectangle([3, 4, 12, 4], fill=hi); d.rectangle([3, 11, 12, 11], fill=(120, 80, 30))
    d.rectangle([2, 2, 4, 3], fill=cu); d.rectangle([11, 2, 13, 3], fill=cu)   # pauldron studs
    d.rectangle([2, 12, 4, 14], fill=dk); d.rectangle([11, 12, 13, 14], fill=dk)  # arm stubs
    # cage window with the blaze
    d.rectangle([5, 5, 10, 10], fill=(30, 22, 22))
    d.rectangle([6, 5, 9, 8], fill=(246, 196, 56))
    d.rectangle([6, 5, 9, 5], fill=(255, 236, 130))
    d.point([(6, 6), (9, 6)], fill=(70, 20, 0)); d.point([(7, 6), (8, 6)], fill=(255, 255, 220))
    d.line([(6, 8), (9, 8)], fill=(200, 110, 14))
    d.point([(5, 9), (10, 9), (7, 10), (8, 10)], fill=(255, 140, 24))   # rods
    # cog bits
    d.point([(1, 7), (1, 8), (14, 7), (14, 8)], fill=(236, 190, 84))
    d.point([(1, 6), (14, 9)], fill=(150, 100, 40))
    im.save(TEX + "item/blaze_harness.png")

if __name__ == "__main__":
    recolor_atlas("entity/arm_psimetal.png", "entity/arm_blaze.png")
    body_frame(); item_icon()
    print("art ok")
