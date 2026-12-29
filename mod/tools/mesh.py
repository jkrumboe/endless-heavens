"""Round and pointed shapes that cuboids cannot show, written as OBJ files for NeoForge's loader. All sizes in pixels, 16 to a block."""
import math, os
from common import A, write_json
M = "endlessheavens:"
B = M + "block/"

def norm(v): n = math.sqrt(sum(c * c for c in v)) or 1; return tuple(c / n for c in v)
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def sub(a, b): return tuple(p - q for p, q in zip(a, b))

class Mesh:
    """Faces are (texture, [(position, uv, normal, colour)]), counter-clockwise from outside."""
    def __init__(self): self.faces = []
    def face(self, t, points, uvs, normals=None, tint=(1, 1, 1)):
        n = norm(cross(sub(points[1], points[0]), sub(points[2], points[0]))) if len({*points[:3]}) == 3 else norm(cross(sub(points[2], points[0]), sub(points[-1], points[0])))
        self.faces.append((t, [(p, uv, (normals[i] if normals else n), tint) for i, (p, uv) in enumerate(zip(points, uvs))])); return self
    def add(self, other): self.faces += other.faces; return self
    def map(self, f, g=None):
        """Moves every point with f and turns every normal with g."""
        m = Mesh(); m.faces = [(t, [(f(p), uv, norm((g or (lambda n: n))(n)), c) for p, uv, n, c in pts]) for t, pts in self.faces]; return m
    def move(self, x=0, y=0, z=0): return self.map(lambda p: (p[0] + x, p[1] + y, p[2] + z))
    def scale(self, x, y=None, z=None):
        y, z = x if y is None else y, x if z is None else z; return self.map(lambda p: (p[0] * x, p[1] * y, p[2] * z), lambda n: (n[0] / x, n[1] / y, n[2] / z))
    def turn(self, axis, deg):
        c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
        f = {"x": lambda p: (p[0], p[1] * c - p[2] * s, p[1] * s + p[2] * c), "y": lambda p: (p[0] * c + p[2] * s, p[1], -p[0] * s + p[2] * c), "z": lambda p: (p[0] * c - p[1] * s, p[0] * s + p[1] * c, p[2])}[axis]
        return self.map(f, f)
    def tint(self, r, g=None, b=None):
        g, b = r if g is None else g, r if b is None else b; m = Mesh(); m.faces = [(t, [(p, uv, n, (c[0] * r, c[1] * g, c[2] * b)) for p, uv, n, c in pts]) for t, pts in self.faces]; return m

    def loft(self, t, rings, u=(0, 1), v=(0, 1), smooth=True, closed=True, cap_top=None, cap_bottom=None):
        """Joins rings of the same number of points. The rings go upwards and run counter-clockwise seen from above (x to -z)."""
        k = len(rings[0]); m = k if closed else k - 1; rows = len(rings)
        def nrm(i, j):
            a, b = rings[i][(j + 1) % k if closed else min(j + 1, k - 1)], rings[i][(j - 1) % k if closed else max(j - 1, 0)]; c, d = rings[min(i + 1, rows - 1)][j % k], rings[max(i - 1, 0)][j % k]
            return norm(cross(sub(a, b), sub(c, d)))
        for i in range(rows - 1):
            for j in range(m):
                q = [(i, j), (i, j + 1), (i + 1, j + 1), (i + 1, j)]; pts = [rings[a][b % k] for a, b in q]
                self.face(t, pts, [(u[0] + (u[1] - u[0]) * b / m, v[1] + (v[0] - v[1]) * a / (rows - 1)) for a, b in q], [nrm(a, b % k) for a, b in q] if smooth else None)
        for ring, tex, up in ((rings[-1], cap_top, True), (rings[0], cap_bottom, False)):
            if not tex: continue
            c = tuple(sum(p[i] for p in ring) / k for i in range(3)); r = max(max(abs(p[0] - c[0]), abs(p[2] - c[2])) for p in ring) or 1; w = lambda p: (.5 + .5 * (p[0] - c[0]) / r, .5 + .5 * (p[2] - c[2]) / r)
            for j in range(k):
                a, b = ring[j], ring[(j + 1) % k]; tri = (c, a, b) if up else (c, b, a); self.face(tex, tri, [w(p) for p in tri])
        return self
    def lathe(self, t, profile, n=16, x=0, z=0, wrap=1, **kw):
        """profile: (radius, y) from the bottom upwards."""
        return self.loft(t, [[(x + r * math.cos(2 * math.pi * j / n), y, z - r * math.sin(2 * math.pi * j / n)) for j in range(n)] for r, y in profile], u=(0, wrap), **kw)
    def ball(self, t, x, y, z, rx, ry=None, rz=None, n=10, rows=6, top=False, **kw):
        ry, rz = rx if ry is None else ry, rx if rz is None else rz; a0 = 0 if top else -90
        rings = [[(x + rx * math.cos(a) * math.cos(2 * math.pi * j / n), y + ry * math.sin(a), z - rz * math.cos(a) * math.sin(2 * math.pi * j / n)) for j in range(n)] for a in (math.radians(a0 + (90 - a0) * i / rows) * .9999 for i in range(rows + 1))]
        return self.loft(t, rings, **kw)
    def box(self, t, a, b, per=16, skip=()):
        """A cuboid. per: how many pixels of room one picture covers."""
        (x1, y1, z1), (x2, y2, z2) = a, b; T = (lambda f: t[f] if f in t else t["side"] if "side" in t else next(iter(t.values()))) if isinstance(t, dict) else (lambda f: t)
        P = {"up": ([(x1, y2, z1), (x1, y2, z2), (x2, y2, z2), (x2, y2, z1)], lambda p: (p[0], p[2])), "down": ([(x1, y1, z2), (x1, y1, z1), (x2, y1, z1), (x2, y1, z2)], lambda p: (p[0], p[2])),
             "north": ([(x2, y2, z1), (x2, y1, z1), (x1, y1, z1), (x1, y2, z1)], lambda p: (-p[0], -p[1])), "south": ([(x1, y2, z2), (x1, y1, z2), (x2, y1, z2), (x2, y2, z2)], lambda p: (p[0], -p[1])),
             "west": ([(x1, y2, z1), (x1, y1, z1), (x1, y1, z2), (x1, y2, z2)], lambda p: (p[2], -p[1])), "east": ([(x2, y2, z2), (x2, y1, z2), (x2, y1, z1), (x2, y2, z1)], lambda p: (-p[2], -p[1]))}
        for f, (pts, w) in P.items():
            if f in skip: continue
            uv = [w(p) for p in pts]
            if per: lo = [min(c[i] for c in uv) for i in (0, 1)]; hi = [max(c[i] for c in uv) for i in (0, 1)]; uv = [tuple(min(1, (c[i] - lo[i]) / max(per, hi[i] - lo[i])) for i in (0, 1)) for c in uv]
            else: lo = [min(c[i] for c in uv) for i in (0, 1)]; hi = [max(c[i] for c in uv) for i in (0, 1)]; uv = [tuple((c[i] - lo[i]) / ((hi[i] - lo[i]) or 1) for i in (0, 1)) for c in uv]
            self.face(T(f), pts, uv)
        return self
    def tube(self, t, a, b, r1, r2=None, n=6, bulge=0):
        """A round bar from a to b, for bones, ropes and masts."""
        r2 = r1 if r2 is None else r2; d = norm(sub(b, a)); s = norm(cross(d, (0, 1, 0) if abs(d[1]) < .9 else (1, 0, 0))); w = cross(s, d); rings = []
        for f, r in ((0, r1 + bulge), (.12, r1 + bulge), (.24, r1), (.76, r2), (.88, r2 + bulge), (1, r2 + bulge)) if bulge else ((0, r1), (1, r2)):
            c = tuple(p + (q - p) * f for p, q in zip(a, b)); rings.append([tuple(c[i] + r * (math.cos(2 * math.pi * j / n) * s[i] - math.sin(2 * math.pi * j / n) * w[i]) for i in range(3)) for j in range(n)])
        m = Mesh().loft(t, rings)
        flip = [pts for _, pts in m.faces[:1]][0]; mid = tuple((p + q) / 2 for p, q in zip(a, b)); c = tuple(sum(p[0][i] for p in flip) / 4 for i in range(3)); n0 = cross(sub(flip[1][0], flip[0][0]), sub(flip[2][0], flip[0][0]))
        if sum(n0[i] * (c[i] - (a[i] + (b[i] - a[i]) * .06)) for i in range(3)) < 0: m.faces = [(x, [(p, uv, tuple(-q for q in nn), cc) for p, uv, nn, cc in reversed(pts)]) for x, pts in m.faces]
        for ring, up in ((rings[-1], 1), (rings[0], -1)):
            c = tuple(sum(p[i] for p in ring) / n for i in range(3))
            for j in range(n):
                tri = (c, ring[j], ring[(j + 1) % n]); nn = cross(sub(tri[1], tri[0]), sub(tri[2], tri[0]))
                if sum(nn[i] * d[i] for i in range(3)) * up < 0: tri = (tri[0], tri[2], tri[1])
                m.face(t, tri, [(.5, .5), (.2, .2), (.8, .2)])
        return self.add(m)
    def crystal(self, t, x, y, z, r, h, n=6, tip=.32, lean=0, way=0, glow=1):
        """A six-sided crystal with a crooked point."""
        m = Mesh(); ring = lambda q, yy, off=0: [(q * math.cos(2 * math.pi * (j + .5) / n) + off, yy + (off and .0), -q * math.sin(2 * math.pi * (j + .5) / n)) for j in range(n)]
        m.loft(t, [ring(r * .82, 0), ring(r, h * (1 - tip))], u=(0, 1), v=(tip, 1), smooth=False); top = ring(r, h * (1 - tip)); p = (r * .18, h, r * .12)
        for j in range(n): m.face(t, (top[j], top[(j + 1) % n], p), [(j / n, tip), ((j + 1) / n, tip), ((j + .5) / n, 0)])
        m = m.tint(glow); m.faces = [(tt, [(p, uv, nn, tuple(v * (.66 + .5 * ((i * 5) % 7) / 7) for v in c)) for p, uv, nn, c in pts]) for i, (tt, pts) in enumerate(m.faces)]
        return self.add(m.turn("z", -lean).turn("y", way).move(x, y, z))

    def write(self, name, textures, shade=True, render="cutout", display=None, parent="minecraft:block/block", item=True, folder="block", glow=()):
        """shade: bakes light and shadow into the colours, as the game only knows six directions. glow: materials that shine by themselves."""
        out, V, T, N, C = [f"mtllib {name}.mtl"], {}, {}, {}, {}; body = []; last = None
        def ref(d, key, kind): 
            if key not in d: d[key] = len(d) + 1; out.append(kind + " " + " ".join(f"{q:g}" for q in key))
            return d[key]
        for t, pts in sorted(self.faces, key=lambda f: f[0]):
            if t != last: body.append("usemtl " + t); last = t
            row = []
            for p, uv, n, c in pts:
                s = 1
                if shade and t not in glow: a = [q * q for q in n]; s = .72 * a[0] + .84 * a[2] + (1.02 if n[1] > 0 else .55) * a[1]
                k = [round(min(1, max(0, q * s)), 3) for q in c]
                row.append("/".join(str(i) for i in (ref(V, tuple(round(q / 16, 5) for q in p), "v"), ref(T, tuple(round(min(1, max(0, q)), 4) for q in uv), "vt"), ref(N, tuple(round(q, 3) for q in n), "vn"), ref(C, (*k, 1), "vc"))))
            body.append("f " + " ".join(row))
        d = A + f"models/{folder}/"; os.makedirs(d, exist_ok=True)
        open(d + name + ".obj", "w", newline="\n").write("\n".join(out + body) + "\n")
        open(d + name + ".mtl", "w", newline="\n").write("\n".join(f"newmtl {t}\nmap_Kd #{t}" + ("\nKa 1 1 1" if t in glow else "") for t in sorted({t for t, _ in self.faces})) + "\n")
        tex = {k: (v if ":" in v else B + v) for k, v in textures.items()}
        m = {"parent": parent, "loader": "neoforge:obj", "model": f"{M}models/{folder}/{name}.obj", "shade_quads": False, "automatic_culling": False, "render_type": "minecraft:" + render, "textures": {"particle": next(iter(tex.values())), **tex}}
        write_json(A + f"models/{folder}/{name}.json", m)
        if item and folder == "block":
            pts = [p for _, f in self.faces for p, *_ in f]; lo, hi = [min(p[i] for p in pts) for i in range(3)], [max(p[i] for p in pts) for i in range(3)]
            size = max(hi[1] - lo[1], (hi[0] - lo[0] + hi[2] - lo[2]) * .72, 14); s = .625 * 17 / size
            write_json(A + f"models/item/{name}.json", {"parent": B + name, "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, round((8 - (lo[1] + hi[1]) / 2) * s * .87, 2), 0], "scale": [round(s, 3)] * 3}}})
        return self
