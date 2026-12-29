"""The spirit herbs: small models of petals and leaves, four ages each, and their pictures for the inventory, which are taken from the same models."""
import math, random
import numpy as np
from PIL import Image
from common import A, write_json
from mesh import Mesh, norm, cross, sub

M = "endlessheavens:"
B = M + "block/"
N = 32                                   # one cell of a texture; every herb has 2 x 2 of them
CELLS = {"petal": (0, 0), "leaf": (1, 0), "stem": (0, 1), "heart": (1, 1)}
GOLD = (255, 214, 110)

# --- Pictures ----------------------------------------------------------------------------------
def noise(n, cell, seed):
    r = np.random.default_rng(seed); g = r.random((n // cell + 3, n // cell + 3)); a = np.arange(n) / cell; i = a.astype(int); f = a - i; f = f * f * (3 - 2 * f)
    top = g[np.ix_(i, i)] * (1 - f) + g[np.ix_(i, i + 1)] * f; low = g[np.ix_(i + 1, i)] * (1 - f) + g[np.ix_(i + 1, i + 1)] * f; return top * (1 - f[:, None]) + low * f[:, None]
def ramp(t, *c):
    t = np.clip(t, 0, 1) * (len(c) - 1); i = np.minimum(t.astype(int), len(c) - 2); f = (t - i)[..., None]; c = np.array(c, float); return c[i] * (1 - f) + c[i + 1] * f
def grid(k=4):
    n = N * k; y, x = np.mgrid[0:n, 0:n]; return (x + .5) / n * 2 - 1, 1 - (y + .5) / n        # u: -1..1 across, t: 0 at the foot, 1 at the tip
def small(rgb, a, k=4):
    a = a.astype(float); w = a.reshape(N, k, N, k).mean((1, 3)); c = (rgb * a[..., None]).reshape(N, k, N, k, 3).sum((1, 3)) / np.maximum(a.reshape(N, k, N, k).sum((1, 3)), 1)[..., None]
    out = np.zeros((N, N, 4), "uint8"); out[..., :3] = np.clip(c, 0, 255); out[..., 3] = np.where(w > .45, 255, 0); return out

def blade(colors, width, seed=1, veins=5, vein=.16, rib=.25, gold=0.0, spots=None):
    """A petal or a leaf. width(t): half of its breadth, 0..1. gold: how far the rim has turned to gold."""
    u, t = grid(); w = np.clip(width(t), 0, 1); q = np.abs(u) / np.maximum(w, 1e-3); a = q < 1; v = noise(N * 4, 18, seed)
    c = ramp(np.clip(t * .92 + .12 * (v - .5), 0, 1), *colors); k = 1 - vein * (np.abs(np.sin((q * veins - t * 2.2) * math.pi)) < .3) * (q > .12) + rib * np.exp(-(q / .1) ** 2) * (1 - t * .6) + .16 * np.clip((q - .74) / .26, 0, 1) - .2 * np.clip(.3 - t, 0, 1) + .1 * (u < 0)
    c = c * k[..., None]
    if spots: s = noise(N * 4, 5, seed + 3) > .74; c = np.where((s & (t < .62) & (q < .7))[..., None], np.array(spots, float), c)
    if gold: g = np.clip((q - (.86 - .16 * gold)) / .1, 0, 1) * min(1, .45 + gold * .5); c = c * (1 - g[..., None]) + np.array(GOLD) * g[..., None]
    return small(c, a)
def frond(colors, seed, gold):
    """A fern leaf: a rib with many small leaflets."""
    u, t = grid(); w = np.clip(np.sin(np.clip(t * 1.02 + .06, 0, 1) * math.pi) ** .6 * (1.02 - .55 * t), 0, 1); q = np.abs(u); row = (t * 6.5 - q * 1.3) % 1; a = (q < .05 * (1.3 - t)) | (q < w) & (row > .2) & (row < .2 + .6 * np.clip(1.05 - (q / np.maximum(w, .01)) ** 2 * .9, 0, 1))
    c = ramp(t * .6 + q * .45, *colors) * (1 - .34 * (row < .32) + .16 * ((row > .55) & (row < .75)))[..., None]; c = np.where((q < .06)[..., None], np.array(colors[0]) * 1.25, c)
    if gold: g = np.clip((q / np.maximum(w, .01) - (.95 - .22 * gold)) / .1, 0, 1); c = c * (1 - g[..., None]) + np.array(GOLD) * g[..., None]
    return small(c, a)
def bark(colors, seed, rings=0, lines=.12):
    """Goes round a stem or covers a round thing."""
    u, t = grid(); v = noise(N * 4, 12, seed) * .6 + noise(N * 4, 5, seed + 1) * .4; c = ramp(np.clip(v * .8 + t * .25, 0, 1), *colors) * (1 - lines * (np.abs(np.sin(u * 9 + v * 3)) < .25))[..., None]
    if rings: r = (t * rings + .12 * v) % 1; c = c * (1 - .38 * (r < .14) + .16 * ((r > .14) & (r < .3)))[..., None]
    return small(c, np.ones_like(u, bool))
def atlas(name, **cells):
    img = np.zeros((2 * N, 2 * N, 4), "uint8")
    for k, p in cells.items(): x, y = CELLS[k]; img[y * N:(y + 1) * N, x * N:(x + 1) * N] = p
    if name: Image.fromarray(img, "RGBA").save(A + f"textures/block/{name}.png")
    return img

# --- Shapes ------------------------------------------------------------------------------------
def at(cell, u, v): x, y = CELLS[cell]; e = .012; return (x + e + u * (1 - 2 * e)) / 2, (y + e + v * (1 - 2 * e)) / 2

class Plant(Mesh):
    """Materials: t what light falls on, g what shines."""
    def both(self, m, pts, uvs, tint):
        """Light shines through petals: the lower side is not much darker than the upper one."""
        n = norm(cross(sub(pts[1], pts[0]), sub(pts[2], pts[0]))); up = norm((n[0], abs(n[1]) + .5, n[2])); self.face(m, pts, uvs, [up] * 4, (tint,) * 3); self.face(m, pts[::-1], uvs[::-1], [up] * 4, (tint * .88,) * 3)
    def leaf(self, cell, base, way, up, down, length, width, segs=3, fold=.18, m="t", tint=1.0, tip=None):
        """Grows from base towards way, first at the angle up, in the end at the angle down. fold: how deep the middle lies."""
        a = math.radians(way); f, s = (math.cos(a), -math.sin(a)), (math.sin(a), math.cos(a)); p, rows = base, []
        for i in range(segs + 1):
            e = math.radians(up + (down - up) * i / segs); d = (f[0] * math.cos(e), math.sin(e), f[1] * math.cos(e)); n = (-f[0] * math.sin(e), math.cos(e), -f[1] * math.sin(e)); h = width / 2
            rows.append([tuple(p[k] + z * h * (s[0], 0, s[1])[k] + abs(z) * fold * width * n[k] for k in range(3)) for z in (-1, 0, 1)]); p = tuple(p[k] + d[k] * length / segs for k in range(3))
        for i in range(segs):
            for j in (0, 1):
                q = (rows[i][j], rows[i][j + 1], rows[i + 1][j + 1], rows[i + 1][j]); uv = [at(cell, x / 2, 1 - y / segs) for x, y in ((j, i), (j + 1, i), (j + 1, i + 1), (j, i + 1))]
                self.both(tip if tip and i == segs - 1 else m, q, uv, tint * (.8 + .2 * (i + 1) / segs))
        return rows[-1][1]
    def stalk(self, points, r1, r2, n=5, cell="stem", m="t"):
        """A round stem through the points."""
        rings = []
        for i, p in enumerate(points): r = r1 + (r2 - r1) * i / (len(points) - 1); rings.append([(p[0] + r * math.cos(2 * math.pi * j / n), p[1], p[2] - r * math.sin(2 * math.pi * j / n)) for j in range(n)])
        return self.part(cell, m, lambda k: k.loft("t", rings))
    def part(self, cell, m, f, tint=1.0):
        """Anything a Mesh can do, painted with one cell."""
        k = Mesh(); f(k); self.faces += [(m, [(p, at(cell, *uv), n, tuple(q * tint for q in c)) for p, uv, n, c in pts]) for _, pts in k.faces]; return self
    def ball(self, cell, p, r, ry=None, m="t", tint=1.0, n=6, rows=4): return self.part(cell, m, lambda k: k.ball("t", *p, r, ry, n=n, rows=rows), tint)
    def flower(self, p, rings, m="t", lean=0, way=0, turn=0, segs=3, cell="petal", fold=.18):
        """rings: (petals, length, width, angle at the foot, angle at the tip, brightness)."""
        k = Plant()
        for i, (n, length, width, up, down, tint) in enumerate(rings):
            for j in range(n): k.leaf(cell, (0, i * .16, 0), turn + 360 * (j + .5 * (i % 2)) / n, up, down, length, width, segs, fold, m, tint)
        self.add(k.turn("z", -lean).turn("y", way).move(*p)); return self
def bend(a, b, sag, n=4): return [tuple(a[k] + (b[k] - a[k]) * (i / n) for k in range(3))[:1] + (a[1] + (b[1] - a[1]) * math.sin(i / n * math.pi / 2) + sag * math.sin(i / n * math.pi),) + (a[2] + (b[2] - a[2]) * i / n,) for i in range(n + 1)]
def around(r, way, y=0): a = math.radians(way); return 8 + r * math.cos(a), y, 8 - r * math.sin(a)

# --- The herbs ---------------------------------------------------------------------------------
# Every one: (pictures for an age, shape for an age). The older a herb is, the more of it there is.
slim = lambda t: .9 * np.sin(np.clip(t * .9 + .1, 0, 1) * math.pi) ** .7
drop = lambda t: np.sin(np.clip(t, 0, 1) ** .8 * math.pi) ** .62 * .96
point = lambda t: np.clip(1.25 * (1 - t) ** .62, 0, 1) * np.clip(.45 + t * 2.2, 0, 1) * .96
def rim(age): return (0, .25, .6, 1.0)[age]

def grass(age):
    def look(): return dict(petal=blade(((18, 92, 84), (40, 158, 134), (104, 226, 200), (214, 255, 244)), lambda t: .9 * (1 - t) ** .5, 3, 2, .1, .3, rim(age)), leaf=blade(((14, 74, 72), (26, 124, 108), (60, 184, 156)), lambda t: .9 * (1 - t) ** .5, 4, 2), stem=bark(((20, 90, 80), (60, 170, 140)), 5), heart=bark(((150, 250, 230), (240, 255, 250)), 6))
    p, r = Plant(), random.Random(3)
    for i in range(10 + 2 * age): w = i * 137.5; p.leaf("leaf", around(1.4 + i % 3 * .6, w), w, r.uniform(66, 80), r.uniform(-8, 30), r.uniform(6, 9.5), 1.7, 3, .22)
    for i in range(6 + age):
        w = i * 360 / (6 + age) + 20; end = p.leaf("petal", around(.8, w), w, 86, r.uniform(28, 62), r.uniform(10.5, 14.5), 1.9, 4, .22, tip="g")
        if i % 2 == 0: p.ball("heart", (end[0], end[1] - .1, end[2]), .5, .7, "g", n=5, rows=3)       # a drop of Qi hangs at the tip
    return look(), p

def blossom(p, at_, way, size, lean=70):
    """A moon orchid: three narrow petals behind, two broad ones in front, and a violet lip."""
    k = Plant()
    for w in (90, 215, 325): k.leaf("petal", (0, 0, 0), w, 18, 34, 3.3 * size, 1.9 * size, 2, .12, tint=.86)
    for w in (12, 168): k.leaf("petal", (0, .15, 0), w, 14, 40, 3.5 * size, 3.2 * size, 2, .12)
    k.leaf("heart", (0, .3, 0), 270, 62, 8, 2.3 * size, 1.9 * size, 2, .3); k.part("heart", "g", lambda q: q.ball("t", 0, .6 * size, 0, .42 * size, n=5, rows=3)); p.add(k.turn("y", 90).turn("z", -lean).turn("y", way).move(*at_))
def orchid(age):
    look = dict(petal=blade(((176, 160, 232), (214, 210, 252), (242, 242, 255), (255, 255, 255)), drop, 11, 3, .1, .1, rim(age)), leaf=blade(((24, 70, 62), (46, 116, 88), (92, 164, 118)), slim, 12, 3, .12, .35, rim(age) * .6), stem=bark(((46, 88, 70), (96, 150, 104)), 13), heart=blade(((255, 236, 150), (150, 96, 226), (104, 54, 190)), drop, 14, 2))
    p = Plant()
    for i in range(4 + age // 2): p.leaf("leaf", around(.5, i * 95 + 30), i * 95 + 30, 58, -22, 7.2 + i % 2 * 1.4, 3.1, 4, .2)
    for i, (w, h, r) in enumerate(((20, 13.2, 4.6), (200, 11, 4.2), (110, 14.6, 3.2))[:2 + (age > 1)]):
        c = bend((8, 0, 8), around(r, w, h), 2.2 - i * .4, 5); p.stalk(c, .42, .24)
        for j, q in enumerate((5, 4, 3)[:3 if i == 0 or age else 2]): blossom(p, tuple(v + d for v, d in zip(c[q], (0, -.15, 0))), w + (0, 100, -100)[j], (1, .92, .8)[j])
    return look, p

def shoot(age):
    look = dict(petal=blade(((18, 84, 60), (34, 132, 84), (96, 204, 118), (232, 255, 196)), lambda t: np.clip(1.5 * (1 - t) ** .75, 0, 1) * .98, 21, 7, .2, .1, max(.12, rim(age))), leaf=blade(((22, 96, 62), (60, 164, 92), (164, 236, 140)), slim, 22, 4, .12, .3, rim(age) * .5), stem=bark(((120, 200, 128), (178, 236, 160), (226, 255, 206)), 23, 4), heart=bark(((190, 255, 190), (250, 255, 230)), 24))
    p = Plant()
    for i, (r, w, h, q) in enumerate(((.3, 0, 15, 2.3), (4.3, 35, 10, 1.8), (4.2, 160, 7.6, 1.6), (4.3, 275, 8.8, 1.7), (5.6, 330, 5, 1.2), (5.8, 105, 5.6, 1.2))[:4 + (age > 0) + (age > 1)]):
        x, _, z = around(r, w); p.part("stem", "t", lambda k: k.lathe("t", [(q * .84, 0), (q * .96, h * .16), (q * .8, h * .5), (q * .4, h * .82), (.05, h)], 7, x=x, z=z)); p.ball("heart", (x, h * .98, z), .36, .9, "g", n=5, rows=3)
        for j in range(5):                                  # each sheath holds the next one, and its tip bends away
            y = h * (.02 + .17 * j); s = q * (1.02 - .17 * j)
            for k in (0, 180): a = j * 90 + i * 40 + k; b = math.radians(a); p.leaf("petal", (x + s * .8 * math.cos(b), y, z - s * .8 * math.sin(b)), a, 97, 58, h * .33, s * 2.5, 3, -.16, tint=.88 + .04 * j)
    for i in range(4 + age): p.leaf("leaf", around(2, i * 90 + 60), i * 90 + 60, 46, -24, 6, 1.9, 3)
    return look, p

def ginseng(age):
    look = dict(petal=blade(((30, 96, 44), (66, 150, 62), (136, 204, 96)), drop, 31, 6, .16, .35, rim(age)), leaf=bark(((196, 26, 30), (250, 74, 54), (255, 150, 110)), 32, 0, 0), stem=bark(((112, 140, 70), (184, 196, 112)), 33), heart=bark(((196, 150, 92), (232, 200, 142), (250, 230, 184)), 34, 6))
    p = Plant(); p.ball("heart", (8, .9, 8), 2.1, 2.3, n=8, rows=5)                                     # the root looks out of the ground
    for w, l in ((25, 3.4), (150, 3.8), (265, 3.2)): a = around(1.3, w, 1.3); b = around(1.3 + l, w + 14, -.1); p.part("heart", "t", lambda k: k.tube("t", a, b, .85, .3, 5))
    top = (8, 9.4, 8); p.stalk([(8, 2, 8), (8.15, 5.5, 7.9), top], .72, .5)
    n = 4 + (age > 1)
    for i in range(n):
        w = i * 360 / n + 15; e = around(3.1, w, 10.1); p.stalk(bend((8, 7.6, 8), e, .4, 3), .26, .18, 4)
        for d, l in ((0, 5.2), (52, 4.4), (-52, 4.4), (104, 3.1), (-104, 3.1)): p.leaf("petal", e, w + d, 16, -34, l, 2.5, 3, .16)
    for i in range(9 + 3 * age): a = i * 137.5; q = 1.5 * math.sqrt(i / (9 + 3 * age)) + .1; x, _, z = around(q, a); p.part("leaf", "t", lambda k: k.ball("t", x, 12.6 - q * q * .5 + (i % 3) * .3, z, .72, n=6, rows=4))
    p.stalk([top, (8, 12.2, 8)], .3, .26, 4); return look, p

def lotus(age, petals, leaves, heart, stamens, seed, wide=1.0, pads=True):
    look = dict(petal=blade(petals, drop, seed, 7, .1, .14, rim(age)), leaf=blade(leaves, lambda t: np.sin(np.clip(t, 0, 1) ** .9 * math.pi) ** .42 * .98, seed + 1, 5, .14, .3, rim(age) * .6), stem=bark((leaves[0], leaves[1], leaves[2]), seed + 2), heart=bark((heart, stamens), seed + 3, 0, .3))
    p = Plant(); y = 4.6
    for i in range(5 + age // 2): w = i * 360 / (5 + age // 2) + 30; p.leaf("leaf", around(.6, w, .5), w, 24 if pads else 40, -14, 7.4, 4.6 * (1 if pads else .72), 3, .1)
    p.stalk([(8, 0, 8), (8.1, y / 2, 8), (8, y, 8)], .62, .8, 6)
    p.flower((8, y, 8), ((8, 6.6 * wide, 3.7, 6, 40, .74), (8, 6.4 * wide, 3.5, 32, 62, .86), (7, 6.0, 3.1, 56, 82, .95), (5, 5.0, 2.5, 74, 98, 1.05)))
    p.part("heart", "g", lambda k: k.lathe("t", [(.3, y + 2.2), (1.0, y + 3), (.9, y + 3.4), (.02, y + 3.6)], 8, x=8, z=8))
    for i in range(8): x, _, z = around(1.5, i * 45); p.part("heart", "g", lambda k: k.tube("t", around(.7, i * 45, y + 2.8), (x, y + 4.4, z), .13, .2, 3))
    return look, p
def blood(age):
    look, p = lotus(age, ((58, 2, 18), (150, 10, 32), (226, 40, 52), (255, 158, 130)), ((30, 40, 32), (56, 72, 42), (128, 124, 66)), (255, 180, 70), (255, 236, 150), 41); return look, p
def snow(age):
    look, p = lotus(age, ((92, 150, 224), (168, 210, 250), (240, 249, 255), (255, 255, 255)), ((56, 104, 106), (112, 160, 150), (190, 222, 212)), (120, 230, 255), (255, 244, 190), 51, 1.02, False)
    for i, (r, w, h) in enumerate(((5.2, 70, 4.2), (5.6, 190, 3.2), (5, 310, 3.8), (6.2, 130, 2.4), (6, 250, 2.6))[:3 + age // 2]): x, _, z = around(r, w); p.part("heart", "i", lambda k: k.crystal("t", x, 0, z, .8, h, 5, lean=14, way=w))
    return look, p
def soul(age=2):
    look, p = lotus(1, ((96, 40, 176), (164, 96, 232), (222, 176, 255), (255, 244, 255)), ((20, 96, 92), (46, 156, 132), (130, 222, 186)), (255, 210, 120), (255, 246, 200), 91); return look, p

def lily(age):
    look = dict(petal=blade(((255, 226, 104), (255, 164, 42), (240, 88, 26), (196, 34, 22)), lambda t: slim(t) * 1.02, 61, 4, .1, .25, rim(age), (150, 30, 20)), leaf=blade(((58, 62, 36), (104, 108, 52), (170, 150, 72)), slim, 62, 3, .14, .3, rim(age) * .6), stem=bark(((66, 60, 36), (120, 108, 58)), 63), heart=bark(((255, 196, 60), (255, 246, 180)), 64))
    p = Plant()
    for i in range(7 + age): p.leaf("leaf", (8, .3 + i * .9, 8), i * 137.5, 50, -12, 6.2 - i * .3, 1.8, 3, .2)
    heads = ((60, 2.8, 11.2, 1.0, 42), (215, 3.4, 8.6, .8, 52), (320, 3.2, 12.8, .78, 40))[:2 + (age > 1)]
    for w, r, h, s, lean in heads:
        c = bend((8, 0, 8), around(r, w, h), 1.4, 5); p.stalk(c, .5, .36)
        k = Plant(); k.flower((0, 0, 0), ((3, 6.2 * s, 2.7 * s, 74, -34, .88), (3, 6.2 * s, 2.9 * s, 70, -26, 1.0)), segs=4, fold=.14)
        for j in range(6): a = math.radians(j * 60 + 15); e = (1.5 * s * math.cos(a), 4.7 * s, -1.5 * s * math.sin(a)); k.part("heart", "g", lambda q: (q.tube("t", (0, .8, 0), e, .13, .1, 3), q.ball("t", *e, .32 * s, .55 * s, n=4, rows=2)))
        p.add(k.turn("z", -lean).turn("y", w).move(*c[-1]))
    return look, p

def lingzhi(age):
    cap = lambda: None; u, t = grid(); v = noise(N * 4, 14, 71); d = np.hypot(u, t * 2 - 1); r = (d * 4.4 + .3 * v) % 1
    top = ramp(np.clip(d * 1.05 + .1 * (v - .5), 0, 1), (54, 18, 72), (112, 44, 142), (170, 84, 196), (226, 160, 216)) * (1 - .3 * (r < .16) + .14 * ((r > .16) & (r < .34)))[..., None]; g = np.clip((d - (.86 - .1 * rim(age))) / .06, 0, 1)[..., None]; top = top * (1 - g) + np.array((250, 212, 132)) * g
    look = dict(petal=small(top, np.ones_like(u, bool)), leaf=bark(((206, 172, 122), (246, 222, 176)), 72, 0, .3), stem=bark(((70, 26, 40), (128, 62, 62), (170, 100, 80)), 73, 7), heart=bark(((210, 130, 255), (250, 226, 255)), 74))
    p = Plant()
    def shelf(x, y, z, r, way, foot):
        """A cap shaped like a kidney, thick in the middle and thin at its golden edge."""
        n = 14; a0 = math.radians(way); e = lambda q, h: [(x + r * q * f(2 * math.pi * j / n) * math.cos(2 * math.pi * j / n + a0), y + h + .16 * r * q * math.cos(2 * math.pi * j / n), z - r * q * f(2 * math.pi * j / n) * math.sin(2 * math.pi * j / n + a0)) for j in range(n)]; f = lambda a: 1 - .42 * math.exp(-((math.atan2(math.sin(a - math.pi), math.cos(a - math.pi))) / .55) ** 2)
        rings = [e(.98, 0), e(1, .3), e(.86, .72), e(.55, .95), e(.2, .8), e(.01, .75)]; back = 1 - .42; c = (x, z)
        for i in range(5):
            for j in range(n):
                q = [rings[i][j], rings[i][(j + 1) % n], rings[i + 1][(j + 1) % n], rings[i + 1][j]]; p.face("t", q, [at("petal", .5 + .5 * (v_[0] - x) / r, .5 + .5 * (v_[2] - z) / r) for v_ in q])
        under = e(.3, -.3)
        for j in range(n): q = [under[j], under[(j + 1) % n], rings[0][(j + 1) % n], rings[0][j]]; p.face("t", q, [at("leaf", j / n, 1), at("leaf", (j + 1) / n, 1), at("leaf", (j + 1) / n, 0), at("leaf", j / n, 0)])
        q = around(0, 0); b = math.radians(way + 180); s = (x + r * .42 * math.cos(b), y + .2, z - r * .42 * math.sin(b)); mid = (foot[0] * .5 + s[0] * .5 + .5, y * .5, foot[1] * .5 + s[2] * .5); p.stalk([(foot[0], 0, foot[1]), mid, s], .95, .7, 6)
    for q in ((9.4, 10.6, 8.6, 5.2, 330, (7.6, 8)), (5.4, 6.8, 6.4, 3.9, 130, (7, 7.6)), (9.4, 4.2, 11.6, 3.1, 270, (8.4, 8.8)), (4.2, 3.2, 11, 2.4, 215, (6.8, 8.6)), (12.6, 6.6, 4.6, 2.5, 50, (8.6, 7.4)))[:3 + (age > 0) + (age > 1)]: shelf(*q)
    for i in range(3 + 2 * age): x, _, z = around(4.6 + i % 2, i * 110 + 40); p.ball("heart", (x, .5 + i % 2 * .4, z), .5, .65, "g", n=5, rows=3)
    return look, p

def fern(age):
    look = dict(petal=frond(((14, 84, 62), (52, 172, 106), (176, 246, 160)), 81, rim(age)), leaf=blade(((255, 200, 84), (255, 238, 160)), lambda t: .55 * (1 - t) ** .4 + .1, 82, 1, 0, 0), stem=bark(((32, 84, 58), (92, 140, 78)), 83), heart=bark(((255, 206, 96), (255, 244, 190)), 84))
    p, r = Plant(), random.Random(8); n = 9 + age
    for i in range(n):
        w = i * 360 / n + r.uniform(-10, 10); end = p.leaf("petal", around(.4, w), w, (80, 62, 86)[i % 3] + r.uniform(-3, 3), (-22, -44, 14)[i % 3], (13.5, 11, 14)[i % 3], 7.4, 5, .1)
        for j in range(2): p.leaf("leaf", end, w + (j * 60 - 30), -60, -96, 1.7 + j * .8, .6, 2, 0, "g")                                             # the golden beard
    for i in range(3 + age):                                                                    # young leaves, still rolled up
        w = i * 120 + 50; x, _, z = around(1.4, w); h = 7.5 + i % 2 * 2.5; c = [(x, 0, z), (x, h * .6, z)]; a = math.radians(w)
        for k in range(8): q = 1.3 * (1 - k / 11); b = math.pi - k * .95; c.append((x + (1.3 + q * math.cos(b)) * math.cos(a), h + q * math.sin(b), z - (1.3 + q * math.cos(b)) * math.sin(a)))
        for g, l in zip(c, c[1:]): p.part("stem", "t", lambda k: k.tube("t", g, l, .36, .34, 4))
    return look, p

HERBS = {"spirit_grass": grass, "moon_orchid": orchid, "jade_shoot": shoot, "cloud_ginseng": ginseng, "blood_lotus": blood, "fire_lily": lily, "snow_lotus": snow, "purple_lingzhi": lingzhi, "dragonbeard_fern": fern}
SIZE = (1, 1.08, 1.22, 1.42)
TINT = {"i": (.8, 1, 1)}               # ice uses a cell that is painted for something else

def picture(mesh, textures, n=64, k=6, way=28, tilt=24, glow=("g",), rim=(18, 16, 26), fill=.96):
    """A photograph of a model for the inventory."""
    m = Mesh(); m.faces = mesh.faces; view = m.move(-8, 0, -8).turn("y", way).turn("x", tilt); pts = np.array([p for _, f in view.faces for p, *_ in f]); lo, hi = pts.min(0), pts.max(0); R = n * k; s = (n - 3) * k * fill / max(hi[0] - lo[0], hi[1] - lo[1]); cx, cy = (lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2
    img, depth = np.zeros((R, R, 4)), np.full((R, R), -1e9)
    for (t, f), (_, g) in zip(view.faces, m.faces):
        q = [(R / 2 + (p[0] - cx) * s, R / 2 - (p[1] - cy) * s, p[2]) for p, *_ in f]; tex = textures[t]; h, w = tex.shape[:2]
        for i in range(1, len(q) - 1):
            a, b, c = q[0], q[i], q[i + 1]; det = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])
            if det >= -1e-6: continue                      # seen from behind
            x0, x1, y0, y1 = max(0, int(min(a[0], b[0], c[0]))), min(R, int(max(a[0], b[0], c[0])) + 2), max(0, int(min(a[1], b[1], c[1]))), min(R, int(max(a[1], b[1], c[1])) + 2); Y, X = np.mgrid[y0:y1, x0:x1] + .5
            l1 = ((X - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (Y - a[1])) / det; l2 = ((b[0] - a[0]) * (Y - a[1]) - (X - a[0]) * (b[1] - a[1])) / det; l0 = 1 - l1 - l2; ok = (l0 >= -1e-4) & (l1 >= -1e-4) & (l2 >= -1e-4); z = l0 * a[2] + l1 * b[2] + l2 * c[2]; D = depth[y0:y1, x0:x1]; ok &= z > D
            if not ok.any(): continue
            v = [f[0], f[i], f[i + 1]]; mixd = lambda e: sum(l[..., None] * np.array(e(p), float) for l, p in zip((l0, l1, l2), v)); uv = mixd(lambda p: p[1]); px = tex[np.clip((uv[..., 1] * h).astype(int), 0, h - 1), np.clip((uv[..., 0] * w).astype(int), 0, w - 1)].astype(float); ok &= px[..., 3] > 127
            nn = mixd(lambda p: p[2]); nn /= np.maximum(np.linalg.norm(nn, axis=-1, keepdims=True), 1e-6); light = np.ones_like(z) * 1.06 if t in glow else .8 + .22 * nn[..., 1] + .2 * nn @ np.array((-.55, .3, .75))
            col = np.clip(px[..., :3] * mixd(lambda p: p[3]) * light[..., None], 0, 255); I = img[y0:y1, x0:x1]; I[ok, :3] = col[ok]; I[ok, 3] = 1; D[ok] = z[ok]
    a = img[..., 3].reshape(n, k, n, k).mean((1, 3)); c = img[..., :3].reshape(n, k, n, k, 3).sum((1, 3)) / np.maximum(img[..., 3].reshape(n, k, n, k).sum((1, 3)), 1)[..., None]; on = a > .4; out = np.zeros((n, n, 4), "uint8"); out[..., :3] = np.clip((c - 110) * 1.1 + 118, 0, 255); out[..., 3] = on * 255
    pad = np.pad(on, 1); edge = np.zeros_like(on)
    for dx, dy in ((0, 1), (0, -1), (1, 0), (-1, 0)): edge |= np.roll(np.roll(pad, dx, 1), dy, 0)[1:-1, 1:-1]
    out[edge & ~on] = (*rim, 255); return Image.fromarray(out, "RGBA")

def run():
    for name, f in HERBS.items():
        for age in range(4):
            look, p = f(age); key = name + (f"_{age}" if age else ""); img = atlas(key, **look); m = Mesh(); m.faces = [(("g" if t in "gi" else "t"), [(q, uv, n, tuple(a * b for a, b in zip(c, TINT.get(t, (1, 1, 1))))) for q, uv, n, c in pts]) for t, pts in p.faces]
            if age == 3:
                for i in range(5): w = i * 72 + 20; m.crystal("s", *(8 + 5.4 * math.cos(math.radians(w)), 6 + i % 3 * 3.2, 8 - 5.4 * math.sin(math.radians(w))), .34, 1.3, 4, .5)       # sparks of gold float around it
            big = m.move(-8, 0, -8).scale(SIZE[age]).move(8, 0, 8); tex = {"t": key, "g": key, **({"s": "ingot_gold"} if age == 3 else {})}; big.write(key, tex, item=False, glow=("g", "s"))
            gold = np.full((2, 2, 4), 255, "uint8"); gold[..., :3] = GOLD; picture(m, {"t": img, "g": img, "s": gold}, glow=("g", "s"), rim=((16, 16, 26), (16, 24, 34), (58, 40, 20), (150, 104, 30))[age]).save(A + f"textures/item/{key}.png")
            write_json(A + f"models/item/{key}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + key}, **({} if age else {"overrides": [{"predicate": {M + "age": a / 10}, "model": M + f"item/{name}_{a}"} for a in (1, 2, 3)]})})
        write_json(A + f"blockstates/{name}.json", {"variants": {f"age={a}": [{"model": B + name + (f"_{a}" if a else ""), **({"y": y} if y else {})} for y in (0, 90, 180, 270)] for a in range(4)}})

if __name__ == "__main__": run()
