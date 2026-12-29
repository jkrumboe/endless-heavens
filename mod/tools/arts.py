"""What a technique looks like in the air: shapes made of blocks, one for every technique. Run through gen_assets.py, or alone with a picture to look at them: python tools/arts.py sheet.png
x to the right, y up, -z ahead, as the one who throws it sees it. A shape is about 24 units high and wide, around the middle."""
import contextlib, math, os, random, struct, sys
import numpy as np
from common import A

QI, GOLD, INK, WHITE, RED, STONE, GREEN, FIRE, ICE, BONE, BLUE, MAGMA, WOOD = range(13)   # QI takes the colour of the technique; the others are the same in client/ArtMesh.java
PALETTE = [(127, 220, 240), (255, 205, 96), (44, 34, 62), (255, 255, 255), (226, 54, 60), (142, 126, 112), (116, 190, 92), (255, 134, 44), (176, 226, 250), (240, 230, 206), (84, 150, 236), (255, 92, 30), (122, 84, 52)]
TAU = math.tau
sin, cos, pi = math.sin, math.cos, math.pi

def rot(axis, deg):
    c, s = cos(math.radians(deg)), sin(math.radians(deg)); m = np.eye(4)
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]; m[i, i] = m[j, j] = c; m[i, j] = -s; m[j, i] = s; return m
def move(x, y, z): m = np.eye(4); m[:3, 3] = x, y, z; return m

class Art:
    def __init__(self): self.quads = []; self.m = np.eye(4)
    @contextlib.contextmanager
    def at(self, x=0, y=0, z=0, *turns, s=1):
        """turns: ("x", 30) and so on, the first one outermost."""
        old = self.m; m = old @ move(x, y, z)
        for a, d in turns: m = m @ rot(a, d)
        self.m = m @ np.diag((s, s, s, 1) if np.isscalar(s) else (*s, 1)); yield self; self.m = old
    def quad(self, pts, n, kind, tone, size):
        p = [(self.m @ (*q, 1))[:3] for q in pts]; n = self.m[:3, :3] @ n; n = n / np.linalg.norm(n)
        self.quads.append((p, n, kind, tone, size))
    def box(self, x0, y0, z0, x1, y1, z1, kind=QI, tone=128, skip=""):
        """tone: 128 is the plain colour, 255 white, 0 black."""
        x0, x1, y0, y1, z0, z1 = min(x0, x1), max(x0, x1), min(y0, y1), max(y0, y1), min(z0, z1), max(z0, z1); X, Y, Z = x1 - x0, y1 - y0, z1 - z0
        for name, pts, n, size in (("e", [(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)], (1, 0, 0), (Z, Y)), ("w", [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], (-1, 0, 0), (Z, Y)),
                ("u", [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)], (0, 1, 0), (X, Z)), ("d", [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], (0, -1, 0), (X, Z)),
                ("s", [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], (0, 0, 1), (X, Y)), ("n", [(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)], (0, 0, -1), (X, Y))):
            if name not in skip: self.quad(pts, n, kind, tone, size)
    def cube(self, x, y, z, w, h=None, d=None, kind=QI, tone=128):
        h = w if h is None else h; d = w if d is None else d; self.box(x - w / 2, y - h / 2, z - d / 2, x + w / 2, y + h / 2, z + d / 2, kind, tone)
    def voxels(self, cells, u=1.0):
        """cells: (i, j, k) -> (kind, tone). Only what can be seen, and equal neighbours in one piece."""
        for axis in range(3):
            a, b = [(1, 2), (2, 0), (0, 1)][axis]
            for way in (-1, 1):
                layers = {}
                for c, look in cells.items():
                    n = list(c); n[axis] += way
                    if tuple(n) not in cells: layers.setdefault(c[axis], {})[c[a], c[b]] = look
                for level, faces in layers.items():
                    left = dict(faces)
                    for i, j in sorted(faces):
                        if (i, j) not in left: continue
                        look = left[i, j]; w = h = 1
                        while w < 16 and left.get((i + w, j)) == look: w += 1
                        while h < 16 and all(left.get((i + q, j + h)) == look for q in range(w)): h += 1
                        for q in range(w):
                            for r in range(h): del left[i + q, j + r]
                        def p(s, t): v = [0, 0, 0]; v[axis] = level + (way > 0); v[a] = s; v[b] = t; return tuple(k * u for k in v)
                        pts = [p(i, j), p(i + w, j), p(i + w, j + h), p(i, j + h)]; nn = [0, 0, 0]; nn[axis] = way
                        self.quad(pts if way > 0 else pts[::-1], nn, *look, (w * u, h * u))
    def along(self, path, wide, kind=QI, tone=lambda t: 128, step=1, over=1.25, flat=1):
        """Blocks on a string. wide(t) is their size."""
        for i in range(0, len(path) - 1, step):
            p, q = np.array(path[i], float), np.array(path[min(len(path) - 1, i + step)], float); d = q - p; l = np.linalg.norm(d); t = i / (len(path) - 1)
            if l < 1e-6: continue
            w = wide(t); yaw = math.degrees(math.atan2(-d[0], -d[2])); pitch = math.degrees(math.asin(d[1] / l))
            with self.at(*((p + q) / 2), ("y", yaw), ("x", pitch)): self.box(-w / 2, -w / 2 * flat, -l / 2 * over, w / 2, w / 2 * flat, l / 2 * over, kind, tone(t))

# --- Voxel bodies ---

def grid(test, r=13, u=1.0):
    n = int(r / u) + 1; out = {}
    for i in range(-n, n):
        for j in range(-n, n):
            for k in range(-n, n):
                look = test((i + .5) * u, (j + .5) * u, (k + .5) * u)
                if look: out[i, j, k] = look
    return out
def ball(r, look): return lambda x, y, z: look(x, y, z) if x * x + y * y + z * z <= r * r else None

# --- Things that several shapes use ---

def hand(a, claws=False, kind=QI):
    """The back of a right hand, as its owner sees it."""
    a.box(-3.2, -12, -1.6, 3.2, -8, 1.6, kind, 112); a.box(-3.9, -9.6, -2.3, 3.9, -8.2, 2.3, WHITE if not claws else INK, 215 if not claws else 60)
    a.box(-5, -8.2, -1.9, 5, 1.6, 1.9, kind, 128); a.box(-4.2, -7, 1.9, 4.2, .6, 2.5, kind, 150, "n")
    for i, (l1, l2) in enumerate(((4.2, 3.2), (4.9, 4), (4.6, 3.6), (3.4, 2.6))):
        x = -3.78 + i * 2.52
        with a.at(x, 1.4, 0, ("z", (1.5 - i) * 3.4), ("x", -5)):
            a.box(-1.1, 0, -1.2, 1.1, l1, 1.2, kind, 136); a.box(-1.25, l1 - .8, .4, 1.25, l1 + .5, 1.5, kind, 172)
            with a.at(0, l1, 0, ("x", -9)):
                a.box(-1, 0, -1.1, 1, l2, 1.1, kind, 150)
                if claws: a.box(-.6, l2, -.6, .6, l2 + 1.7, .5, WHITE, 235); a.box(-.35, l2 + 1.7, -.7, .35, l2 + 3, .1, WHITE, 255)
                else: a.box(-.7, l2 - 1.7, 1.1, .7, l2 - .2, 1.35, WHITE, 230, "n")
    with a.at(-4.4, -5.2, 0, ("z", 46), ("x", -8)):
        a.box(-1.3, 0, -1.4, 1.3, 4.6, 1.4, kind, 136); a.box(-1.1, 4.6, -1.2, 1.1, 7.8, 1.2, kind, 152)
        if claws: a.box(-.5, 7.8, -.6, .5, 9.8, .4, WHITE, 240)

def sword(a, kind=QI, hilt=GOLD, wide=1.0):
    """Points up, 24 long."""
    a.box(-1.3 * wide, -5, -.45, 1.3 * wide, 7.6, .45, kind, 150); a.box(-.4 * wide, -5, -.75, .4 * wide, 8.6, .75, WHITE, 235)
    a.box(-.9 * wide, 7.6, -.4, .9 * wide, 10, .4, kind, 170); a.box(-.45 * wide, 10, -.35, .45 * wide, 11.8, .35, WHITE, 240)
    a.box(-3.2, -6.3, -1, 3.2, -5, 1, hilt, 140); a.box(-3.8, -5.8, -.8, -2.8, -4.2, .8, hilt, 170); a.box(2.8, -5.8, -.8, 3.8, -4.2, .8, hilt, 170); a.box(-.65, -10, -.65, .65, -6.3, .65, INK, 100); a.cube(0, -10.8, 0, 1.8, kind=hilt, tone=150)

def saber(a, kind, edge):
    """A broad curved blade."""
    for i in range(8): w = 2 + .32 * i - (2 if i == 7 else 0); x = .05 * i * i; a.box(-1.2 + x, -5 + 2 * i, -.6, w + x, -3 + 2 * i, .6, kind, 128); a.box(w + x - .9, -5 + 2 * i, -.35, w + x + .5, -3 + 2 * i, .35, edge, 200)
    a.box(-2.6, -6.3, -1.4, 3.2, -5, 1.4, GOLD, 130); a.box(-.8, -11, -.8, .8, -6.3, .8, INK, 110); a.cube(0, -11.4, 0, 2.2, kind=GOLD, tone=160)

def flame(a, h, w, tip=GOLD):
    for i, (s, t) in enumerate(((1, FIRE), (.86, FIRE), (.62, tip), (.36, tip), (.16, WHITE))):
        with a.at((i % 2 - .5) * w * .22 * (i > 0), 0, (i % 3 - 1) * w * .12 * (i > 0), ("y", 14 * i)): a.box(-w * s / 2, h * i / 5, -w * s / 2, w * s / 2, h * (i + 1) / 5 + .2, w * s / 2, t, 120 + 18 * i)

def eyes(a, x, y, z, s=1.0, kind=WHITE):
    for q in (-1, 1): a.box(q * x - .6 * s, y - .45 * s, z - .3, q * x + .6 * s, y + .45 * s, z + .5, kind, 250)

def dragon_head(a, kind=QI, horn=BONE):
    """Looks ahead, its neck ends at 0, 0, 0."""
    a.box(-2.6, -1.8, -4.6, 2.6, 2.4, .6, kind, 132); a.box(-1.9, -.5, -9.6, 1.9, 1.5, -4.4, kind, 144); a.box(-2.2, .9, -10, 2.2, 2.1, -8, kind, 168)
    with a.at(0, -1, -4, ("x", -16)): a.box(-1.7, -1.1, -4.8, 1.7, .2, .6, kind, 112); [a.box(q * 1.4 - .3, .2, -4.5 + 1.7 * i, q * 1.4 + .3, 1.2, -4 + 1.7 * i, WHITE, 255) for q in (-1, 1) for i in range(2)]
    for q in (-1, 1):
        [a.box(q * 1.5 - .3, -1.5, -9.2 + 1.8 * i, q * 1.5 + .3, -.4, -8.6 + 1.8 * i, WHITE, 255) for i in range(2)]
        with a.at(q * 1.6, 2.2, -1.6, ("x", 38), ("z", -q * 16)): a.box(-.6, 0, -.6, .6, 3.4, .6, horn, 140); a.box(-.4, 3, -.2, .4, 6, .5, horn, 175)
        with a.at(q * 2.4, 0, -.4, ("y", q * 34)): a.box(-.5, -2, 0, .5, 2.4, 3.4, GOLD, 128); a.box(-.4, -.8, 3, .4, 1.6, 5.2, GOLD, 165)
        with a.at(q * 1.9, .2, -9, ("y", q * 60), ("x", 14)): a.box(-.2, -.2, -4.6, .2, .2, 0, WHITE, 220)
    eyes(a, 2.2, 1.3, -4.4, 1.1); a.box(-.5, 2.4, -3.4, .5, 3.6, 2, GOLD, 150)

def dragon(a, path, wide, kind=QI, horn=BONE, turn=()):
    a.along(path, wide, kind, lambda t: 118 + 26 * (int(t * 40) % 2)); n = len(path) - 1
    for i in range(2, n - 1, 2):                                                                  # the crest and the claws
        p, q = np.array(path[i], float), np.array(path[i + 1], float); d = q - p; l = np.linalg.norm(d); w = wide(i / n)
        with a.at(*p, ("y", math.degrees(math.atan2(-d[0], -d[2]))), ("x", math.degrees(math.asin(d[1] / l)))):
            a.box(-.35, w / 2 - .1, -.8, .35, w / 2 + 1.1, .7, GOLD, 150); a.box(-w * .32, -w / 2 - .25, -.9, w * .32, -w / 2 + .1, .9, BONE, 150)
            if i in (n // 3 * 1 // 2 * 2, n * 2 // 3 // 2 * 2):
                for s in (-1, 1): a.box(s * w * .5, -w * .5 - 1.2, -.5, s * (w * .5 + 1), 0, .5, kind, 150); [a.box(s * (w * .5 + .5) - .2 + .6 * k, -w * .5 - 2.2, -.6, s * (w * .5 + .5) + .2 + .6 * k, -w * .5 - 1.1, -.2, WHITE, 240) for k in (-1, 0, 1)]
    p, q = np.array(path[-2], float), np.array(path[-1], float); d = q - p; l = np.linalg.norm(d)
    with a.at(*q, ("y", math.degrees(math.atan2(-d[0], -d[2]))), ("x", math.degrees(math.asin(d[1] / l))), *turn, s=wide(1) / 3.6): dragon_head(a, kind, horn)

def beast_legs(a, kind, x, y0, y1, zs, w=2.2, tone=118):
    for i, z in enumerate(zs):
        for q in (-1, 1): a.box(q * x - w / 2, y0, z - w / 2 + (q if i else -q) * .9, q * x + w / 2, y1, z + w / 2 + (q if i else -q) * .9, kind, tone); a.box(q * x - w / 2 - .2, y0, z - w / 2 - 1 + (q if i else -q) * .9, q * x + w / 2 + .2, y0 + 1.4, z + (q if i else -q) * .9, kind, tone + 30)

def leaf(a, s=1.0, kind=GREEN):
    """Grows upwards from 0."""
    for y, w in ((0, .5), (1, 1.4), (2, 1.9), (3, 1.7), (4, 1.1), (5, .5)): a.box(-w * s, y * s, -.25 * s, w * s, (y + 1) * s, .25 * s, kind, 124 + 5 * y)
    a.box(-.2 * s, 0, -.4 * s, .2 * s, 5.2 * s, .4 * s, kind, 180)

def petals(a, n, r, h, w, lean, kind, tone=140, start=0):
    for i in range(n):
        with a.at(0, 0, 0, ("y", start + 360 / n * i), ("x", -lean)):
            with a.at(0, 0, -r): a.box(-w * .3, 0, -.4, w * .3, h * .3, .4, kind, tone - 12); a.box(-w / 2, h * .3, -.4, w / 2, h * .75, .4, kind, tone); a.box(-w * .28, h * .75, -.35, w * .28, h, .35, kind, tone + 50)

def ring_of(a, n, r, make, start=0, y=0):
    for i in range(n):
        with a.at(0, y, 0, ("y", start + 360 / n * i)):
            with a.at(0, 0, -r): make(i)

def cloud(a, x, y, z, s, tone=205):
    for dx, dy, dz, w, h, d in ((0, 0, 0, 7, 3, 4), (-1.4, 1.8, 0, 3.6, 2.4, 3.2), (1.9, 1.4, .4, 2.8, 1.8, 2.8), (-3.8, -.3, .3, 2.4, 1.8, 2.8), (4.1, -.4, -.2, 2.2, 1.6, 2.4)): a.cube(x + dx * s, y + dy * s, z + dz * s, w * s, h * s, d * s, WHITE if dy > 1 else QI, tone if dy <= 1 else 245)

def rock(r, seed, kind=STONE, hot=0.0):
    rng = random.Random(seed); bumps = [(np.array([rng.gauss(0, 1) for _ in range(3)]), rng.uniform(.82, 1.12)) for _ in range(9)]; bumps = [(b / np.linalg.norm(b), k) for b, k in bumps]
    def test(x, y, z):
        l = math.sqrt(x * x + y * y + z * z) or 1e-6; k = max(((b @ (x / l, y / l, z / l)), s) for b, s in bumps)[1]
        if l > r * k: return None
        v = math.sin(x * .9 + seed) + math.sin(y * 1.1 + 2) + math.sin(z * .8 + x * .5)
        return (MAGMA, 170) if abs(v) < hot else (kind, 96 + 14 * (int(x * 1.3 + y * 1.7 + z) % 4))
    return grid(test, r * 1.15)

# --- One for every technique ---

def qi_palm(a): hand(a)
def blood_palm(a):
    hand(a, True)
    for x, y, h in ((-3.4, -9.6, 2.6), (.4, -12, 2), (2.6, -9.8, 3.4)): a.box(x - .5, y - h, 1.2, x + .5, y, 2.2, RED, 120)
def flash_step(a):
    for i, (x, y, z) in enumerate(((-3, 6, 3), (2, 0, 0), (-2, -6, -3))): cloud(a, x, y, z, 1.25 - .15 * i); a.box(x + 3, y - .4, z + 2, x + 3.8, y + .4, z + 11, WHITE, 230)
def crescent(a):
    """Lies flat and flies ahead."""
    for i in range(-10, 11):
        t = i / 10; an = t * 1.25; r = 11; w = 3.4 * (1 - abs(t) ** 1.7) + .5
        with a.at(sin(an) * r, 0, 11 - cos(an) * r - 5, ("y", -math.degrees(an))): a.box(-.8, -.55 * (1 - .4 * abs(t)), 0, .8, .55 * (1 - .4 * abs(t)), w, QI, 128); a.box(-.8, -.3, -.8, .8, .3, .2, WHITE, 245); a.box(-.75, -.35, w, .75, .35, w + 1, QI, 90)
def sword_wave(a):
    with a.at(0, 0, 0, ("x", 90)): crescent(a)
    with a.at(0, -1, 2.6, ("z", 0), s=.8): sword(a)
def iron_body(a):
    def plate(i):
        a.box(-3.6, -8, -.8, 3.6, 7, .8, QI, 126); a.box(-2.4, 7, -.7, 2.4, 9.4, .7, QI, 150); a.box(-2.4, -10, -.7, 2.4, -8, .7, QI, 108); a.box(-2.5, -6.4, -1.3, 2.5, 5.4, -.8, QI, 158); a.cube(0, 0, -1.6, 1.8, 1.8, 1, GOLD, 170)
        for x in (-2.9, 2.9): a.cube(x, 6, -1.1, .9, .9, .8, WHITE, 220); a.cube(x, -7, -1.1, .9, .9, .8, WHITE, 220)
    ring_of(a, 6, 9.4, plate)
def dragon_uppercut(a):
    path = []
    for i in range(35): t = i / 34; an = t * TAU * 1.55; r = 7.4 * (1 - t) ** .7 + 1.7; path.append((cos(an) * r, -12 + 19 * t, sin(an) * r))
    dragon(a, path, lambda t: 1.1 + 2.7 * min(1, t * 2.2), QI, turn=(("x", -28),))
def needle(a): a.box(-.7, -7, -.7, .7, 5, .7, QI, 150); a.box(-.4, 5, -.4, .4, 9, .4, WHITE, 235); a.box(-.16, 9, -.16, .16, 12, .16, WHITE, 255); a.box(-1.3, -9.4, -.5, 1.3, -7, .5, GOLD, 150)
def needle_rain(a):
    for i in range(7):
        with a.at(0, -9, 0, ("z", 45 - 15 * i), ("x", (i % 2 - .5) * 16)):
            with a.at(0, 11, 0, s=.8): needle(a)
def petal(a): a.box(-1, 0, -.35, 1, 2, .35, QI, 118); a.box(-2.2, 2, -.35, 2.2, 6, .35, QI, 136); a.box(-1.7, 6, -.3, 1.7, 8, .3, QI, 170); a.box(-.8, 8, -.25, .8, 9.6, .25, WHITE, 235); a.box(-.25, 0, -.55, .25, 7, .55, WHITE, 215)
def petal_blades(a):
    for i in range(14):
        with a.at(0, (i % 3 - 1) * 3.4, 0, ("y", 360 / 14 * i)):
            with a.at(10, 0, 0, ("x", -90 + 24 * (i % 2)), ("z", 24), s=.42): petal(a)
def blossom(a):
    petals(a, 5, 1, 8, 5, 74, QI); petals(a, 5, .8, 6, 4, 40, QI, 170, 36); a.cube(0, 1, 0, 2.6, 2, 2.6, GOLD, 160)
def lions_roar(a):
    for r, n, z, k, t in ((10, 13, 2.2, GOLD, 104), (7.6, 11, .4, GOLD, 134)):
        for i in range(n):
            with a.at(0, .5, z, ("z", 360 / n * i)): a.box(-2.1, r - 5, -1.8, 2.1, r, 1.8, k, t); a.box(-1.2, r, -1.2, 1.2, r + 1.6, 1.2, k, t + 40)
    a.box(-5.4, -5, -5, 5.4, 5.6, 2, GOLD, 158); a.box(-3.2, -4.2, -8.6, 3.2, .4, -4.8, BONE, 160); a.box(-1.5, -.6, -9.2, 1.5, 1, -8, INK, 60); a.box(-1.1, .4, -7.4, 1.1, 4.4, -4.8, GOLD, 180)
    with a.at(0, -4.2, -4.6, ("x", -30)): a.box(-2.8, -1.8, -3.6, 2.8, -.2, .4, BONE, 126); [a.box(q * 2 - .4, -.2, -3.4, q * 2 + .4, 1.6, -2.6, WHITE, 255) for q in (-1, 1)]
    for q in (-1, 1): a.box(q * 2.3 - .5, -6, -8.4, q * 2.3 + .5, -4, -7.6, WHITE, 255); a.box(q * 1.5, 4, -5.8, q * 5, 5.2, -4.8, INK, 70); a.cube(q * 4.6, 7, -1, 2.8, 3, 1.8, GOLD, 140)
    a.box(-2.4, -5, -5.6, 2.4, -3.6, -4.7, RED, 96); eyes(a, 3.1, 3, -5, 1.7); [a.box(q * 3.1 - .4, 2.6, -5.7, q * 3.1 + .4, 3.5, -5.2, INK, 40) for q in (-1, 1)]
def sword_rain(a):
    for x, y, z, s in ((0, -2, 0, .95), (-6, 2, 3, .7), (6, 2.6, 2, .7), (-3.4, 4, -5, .62), (4.2, 5, -4.6, .6)):
        with a.at(x, y, z, ("z", 180), s=s): sword(a)
def shadow_step(a):
    a.voxels(grid(lambda x, y, z: (INK, 100 + 10 * (int(y) % 3)) if abs(x) < 4.4 - .1 * max(0, y - 5) ** 2 + max(0, -y) * .28 and -12 < y < 9.6 and abs(z) < 3 + max(0, -y) * .14 and not (abs(x) < 2.8 and 1 < y < 7.4 and z < -1) and (y > -8 or (int(x + 40) % 4 + y) > -11) else None))
    a.box(-2.4, 1.2, -2.6, 2.4, 7, -1.6, QI, 150); eyes(a, 1.2, 4.6, -2.8, 1.1); a.box(-1.2, 2.1, -2.9, 1.2, 2.6, -2.5, INK, 40)
    for q in (-1, 1):
        with a.at(q * 6, -2, -4, ("x", -64), ("z", q * 14), s=.5): sword(a, QI, INK)
def mountain(a, snow=True):
    peaks = ((0, 0, 23, 9.6), (-6, 2, 13, 6), (6, -1, 15, 6.4), (2, 6, 10, 5), (-2, -6, 11, 5))
    def test(x, y, z):
        for px, pz, h, w in peaks:
            q = 1 - (y + 12) / h; r = max(abs(x - px) * .92 + abs(z - pz) * .34, abs(z - pz) * .92 + abs(x - px) * .34) + .5 * math.sin(x * 2.1 + y * 1.3 + z)
            if q > 0 and r < w * q: return (WHITE, 235) if snow and y > px * 0 + h * .62 - 12 and h > 12 else (STONE, 92 + 16 * (int(y * .7 + x * .5 + 40) % 4)) if (int(x * 1.7) + int(z * 1.3) + int(y)) % 11 else (GREEN, 100)
    a.voxels(grid(test, 12))
def mountain_crush(a): mountain(a)
def spring_rain(a):
    with a.at(0, -8, 0): petals(a, 8, 2.4, 9, 5, 58, QI, 136); petals(a, 6, 1.6, 8.6, 4.4, 28, QI, 165, 20); a.cube(0, 2.6, 0, 3.4, 3, 3.4, GOLD, 160)
    for i in range(9): an = i * 2.4; r = 3 + i % 3 * 3; y = 3 + (i * 5 % 8); a.box(cos(an) * r - .5, y, sin(an) * r - .5, cos(an) * r + .5, y + 1.6, sin(an) * r + .5, BLUE, 190); a.box(cos(an) * r - .25, y + 1.6, sin(an) * r - .25, cos(an) * r + .25, y + 2.6, sin(an) * r + .25, WHITE, 230)
def sword_array(a):
    def one(i):
        with a.at(0, 0, 0, ("x", 26), s=.72): sword(a)
    ring_of(a, 8, 8.4, one)
def star_fall(a):
    """Falls ahead; what burns lies behind it."""
    a.voxels(rock(7.4, 3, STONE, .5))
    for i, (x, y, s) in enumerate(((0, 0, 1.2), (-4, 2, .8), (4, 1.4, .85), (1, -4.4, .8), (-2, 5, .7), (3, 5, .6))):
        with a.at(x, y, 3 + i % 2, ("x", 90)): flame(a, 13 * s, 6 * s)
def domain(a):
    def test(x, y, z):
        r = math.hypot(x, z)
        if abs(y) > 1 or r > 7: return None
        d1, d2 = math.hypot(x, z - 3.5), math.hypot(x, z + 3.5); light = x > 0
        if d1 < 3.5: light = True
        if d2 < 3.5: light = False
        if d1 < 1.2: light = False
        if d2 < 1.2: light = True
        return (WHITE, 235) if light else (INK, 80)
    a.voxels(grid(test, 8))
    def sign(i):
        for j in range(3):
            z = -1.7 * j
            if (0b111, 0b110, 0b101, 0b100, 0b011, 0b010, 0b001, 0b000)[i] >> j & 1: a.box(-2.8, -.8, z - .5, 2.8, .8, z + .5, QI, 165)
            else: a.box(-2.8, -.8, z - .5, -.6, .8, z + .5, QI, 165); a.box(.6, -.8, z - .5, 2.8, .8, z + .5, QI, 165)
    ring_of(a, 8, 8.2, sign)
def wildfire(a):
    for x, z, h, w in ((0, 0, 22, 9), (-6, 2, 14, 6), (6, 1, 15, 6.4), (1.4, -6, 12, 5.4), (-2, 6, 13, 5.6)):
        with a.at(x, -11, z): flame(a, h, w)
    for i in range(6): an = i * 1.05; a.cube(cos(an) * 8, 3 + i % 3 * 3, sin(an) * 8, .9, kind=GOLD, tone=170)
def magma_burst(a):
    def test(x, y, z):
        r = math.hypot(x, z) + .5 * math.sin(3 * math.atan2(z, x)); w = 10.5 - (y + 12) * .62
        if y > 0 or r > w or (y > -3 and r < 2.4): return None
        return (MAGMA, 160) if abs(math.sin(math.atan2(z, x) * 2.5 + y * .22)) < .2 and r > w - 1.6 else (STONE, 70 + 12 * (int(y * 1.2 + x) % 4))
    a.voxels(grid(test, 12)); a.box(-1.8, -3, -1.8, 1.8, 7, 1.8, FIRE, 130); a.box(-1.1, 7, -1.1, 1.1, 11, 1.1, GOLD, 170)
    for i in range(8): an = i * TAU / 8 + .3; r = 3.6 + i % 3 * 1.7; h = 8 - i % 3 * 3; a.cube(cos(an) * r, h, sin(an) * r, 1.9 - i % 2 * .6, kind=MAGMA if i % 2 else FIRE, tone=150)
def bell_body(kind=GOLD, h0=-12, h1=9):
    def radius(y): t = (y - h0) / (h1 - h0); return 10.6 - 3.2 * min(1, t * 4) ** .6 - 1.1 * t - 4.4 * max(0, t - .8) ** 1.5 * 8
    def test(x, y, z):
        if not h0 < y < h1: return None
        r = math.hypot(x, z); w = radius(y)
        if r > w or r < w - 1.6 and y < h1 - 1.6: return None
        band = any(abs(y - q) < .6 for q in (-8.5, -2.5, 4.5)); an = math.degrees(math.atan2(z, x)) % 45
        return (kind, 195) if band or y < h0 + 1 else (kind, 165) if an < 5 or an > 40 else (kind, 124)
    return test, radius
def golden_bell(a):
    test, radius = bell_body(); a.voxels(grid(test, 13))
    for i in range(8):
        for j in range(2):
            for q in (-9, 9): an = math.radians(45 * i + 22.5 + q); y = -.6 + 3 * j; a.cube(cos(an) * (radius(y) + .3), y, sin(an) * (radius(y) + .3), 1.3, kind=WHITE, tone=225)
    a.box(-2.6, 9, -1, -1.4, 11.4, 1, GOLD, 170); a.box(1.4, 9, -1, 2.6, 11.4, 1, GOLD, 170); a.box(-2.6, 10.8, -1, 2.6, 12, 1, GOLD, 200)
def mirror_blades(a):
    for i in range(-2, 3):
        with a.at(0, -11, abs(i) * 1.4, ("z", -24 * i)):
            with a.at(0, 12, 0, s=.82): sword(a, QI, WHITE)
    with a.at(0, -9, 1): a.voxels({(i, j, k): ((ICE, 200) if i * i + j * j < 16 else (GOLD, 150)) for i in range(-5, 6) for j in range(-5, 6) for k in (0, 1) if i * i + j * j < 27})
def verdant_tide(a):
    def test(x, y, z):
        c = 1 - (abs(x) / 12.5) ** 2; top = -12 + 19 * c * (1 if z > -2 else 0) - max(0, z) * 1.6 * (1.2 - c * .2); curl = c > .35 and -9 < z <= -2 and 11 - 19 + 19 * c - 3 < y < 7 * c + .5 * z * .6 + 1.5 and y > 2.6 + z * -.2 - (1 - c) * 8
        if z > 7 or not (y < top and z > -2 or curl): return None
        return (WHITE, 235) if curl and (z < -6 or y > 7 * c) or y > top - 1 and z > -2 and c > .3 and (int(x) % 3 == 0) else (QI, 112 + 14 * (int(y + z * .5 + 30) % 4))
    a.voxels(grid(test, 13))
    for i, (x, y, z) in enumerate(((-6, 1, 1), (0, 7, 0), (6, 1, 1), (-3, 5, -4), (4, 6, -3))):
        with a.at(x, y, z, ("z", 40 - 22 * i), ("x", -30), s=.9): leaf(a)

# --- 3.4 ---

def gale_kick(a):
    with a.at(0, -1, 4, ("x", -68)):
        a.box(-2.6, -9, -2.6, 2.6, 5, 2.6, QI, 128); a.box(-3.1, -9.6, -3.1, 3.1, -7.6, 3.1, WHITE, 215); a.box(-2.9, 2, -2.9, 2.9, 3.6, 2.9, GOLD, 140); a.box(-2.7, 5, -7, 2.7, 9, 2.8, INK, 110); a.box(-2.9, 8.4, -7.4, 2.9, 9.6, 3, WHITE, 230)
    for i in range(3):
        for k in range(9): an = k * .42 + i * 2.1; r = 7 + i; a.cube(cos(an) * r, sin(an) * r * .9, 2 + 3 * i + k * .4, 1.5 - k * .12, .9, 2, WHITE, 235)
def spike(a, h, w, k=STONE, t=110):
    for i in range(5): s = 1 - i / 5.2; a.box(-w * s / 2, h * i / 5, -w * s / 2, w * s / 2, h * (i + 1) / 5, w * s / 2, k if i < 4 else QI, t + 9 * i if i < 4 else 190)
def stone_spikes(a):
    for x, z, h, w, lean in ((0, 0, 22, 6.4, 0), (-6, 1, 14, 5, 16), (6, 0, 15, 5, -16), (-2, -6, 12, 4.4, 6), (3, 6, 11, 4.4, -8)):
        with a.at(x, -12, z, ("z", lean), ("x", z * -2)): spike(a, h, w)
def finger_ray(a):
    with a.at(0, 0, 6, ("x", -90), s=.78):
        a.box(-4, -9, -2.4, 4, 0, 2.4, QI, 128); a.box(-3.2, -13, -2, 3.2, -9, 2, QI, 110); a.box(-3.8, -10, -2.6, 3.8, -8.6, 2.6, WHITE, 215)
        a.box(-3.6, 0, -1.2, -1.4, 6, 1.4, QI, 145); a.box(-3.4, 6, -1, -1.6, 11, 1.1, QI, 175); a.box(-1.2, 0, -1.2, 1, 6.4, 1.4, QI, 145); a.box(-1, 6.4, -1, .8, 11.6, 1.1, QI, 175)
        for x in (1.3, 3.1): a.box(x - .1, -.6, -3.6, x + 1.6, 2, 1.4, QI, 120)
        with a.at(-3.6, -5, -1.4, ("z", -40)): a.box(-1.1, 0, -1.6, 1.1, 6, .6, QI, 140)
    a.box(-.8, -.8, -13, .8, .8, -4, WHITE, 255); a.box(-1.5, -.4, -9, 1.5, .4, -5, QI, 200); a.box(-.4, -1.5, -9, .4, 1.5, -5, QI, 200)
def tortoise(a, shell, skin):
    a.voxels(grid(lambda x, y, z: ((GOLD, 150) if (int(x + 40) % 5 == 0 or int(z + 40) % 5 == 0) else (shell, 118 + 12 * (int(y) % 2))) if y > -5 and (x / 9) ** 2 + (z / 10.5) ** 2 + ((y + 5) / 9.5) ** 2 < 1 else None, 11))
    a.box(-8, -7, -9.4, 8, -5, 9.4, BONE, 110)
    for x in (-1, 1):
        for z in (-1, 1): a.box(x * 5, -11.6, z * 7 - 1.8, x * 8.8, -6, z * 7 + 1.8, skin, 116); a.box(x * 4.8, -12, z * 7 - 2.6, x * 9, -10.6, z * 7 + 1.4, skin, 150)
    a.box(-1.8, -6, -13.4, 1.8, -2, -9, skin, 130); a.box(-2.3, -4.4, -16.4, 2.3, .2, -12, skin, 145); eyes(a, 2, -1.6, -15.4, 1); a.box(-.8, -7, 10, .8, -5.6, 13, skin, 130)
def turtle_breath(a):
    with a.at(0, 1, 1.6, s=.8): tortoise(a, QI, QI)
def tiger_claws(a):
    for i in (-1, 0, 1):
        for k in range(13): t = k / 12; y = 11 - 22 * t; w = 1.9 * sin(pi * min(1, .08 + t)) + .3; a.cube(i * 6 + 3.4 * sin(t * 2.2) - 2, y, -3.6 * sin(pi * t), w, 2.1, w * 1.1, WHITE if w > 1.5 else QI, 240 if w > 1.5 else 140)
    with a.at(0, -2, 5, s=.62): hand(a, True)
def cloud_hands(a):
    for q in (-1, 1): cloud(a, q * 2, q * 6, 0, 1.15)
    for k in range(20):
        an = k * TAU / 20; a.cube(cos(an) * 10, sin(an) * 10, 0, 2, 2, 1.6, WHITE if k < 10 else QI, 235 if k < 10 else 128)
    for q in (-1, 1):
        with a.at(q * 5, 0, 1.6, ("z", 90 if q > 0 else -90), s=.46): hand(a)
def frozen_moon(a):
    a.voxels(grid(lambda x, y, z: (WHITE, 230) if math.hypot(x, y) < 9.6 and abs(z) < 1.8 and math.hypot(x - 4.6, y - 2.6) > 7.6 and int(x * 1.3 + y) % 6 else (ICE, 140) if math.hypot(x, y) < 9.6 and abs(z) < 1.8 and math.hypot(x - 4.6, y - 2.6) > 7.6 else None))
    for i in range(7):
        with a.at(3.6, 2, 0, ("z", 360 / 7 * i)): a.box(-.7, 1, -.7, .7, 5, .7, ICE, 170); a.box(-.35, 5, -.35, .35, 7.4, .35, WHITE, 245)
    for x, y, s in ((-9, 8, 1.4), (9, -8, 1.6), (10, 8, 1), (-6, -11, 1.2)):
        with a.at(x, y, 0, ("z", 45), ("y", 45)): a.cube(0, 0, 0, s, kind=ICE, tone=200)
def fist(a):
    """Strikes ahead."""
    a.box(-4.6, -4.4, -5, 4.6, 4.4, 4, QI, 128); a.box(-3.4, -3.4, 4, 3.4, 3.4, 12, QI, 108); a.box(-4, -4, 5, 4, 4, 7, WHITE, 215)
    for i in range(4): x = -3.45 + 2.3 * i; a.box(x - 1.05, -2.6, -7.4, x + 1.05, 4.2, -4.6, QI, 146); a.box(x - .9, 2.4, -8.2, x + .9, 4.5, -5.6, WHITE, 220); a.box(x - 1, -4.6, -6.6, x + 1, -2.8, -3, QI, 118)
    a.box(-6, -2.6, -5.6, -4.4, .6, 1, QI, 150); a.box(-6, -2.4, -7.4, -2.4, -.2, -5.4, QI, 165)
def thousand_fists(a):
    for x, y, z, s in ((0, 0, -4, .8), (-7.4, 5, 3, .5), (7.6, 4, 2, .52), (-6.6, -6.4, 4, .46), (7, -6.6, 4, .46)):
        with a.at(x, y, z, s=s): fist(a)
def spirit_chains(a):
    for y, tilt in ((-5, 14), (1, -12), (7, 10)):
        with a.at(0, y, 0, ("z", tilt)):
            n = 14
            for i in range(n):
                with a.at(0, 0, 0, ("y", 360 / n * i)):
                    with a.at(0, 0, -7.6, ("x", 90 * (i % 2))): a.box(-2.1, -1.1, -.4, 2.1, -.5, .4, QI, 150); a.box(-2.1, .5, -.4, 2.1, 1.1, .4, QI, 150); a.box(-2.1, -.5, -.4, -1.4, .5, .4, WHITE, 215); a.box(1.4, -.5, -.4, 2.1, .5, .4, WHITE, 215)
    a.box(-2, -2, -9.6, 2, 2, -7.4, GOLD, 150); a.box(-.5, -1, -10, .5, .6, -9.5, INK, 40)
def whirlwind(a):
    for j in range(12):
        y = -11.5 + 2 * j; r = 1.6 + .062 * (j + 1) ** 2.05 + .2 * j; n = 5 + j; w = TAU * r / n * .62
        for i in range(n):
            with a.at(.8 * sin(j * .8), y, .8 * cos(j * .7), ("y", 360 / n * i + 19 * j)): a.box(-w / 2, -.8, -r - .7, w / 2, .8, -r + .7, WHITE if (i + j) % 3 == 0 else QI, 230 if (i + j) % 3 == 0 else 120 + 5 * j)
def wings(a, kind, tip, span=6, lift=24, sweep=20, feather=7.0, y=0, z=0):
    for q in (-1, 1):
        with a.at(q * 1.6, y, z, ("z", q * lift), ("y", -q * sweep)):
            for i in range(span):
                l = feather * (1 - .07 * i); a.box(q * (i * 1.9), -.45 + .1 * i, -1.6, q * (i * 1.9 + 1.7), .35 + .1 * i, l * .55, kind, 124 + 7 * i); a.box(q * (i * 1.9), -.35 + .1 * i, l * .55, q * (i * 1.9 + 1.5), .2 + .1 * i, l, tip, 140 + 8 * i)
            a.box(0, -.7, -2.2, q * span * 1.9, .7, -1.2, kind, 175)
def crane_dive(a):
    with a.at(0, 0, 0, ("x", -26)):
        a.box(-2.2, -2, -5, 2.2, 2, 5, WHITE, 225); a.box(-1.4, -1.2, 5, 1.4, 1, 8.6, INK, 80); wings(a, WHITE, INK, 6, 26, 14, 7.5, .8, -1)
        with a.at(0, .6, -4.4, ("x", 24)): a.box(-.9, -.8, -5.4, .9, .9, 0, WHITE, 215); a.box(-1.3, -.6, -8.4, 1.3, 1.5, -5.2, WHITE, 240); a.box(-1, 1.4, -8, 1, 2.1, -5.8, RED, 128); a.box(-.4, -.2, -12, .4, .6, -8.2, GOLD, 140); eyes(a, 1.2, .7, -7.4, .6, INK)
        for q in (-1, 1): a.box(q * .9 - .3, -1.8, 4, q * .9 + .3, -1.2, 12, INK, 90)
def soul_chime(a):
    a.voxels(grid(lambda x, y, z: ((GOLD, 170) if abs(y + 5.4) < 1 or abs(y - 3.5) < 1 else (QI, 130)) if -6 < y < 6 and 5.4 - .32 * (y + 6) - .5 * max(0, y - 3) - 1.4 < math.hypot(x, z) < 5.4 - .32 * (y + 6) - .5 * max(0, y - 3) or 5 < y < 6 and math.hypot(x, z) < 2.4 else None, 8))
    a.box(-.4, 6, -.4, .4, 11.6, .4, RED, 128); a.box(-1.5, 8, -.7, 1.5, 9.6, .7, RED, 160); a.box(-.3, -9, -.3, .3, 0, .3, WHITE, 220); a.cube(0, -8, 0, 2, kind=GOLD, tone=170); a.box(-1.7, -12, -.2, 1.7, -8.6, .2, WHITE, 230)
    for i in range(3):
        for k in range(16): an = k * TAU / 16; r = 7.4 + 2.2 * i; a.cube(cos(an) * r, -3 + i * .2, sin(an) * r, 1.7 - .4 * i, .5, .8, QI, 190)
def phoenix_flight(a):
    a.box(-2.2, -2, -5, 2.2, 2, 4, FIRE, 128); wings(a, RED, GOLD, 6, 22, 24, 9, .6, -1)
    with a.at(0, 1, -4.6, ("x", 28)): a.box(-1.3, -1.2, -4, 1.3, 1.2, 0, FIRE, 140); a.box(-1.6, -1, -7, 1.6, 1.6, -3.8, FIRE, 160); a.box(-.5, -.8, -9.4, .5, .4, -6.8, GOLD, 170); eyes(a, 1.5, .6, -6, .7); [a.box(-.3, 1.4, -6.4 + 1.6 * i, .3, 3.4 + i * .5, -5.8 + 1.6 * i, GOLD, 190) for i in range(3)]
    for i, x in enumerate((-2.6, 0, 2.6)):
        path = [(x * (1 + t * 1.6), -.4 + 1.4 * sin(t * 4 + i), 3.4 + 9.6 * t) for t in np.linspace(0, 1, 8)]; a.along(path, lambda t: 1.5 - .5 * t, RED if i != 1 else FIRE, lambda t: 130 + int(50 * t)); a.cube(*path[-1], 2.6, 1, 2.6, GOLD, 160); a.cube(*path[-1], 1.2, 1.3, 1.2, BLUE, 170)
def black_tortoise(a):
    with a.at(0, -.6, 1.6, s=.78): tortoise(a, INK, STONE)
    path = [(cos(t) * (9.2 - .4 * t), -5.4 + 1.1 * t, 1.4 + sin(t) * (9.6 - .4 * t)) for t in np.linspace(.2, 8.8, 30)]; path += [(path[-1][0] - .4, path[-1][1] + 1.6, path[-1][2] - 1.4), (path[-1][0] - .4, path[-1][1] + 2, path[-1][2] - 3.4)]; a.along(path, lambda t: .9 + .9 * min(1, t * 3), QI, lambda t: 118 + 30 * (int(t * 40) % 2))
    x, y, z = path[-1]; a.box(x - 1.3, y - .8, z - 3, x + 1.3, y + .9, z, QI, 160)
    for q in (-1, 1): a.cube(x + q * 1.2, y + .4, z - 2, .6, kind=RED, tone=150)
def thunder_drum(a):
    with a.at(0, 1.4, 0, ("x", 90)):
        a.voxels(grid(lambda x, y, z: ((BONE, 175) if abs(y) > 5 and math.hypot(x, z) < 7.6 else (GOLD, 150) if abs(y) > 4 else (RED, 124)) if abs(y) < 6 and math.hypot(x, z) < 8.6 + .8 * (1 - (y / 6) ** 2) else None, 11))
        for i in range(12): an = i * TAU / 12; [a.cube(cos(an) * 9.1, q * 4.6, sin(an) * 9.1, .9, kind=WHITE, tone=230) for q in (-1, 1)]
        for q in (-1, 1): a.box(-1.2, q * 6, -4.6, .8, q * 6.4, -.4, QI, 150); a.box(-2, q * 6, -.8, 2, q * 6.4, .8, QI, 170); a.box(-.8, q * 6, .4, 1.2, q * 6.4, 4.6, QI, 150)
    for q in (-1, 1): a.box(q * 5 - 1, -12, -5, q * 5 + 1, -7, 5, WOOD, 120)
    for i in range(3):
        with a.at(0, 1.4, 0, ("z", 120 * i + 60)): a.box(-.7, 10, -.6, 1.3, 13, .6, QI, 200); a.box(-1.7, 12, -.6, .3, 15, .6, WHITE, 245)
def heaven_palm(a):
    """The palm looks down, the fingers ahead."""
    with a.at(0, 0, 0, ("x", -90)): hand(a)
    for i in range(5): cloud(a, cos(i * 1.257) * 9, 4.4, sin(i * 1.257) * 9, .8)
def void_swallow(a):
    a.voxels(grid(ball(5.6, lambda x, y, z: (INK, 60 + 12 * (int(x + y + z) % 3)))))
    for tilt, r, k in ((18, 9.4, QI), (18, 11.4, WHITE)):
        with a.at(0, 0, 0, ("z", tilt)):
            n = 22
            for i in range(n):
                if i % 7 == 6: continue
                with a.at(0, 0, 0, ("y", 360 / n * i)): w = TAU * r / n * .8; a.box(-w / 2, -.4, -r - .8, w / 2, .4, -r + .8, k, 128 + 5 * (i % 11) if k == QI else 225)
def white_tiger(a):
    a.box(-3.6, -4, -6, 3.6, 3, 8, WHITE, 215); [a.box(-3.8, -1.6 + .8 * (i % 2), -4.6 + 3 * i, 3.8, 3.2, -3.6 + 3 * i, INK, 70) for i in range(4)]; beast_legs(a, WHITE, 2.7, -11.6, -3, (-4.4, 6.2), 2.4, 200)
    a.box(-4, -1, -12.4, 4, 6, -5.6, WHITE, 230); a.box(-2.4, -1, -15, 2.4, 2, -12, WHITE, 245); a.box(-1, 1.2, -15.4, 1, 2.2, -14.6, RED, 110); a.box(-1.8, -2.4, -14.4, 1.8, -1, -11, WHITE, 205); eyes(a, 2.4, 3.4, -12.4, 1.2, BLUE)
    for q in (-1, 1): a.box(q * 2.2, 6, -9.4, q * 4.4, 8, -8, WHITE, 235); a.box(q * 1.5 - .35, -2.2, -14.9, q * 1.5 + .35, -.8, -14.3, WHITE, 255); a.box(q * 3.9, 1, -10, q * 4.2, 2, -7, INK, 70); a.box(q * 3.9, 3, -9, q * 4.2, 4, -6.6, INK, 70)
    a.box(-1.6, 5.9, -12.5, 1.6, 6.3, -7, INK, 70); a.box(-.5, 3.6, -12.7, .5, 5.8, -12.3, INK, 70); a.box(-1.4, 4.9, -12.7, 1.4, 5.5, -12.3, INK, 70)
    a.along([(0, 2 + 7 * sin(t * 1.4), 8 + 4.6 * sin(t * 2.4) + t) for t in np.linspace(0, 1.4, 7)], lambda t: 1.6, WHITE, lambda t: 90 if int(t * 8) % 2 else 225)
def azure_dragon(a):
    path = [(cos(t) * (8.6 + .5 * sin(3 * t)), 1.6 * sin(2 * t + .6), sin(t) * (8.6 + .5 * sin(3 * t))) for t in np.linspace(.5, 5.9, 30)]; dragon(a, path, lambda t: 1 + 2.4 * min(1, t * 2.4), QI, GOLD); a.voxels({k: (WHITE, 235) for k in grid(ball(2.2, lambda x, y, z: 1), 3)})
def mountain_seal(a):
    a.box(-9, -11, -9, 9, -3, 9, QI, 122); a.box(-9.6, -5, -9.6, 9.6, -3, 9.6, GOLD, 140); a.box(-9.4, -12, -9.4, 9.4, -10.6, 9.4, RED, 120); a.box(-6.6, -3, -6.6, 6.6, -1.4, 6.6, QI, 150)
    for s in (1, -1):
        for x, w in ((-5, 1), (0, 1.3), (5, 1)): a.box(x - w, -9.6, s * 9, x + w, -6, s * 9.5, GOLD, 170)
        a.box(-6, -8.4, s * 9, 6, -7.4, s * 9.4, GOLD, 170)
    with a.at(0, -1.4, 0, s=.62): a.box(-3.4, 1, -4, 3.4, 8, 6, QI, 140); beast_legs(a, QI, 2.8, 0, 4, (-3, 5), 2.6, 120); a.box(-4.6, 7, -9, 4.6, 15.4, -2, QI, 150); a.box(-2.8, 7, -11.4, 2.8, 10.4, -9, QI, 175); eyes(a, 2.7, 12.4, -9, 1.7, GOLD); [a.cube(4.8 * cos(i), 11 + 4.4 * sin(i), -2.6, 2.6, kind=GOLD, tone=150) for i in range(7)]; a.box(-1.4, 7, 6, 1.4, 13, 8, GOLD, 150)
def still_world(a):
    for y in (-11, 11): a.box(-7.6, y - 1, -7.6, 7.6, y + 1, 7.6, GOLD, 132); a.box(-6, y - 1.5, -6, 6, y + 1.5, 6, GOLD, 165)
    for x in (-1, 1): [a.box(x * 6.6 - .7, -10, z * 6.6 - .7, x * 6.6 + .7, 10, z * 6.6 + .7, GOLD, 150) for z in (-1, 1)]
    def test(x, y, z):
        r = math.hypot(x, z); w = .9 + 4.9 * min(1, abs(y) / 8) ** .8
        if abs(y) > 10 or r > w: return None
        return (GOLD, 185) if (y > 0 and y < 5.4 or y < -6.4 + (3 - r)) and r < w - .1 and r < w - (0 if y < 0 else 0) else (ICE, 180)
    a.voxels(grid(test, 11))
    for i in range(12): an = i * TAU / 12; a.cube(cos(an) * 11.4, 0, sin(an) * 11.4, 1.8 if i % 3 else 2.6, .8, 1 if i % 3 else 1.8, QI, 175)
def heaven_severing(a):
    sword(a, QI, GOLD, 1.5)
    for q in (-1, 1): [a.box(q * (2.1 + .3 * i), -3 + 3 * i, -.25, q * (3.6 + .5 * i - i * i * .18), -.6 + 3 * i, .25, QI, 185) for i in range(4)]
def nine_suns(a):
    a.voxels(grid(ball(7, lambda x, y, z: (GOLD, 205) if (int(x + 30) + int(y + 30) + int(z + 30)) % 5 == 0 else (FIRE, 165))))
    for i in range(12):
        with a.at(0, 0, 0, ("z", 30 * i)): l = 11.6 if i % 2 == 0 else 9.8; a.box(-1.1, 7, -1.1, 1.1, l - 1.4, 1.1, GOLD, 150); a.box(-.5, l - 1.4, -.5, .5, l, .5, WHITE, 235)
    a.box(-.8, 1, -7.6, .8, 3, -6.6, RED, 90); a.box(-2.8, -.6, -7.6, 2.8, .8, -6.6, RED, 90); a.box(-1, -3, -7.6, 1, -.6, -6.6, RED, 90)            # the crow that lives in it
def world_turning(a):
    """An island with everything on it, upside down."""
    with a.at(0, 0, 0, ("z", 180)):
        a.voxels(grid(lambda x, y, z: None if (r := math.hypot(x, z) + .6 * math.sin(3 * math.atan2(z, x))) > (10.4 if -1 <= y < 2 else 10.4 + 1.08 * (y + 1) if -11 < y < -1 else 0) else (GREEN, 120) if y > 1 else (WOOD, 120) if y > -1 else (STONE, 90 + 12 * (int(y + x * .6 + 40) % 4)), 12))
        with a.at(-3, 2, 1): a.box(-3, 0, -3, 3, 1, 3, STONE, 150); [(a.box(-2.2 + .5 * i, 1 + 2.8 * i, -2.2 + .5 * i, 2.2 - .5 * i, 3 + 2.8 * i, 2.2 - .5 * i, RED, 130), a.box(-3.2 + .5 * i, 3 + 2.8 * i, -3.2 + .5 * i, 3.2 - .5 * i, 3.8 + 2.8 * i, 3.2 - .5 * i, GOLD, 140)) for i in range(3)]; a.box(-.3, 9.4, -.3, .3, 11.6, .3, GOLD, 190)
        for x, z, h in ((5, -3, 4), (4, 5, 5), (7.4, 1, 3)): a.box(x - .5, 2, z - .5, x + .5, 2 + h, z + .5, WOOD, 110); a.cube(x, 2.6 + h, z, 3.4, 2.4, 3.4, GREEN, 140)
def steam_burst(a):
    a.box(-4.6, -9, -4.6, 4.6, -4, 4.6, STONE, 90); a.box(-5.6, -5, -5.6, 5.6, -3.4, 5.6, GOLD, 135); [a.box(x * 4 - .8, -12, z * 4 - .8, x * 4 + .8, -9, z * 4 + .8, STONE, 80) for x in (-1, 1) for z in (-1, 1)]; a.box(-4, -3.6, -4, 4, -3, 4, BLUE, 180)
    for i in range(9): an = i * 2.4; r = 1 + .55 * i; a.cube(cos(an) * r, -1.4 + 1.5 * i, sin(an) * r, 5.4 - .3 * i + i % 2, 3.6, 5 - .3 * i, WHITE, 205 + 5 * i)
    for i in range(4):
        with a.at(cos(i * 1.57 + .7) * 5.4, -12, sin(i * 1.57 + .7) * 5.4): flame(a, 5, 2.6)
def molten_blade(a):
    with a.at(0, 0, 0, s=1.02): saber(a, MAGMA, GOLD)
    for i in range(5): a.cube(3.4 + i % 2, -3 + 3 * i, (i % 3 - 1) * 1.2, 1.1, 1.6, 1.1, FIRE, 160)
def thorn_garden(a):
    for i in range(5):
        an = i * TAU / 5; path = [(cos(an + t * 1.8) * (8.6 - 5 * t), -12 + 20 * sin(t * 1.9) * (.7 + .1 * (i % 3)), sin(an + t * 1.8) * (8.6 - 5 * t)) for t in np.linspace(0, 1, 12)]; a.along(path, lambda t: 2 - 1.2 * t, GREEN, lambda t: 84 + int(30 * t))
        for k in range(1, 11):
            with a.at(*path[k], ("y", 77 * k), ("x", 62)): a.box(-.4, 0, -.4, .4, 2.2, .4, QI, 200); a.box(-.18, 2.2, -.18, .18, 3.4, .18, WHITE, 245)
    with a.at(0, 1, 0, s=.6): blossom(a)
def ancient_roots(a):
    for i in range(7):
        an = i * TAU / 7; path = [(cos(an + .9 * sin(t * 3)) * (9.6 * (1 - t) ** 1.2 + 1.2), -12 + 19 * t ** .9, sin(an + .9 * sin(t * 3)) * (9.6 * (1 - t) ** 1.2 + 1.2)) for t in np.linspace(0, 1, 11)]; a.along(path, lambda t: 2.7 - 1 * t, WOOD, lambda t: 100 + 14 * (int(t * 11) % 2))
    for i in range(9):
        with a.at(cos(i * 2.4) * (1.5 + i * .5), 5 + i % 4 * 1.3, sin(i * 2.4) * (1.5 + i * .5), ("y", 40 * i), ("x", -48)): leaf(a, .85)
def swallowing_mire(a):
    for j, r in enumerate((11, 8.6, 6.2)):
        n = 18 - 3 * j
        for i in range(n):
            with a.at(0, -11 + .8 * j, 0, ("y", 360 / n * i + 11 * j)): w = TAU * r / n * .9; a.box(-w / 2, -.8, -r - 1.1, w / 2, .8 + .4 * (i % 2), -r + 1.1, WOOD if (i + j) % 4 else BLUE, 110 + 10 * j)
    with a.at(0, .6, 0, s=.86): hand(a, False, WOOD)
    for x, y in ((-3, -4), (2, -6), (4, -2)): a.box(x - .6, y - 3, 1.7, x + .6, y, 2.6, WOOD, 80)

EXTRA = ("sword", "crescent", "needle")     # flying blades have their own

def make(name):
    a = Art(); globals()[name](a); return a

def write(name):
    a = make(name); out = [struct.pack(">i", len(a.quads))]; low = min(p[1] for q in a.quads for p in q[0])
    for pts, n, kind, tone, (w, h) in a.quads:
        out.append(struct.pack(">3b2B2B", *(int(round(max(-1, min(1, v)) * 127)) for v in n), kind, int(max(0, min(255, tone))), min(16, max(1, round(w))), min(16, max(1, round(h)))))
        for p in pts: out.append(struct.pack(">3h", *(int(round(v / 12 * 4000)) for v in p)))
    os.makedirs(A + "arts", exist_ok=True); open(A + f"arts/{name}.art", "wb").write(b"".join(out)); return len(a.quads)

def face():
    """What every block is covered with: quiet, with a little grain, and never quite even."""
    from PIL import Image
    r = np.random.default_rng(11); t = 226 + r.integers(-3, 4, (16, 16)) * 7; t[0, :] = np.minimum(255, t[0, :] + 16); t[:, 0] = np.minimum(255, t[:, 0] + 10)
    out = np.full((16, 16, 4), 255, "uint8"); out[..., :3] = np.clip(t, 190, 255)[..., None]; Image.fromarray(out, "RGBA").save(A + "textures/particle/art.png")

def run():
    import sigils; from common import write_json
    face(); total = {n: write(n) for n in (*sigils.ORDER, *EXTRA)}
    for look in ("figure", "sword"): write_json(A + f"particles/{look}.json", {"textures": ["endlessheavens:art"]})
    return total

def picture(name, size=300, yaw=30, pitch=-18, color=None):
    """Only to look at them here."""
    from PIL import Image, ImageDraw
    a = make(name); m = rot("x", -pitch) @ rot("y", yaw); k = size * 2; img = Image.new("RGB", (k, k), (52, 60, 82)); d = ImageDraw.Draw(img); s = k / 34; todo = []
    for pts, n, kind, tone, _ in a.quads:
        nn = m[:3, :3] @ n
        if nn[2] <= 0: continue
        p = [(m @ (*q, 1))[:3] for q in pts]; c = np.array(color if kind == QI and color else PALETTE[kind], float); c = c * tone / 128 if tone <= 128 else c + (255 - c) * (tone - 128) / 127
        c = c * (.8 + .2 * n[1] + .06 * n[0] - .05 * abs(n[2])); todo.append((sum(q[2] for q in p) / 4, [(k / 2 + q[0] * s, k / 2 - q[1] * s) for q in p], tuple(int(max(0, min(255, v))) for v in c)))
    for _, p, c in sorted(todo, key=lambda t: t[0]): d.polygon(p, fill=c)
    return img.resize((size, size), Image.LANCZOS), len(a.quads)

if __name__ == "__main__":
    from PIL import Image, ImageDraw
    import sigils
    helpers = ("needle", "petal", "fist")
    names = sys.argv[2:] or [n for n, f in list(globals().items()) if type(f) is type(hand) and f.__module__ == "__main__" and f.__code__.co_varnames[:f.__code__.co_argcount] in (("a",), ("a", "snow")) and n not in helpers]
    cols = 8; size = 230; out = Image.new("RGB", (cols * size, -(-len(names) // cols) * size)); d = ImageDraw.Draw(out)
    for i, n in enumerate(names): p, q = picture(n, size, color=sigils.LOOKS[n][1] if n in sigils.LOOKS else None); x, y = i % cols * size, i // cols * size; out.paste(p, (x, y)); d.text((x + 5, y + 4), f"{n} {q}", fill=(255, 255, 255))
    out.save(sys.argv[1])
