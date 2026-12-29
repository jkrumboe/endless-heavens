"""The workshop behind relics.py: materials, round and sharp shapes, the files the game reads, and smooth pictures of the same shapes.
A shape is a dict of parts. Units: weapons stand upright and are 16 long; armour is measured in pixels of the body, y up, front at -z, the right side at +x."""
import math, os, struct
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A
from mesh import Mesh, norm, cross, sub

METAL, TRIM, GRIP, CLOTH, GEM, RUNE, SWAY = range(7)      # the same order as in client/RelicMesh.java
CELL = 256; GRID = 4
CELLS = ("steel", "damask", "gold", "metal", "wood", "silk", "brocade", "leather", "lamellar", "scales", "jade", "glyph", "paint", "feather", "stone", "leaf")

def mul(c, f): return tuple(max(0, min(255, v * f)) for v in c)
def mix(a, b, t): return tuple(p + (q - p) * t for p, q in zip(a, b))

# --- Materials ---

def noise(rng, fx, fy, n=CELL):
    """Soft clouds: fx, fy spots across."""
    g = rng.random((fy, fx)); g = np.concatenate([g, g[:1]], 0); g = np.concatenate([g, g[:, :1]], 1)
    return np.asarray(Image.fromarray((g * 255).astype("uint8")).resize((n + n // max(1, fx), n + n // max(1, fy)), Image.BICUBIC).crop((0, 0, n, n)), float) / 255 * 2 - 1

def drawn(paint, blur=1.2, k=4, mode="L", back=0):
    img = Image.new(mode, (CELL * k, CELL * k), back); paint(ImageDraw.Draw(img), CELL * k); img = img.resize((CELL, CELL), Image.LANCZOS)
    return np.asarray(img.filter(ImageFilter.GaussianBlur(blur)) if blur else img, float) / 255

def curl(d, x, y, r, s, way, w):
    """A cloud curl, as engraved on old bronze."""
    pts = [(x + way * math.cos(a) * r * (1 - a / 9), y + math.sin(a) * r * (1 - a / 9)) for a in np.linspace(0, 7.6, 40)]; d.line(pts, fill=s, width=w, joint="curve")

def materials():
    rng = np.random.default_rng(81); y, x = np.mgrid[0:CELL, 0:CELL] / CELL; one = np.ones((CELL, CELL)); out = {}
    grey = lambda v: np.dstack([np.clip(v, 0, 1)] * 3 + [one])
    out["steel"] = grey(.88 + .035 * noise(rng, 64, 2) + .04 * noise(rng, 12, 3) + .02 * noise(rng, 128, 4))
    flow = noise(rng, 5, 9) * 1.6 + noise(rng, 9, 22) * .7; band = np.sin((x * 3 + flow * .55 + y * 3) * 2 * math.pi)
    out["damask"] = grey(.91 + .045 * np.tanh(band * 1.5) + .015 * noise(rng, 64, 3))
    def engraved(d, n):
        for i in range(4):
            for j in range(4): curl(d, (i + .5) * n / 4, (j + .5) * n / 4, n * .1, 255, 1 if (i + j) % 2 else -1, n // 90); d.line([(i * n / 4, (j + .97) * n / 4), ((i + 1) * n / 4, (j + .97) * n / 4)], fill=150, width=n // 160)
    e = drawn(engraved); out["gold"] = grey(.9 - .34 * e + .2 * np.roll(e, (2, 2), (0, 1)) + .04 * noise(rng, 8, 8))
    out["metal"] = grey(.88 + .06 * noise(rng, 14, 14) + .03 * noise(rng, 48, 48))
    out["wood"] = grey(.84 + .08 * noise(rng, 26, 2) + .07 * np.sin((x * 5 + noise(rng, 3, 3) * .8) * 2 * math.pi))
    weave = np.sin((x + y) * CELL * math.pi / 3) * np.sin((x - y) * CELL * math.pi / 3); fold = np.sin(x * 2 * math.pi * 3 + noise(rng, 3, 2) * 1.2)
    out["silk"] = grey(.87 + .025 * weave + .05 * fold)
    def motif(d, n):
        for i in range(4):
            for j in range(4):
                cx, cy = (i + (.5 if j % 2 else 0)) * n / 4 % n, (j + .5) * n / 4; curl(d, cx - n * .03, cy, n * .05, 255, 1, n // 100); curl(d, cx + n * .04, cy + n * .02, n * .04, 255, -1, n // 100); d.line([(cx - n * .08, cy + n * .065), (cx + n * .09, cy + n * .065)], fill=220, width=n // 110)
    out["brocade"] = grey(.8 + .02 * weave + .04 * fold + .24 * drawn(motif))
    out["leather"] = grey(.82 + .08 * noise(rng, 60, 60) + .06 * noise(rng, 12, 12))
    def plates(d, n):
        c, r = n / 6, n / 8
        for j in range(8):
            for i in range(6):
                a, b = i * c, j * r; d.rounded_rectangle((a + n * .006, b + n * .008, a + c - n * .006, b + r - n * .002), n * .03, fill=215); d.rounded_rectangle((a + n * .012, b + n * .012, a + c * .55, b + r - n * .02), n * .02, fill=250)
                for hx in (.3, .7): d.ellipse((a + c * hx - n * .009, b + r * .2, a + c * hx + n * .009, b + r * .2 + n * .018), fill=60)
    out["lamellar"] = grey(.3 + .66 * drawn(plates, .7) + .03 * noise(rng, 30, 30))
    def fish(d, n):
        r = n / 16
        for j in range(17, -2, -1):
            for i in range(-1, 9): cx, cy = (i + (.5 if j % 2 else 0)) * 2 * r, j * r; d.ellipse((cx - r, cy - r * .6, cx + r, cy + r * 1.5), fill=70); d.ellipse((cx - r * .9, cy - r * .6, cx + r * .9, cy + r * 1.36), fill=205); d.ellipse((cx - r * .6, cy - r * .3, cx + r * .45, cy + r * 1.0), fill=250)
    out["scales"] = grey(.26 + .72 * drawn(fish, .8))
    out["jade"] = grey(.86 + .1 * noise(rng, 5, 5) + .05 * noise(rng, 14, 14))
    def glyphs(d, n):     # four signs of our own, each in a quarter
        signs = ((((.5, .08), (.5, .92)), ((.2, .26), (.8, .26)), ((.3, .5), (.7, .5)), ((.12, .74), (.12, .92), (.88, .92), (.88, .74))),
            (((.12, .14), (.88, .14)), ((.5, .14), (.5, .56)), ((.2, .36), (.2, .6), (.8, .6), (.8, .36)), ((.5, .6), (.14, .92)), ((.5, .6), (.86, .92))),
            (((.5, .06), (.14, .4)), ((.5, .06), (.86, .4)), ((.28, .5), (.72, .5)), ((.5, .32), (.5, .92)), ((.2, .92), (.8, .92))),
            (((.18, .1), (.18, .62)), ((.18, .1), (.82, .1), (.82, .62)), ((.36, .36), (.64, .36)), ((.5, .36), (.5, .8)), ((.14, .8), (.5, .8), (.86, .94))))
        for i, sign in enumerate(signs):
            x, y = i % 2, i // 2; w = int(n * .046)
            for line in sign: p = [((x + .09 + .82 * u) * n / 2, (y + .09 + .82 * v) * n / 2) for u, v in line]; d.line(p, fill=255, width=w, joint="curve"); [d.ellipse((q[0] - w / 2, q[1] - w / 2, q[0] + w / 2, q[1] + w / 2), fill=255) for q in p]
    out["glyph"] = np.dstack([one, one, one, drawn(glyphs, .8)])
    # The painting on a fan: across is the angle, upwards is the distance from the hand
    def picture(d, n):
        for k, (c, base, tall) in enumerate((((196, 214, 216), .5, .2), ((150, 184, 194), .6, .22), ((96, 142, 160), .72, .2))):
            pts = [(0, n)] + [(i * n / 60, n * (base - tall * (.5 + .5 * math.sin(i * .37 + k * 2.1)) * (.6 + .4 * math.sin(i * .9 + k)))) for i in range(61)] + [(n, n)]; d.polygon(pts, fill=c)
            for q in range(9): yy = n * (base + .06 + q * .012); d.line([(0, yy), (n, yy)], fill=tuple(int(v + (244 - v) * q / 9) for v in c), width=n // 80)
        d.ellipse((n * .68, n * .1, n * .8, n * .22), fill=(222, 92, 76)); d.line([(0, n * .32), (n * .2, n * .24), (n * .36, n * .27)], fill=(84, 58, 48), width=n // 90)
        import random; r = random.Random(4)
        for _ in range(26):
            cx, cy = r.uniform(.02, .38) * n, r.uniform(.2, .34) * n
            for q in range(5): a = q * 1.257; d.ellipse((cx + math.cos(a) * n * .011 - n * .009, cy + math.sin(a) * n * .011 - n * .009, cx + math.cos(a) * n * .011 + n * .009, cy + math.sin(a) * n * .011 + n * .009), fill=(232, 120, 150))
    p = drawn(picture, .5, 4, "RGB", (246, 240, 224)); out["paint"] = np.dstack([p, one])
    barb = np.abs(x - .5) * 2; out["feather"] = grey(.9 - .1 * np.abs(np.sin((y * 30 + barb * 9) * math.pi)) - .22 * np.exp(-(barb * 16) ** 2) - .12 * barb ** 3)
    ridge = 1 - np.abs(noise(rng, 6, 6)); out["stone"] = grey(.62 + .16 * noise(rng, 9, 9) + .1 * noise(rng, 34, 34) + .16 * ridge ** 3)
    vein = np.abs(np.sin((y * 9 + barb * 2.4) * math.pi)); out["leaf"] = grey(.84 + .1 * vein - .2 * np.exp(-(barb * 14) ** 2) + .03 * noise(rng, 20, 20))
    return out

_atlas = None
def atlas():
    global _atlas
    if _atlas is None:
        m = materials(); a = np.zeros((CELL * GRID, CELL * GRID, 4))
        for i, n in enumerate(CELLS): r, c = divmod(i, GRID); a[r * CELL:(r + 1) * CELL, c * CELL:(c + 1) * CELL] = m[n]
        _atlas = a
    return _atlas

# --- Shapes ---

FAR = 0         # 1: everything gets a simple form for people who are far away. 2: only the outline, for a few dots on the screen
def rough(on):
    global FAR
    FAR = on
def sign_uv(i):
    """The quarter of the picture with this sign: left, top, right, bottom."""
    x, y = i % 2 / 2, i // 2 % 2 / 2; return x + .02, y + .02, x + .48, y + .48
def few(n, least=4): return max(3, n // 6) if FAR == 2 else max(least, n * 2 // 5) if FAR else n

class Shape(Mesh):
    """The name of a face is (cell, material)."""
    def put(self, cell, mat, color, mesh, rep=None):
        c = tuple(v / 255 for v in color); m = mesh.tint(*c)
        for _, pts in m.faces:
            if rep:
                q = [(p, (uv[0] * rep[0], uv[1] * rep[1]), n, k) for p, uv, n, k in pts]; lo = [math.floor(min(e[1][i] for e in q) + 1e-6) for i in (0, 1)]; pts = [(p, (min(1, uv[0] - lo[0]), min(1, uv[1] - lo[1])), n, k) for p, uv, n, k in q]
            self.faces.append(((cell, mat), pts))
        return self
    def lathe(self, cell, mat, color, profile, n=14, x=0, z=0, rep=None): return self.put(cell, mat, color, Mesh().lathe("t", profile, few(n, 5), x, z), rep)
    def ball(self, cell, mat, color, x, y, z, rx, ry=None, rz=None, n=12, rows=7): return self.put(cell, mat, color, Mesh().ball("t", x, y, z, rx, ry, rz, few(n, 5), few(rows, 3)))
    def loft(self, cell, mat, color, rings, smooth=True, closed=True, rep=None, caps=False): return self.put(cell, mat, color, Mesh().loft("t", rings, smooth=smooth, closed=closed, cap_top="t" if caps else None, cap_bottom="t" if caps else None), rep)
    def quad(self, cell, mat, color, pts, uv=((0, 0), (0, 1), (1, 1), (1, 0))): return self.put(cell, mat, color, Mesh().face("t", list(pts), list(uv)))
    def sweep(self, cell, mat, color, path, a, b=None, n=8, up=(0, 0, 1), closed=False, rep=None, smooth=True):
        """A bar along a path. a: half width in the plane, b: half thickness along up. Numbers, or functions of 0..1."""
        if FAR:
            if not callable(a) and a < (.5 if FAR == 2 else .24): return self
            path = path if len(path) <= 8 else [*path[:-1:3], path[-1]] if not closed else path[::len(path) // 8 or 1]; n = 4
            if FAR == 2: path = path if len(path) <= 4 else [path[0], path[len(path) // 3], path[len(path) * 2 // 3], path[-1]]; n = 3
        k = len(path); b = a if b is None else b; fa = a if callable(a) else lambda t: a; fb = b if callable(b) else lambda t: b; rings = []
        for i, p in enumerate(path):
            q, r = path[(i + 1) % k if closed else min(i + 1, k - 1)], path[(i - 1) % k if closed else max(i - 1, 0)]; d = norm(sub(q, r)); s = norm(cross(d, up)); w = norm(cross(s, d)); t = i / max(1, k - 1)
            rings.append([tuple(p[j] + fa(t) * math.cos(2 * math.pi * e / n) * s[j] - fb(t) * math.sin(2 * math.pi * e / n) * w[j] for j in range(3)) for e in range(n)])
        if closed: rings.append(rings[0])
        m = Mesh().loft("t", rings, smooth=smooth, cap_top=None if closed else "t", cap_bottom=None if closed else "t")
        # Make sure that everything looks outwards
        flips = 0
        for i, (_, pts) in enumerate(m.faces[:n]): c = [sum(e[0][j] for e in pts) / len(pts) - (path[0][j] + path[1][j]) / 2 for j in range(3)]; flips += sum(c[j] * pts[0][2][j] for j in range(3)) < 0
        if flips > n / 2: m.faces = [(t, [(p, uv, tuple(-v for v in nn), c) for p, uv, nn, c in reversed(pts)]) for t, pts in m.faces]
        return self.put(cell, mat, color, m, rep)
    def torus(self, cell, mat, color, x, y, z, R, r, rz=None, n=28, m=8, axis="z", start=0, end=360, taper=None):
        n = few(n, 8); full = end - start >= 360; k = n if full else n + 1; at = [math.radians(start + (end - start) * i / n) for i in range(k)]
        path = [(x + math.cos(t) * R, y + math.sin(t) * R, z) if axis == "z" else (x + math.cos(t) * R, y, z - math.sin(t) * R) if axis == "y" else (x, y + math.cos(t) * R, z + math.sin(t) * R) for t in at]
        up = {"z": (0, 0, 1), "y": (0, 1, 0), "x": (1, 0, 0)}[axis]; ra = r if not taper else (lambda t: max(.02, r * taper(t))); rb = (rz or r) if not taper else (lambda t: max(.02, (rz or r) * taper(t)))
        return self.sweep(cell, mat, color, path, ra, rb, m, up, full)
    def plate(self, cell, mat, color, left, right, z, thick, steps=12, bevel=.18, edge=None):
        """A flat piece between two outlines (functions of 0..1 giving x, y), with slanted edges. thick may be a function."""
        steps = few(steps, 2 if FAR == 2 else 5); th = thick if callable(thick) else lambda t: thick; rows = []
        for i in range(steps + 1):
            t = i / steps; (xa, ya), (xb, yb) = left(t), right(t); e = min(.49, bevel); q = th(t); rows.append([(xa, ya, z), (xa + (xb - xa) * e, ya + (yb - ya) * e, z + q), (xb - (xb - xa) * e, yb - (yb - ya) * e, z + q), (xb, yb, z), (xb - (xb - xa) * e, yb - (yb - ya) * e, z - q), (xa + (xb - xa) * e, ya + (yb - ya) * e, z - q)])
        for i in range(steps):
            for j in range(6):
                p = [rows[i][j], rows[i][(j + 1) % 6], rows[i + 1][(j + 1) % 6], rows[i + 1][j]]; p = p[::-1] if j < 99 else p; us = (0, .2, .8, 1, .8, .2, 0); u1, u2 = us[j], us[j + 1]; v1, v2 = 1 - i / steps, 1 - (i + 1) / steps
                n = norm(cross(sub(p[1], p[0]), sub(p[2], p[0]))) if p[0] != p[1] and p[1] != p[2] else norm(cross(sub(p[2], p[0]), sub(p[3], p[0]))); want = 1 if j in (0, 1, 2) else -1
                if n[2] * want < 0: n = tuple(-v for v in n); p = p[::-1]; uv = [(u1, v1), (u2, v1), (u2, v2), (u1, v2)]
                else: uv = [(u1, v2), (u2, v2), (u2, v1), (u1, v1)]
                self.put(cell, mat, mul(color, 1) if j in (1, 4) or edge is None else edge, _flat(p, uv, n))
        return self
    def add(self, other, f=None):
        self.faces += other.faces; return self
    def side(self):
        """The same on the other side of the body."""
        s = Shape(); s.faces = [(t, [((-p[0], p[1], p[2]), uv, (-n[0], n[1], n[2]), c) for p, uv, n, c in reversed(pts)]) for t, pts in self.faces]; return s
    def moved(self, x=0, y=0, z=0): return self.like(self.move(x, y, z))
    def turned(self, axis, deg): return self.like(self.turn(axis, deg))
    def scaled(self, x, y=None, z=None): return self.like(self.scale(x, y, z))
    def like(self, m): s = Shape(); s.faces = m.faces; return s

def _flat(p, uv, n): m = Mesh(); m.faces = [("t", [(q, w, n, (1, 1, 1)) for q, w in zip(p, uv)])]; return m

def curve(points):
    """A soft curve through (t, x, y)."""
    from bisect import bisect_right
    t = [p[0] for p in points]
    def at(u):
        i = max(0, min(len(t) - 2, bisect_right(t, u) - 1)); p = [points[max(0, i - 1)], points[i], points[i + 1], points[min(len(t) - 1, i + 2)]]; h = p[2][0] - p[1][0]; s = (u - p[1][0]) / h; out = []
        for k in (1, 2):
            m1 = (p[2][k] - p[0][k]) / max(1e-6, p[2][0] - p[0][0]) * h; m2 = (p[3][k] - p[1][k]) / max(1e-6, p[3][0] - p[1][0]) * h
            out.append((2 * s ** 3 - 3 * s * s + 1) * p[1][k] + (s ** 3 - 2 * s * s + s) * m1 + (-2 * s ** 3 + 3 * s * s) * p[2][k] + (s ** 3 - s * s) * m2)
        return tuple(out)
    return at

def box_ring(hx, hz, y, r=1.6, cx=0, cz=0, k=3, tilt=0):
    """A rounded rectangle around the body, counter-clockwise seen from above."""
    r = min(r, hx * .98, hz * .98); pts = []; k = 1 if FAR else k
    for q, (sx, sz) in enumerate(((1, -1), (-1, -1), (-1, 1), (1, 1))):
        for i in range(k + 1): a = math.radians(q * 90 + 90 * i / k); pts.append((cx + sx * (hx - r) + r * math.cos(a), y + tilt * (sz * hz) * 0, cz + sz * (hz - r) - r * math.sin(a)))
    return pts

# --- Files for the game ---

def uv_in(cell, uv):
    i = CELLS.index(cell); r, c = divmod(i, GRID); m = .012; return (c + m + min(1, max(0, uv[0])) * (1 - 2 * m)) / GRID, (r + m + min(1, max(0, uv[1])) * (1 - 2 * m)) / GRID

def fewer(shape, cell):
    """Points that lie close together become one. What has no surface left goes, and what looks the same is kept once."""
    at, key = {}, lambda p: tuple(round(v / cell) for v in p)
    for _, pts in shape.faces:
        for p, *_ in pts: at.setdefault(key(p), []).append(p)
    mean = {k: tuple(sum(p[i] for p in v) / len(v) for i in range(3)) for k, v in at.items()}; seen = {}; out = Shape()
    for t, pts in shape.faces:
        if t[1] in (RUNE, GEM): continue
        ks = [key(e[0]) for e in pts]
        if len(set(ks)) < 3: continue
        q = [mean[k] for k in ks]; size = sum(v * v for v in cross(sub(q[1], q[0]), sub(q[2], q[0]))) + sum(v * v for v in cross(sub(q[2], q[0]), sub(q[-1], q[0])))
        if size < 1e-4: continue
        n = [sum(e[2][i] for e in pts) for i in range(3)]; side = max(range(3), key=lambda i: abs(n[i])); name = (frozenset(ks), side, n[side] > 0)
        if name in seen: continue
        seen[name] = 1; out.faces.append((t, [(m, uv, nn, c) for m, (_, uv, nn, c) in zip(q, pts)]))
    return out

def write(name, parts, pivots=None):
    """pivots: where each part sits when the thing lies on the ground as a whole."""
    d = A + "relics/"; os.makedirs(d, exist_ok=True); out = [struct.pack(">b", len(parts))]; total = 0
    clamp = lambda v, m: int(max(-m, min(m, round(v))))
    if FAR == 2: parts = {k: fewer(s, 1.1 if pivots is None and len(parts) == 1 and k == 'blade' else 1.7) for k, s in parts.items()}
    for part, shape in parts.items():
        n = part.encode(); out.append(struct.pack(">b", len(n)) + n + struct.pack(">3f", *((pivots or {}).get(part, (0, 0, 0)))) + struct.pack(">i", len(shape.faces))); total += len(shape.faces)
        for (cell, mat), pts in sorted(shape.faces, key=lambda f: f[0][1]):
            out.append(struct.pack(">b", mat)); pts = pts if len(pts) == 4 else [*pts, pts[-1]]
            for p, uv, nn, c in pts:
                u, v = uv_in(cell, uv); out.append(struct.pack(">3h3b2h3B", *(clamp(q * 1000, 32767) for q in p), *(clamp(q * 127, 127) for q in nn), int(u * 32767), int(v * 32767), *(int(max(0, min(1, q)) * 255) for q in c)))
    open(d + name + ".mesh", "wb").write(b"".join(out)); return total

# --- Pictures ---

LIGHT = norm((-.45, .75, .62)); FILL = norm((.7, .1, .5)); HALF = norm((LIGHT[0], LIGHT[1], LIGHT[2] + 1))
TINT = {"flawed": {METAL: (.66, .59, .52), TRIM: (.58, .52, .46), GRIP: (.7, .68, .66), CLOTH: (.66, .64, .62), GEM: (.5, .5, .5), RUNE: (.3, .3, .3), SWAY: (.62, .6, .58)}, "common": {}, "fine": {METAL: (1.04, 1.09, 1.16), TRIM: (1.1, 1.08, 1.04)}, "heavenly": {METAL: (1.16, 1.12, 1.0), TRIM: (1.24, 1.12, .86), CLOTH: (1.1, 1.08, 1.02)}}
GLOW = {"fine": (120, 205, 255), "heavenly": (255, 206, 92)}

def matrix(turns):
    m = np.eye(3)
    for axis, deg in turns:
        c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg)); m = np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis]) @ m
    return m

def shoot(shapes, turns, size=128, over=4, levels=("common",), pad=.05):
    """Pictures from the front (+z looks at us), once per quality."""
    N = size * over; R = matrix(turns); tex = atlas(); P, U, NN, C, M = [], [], [], [], []
    for shape in shapes:
        for (cell, mat), pts in shape.faces:
            e = [(p, uv_in(cell, uv), n, c) for p, uv, n, c in pts]
            for a, b, c in ((0, 1, 2), (0, 2, 3)) if len(e) == 4 else ((0, 1, 2),): P.append([e[i][0] for i in (a, b, c)]); U.append([e[i][1] for i in (a, b, c)]); NN.append([e[i][2] for i in (a, b, c)]); C.append([e[i][3] for i in (a, b, c)]); M.append(mat)
    P = np.array(P) @ R.T; NN = np.array(NN) @ R.T; U = np.array(U); C = np.array(C); lo, hi = P.reshape(-1, 3).min(0), P.reshape(-1, 3).max(0); k = N * (1 - 2 * pad) / max(hi[0] - lo[0], hi[1] - lo[1]); mid = (lo + hi) / 2
    X = N / 2 + (P[..., 0] - mid[0]) * k; Y = N / 2 - (P[..., 1] - mid[1]) * k; Z = P[..., 2]
    depth = np.full((N, N), -1e9); nrm = np.zeros((N, N, 3)); alb = np.zeros((N, N, 3)); mats = np.full((N, N), -1); lit = np.zeros((N, N)); T = tex.shape[0]
    for i in np.argsort([m == RUNE for m in M], kind="stable"):
        x, y, z = X[i], Y[i], Z[i]; area = (x[1] - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (y[1] - y[0])
        if abs(area) < 1e-6: continue
        x0, x1, y0, y1 = max(0, int(x.min())), min(N - 1, int(x.max()) + 1), max(0, int(y.min())), min(N - 1, int(y.max()) + 1)
        if x1 < x0 or y1 < y0: continue
        gy, gx = np.mgrid[y0:y1 + 1, x0:x1 + 1] + .5; w1 = ((gx - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (gy - y[0])) / area; w2 = ((x[1] - x[0]) * (gy - y[0]) - (gx - x[0]) * (y[1] - y[0])) / area; w0 = 1 - w1 - w2
        inside = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
        if not inside.any(): continue
        zz = w0 * z[0] + w1 * z[1] + w2 * z[2]; box = (slice(y0, y1 + 1), slice(x0, x1 + 1)); ok = inside & (zz > depth[box] - (.02 if M[i] == RUNE else 0))
        if not ok.any(): continue
        W = np.stack([w0[ok], w1[ok], w2[ok]], 1); uv = W @ U[i]; t = tex[np.clip((uv[:, 1] * T).astype(int), 0, T - 1), np.clip((uv[:, 0] * T).astype(int), 0, T - 1)]; ys, xs = np.nonzero(ok); ys += y0; xs += x0
        if M[i] == RUNE: lit[ys, xs] = np.maximum(lit[ys, xs], t[:, 3]); alb[ys, xs] = alb[ys, xs] * (1 - t[:, 3:] * .85) + (W @ C[i]) * t[:, 3:] * .85; continue
        depth[ys, xs] = zz[ok]; n = W @ NN[i]; n[n[:, 2] < 0] *= -1; nrm[ys, xs] = n; alb[ys, xs] = t[:, :3] * (W @ C[i]); mats[ys, xs] = M[i]; lit[ys, xs] = 0
    solid = mats >= 0; nrm /= np.maximum(np.linalg.norm(nrm, axis=2, keepdims=True), 1e-6); d = np.clip(nrm @ np.array(LIGHT), 0, 1); f = np.clip(nrm @ np.array(FILL), 0, 1); s = np.clip(nrm @ np.array(HALF), 0, 1)
    # Edges between things lying in front of each other get a little darker
    dz = depth.copy(); dz[~solid] = lo[2]; blur = np.asarray(Image.fromarray(dz.astype("float32"), "F").resize((N // 8, N // 8), Image.BOX).resize((N, N), Image.BICUBIC)); hollow = np.clip((blur - dz) / max(1e-6, .06 * (hi[2] - lo[2]) + .02 * max(hi - lo)), 0, 1) * .35
    out = {}
    for level in levels:
        a = alb.copy(); shine = np.zeros((N, N))
        for m in range(7):
            q = mats == m; a[q] *= np.array(TINT[level].get(m, (1, 1, 1))); shine[q] = {METAL: .42, TRIM: .6, GEM: .9, GRIP: .12, CLOTH: .1, SWAY: .12}.get(m, 0) * (.35 if level == "flawed" else 1.15 if level == "heavenly" else 1)
        c = a * (.36 + .6 * d + .14 * f)[..., None] * (1 - hollow)[..., None] + (shine * (s ** 30 * .8 + s ** 6 * .1))[..., None]; g = mats == GEM; c[g] = c[g] * .7 + a[g] * .45; r = lit[..., None] * (.3 if level == "flawed" else .75); c = c * (1 - r) + a * 1.25 * r
        rgba = np.dstack([np.clip(c, 0, 1) * solid[..., None], solid.astype(float)]); img = Image.fromarray((rgba * 255).astype("uint8"), "RGBA"); small = np.stack([np.asarray(Image.fromarray(rgba[..., i].astype("float32"), "F").resize((size, size), Image.BOX)) for i in range(4)], -1)
        out[level] = finish(small, size, level)
    return out

def finish(px, size, level):
    """px: colours times alpha. A soft dark edge, and light around what is better than usual."""
    al = px[..., 3]; big = Image.fromarray((np.clip(al, 0, 1) * 255).astype("uint8")); edge = np.asarray(big.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(.7)), float) / 255
    base = np.zeros((size, size, 3)); ba = np.clip(edge * .95, 0, 1); base[:] = np.array((26, 20, 34)) / 255
    if level in GLOW:
        halo = np.asarray(big.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(size / 26)), float) / 255; halo = np.clip(halo * (1.25 if level == "heavenly" else .85), 0, .9); g = np.array(GLOW[level]) / 255
        na = ba + halo * (1 - ba); base = (base * ba[..., None] + g * (halo * (1 - ba))[..., None]) / np.maximum(na, 1e-6)[..., None]; ba = na
    a = al + ba * (1 - al); rgb = (px[..., :3] + base * (ba * (1 - al))[..., None]) / np.maximum(a, 1e-6)[..., None]
    if level == "heavenly": rgb = np.clip(rgb * 1.04, 0, 1)
    return Image.fromarray((np.dstack([np.clip(rgb, 0, 1), np.clip(a, 0, 1)]) * 255).astype("uint8"), "RGBA")
