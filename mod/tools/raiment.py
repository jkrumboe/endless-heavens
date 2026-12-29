"""Armour as real shapes, in the same way as the weapons. Every part of the body has its own middle (see PIVOTS), y up, the face at -z, the right side at +x."""
import math
from relic import *
from relics import lin, ramp, arch, gem, sheet, _outward, GOLD, JADE

INK = (40, 36, 48)
PIVOTS = {"head": (0, 24, 0), "body": (0, 24, 0), "right_arm": (5, 22, 0), "left_arm": (-5, 22, 0), "right_leg": (1.9, 12, 0), "left_leg": (-1.9, 12, 0)}     # only for the pictures; the game has its own

class Look:
    """What a set is made of."""
    def __init__(self, metal, trim, cloth, under, stone, plate="lamellar", weave="brocade", rune=None): self.metal, self.trim, self.cloth, self.under, self.stone, self.plate, self.weave, self.rune = metal, trim, cloth, under, stone, plate, weave, rune or stone

def hull(s, cell, mat, color, rows, rep=None, r=1.7, caps=False, k=2):
    """rows: (y, half width, half depth[, x, z]) from the bottom upwards."""
    rows = [tuple(w) for w in rows]; first = rows[0]; head = first[2] >= 4.4 and (len(first) < 4 or first[3] == 0)
    # What lies on the body has to cover its corners: (half width, half depth, where it ends above)
    cx, cz, top = (4.5 if first[1] < 4.7 else 4, 4.5 if first[1] < 4.7 else 4, 0) if head else (2, 2, 2) if len(first) > 3 and first[3] >= .9 else (4, 2, 0) if first[1] > 4 else (2, 2, 0)
    if not head and rows[-1][0] > top >= rows[0][0] and rows[-1][1] < cx + .3 and len(rows) > 1 and rows[-2][1] > cx and rows[-2][0] < top + .06:
        rows[-1:] = [(top + .06, *rows[-2][1:]), (max(rows[-1][0], top + .4), *rows[-1][1:])]
    free = [min(w[1] - cx, w[2] - cz) for w in rows if w[0] <= top + .07 and w[1] > cx and w[2] > cz]; r = max(.25, min([r, *(3.3 * f if not FAR else 1.9 * f for f in free)]))
    s.loft(cell, mat, color, [box_ring(w[1], w[2], w[0], r, w[3] if len(w) > 3 else 0, w[4] if len(w) > 4 else 0, k) for w in rows], rep=rep, caps=caps); return s

def rim(s, color, y, hx, hz, t=.28, r=1.7, cell="gold", x=0, z=0): s.sweep(cell, TRIM, color, box_ring(hx, hz, y, r, x, z, 2), t, t * .7, 5, (0, 1, 0), True); return s

def panel(s, cell, mat, color, top, bottom, y1, y2, z, bend=.0, flare=0, steps=6, cols=6, edge=None, rep=(1, 2), x=0, thick=.18):
    """A hanging piece of cloth or plates in front (z < 0) or behind (z > 0)."""
    out = 1 if z > 0 else -1; at = lambda u, t: (x + (u - .5) * 2 * (top + (bottom - top) * t), y1 + (y2 - y1) * t, z + out * (flare * t ** 1.4 - bend * (2 * u - 1) ** 2))
    steps, cols = few(steps, 3), few(cols, 2)
    for i in range(steps):
        for j in range(cols):
            a, b, c, d = j / cols, (j + 1) / cols, i / steps, (i + 1) / steps; q = [at(a, c), at(a, d), at(b, d), at(b, c)]; uv = [(a, c), (a, d), (b, d), (b, c)]
            m = Mesh().face("t", q, uv); n = m.faces[0][1][0][2]
            if n[2] * out < 0: m = Mesh().face("t", q[::-1], uv[::-1])
            s.put(cell, mat, color, m, rep)
    if edge: s.sweep("gold", TRIM, edge, [at(0, 0)] + [at(0, t) for t in lin(.1, 1, 5)] + [at(u, 1) for u in lin(.2, .8, 4)] + [at(1, t) for t in lin(1, .1, 5)] + [at(1, 0)], .16, .12, 5)
    return s

def shoulder(s, look, y, reach, high, layers=3, drop=1.15, horn=False, cell=None, mat=METAL):
    """Plates that lie over each other like the tiles of a roof. For the right arm, whose middle is at x = 1."""
    for i in range(layers):
        k = 1 - i * .02; rows = []
        for a in lin(0, 1, 7):
            t = a * 1.35; w = max(reach, 4.4) * k * math.sin(t) ** .85 + .3 * i; h = .95 + high * math.cos(t) ** .55 - i * drop - .55 * a * a; rows.append([(-1.6 + (w + 1.4) * 1.0 if a else -1.4, y + h - low * (1 - .55 * a), z * (2.95 + .25 * i) * (.92 + .08 * math.sin(min(1.57, t * 1.6)))) for z, low in ((-1, 2.3), (-1, 1.1), (-.95, .3), (-.6, 0), (0, 0), (.6, 0), (.95, .3), (1, 1.1), (1, 2.3))])
        m = Mesh()
        for a in range(6):
            for b in range(8):
                q = [rows[a][b], rows[a][b + 1], rows[a + 1][b + 1], rows[a + 1][b]]; uv = [(b / 8, a / 6), ((b + 1) / 8, a / 6), ((b + 1) / 8, (a + 1) / 6), (b / 8, (a + 1) / 6)]; f = Mesh().face("t", q, uv)
                nn = f.faces[0][1][0][2]; side = sum(p[2] for p in q)      # plates bend down in front and behind, and are seen from outside
                if nn[0] + nn[1] + (2 * nn[2] * math.copysign(1, side) if abs(side) > 6 else 0) < 0: f = Mesh().face("t", q[::-1], uv[::-1])
                m.add(f)
        s.put(cell or look.plate, mat, mix(look.metal, INK, .06 * i) if mat == METAL else look.cloth, m); s.sweep("gold", TRIM, look.trim, rows[-1], .22, .2, 6, (1, 0, 0))
    if horn: s.sweep("metal", TRIM, look.trim, [(1.2 + 2.4 * t, y + high * (.75 + .1 * t) + 2.2 * t * t, 0) for t in lin(0, 1, 7)], lambda t: .52 * (1 - t) + .03, None, 8)
    return s

def torso(s, look, puff=0): return hull(s, look.weave, CLOTH, look.under, [(-12.15, 4.5 + puff, 2.55), (-8, 4.42, 2.5), (-4, 4.5, 2.6), (-.6, 4.5, 2.6), (.12, 3.4, 2.3)], (3, 2))

def belt(s, look, y=-9.6, big=1.0):
    hull(s, "leather", GRIP, mix(look.under, INK, .5), [(y - .85, 4.72, 2.8), (y + .85, 4.72, 2.8)]); rim(s, look.trim, y + .85, 4.75, 2.82, .16); rim(s, look.trim, y - .85, 4.75, 2.82, .16)
    s.torus("gold", TRIM, look.trim, 0, y, -2.95, 1.0 * big, .26, .24, 20, 7); s.ball("jade", GEM, look.stone, 0, y, -2.95, .66 * big, .66 * big, .36)
    for k in (-1, 1): s.ball("gold", TRIM, look.trim, k * 2.6, y, -2.85, .5, .5, .26, 10, 5)
    return s

def sleeve(s, look, cell, wide, y2, tip=None, cuff=True, band=True):
    """A sleeve of cloth. The arm's middle is at x = 1."""
    hull(s, cell, CLOTH, look.cloth, [(y2, 2.4 + wide, 2.45 + wide, 1 + wide * .4), (y2 + 2.6, 2.4 + wide * .55, 2.45 + wide * .55, 1 + wide * .2), (-2, 2.42, 2.45, 1), (1.4, 2.45, 2.5, 1), (2.3, 1.9, 2.0, .7)], (2, 2), caps=True)
    if cuff: rim(s, look.trim, y2, 2.44 + wide, 2.49 + wide, .24, x=1 + wide * .4); hull(s, "silk", CLOTH, look.under, [(y2 + .05, 2.2 + wide, 2.25 + wide, 1 + wide * .4), (y2 + 2.2, 1.9, 2.0, 1)])
    return s

def bracer(s, look, y1=-9.4, y2=-5, cell="metal"):
    hull(s, cell, METAL, look.metal, [(y1, 2.42, 2.42, 1), (y1 + .5, 2.62, 2.62, 1), (y2 - .6, 2.78, 2.78, 1), (y2, 2.9, 2.9, 1)], r=1.4)
    for y in (y1 + .1, y2): rim(s, look.trim, y, 2.62 if y < y2 else 2.95, 2.62 if y < y2 else 2.95, .2, 1.4, x=1)
    s.ball("jade", GEM, look.stone, 3.75, (y1 + y2) / 2, 0, .3, .62, .62, 10, 6); s.torus("gold", TRIM, look.trim, 3.7, (y1 + y2) / 2, 0, .72, .16, None, 16, 6, "x"); return s

def sign(s, look, part_x, y1, y2, w, z, n=0):
    """Signs that light up with the grade, one below the other."""
    k = -1 if z < 0 else 1; n = n or max(1, round((y2 - y1) / (2.2 * w))); step = (y2 - y1) / n
    for i in range(n):
        y = y2 - (i + .5) * step; h = min(w, step * .46); u1, v1, u2, v2 = sign_uv(i); q = [(part_x - w * k, y - h, z), (part_x + w * k, y - h, z), (part_x + w * k, y + h, z), (part_x - w * k, y + h, z)]
        m = Mesh(); m.faces = [("t", [(p, uv, (0, 0, k), (1, 1, 1)) for p, uv in zip(q, ((u1, v2), (u2, v2), (u2, v1), (u1, v1)))])]; s.put("glyph", RUNE, look.rune, m)

def mirrors(s, look, r=1.9):
    """The round plate that protects the heart."""
    s.torus("gold", TRIM, look.trim, 0, -4.1, -2.95, r, .28, .3, 24, 7); s.ball("steel", METAL, mix(look.metal, (255, 255, 255), .3), 0, -4.1, -2.8, r, r, .5, 18, 8); s.torus("gold", TRIM, look.trim, 0, -4.1, -3.25, r * .5, .18, .16, 16, 6); s.ball("jade", GEM, look.stone, 0, -4.1, -3.25, .55, .55, .34)
    for k in (-1, 1): s.sweep("silk", CLOTH, look.trim, [(k * 1.5, -2.9, -3.0), (k * 2.7, -1.6, -3.0), (k * 3.3, -.2, -2.7)], .24, .14, 6)

def lapels(s, look, w=.62, high=True):
    """Two collars that cross, left over right."""
    for k, z in ((-1, -2.82), (1, -2.98)): s.sweep("gold", TRIM, look.trim if k > 0 else mul(look.trim, .85), ([(k * 2.5, .25, 1.0), (k * 2.9, .3, -1.2)] if high else []) + [(k * 2.35, -1.1 if high else -2.2, z), (k * .6, -4.6, z - .02), (-k * 1.7, -8.4, z)], w, .14, 6, (0, .25, 1))

def cape(s, look, y2=-19, w1=4.6, w2=6.4, cell="brocade", flare=2.6): return panel(s, cell, CLOTH, look.cloth, w1, w2, -.4, y2, 3.35, .5, flare, 8, 8, look.trim, (3, 4))

# --- What is worn on the head ---

def crown(look):
    """A scholar's crown with a long pin and two ribbons."""
    s = Shape(); hull(s, "silk", CLOTH, mix(look.cloth, INK, .5), [(-2.9, 4.6, 4.6), (-1.6, 4.62, 4.62)], (4, 1), 2.0)
    for y in (-1.6, -2.9): rim(s, look.trim, y, 4.66, 4.66, .2, 2.0)
    s.torus("gold", TRIM, look.trim, 0, -2.2, -4.55, .72, .2, .2, 16, 6); s.ball("jade", GEM, look.stone, 0, -2.2, -4.6, .52, .6, .34)
    hull(s, "metal", METAL, look.metal, [(.2, 2.2, 2.2, 0, .8), (.6, 2.5, 2.5, 0, .8), (1.6, 1.9, 1.9, 0, .8), (3.4, 1.7, 1.7, 0, .9), (3.6, 1.1, 1.1, 0, .9)], None, 1.2, True); rim(s, look.trim, .5, 2.55, 2.55, .24, 1.2, z=.8); rim(s, look.trim, 3.4, 1.72, 1.72, .18, 1.0, z=.9)
    for k in (-1, 1):
        s.sweep("gold", TRIM, look.trim, arch([(k * .8, 2.2), (k * 2.2, 3.2), (k * 2.6, 4.9), (k * 1.7, 5.6), (k * 1.3, 4.8)], 16), lambda t: .32 * (1 - .75 * t), .2, 6)
        s.sweep("silk", SWAY, look.cloth, [(k * 1.1, .8, 2.9), (k * 1.6, -1.2, 4.7), (k * 1.7, -4.5, 5.1), (k * 2.0, -8.6, 5.4)], .52, .05, 6)
    s.sweep("gold", TRIM, look.trim, [(-3.9, 1.9, .9), (0, 1.9, .9), (3.4, 1.9, .9)], .17, None, 7); s.ball("jade", GEM, look.stone, 3.9, 1.9, .9, .46); s.ball("jade", GEM, look.stone, 0, 2.2, -1.0, .5, .7, .3); return s

def helm(look):
    """Round, with a brow of gold, scales over the neck and a plume."""
    s = Shape(); hull(s, look.plate, METAL, look.metal, [(-2.6, 4.85, 4.85, 0, .1), (-.6, 4.85, 4.85, 0, .1), (.8, 4.4, 4.4, 0, .1), (1.8, 3.2, 3.2, 0, .1), (2.4, 1.4, 1.4, 0, .1)], (4, 2), 2.4, True, 4); rim(s, look.trim, -2.5, 4.95, 4.95, .34, 2.4, z=.1)
    for k in (-1, 1): s.sweep("gold", TRIM, look.trim, [(k * .4, -2.4, -5.0), (k * 2.3, -1.3, -5.0), (k * 4.4, -1.0, -3.7), (k * 5.3, .8, -2.0), (k * 5.6, 2.6, -1.0)], lambda t: .5 * (1 - .8 * t), .22, 7); s.sweep("gold", TRIM, look.trim, [(k * 2.6, 1.6, z) for z in ()] or [(k * 3.0, .8, -3.4), (k * 2.6, 2.0, -1.0), (k * 2.2, 2.2, 1.8), (k * 2.4, .6, 4.2)], .2, .16, 6)
    s.sweep("gold", TRIM, look.trim, [(0, -2.3, -5.1), (0, -.4, -5.0), (0, 1.4, -3.8), (0, 2.5, -1.6), (0, 2.7, .6), (0, 1.7, 3.4), (0, -.6, 4.9)], .34, .24, 7, (1, 0, 0)); s.ball("jade", GEM, look.stone, 0, -1.5, -5.2, .62, .74, .4); s.torus("gold", TRIM, look.trim, 0, -1.5, -5.15, .8, .18, None, 16, 6)
    for i in range(3): hull(s, look.plate, METAL, mix(look.metal, INK, .08 * i), [(-5.2 - i * 1.35 + 1.3, 5.0 + .32 * i, 3.1, 0, 2.2 + .25 * i), (-2.6 - i * 1.35 + .6, 4.75 + .3 * i, 2.9, 0, 2.1 + .25 * i)], (4, 1), 1.9); rim(s, look.trim, -3.9 - i * 1.35, 5.02 + .32 * i, 3.12, .16, 1.9, z=2.2 + .25 * i)
    s.lathe("gold", TRIM, look.trim, [(.75, 2.3), (.9, 2.7), (.45, 3.1), (.6, 3.6), (.3, 3.9)], 10, 0, .1)
    for i in range(7): a = (i - 3) * .12; s.sweep("feather", SWAY, mix(look.cloth, (255, 255, 255), .08 * (i % 3)), [(0, 3.8, .1), (a * 2, 6.2, .9), (a * 5, 6.8, 3.0), (a * 8, 4.8, 5.4 + .2 * (i % 2)), (a * 10, 1.4 - .4 * (i % 3), 6.6)], lambda t: .55 * math.sin(math.pi * min(1, .15 + t * .85)) + .03, .12, 6)
    return s

def visor(look):
    """Cut like a rock, with horns."""
    s = Shape(); R = lambda y, w, d, z=0: [(x * w, y, zz * d + z) for x, zz in ((1, -.74), (.74, -1), (-.74, -1), (-1, -.74), (-1, .76), (-.76, 1), (.76, 1), (1, .76))]
    s.put("metal", METAL, look.metal, _outward(Mesh().loft("t", [R(-2.4, 5.0, 5.0), R(0, 5.1, 5.1), R(1.7, 3.9, 4.1), R(2.7, 2.2, 2.6)], smooth=False, cap_top="t"), (0, -1, 0)), (4, 1)); s.put("metal", METAL, mul(look.metal, .82), _outward(Mesh().loft("t", [[(x, y - (3.4 if z > -1 else 0), z * 1.03) for x, y, z in R(-2.4, 5.2, 5.2)], R(-2.3, 5.0, 5.0)], smooth=False), (0, -3, 0)), (4, 1))
    s.sweep("gold", TRIM, look.trim, [p for p in R(-2.4, 5.15, 5.15)], .34, .3, 6, (0, 1, 0), True)
    for k in (-1, 1):
        s.sweep("metal", TRIM, look.trim, [(k * (4.6 + 2.3 * math.sin(t * 1.7)), -.4 + 1.0 * t + 5.6 * t * t, -1.5 - 1.6 * t) for t in lin(0, 1, 9)], lambda t: .88 * (1 - t) ** .8 + .04, None, 9); s.torus("gold", TRIM, look.trim, k * 5.1, -.35, -1.5, .92, .22, None, 14, 6, "x")
        q = lambda y, w: [(k * 5.15, y, -4.4), (k * 5.15, y, 1.6)]; s.sweep("metal", METAL, look.metal, [(k * 4.75, -2.6, -3.9), (k * 4.85, -4.6, -4.2), (k * 4.4, -6.7, -4.5)], lambda t: 1.25 - .55 * t, .3, 6, (1, 0, 0), smooth=False)
    s.sweep("gold", TRIM, look.trim, [(0, -3.6, -5.3), (0, -1.6, -5.45), (0, .4, -5.3), (0, 2.3, -3.6), (0, 3.1, -1), (0, 2.9, 1.6)], lambda t: .62 - .2 * t, .32, 6, (1, 0, 0)); s.ball("jade", GEM, look.stone, 0, .2, -5.6, .6, .84, .4); return s

# --- Chest ---

def robe(look, wide=1.5, capelet=True):
    b = Shape(); torso(b, look, .1); hull(b, look.weave, CLOTH, look.cloth, [(-9.6, 4.62, 2.7), (-5, 4.6, 2.72), (-.8, 4.62, 2.74), (.3, 3.3, 2.4)], (3, 2)); lapels(b, look, high=not capelet); belt(b, look, -9.2, .8)
    if capelet:
        hull(b, "silk", CLOTH, mix(look.cloth, (255, 255, 255), .25), [(-3.4, 5.35, 3.35), (-1.6, 5.1, 3.1), (.2, 4.2, 2.8), (.7, 2.9, 2.4)], (4, 1), 2.2); rim(b, look.trim, -3.4, 5.4, 3.4, .22, 2.2)
        for i in range(9): a = math.radians(-64 + 16 * i); b.ball("jade", GEM, look.stone, math.sin(a) * 4.7, -3.75, -math.cos(a) * 2.4 - 1.05, .24, .36, .24, 8, 5)
    sign(b, look, 0, -7.6, -3.9, .8, 2.86); a = Shape(); sleeve(a, look, look.weave, wide, -9.2); return {"body": b, "right_arm": a}

def coat(look, beast=True):
    b = Shape(); torso(b, look)
    for i in range(4): y = -8.6 + i * 2.0; hull(b, look.plate, METAL, mix(look.metal, INK, .05 * (3 - i)), [(y - .5, 4.86 - .04 * i, 2.96), (y + 1.9, 4.62 - (.5 if i == 3 else 0), 2.76)], (4, 1)); rim(b, look.trim, y - .5, 4.88 - .04 * i, 2.98, .13)
    mirrors(b, look); belt(b, look); hull(b, "leather", CLOTH, look.cloth, [(-.7, 4.0, 2.9), (.5, 3.2, 2.6), (1.0, 3.0, 2.5)]); rim(b, look.trim, 1.0, 3.05, 2.55, .2); sign(b, look, 0, -7.4, -1.4, .95, 3.06); a = Shape(); hull(a, "silk", CLOTH, look.under, [(-6, 2.35, 2.35, 1), (1.6, 2.4, 2.4, 1), (2.2, 1.9, 1.9, .8)], (2, 2)); shoulder(a, look, 1.2, 4.0, 1.9, 3); bracer(a, look)
    if beast:   # a small beast looks out from the shoulder
        a.ball("scales", TRIM, look.trim, 2.6, 3.5, -.9, 1.1, .9, 1.3, 12, 7)
        for k in (-1, 1): a.ball("jade", GEM, look.stone, 2.6 + k * .5, 3.9, -1.9, .2); a.sweep("gold", TRIM, look.trim, [(2.6 + k * .6, 4.1, -.8), (2.6 + k * 1.1, 5.1, -.2), (2.6 + k * 1.0, 5.7, .7)], lambda t: .2 * (1 - .85 * t), None, 6)
    return {"body": b, "right_arm": a}

def bulwark(look, spikes=True, cell="metal"):
    b = Shape(); torso(b, look); f = lambda y, w, d: [(x * w, y, z * d) for x, z in ((1, -.35), (.52, -1), (-.52, -1), (-1, -.35), (-1, .4), (-.6, 1), (.6, 1), (1, .4))]
    b.put(cell, METAL, look.metal, _outward(Mesh().loft("t", [f(-8.4, 4.7, 3.0), f(-6.2, 4.9, 3.5), f(-3.2, 5.1, 3.95), f(-.6, 4.7, 3.3), f(.4, 3.6, 2.9)], smooth=False), (0, -4, 0)), (4, 2))
    for y, w, d in ((-8.4, 4.8, 3.1), (-3.2, 5.2, 4.05), (.4, 3.7, 3.0)): b.sweep("gold", TRIM, look.trim, f(y, w, d), .26, .22, 6, (0, 1, 0), True)
    b.torus("gold", TRIM, look.trim, 0, -3.3, -4.0, 1.25, .28, .3, 8, 6); b.ball("jade", GEM, look.stone, 0, -3.3, -4.0, .95, .95, .5, 8, 6)
    for k in (-1, 1): b.sweep("gold", TRIM, look.trim, [(k * 1.3, -3.3, -4.05), (k * 2.6, -2.2, -3.95), (k * 4.4, -1.4, -2.2)], .2, .16, 6); b.sweep("gold", TRIM, look.trim, [(k * .9, -4.3, -4.0), (k * 1.6, -6.4, -3.55), (k * 1.4, -8.2, -3.1)], .18, .15, 6)
    hull(b, "metal", METAL, mul(look.metal, .9), [(.1, 3.7, 3.3), (1.7, 3.95, 3.5), (1.75, 3.6, 3.2), (.3, 3.3, 2.9)], (4, 1)); rim(b, look.trim, 1.75, 3.85, 3.4, .24); belt(b, look, -9.7, 1.25); sign(b, look, 0, -7.6, -1.0, 1.1, 4.02)
    a = Shape(); hull(a, "leather", CLOTH, look.under, [(-6, 2.35, 2.35, 1), (1.6, 2.4, 2.4, 1), (2.2, 1.9, 1.9, .8)], (2, 2)); shoulder(a, look, 1.5, 5.0, 2.6, 3, 1.3, spikes, cell); bracer(a, look, -9.8, -4.4, cell); a.ball("jade", GEM, look.stone, 3.0, 2.4, -2.3, .5); a.torus("gold", TRIM, look.trim, 3.0, 2.4, -2.3, .62, .16, None, 14, 6); return {"body": b, "right_arm": a}

# --- Legs and feet ---

def skirt(look):
    b = Shape(); hull(b, look.weave, CLOTH, look.cloth, [(-12.4, 4.75, 2.9), (-10.2, 4.6, 2.72)], (3, 1)); belt(b, look, -10.4, .7); panel(b, look.weave, CLOTH, mix(look.cloth, (255, 255, 255), .2), 1.5, 1.8, -10.8, -20.5, -3.2, .1, .5, 7, 4, look.trim, (1, 3))
    l = Shape(); hull(l, look.weave, CLOTH, look.cloth, [(-9.8, 3.2, 3.5, .5), (-6, 2.85, 3.0, .3), (-2, 2.6, 2.7, .1), (.4, 2.5, 2.55)], (2, 3)); rim(l, look.trim, -9.8, 3.24, 3.54, .2, x=.5); return {"body": b, "right_leg": l}

def tassets(look, heavy=False):
    b = Shape(); hull(b, "leather", CLOTH, look.under, [(-12.4, 4.6, 2.75), (-10, 4.55, 2.68)], (3, 1)); belt(b, look, -10.8, 1.1); panel(b, look.weave, CLOTH, look.cloth, 1.25, 1.5, -11.6, -20, -3.25, .1, .4, 6, 4, look.trim, (1, 3))
    l = Shape(); hull(l, "silk", CLOTH, look.under, [(-7.5, 2.42, 2.42), (.4, 2.4, 2.4)], (2, 2))
    for i in range(3):
        y = -.6 - i * 2.1; out = .25 * i; c = mix(look.metal, INK, .06 * i); cell = "metal" if heavy else look.plate
        l.loft(cell, METAL, c, [[(.2 + math.cos(a) * (3.0 + out), y - 2.3 * (1 - t) + .2, -math.sin(a) * (3.0 + out)) for a in np.linspace(-1.95, 1.95, 13)] for t in (0, 1)], closed=False, rep=(3, 1), smooth=not heavy)
        l.sweep("gold", TRIM, look.trim, [(.2 + math.cos(a) * (3.02 + out), y - 2.1, -math.sin(a) * (3.02 + out)) for a in np.linspace(-1.95, 1.95, 13)], .17, .15, 5, (0, 1, 0))
    if heavy: l.ball("jade", GEM, look.stone, 0, -1.6, -3.1, .5)
    return {"body": b, "right_leg": l}

def boots(look, kind):
    l = Shape(); top = {"cloth": -6.4, "scale": -5.2, "plate": -4.6}[kind]; cell, mat, col = {"cloth": ("silk", CLOTH, mix(look.cloth, INK, .45)), "scale": (look.plate, METAL, look.metal), "plate": ("metal", METAL, look.metal)}[kind]
    hull(l, cell, mat, col, [(-11.2, 2.5, 2.55), (-9.4, 2.45, 2.45), (top, 2.75, 2.75)], (3, 2), 1.4); rim(l, look.trim, top, 2.8, 2.8, .26, 1.4); hull(l, "leather", GRIP, mix(INK, (90, 60, 40), .4), [(-12.05, 2.6, 3.3, 0, -.6), (-11.5, 2.65, 3.35, 0, -.6)], None, 1.5, True)
    hull(l, cell, mat, mul(col, 1.05), [(-11.6, 2.55, 3.2, 0, -.6), (-10.3, 2.45, 2.9, 0, -.5), (-9.4, 2.2, 2.3, 0, -.1)], (2, 1), 1.5); rim(l, look.trim, -11.45, 2.68, 3.38, .15, 1.5, z=-.6)
    if kind == "cloth": l.sweep("silk", CLOTH, look.cloth, [(0, -11.2, -3.5), (0, -10.8, -4.5), (0, -9.9, -5.0), (0, -9.3, -4.7)], lambda t: 1.1 * (1 - t) + .15, .5, 8, (1, 0, 0)); l.ball("jade", GEM, look.stone, 0, top - .9, -2.9, .38)
    else:
        l.ball("metal", TRIM, look.trim, 0, top + .1, -2.7, 1.25, 1.4, .7, 12, 7); l.ball("jade", GEM, look.stone, 0, top + .1, -3.35, .42)
        for y in (-7.4, -8.9): l.sweep("gold", TRIM, look.trim, box_ring(2.62, 2.66, y, 1.4, 0, 0, 3), .14, None, 5, (0, 1, 0), True)
        if kind == "plate": l.sweep("metal", TRIM, look.trim, [(0, -11.2, -3.7), (0, -10.7, -4.6), (0, -10.2, -5.3)], lambda t: .8 * (1 - t) + .05, .4, 6, (1, 0, 0), smooth=False)
    return {"right_leg": l}

# --- Sets ---

CLOUD = Look((222, 232, 244), (226, 196, 118), (112, 170, 214), (232, 238, 244), (130, 240, 255)); TIDE = Look((92, 158, 168), (230, 182, 92), (184, 44, 50), (56, 48, 62), (110, 246, 214), "scales"); MOUNT = Look((132, 140, 158), (226, 164, 78), (96, 52, 44), (58, 48, 50), (255, 158, 66), "metal")
IRON_SET = Look((146, 150, 158), (142, 122, 96), (124, 58, 52), (70, 60, 58), (150, 170, 176))

def both(parts, twist=None):
    """The left side mirrors the right one."""
    for n in ("arm", "leg"):
        if "right_" + n in parts: parts["left_" + n] = parts["right_" + n].side()
    return parts

def azure():
    p = robe(Look((236, 242, 250), (232, 236, 248), (62, 120, 196), (238, 242, 250), (150, 232, 255)), 2.2); b = p["body"]; look = Look((236, 242, 250), (232, 236, 248), (92, 156, 226), (238, 242, 250), (150, 232, 255)); cape(b, look, -20, 4.6, 7.4, "brocade", 3.2)
    for k in (-1, 1):
        for i in range(3): b.sweep("silk", SWAY, mix((150, 206, 255), (255, 255, 255), .25 * i), [(k * (3 + i * .4), .4 - i, 3.2), (k * (6.6 + i), 2.6 - i * 1.6, 5.2), (k * (8.6 + i * .8), -.8 - i * 2, 6.6), (k * (7.6 + i), -6 - i * 2.4, 7.2)], lambda t: .62 * math.sin(math.pi * min(1, .2 + t * .8)) + .03, .06, 6)
    return p
def night():
    look = Look((90, 78, 132), (176, 160, 216), (46, 36, 74), (30, 26, 44), (206, 120, 255), "scales"); p = coat(look, False); b = p["body"]; cape(b, look, -21, 4.8, 6.2, "silk", 2.2); a = p["right_arm"]
    for i in range(4): a.sweep("feather", METAL, mix(look.metal, look.stone, .1 * i), [(1.0 + i * .7, 2.8 - .2 * i, 0), (3.2 + i * .7, 4.2 - .7 * i, .8), (4.4 + i * .8, 6.4 - 1.5 * i, 2.4)], lambda t: .7 * (1 - t) ** .7 + .03, .13, 6)
    return p
def moon():
    look = Look((124, 34, 46), (222, 92, 80), (60, 18, 28), (36, 24, 30), (255, 66, 80), "scales"); p = coat(look, False); b = p["body"]; cape(b, look, -18, 4.8, 6.0, "brocade", 2.4); b.torus("gold", TRIM, (255, 206, 190), 0, -1.6, 4.4, 4.4, .62, .34, 36, 8, "z", 160, 380, lambda t: .08 + math.sin(t * math.pi)); b.torus("jade", GEM, look.stone, 0, -1.6, 4.15, 4.4, .26, .2, 36, 6, "z", 170, 370, lambda t: .05 + math.sin(t * math.pi)); return p
def heart():
    look = Look((112, 116, 128), (240, 184, 88), (78, 54, 46), (54, 46, 48), (255, 122, 40), "stone"); p = bulwark(look, False, "stone"); a = p["right_arm"]
    for i, (x, z, h, lean) in enumerate(((1.6, -.9, 2.6, 8), (2.8, .7, 3.2, 20), (3.9, -.6, 2.4, 38), (4.6, .9, 1.7, 56))): a.put("jade", GEM, mix(look.stone, (255, 220, 140), .15 * i), Mesh().crystal("t", 0, 0, 0, .55, h, 6, .4, lean, 0).move(x, 3.7 - i * .5, z))
    return p
def evergreen():
    look = Look((186, 206, 160), (236, 214, 124), (74, 142, 88), (240, 240, 220), (255, 176, 206)); p = robe(look, 1.9, False); b, a = p["body"], p["right_arm"]
    for row in range(2):
        for i in range(13):
            d = -math.pi * i / 6.5 + row * .24; x, z = math.cos(d), math.sin(d); L = 3.4 - row * .7; b.sweep("leaf", CLOTH, mix((96, 178, 96), (214, 232, 140), .16 * ((i + row) % 4)), [(x * 3.0, .8 + row * .3, z * 2.3), (x * 4.6, -.1 + row * .4, z * 3.3), (x * (5.4 + L * .12), -L + row * .5, z * (3.7 + L * .1))], lambda t: 1.0 * math.sin(math.pi * min(1, .25 + t * .75)) + .03, .08, 6)
    for i in range(5): t = i / 4; b.ball("jade", GEM, look.stone, -3.0 + 1.5 * i, -1.2 - 1.3 * math.sin(t * math.pi), -3.65, .34, .34, .26, 9, 5)
    for i in range(3): a.sweep("leaf", CLOTH, mix((86, 164, 92), (214, 232, 140), .2 * i), [(1.4, 2.6, -1 + i), (3.6, 2.4, -1.4 + i * 1.4), (5.0, .4 - i * .2, -1.8 + i * 1.8)], lambda t: .95 * math.sin(math.pi * min(1, .25 + t * .75)) + .03, .1, 6)
    return p
def dawn():
    look = Look((255, 240, 206), (255, 198, 92), (248, 240, 222), (196, 110, 46), (255, 156, 62)); p = robe(look, 2.0); b = p["body"]; cape(b, Look(look.metal, look.trim, (240, 168, 70), look.under, look.stone), -20, 4.6, 7.0, "brocade", 2.8); c = (0, -.6, 4.6); b.torus("gold", TRIM, look.trim, *c, 4.2, .24, .24, 36, 6)
    for i in range(16): a = i * math.pi / 8; r = 6.4 if i % 2 else 5.4; b.sweep("metal", TRIM, look.trim, [(math.cos(a) * 4.3, c[1] + math.sin(a) * 4.3, c[2]), (math.cos(a) * r, c[1] + math.sin(a) * r, c[2])], lambda t: .42 * (1 - t) + .02, .14, 5)
    return p

PIECES = {}
def kit(name, look, head, chest, legs, kind):
    # the head is drawn from its top
    PIECES[name + "_helmet"] = lambda: {"head": head(look).moved(0, 8, 0)}; PIECES[name + "_chestplate"] = lambda: both(chest(look)); PIECES[name + "_leggings"] = lambda: both(legs(look)); PIECES[name + "_boots"] = lambda: both(boots(look, kind))
kit("cloud", CLOUD, crown, robe, skirt, "cloth"); kit("tide", TIDE, helm, coat, tassets, "scale"); kit("mountain", MOUNT, visor, bulwark, lambda l: tassets(l, True), "plate"); kit("iron_guard", IRON_SET, helm, lambda l: coat(l, False), tassets, "scale")
for n, f in (("cloud_treading_mantle", azure), ("veil_of_nights", night), ("moonblood_cuirass", moon), ("mountain_heart_plate", heart), ("evergreen_vestment", evergreen), ("ninth_dawn_robe", dawn)): PIECES[n] = lambda f=f: both(f())
COMMON = [n for n in PIECES if n.split('_')[0] in ("cloud", "tide", "mountain") and n.split('_')[-1] in ("helmet", "chestplate", "leggings", "boots")]

def dressed(names):
    """All shapes at their place on the body."""
    return [s.moved(*PIVOTS[part]) for n in names for part, s in PIECES[n]().items()]
def turns(back=False): return [("y", (180 if not back else 0) + 24), ("x", 14)]

if __name__ == "__main__":
    import sys; pics = []; doll = Shape()
    for part, (w, h, x) in {"head": (4, 8, 0), "body": (4, 12, 0), "right_arm": (2, 12, 1), "right_leg": (2, 12, 0)}.items():
        top = {"head": 8, "right_arm": 2}.get(part, 0); sh = Shape(); hull(sh, "silk", CLOTH, (222, 180, 150) if part == "head" else (84, 84, 96), [(top - h, w, 4 if part == "head" else 2, x), (top, w, 4 if part == "head" else 2, x)], None, .4, True); doll.add(sh.moved(*PIVOTS[part]))
        if part.startswith("right"): doll.add(sh.side().moved(*PIVOTS[part.replace("right", "left")]))
    kits = [[k + "_" + q for q in ("helmet", "chestplate", "leggings", "boots")] for k in ("cloud", "tide", "mountain", "iron_guard")]
    looks = kits + [["cloud_helmet", "cloud_treading_mantle", "cloud_leggings", "cloud_boots"], ["veil_of_nights", "tide_leggings", "tide_boots"], ["moonblood_cuirass", "tide_leggings", "tide_boots"], ["mountain_helmet", "mountain_heart_plate", "mountain_leggings", "mountain_boots"], ["evergreen_vestment", "cloud_leggings", "cloud_boots"], ["ninth_dawn_robe", "cloud_leggings", "cloud_boots"]]
    for l in [looks[int(i)] for i in sys.argv[2:]] or looks:
        d = dressed(l); print(l[0], [sum(len(s.faces) for s in PIECES[n]().values()) for n in l])
        for back in (False, True): pics.append(shoot([doll, *d], turns(back), 420, 2)["common"])
    sheet(pics, sys.argv[1], 420, 4)
