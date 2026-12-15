"""Single source of truth for the Blaze Burner harness back unit.

Defines every cube (model px, y down, harness back is +z), packs UVs on a 128x128 logical grid
(4 px per unit => 512 px textures) and exposes the part tree to gen_blaze.py (Java + textures)
and to the offline preview renderer. All dims are multiples of 0.25 so UVs land on whole pixels.
"""
import math

# part tree: name -> dict(group, pose=(x,y,z,rx,ry,rz), cubes=[(mat, x,y,z,w,h,d, glow)])
PARTS = {}
ORDER = []

def part(name, group, pose=(0, 0, 0, 0, 0, 0)):
    PARTS[name] = dict(group=group, pose=pose, cubes=[])
    ORDER.append(name)
    return PARTS[name]["cubes"]

def cog(name, pose, r):
    """Gear whose axis is z (mounted on the back face, readable from back and 3/4)."""
    c = part(name, "unit", pose)
    t = 0.75
    c.append(("cog", -r, -r * .45, -t / 2, 2 * r, r * .9, t, None))
    c.append(("cog", -r * .45, -r, -t / 2, r * .9, 2 * r, t, None))
    c.append(("cog", -r * .7, -r * .7, -t / 2 - .25, r * 1.4, r * 1.4, t + .5, None))
    for sy in (-1, 1):
        for sx in (-1, 1):
            c.append(("cog", sx * r * .68 - .5, sy * r * .68 - .5, -t / 2, 1, 1, t, None))
    c.append(("iron", -.5, -.5, -t / 2 - .5, 1, 1, t + 1, None))

# ---------------- static pack ----------------
s = part("pack", "unit")
# tank (andesite casing) + brass bands + rivets
s += [("andesite", -4, 8, 3, 8, 3.5, 5, None),
      ("brass", -4.25, 7.75, 2.75, 8.5, .75, 5.5, None),
      ("brass", -4.25, 10.75, 2.75, 8.5, .75, 5.5, None),
      ("iron", -2.5, 9, 8, 5, 1.5, .25, "slit")]
for x in (-3.75, -1.5, 1.0, 3.25):
    s.append(("iron", x, 7.9, 8.25, .5, .5, .25, None))
    s.append(("iron", x, 10.9, 8.25, .5, .5, .25, None))
# cage: top ring, caps, posts, clamps, crossbars
s += [("brass", -4, 0, 3, 8, 1, 5, None)]
for x in (-4.25, 2.75):
    for z in (2.75, 6.75):
        s.append(("brass", x, -.5, z, 1.5, .5, 1.5, None))
for x in (-4, 3):
    for z in (3, 7):
        s.append(("iron", x, 1, z, 1, 7, 1, "vein"))
        s.append(("brass", x - .25, 5.25, z - .25, 1.5, .75, 1.5, None))
s += [("iron", -3, 4.25, 7, 6, .5, 1, None), ("iron", -3, 4.25, 3, 6, .5, 1, None),
      ("iron", -4, 4.25, 4, 1, .5, 3, None), ("iron", 3, 4.25, 4, 1, .5, 3, None)]
# exhaust stacks + hopper
for x in (-3, 1):
    s += [("iron", x, -3, 4.5, 2, 2.5, 2, None), ("brass", x - .25, -3.5, 4.25, 2.5, .75, 2.5, None),
          ("brass", x - .25, -.75, 4.25, 2.5, .5, 2.5, None)]
s += [("brass", -1, -1.5, 4.5, 2, 1.5, 2, None), ("iron", -1.25, -1.75, 4.25, 2.5, .25, 2.5, None),
      ("copper", -.5, -2.25, 5, 1, .5, 1, None)]
# copper pipes tank -> stacks
s += [("copper", -3.75, 1, 3.25, .5, .5, 4.25, None), ("copper", 3.25, 1, 3.25, .5, .5, 4.25, None)]
# bracket arms carrying the small cogs
for sx in (-1, 1):
    s.append(("iron", 3.5 if sx > 0 else -5.75, 5.5, 7.75, 2.25, 1, .5, None))
# front rig: straps, plate, dial, buckle, pauldrons (unscaled, hugs the torso)
s = part("rig", "base")
s += [("leather", -3.9, -.5, -2.5, 1.75, .5, 5.5, None), ("leather", 2.15, -.5, -2.5, 1.75, .5, 5.5, None),
      ("leather", -3.9, 0, -2.75, 1.75, 9, .5, None), ("leather", 2.15, 0, -2.75, 1.75, 9, .5, None),
      ("brass", -2.25, 1, -3.25, 4.5, 3.5, .75, None), ("iron", -1.25, 1.5, -3.5, 2.5, 2.5, .25, "dial"),
      ("leather", -4.25, 9, -2.75, 8.5, 1.25, .5, None), ("brass", -1.25, 8.75, -3.25, 2.5, 1.75, .5, None),
      ("iron", -.5, 9.25, -3.5, 1, .75, .25, "bulb")]
for sx in (-1, 1):
    x0 = -8.25 if sx < 0 else 4.25
    s += [("brass", x0, -1.25, -2.5, 4, 1.25, 5, None), ("brass", x0 + .25, -1.75, -2.25, 3.5, .5, 4.5, None)]
    for dz in (-1.75, 0.75):
        s.append(("iron", x0 + 1.75, -1.5, dz, .5, .25, .5, None))
n = part("needle", "base", (0, 2.75, -3.6, 0, 0, 0))
n.append(("copper", -.25, -1, -.125, .5, 1.25, .25, None))
# gear trains on the back face (axis = z)
cog("cog_l_big", (-4.0, 9.5, 8.5, 0, 0, 0), 2.25)
cog("cog_l_small", (-5.7, 6.0, 8.5, 0, 0, 0), 1.25)
cog("cog_r_big", (4.0, 9.5, 8.5, 0, 0, 0), 2.25)
cog("cog_r_small", (5.7, 6.0, 8.5, 0, 0, 0), 1.25)
# smoke puffs and fuel-hatch steam (animated in Java)
for i in range(6):
    part(f"smoke{i}", "smoke", (0, -4, 5, 0, 0, 0)).append(("smoke", -.5, -.5, -.5, 1, 1, 1, None))

# ---------------- hot parts (variant textures: ash / flame / seething) ----------------
h = part("head", "hot", (0, 2.75, 5.5, 0, 0, 0))
h.append(("blazehead", -1.625, -1.625, -1.625, 3.25, 3.25, 3.25, "face"))
r = part("rods_a", "hot", (0, 6.5, 5.5, 0, 0, 0))
for x, z in ((1.6, -.4), (-2.4, -.4), (-.4, 1.6), (-.4, -2.4)):
    r.append(("rod", x, -1.75, z, .75, 3.5, .75, "rod"))
r = part("rods_b", "hot", (0, 6.0, 5.5, 0, 0, 0))
for x, z in ((1.0, 1.0), (-1.75, 1.0), (1.0, -1.75), (-1.75, -1.75)):
    r.append(("rod", x, -1.25, z, .75, 2.5, .75, "rod"))
f = part("flame", "hot", (0, 8, 5.5, 0, 0, 0))
f += [("flame", -1.25, -1, -1.25, 2.5, 1, 2.5, "full"), ("flame", -.75, -2, -.75, 1.5, 1, 1.5, "full"),
      ("flame", -.5, -3, -.5, 1, 1, 1, "full")]
for i in range(6):
    part(f"ember{i}", "hot", (0, 8, 5.5, 0, 0, 0)).append(("ember", -.25, -.25, -.25, .5, .5, .5, "full"))

HOT_NAMES = [n for n in ORDER if PARTS[n]["group"] == "hot"]

# uniform scale of the back unit and the blaze about a pivot (model px); front rig stays unscaled
UNIT_SCALE = 1.25
UNIT_PIVOT = (0.0, 2.5, 5.9)

def ceil4(v):
    return math.ceil(v * 4 - 1e-6) / 4

def pack():
    """Assign (u,v) per cube on a 128x128 logical grid. Returns list of rects and mutates cubes."""
    rects = []
    for n in ORDER:
        for i, c in enumerate(PARTS[n]["cubes"]):
            mat, x, y, z, w, h, d, g = c
            W = math.ceil(2 * d + 2 * w - 1e-6)
            H = math.ceil(d + h - 1e-6)
            rects.append((H, W, n, i))
    rects.sort(key=lambda t: (-t[0], -t[1]))
    # shelf packing
    GRID = 128
    placed = {}
    x = y = shelf_h = 0
    for H, W, n, i in rects:
        if x + W > GRID:
            x = 0; y += shelf_h; shelf_h = 0
        if y + H > GRID:
            raise SystemExit("UV grid overflow at %s" % n)
        placed[(n, i)] = (x, y)
        x += W; shelf_h = max(shelf_h, H)
    used = y + shelf_h
    return placed, used

if __name__ == "__main__":
    pl, used = pack()
    print("cubes", len(pl), "grid rows used", used)
