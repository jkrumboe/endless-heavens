"""Round things: ingots, crystals, chests, bells, boats, bones, traps and the boards of the games. Run by furniture.py."""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, D, write_json
from deco import tex, mul, mix, el, box, model, states, item, named, turned, drops, B, M, AXE, PICK, GOLD, RED
from mesh import Mesh
import workshop as W

T, I = A + "textures/block/", A + "textures/item/"
def save(img, name, d=T): img.convert("RGBA").save(d + name + ".png")
def paint(size, f, k=4):
    """Draws four times as large and shrinks it: f(draw, scale)."""
    w, h = size if isinstance(size, tuple) else (size, size); img = Image.new("RGBA", (w * k, h * k)); f(ImageDraw.Draw(img), k); return img.resize((w, h), Image.LANCZOS)
def ground(n, a, b, seed, cell=10, stretch=1):
    v = W.noise(n, n, cell, seed); v = np.repeat(v[:, ::1], 1, 1) if stretch == 1 else np.array(Image.fromarray((v * 255).astype("uint8")).resize((n, n * stretch)).crop((0, 0, n, n))) / 255
    return W.picture(W.ramp(v, a, b)).convert("RGBA")

# --- Spirit stones -----------------------------------------------------------------------------
# dark, middle, light, spark, and how the item is cut
GRADES = {"spirit_stone": ((18, 84, 112), (52, 170, 190), (160, 240, 240), (235, 255, 255)), "middle_spirit_stone": ((14, 92, 60), (56, 186, 116), (176, 246, 190), (240, 255, 236)),
          "high_spirit_stone": ((72, 30, 130), (150, 90, 220), (222, 180, 255), (255, 240, 255)), "supreme_spirit_stone": ((150, 82, 20), (240, 176, 62), (255, 236, 160), (255, 255, 240))}
GRADE_NAMES = {"middle_spirit_stone": ("Middle Spirit Stone", "Mittlerer Geiststein"), "high_spirit_stone": ("High Spirit Stone", "Hoher Geiststein"), "supreme_spirit_stone": ("Supreme Spirit Stone", "Höchster Geiststein")}

def crystal_texture(name, c, seed):
    """Six facets side by side, brighter to the tip, with veins and a shine."""
    n = 64; y, x = np.mgrid[0:n, 0:n]; v = W.noise(n, n, 14, seed); f = (x * 6 // n); u = (x * 6 / n) % 1
    t = np.clip(.62 - .5 * y / n + .16 * ((f * 5) % 6) / 5 + .3 * (v - .5) + .22 * np.exp(-((u - .32 - .1 * y / n) / .07) ** 2) + .3 * np.exp(-(u / .035) ** 2), 0, 1)
    save(W.picture(W.ramp(t, *c)), name)

def gem(cut, c):
    """The picture of one stone: 0 raw shard, 1 two crystals, 2 a cut gem, 3 a gem that shines."""
    dark, mid, light, spark = c; n = 32
    def shard(d, k, pts, inner, col=(dark, mid, light)):
        P = [(x * k, y * k) for x, y in pts]; q = (inner[0] * k, inner[1] * k); m = len(P)
        for i in range(m):
            a, b = P[i], P[(i + 1) % m]; ax, ay = (a[0] + b[0]) / 2 - q[0], (a[1] + b[1]) / 2 - q[1]; l = math.hypot(ax, ay) or 1; s = (-.55 * ax / l - .83 * ay / l + 1) / 2
            d.polygon((a, b, q), fill=tuple(int(v) for v in (mix(col[0], col[1], s * 2) if s < .5 else mix(col[1], col[2], s * 2 - 1))) + (255,))
        d.line(P + [P[0]], fill=tuple(int(v * .55) for v in dark) + (255,), width=k); [d.line((p, q), fill=tuple(int(v) for v in mix(mid, spark, .38)) + (255,), width=max(1, k // 3)) for p in P]
    def f(d, k):
        if cut == 3:
            for i in range(12): a = i * math.pi / 6; r = 15.5 if i % 2 == 0 else 11; d.polygon([((16 + math.cos(a + s) * q) * k, (16 + math.sin(a + s) * q) * k) for s, q in ((-.12, 6), (0, r), (.12, 6))], fill=(*light, 255))
        if cut == 0: shard(d, k, ((14, 2), (21, 8), (22, 20), (18, 29), (10, 28), (7, 17), (9, 7)), (13, 13)); shard(d, k, ((23, 15), (27, 20), (26, 28), (20, 29), (20, 20)), (23, 21))
        elif cut == 1: shard(d, k, ((19, 1), (25, 6), (25, 24), (20, 30), (14, 25), (13, 7)), (18, 9)); shard(d, k, ((8, 11), (13, 15), (14, 26), (9, 30), (4, 25), (4, 15)), (8, 17))
        else:
            r = 14 if cut == 2 else 12.5; o = [(16 + r * math.sin(i * math.pi / 4) * (.92 if i % 2 else 1), 16 - r * math.cos(i * math.pi / 4) * (.92 if i % 2 else 1)) for i in range(8)]; q = [(16 + (x - 16) * .55, 16 + (y - 16) * .55) for x, y in o]
            shard(d, k, o, (16, 16)); shard(d, k, q, (14.6, 13.4), (mid, light, spark))
        x, y = ((12, 9), (17, 8), (12, 11), (12.4, 12))[cut]
        for dx, dy in ((3.4, 0), (0, 3.4)): d.polygon([((x - dx) * k, (y - dy) * k), ((x + dy * .16) * k, (y + dx * .16) * k), ((x + dx) * k, (y + dy) * k), ((x - dy * .16) * k, (y - dx * .16) * k)], fill=(255, 255, 255, 255))
    img = np.array(paint(n, f, 8)); img[..., 3] = np.where(img[..., 3] > 118, 255, 0); return Image.fromarray(img, "RGBA")      # half-transparent edges look like glass in the hand

def ore(name, host, c, seed, crystal, squat=1.0):
    """The rock around it stays as it is. Cracks run through it, and out of them grow crystals that can be seen from the side. host: the game's own pictures for the sides and the ends.
    Crystals on a covered side are left out by client/OreModel.java."""
    n, k = 32, 8; r = random.Random(seed); img = Image.new("RGBA", (n * k, n * k)); d = ImageDraw.Draw(img); dark, mid, light, spark = c; I = lambda v: tuple(int(q) for q in v) + (255,)
    pockets = ((10.5, 19.5, 6.6), (22.5, 9.5, 5.2), (25, 24.5, 3.4), (6, 6.5, 2.8))
    def crack(x, y, a, l, w):
        while l > 0 and w > .3:
            q = min(l, r.uniform(1.6, 2.8)); u, v = x + math.cos(a) * q, y + math.sin(a) * q; d.line((x * k, y * k, u * k, v * k), fill=(26, 24, 32, 255), width=int((w + 1.1) * k)); lines.append((x, y, u, v, w))
            if r.random() < .3: crack(u, v, a + r.choice((-1, 1)) * r.uniform(.6, 1.1), l * .45, w * .7)
            x, y, l, w, a = u, v, l - q, w * .86, a + r.uniform(-.5, .5)
    lines = []
    for (x, y, s), (u, v, _) in ((pockets[0], pockets[1]), (pockets[1], pockets[2]), (pockets[0], pockets[2]), (pockets[3], pockets[0])): crack(x, y, math.atan2(v - y, u - x), math.hypot(u - x, v - y), 1.0)
    for x, y, s in pockets[:2]: [crack(x, y, r.uniform(0, 6.3), s + 4.5, .9) for _ in range(3)]
    for x, y, u, v, w in lines: d.line((x * k, y * k, u * k, v * k), fill=I(mix(dark, mid, .75)), width=int(w * k))
    for x, y, s in pockets:                                        # a hollow, broken open, full of small facets
        m = 9; P = [(x + s * r.uniform(.78, 1.06) * math.cos(i * 2 * math.pi / m), y + s * r.uniform(.72, .98) * math.sin(i * 2 * math.pi / m)) for i in range(m)]; big = lambda q, t=1.0: [((x + (a - x) * t) * k, (y + (b - y) * t) * k) for a, b in q]
        d.polygon(big(P, 1.14), fill=(24, 22, 30, 255)); d.polygon(big(P), fill=I(mix(dark, (10, 10, 20), .35))); q = [(x + s * .5 * math.cos(i * 1.4 + .4) * r.uniform(.6, 1), y + s * .45 * math.sin(i * 1.4 + .4)) for i in range(5)]
        for i in range(m):
            a, b = P[i], P[(i + 1) % m]; z = q[i % 5]; d.polygon(big((a, b, z), .92), fill=I(mix(dark, mid, .25 + .7 * r.random()))); t = ((a[0] + b[0]) / 2 * .6 + z[0] * .4, (a[1] + b[1]) / 2 * .6 + z[1] * .4); d.polygon(big((a, t, z), .86), fill=I(mix(mid, light, r.random() * .9)))
        for _ in range(int(s)): a, b = r.uniform(0, 6.3), r.uniform(0, .6) * s; u, v = x + b * math.cos(a), y + b * math.sin(a); d.rectangle((u * k, v * k, (u + .8) * k, (v + .8) * k), fill=I(spark))
    a = np.array(img.resize((n, n), Image.LANCZOS)); a[..., 3] = np.where(a[..., 3] > 120, 255, 0); save(Image.fromarray(a, "RGBA"), name)
    crystal_texture(crystal, c, seed) if crystal not in ("crystal_0", "crystal_2") else None
    m = Mesh()
    for f, (axis, deg) in enumerate((("x", 0), ("x", 180), ("x", 90), ("x", -90), ("z", 90), ("z", -90))):
        g = Mesh().face("o", [(-8, 8.03, -8), (-8, 8.03, 8), (8, 8.03, 8), (8, 8.03, -8)], [(0, 0), (0, 1), (1, 1), (1, 0)]); q = random.Random(seed * 7 + f)
        for (x, y, s), count in zip(pockets, (4, 3, 1)):
            for i in range(count):
                far = 0 if i == 0 else .5; w = q.uniform(0, 360) if i == 0 else i * 360 / (count - 1) + q.uniform(-25, 25); b = math.radians(w); h = s * (.62 if i == 0 else .42) * q.uniform(.85, 1.1) * squat
                g.crystal("c", x / 2 - 8 + s / 2 * far * math.cos(b), 7.5, y / 2 - 8 - s / 2 * far * math.sin(b), s * (.17 if i == 0 else .125) / squat ** .7, h + .6, 5 if squat == 1 else 4, .38, q.uniform(4, 14) if i == 0 else q.uniform(24, 38), w, 1.1)
        m.add(g.turn(axis, deg))
    m.move(8, 8, 8).write(name + "_crystals", {"o": name, "c": crystal}, item=False, glow=("c",))
    side, end = host; write_json(A + f"models/block/{name}_rock.json", {"parent": "minecraft:block/cube_column", "render_type": "minecraft:solid", "textures": {"side": "minecraft:block/" + side, "end": "minecraft:block/" + end}})
    write_json(A + f"models/block/{name}.json", {"parent": "minecraft:block/block", "loader": "neoforge:composite", "textures": {"particle": "minecraft:block/" + side}, "children": {"rock": {"parent": B + name + "_rock"}, "crystals": {"parent": B + name + "_crystals"}}})
    turns = [{"y": y} for y in (0, 90, 180, 270)] + ([{"x": 90, "y": y} for y in (0, 90, 180, 270)] if side == end else [])
    states(name, {"": [{"model": B + name, **{q: v for q, v in t.items() if v}} for t in turns]}); item(name)

def stones():
    for i, (n, c) in enumerate(GRADES.items()): crystal_texture(f"crystal_{i}", c, 21 + i); save(gem(i, c), n, I); write_json(A + f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + n}})
    stone, deep = ("stone", "stone"), ("deepslate", "deepslate_top"); ore("spirit_stone_ore", stone, GRADES["spirit_stone"], 5, "crystal_0"); ore("deepslate_spirit_stone_ore", deep, GRADES["spirit_stone"], 6, "crystal_0"); ore("radiant_spirit_stone_ore", stone, GRADES["high_spirit_stone"], 7, "crystal_2")
    save(ground(32, (58, 56, 66), (124, 120, 130), 9, 6), "crystal_rock")
    def cluster(name, en, de, t, s, second=None):
        m = Mesh(); r = random.Random(s); base = []
        for i in range(4):                                     # a low, broken rock
            q = (7.4, 7.6, 5.4, 2.4)[i]; base.append([(8 + q * math.cos(2 * math.pi * j / 9) * r.uniform(.86, 1.04), (0, 1.3, 2.6, 3.3)[i], 8 - q * math.sin(2 * math.pi * j / 9) * r.uniform(.86, 1.04)) for j in range(9)])
        m.loft("r", base, smooth=False, cap_top="r")
        for i, (x, z, rad, h, lean, way) in enumerate(((8, 8, 2.3, 15.5, 4, 40), (5.2, 7, 1.7, 10.5, 20, 170), (10.8, 6.2, 1.6, 11.5, 18, 40), (9.6, 10.8, 1.5, 9.5, 22, 300), (6, 10.6, 1.4, 8, 26, 230), (12.6, 9.6, 1.1, 6.6, 34, 350), (3.4, 9.6, 1, 5.6, 38, 190), (8, 4, 1.1, 6.8, 30, 90), (11.6, 12, .9, 4.6, 38, 310), (4.4, 4.6, .9, 4.8, 36, 130))):
            m.crystal("d" if second and i in (2, 4, 7) else "c", x, 1.8, z, rad, h, lean=lean, way=way, glow=1.12)
        m.write(name, {"c": t, "r": "crystal_rock", **({"d": second} if second else {})}); turned(name)
        if en: named(name, en, de, PICK)
    cluster("spirit_stone_heap", "Spirit Crystal Cluster", "Geistkristallgruppe", "crystal_0", 3); cluster("radiant_spirit_stone_heap", "Radiant Crystal Cluster", "Strahlende Kristallgruppe", "crystal_2", 4, "crystal_3")

# --- Gold --------------------------------------------------------------------------------------
def gold_textures():
    v = W.noise(32, 32, 16, 4); y = np.mgrid[0:32, 0:32][0] / 32; save(W.picture(W.ramp(np.clip(.72 - .35 * y + .25 * (v - .5), 0, 1), (120, 66, 14), (206, 140, 34), (250, 206, 92), (255, 244, 190))), "ingot_gold")
    def coin(d, k):
        d.ellipse((1 * k, 1 * k, 31 * k, 31 * k), fill=(168, 104, 28, 255)); d.ellipse((2 * k, 2 * k, 30 * k, 30 * k), fill=(240, 190, 84, 255)); d.ellipse((4 * k, 4 * k, 28 * k, 28 * k), fill=(206, 148, 48, 255)); d.rectangle((10 * k, 10 * k, 22 * k, 22 * k), fill=(246, 204, 106, 255)); d.rectangle((12 * k, 12 * k, 20 * k, 20 * k), fill=(0, 0, 0, 0))
        for a, b in (((14, 6), (18, 6)), ((16, 5), (16, 9)), ((14, 25), (18, 25)), ((15, 23), (15, 27)), ((17, 23), (17, 27)), ((6, 14), (9, 14)), ((6, 17), (9, 17)), ((7, 13), (7, 19)), ((23, 16), (27, 16)), ((25, 13), (25, 19))): d.line((a[0] * k, a[1] * k, b[0] * k, b[1] * k), fill=(250, 222, 140, 255), width=k)
    save(paint(32, coin), "old_coin")

def ingot(s=1.0):
    """The old boat-shaped ingot: high ends, and a round belly in the middle."""
    m, n = Mesh(), 14; ring = lambda a, b, y, up=0: [(a * math.cos(2 * math.pi * j / n), y + up * abs(math.cos(2 * math.pi * j / n)) ** 3, -b * math.sin(2 * math.pi * j / n)) for j in range(n)]
    m.loft("g", [ring(2.0, 1.25, 0), ring(3.0, 1.7, .9, .3), ring(3.9, 2.0, 1.7, 1.3), ring(3.6, 1.7, 1.75, 1.3), ring(2.2, 1.4, 1.35, .1)], cap_bottom="g"); m.ball("g", 0, 1.1, 0, 2.3, 1.6, 1.5, n=10, rows=3, top=True); return m.scale(s)
def coin(x, y, z, r=1.7, lean=0, way=0):
    m = Mesh(); n = 10; ring = lambda h: [(r * math.cos(2 * math.pi * j / n), h, -r * math.sin(2 * math.pi * j / n)) for j in range(n)]
    m.loft("g", [ring(0), ring(.35)]); q = r
    m.face("c", [(-q, .36, -q), (-q, .36, q), (q, .36, q), (q, .36, -q)], [(0, 0), (0, 1), (1, 1), (1, 0)]); return m.turn("z", lean).turn("y", way).move(x, y, z)

def gold():
    gold_textures(); m = Mesh(); r = random.Random(12)
    m.box("w", (.6, 0, 1.2), (15.4, 1, 14.8)); [m.box("w", a, b) for a, b in (((.4, .6, 1), (15.6, 1.9, 1.8)), ((.4, .6, 14.2), (15.6, 1.9, 15)), ((.4, .6, 1.8), (1.2, 1.9, 14.2)), ((14.8, .6, 1.8), (15.6, 1.9, 14.2)))]
    for x, z, w in ((4.6, 4.2, 6), (11.4, 4, -8), (4.8, 8, -4), (11.2, 7.8, 5), (4.6, 11.8, 8), (11.4, 11.7, -5)): m.add(ingot(.82).turn("y", w).tint(r.uniform(.9, 1.05)).move(x, 1, z))
    for x, z, w in ((7.4, 5.6, 84), (8.6, 9.8, 96), (5.6, 9.4, 20)): m.add(ingot(.82).turn("y", w).tint(r.uniform(.94, 1.06)).move(x, 3.1, z))
    m.add(ingot(.86).turn("y", 12).move(8.2, 5.2, 7.6))
    for x, z, y, l, w in ((8, 2.6, 1, 6, 0), (8.4, 13.2, 1, 4, 70), (13, 13.4, 1, 0, 20), (2.8, 2.7, 1, 0, 80), (8, 13.6, 1.6, 12, 160), (13.4, 9.8, 1.2, 28, 10), (2.7, 9.9, 1.4, -26, 40), (12.4, 5.9, 3.4, 14, 60), (10.9, 11.9, 3.5, 10, 200)): m.add(coin(x, y, z, 1.5, l, w).tint(r.uniform(.9, 1.06)))
    for i, y in enumerate((1.0, 1.36, 1.72, 2.08, 2.44)): m.add(coin(13.2 + r.uniform(-.15, .15), y, 2.9 + r.uniform(-.15, .15), 1.3, 0, i * 37))
    m.write("treasure_heap", {"g": "ingot_gold", "c": "old_coin", "w": "carved_red"}); turned("treasure_heap"); named("treasure_heap", "Tray of Gold Ingots", "Tablett mit Goldbarren", PICK)

# --- Chests ------------------------------------------------------------------------------------
CHESTS = {"lacquer": ("Lacquer Chest", "Lacktruhe"), "iron": ("Iron-Bound Chest", "Eisenbeschlagene Truhe"), "bronze": ("Burial Coffer", "Grabtruhe"), "jade": ("Jade Casket", "Jadeschatulle")}
def cloud(d, x, y, s, k, c, w=1.0):
    """A curled cloud, as painted on lacquer."""
    for cx, cy, r, a, b in ((x, y, s, 150, 400), (x - s * 1.3, y + s * .5, s * .7, 90, 330), (x + s * 1.3, y + s * .5, s * .7, 210, 450)): d.arc([(cx - r) * k, (cy - r) * k, (cx + r) * k, (cy + r) * k], a, b, fill=c, width=int(w * k)); d.arc([(cx - r * .45) * k, (cy - r * .45) * k, (cx + r * .45) * k, (cy + r * .45) * k], a, b - 60, fill=c, width=int(w * k))
    d.line([((x - s * 2) * k, (y + s * 1.2) * k), ((x + s * 2) * k, (y + s * 1.2) * k)], fill=c, width=int(w * k))

def chest_textures():
    G, G2 = (232, 184, 92, 255), (140, 92, 34, 255)
    def frame(d, k, c, w=3):
        for i, col in ((0, G2), (1, c)): d.rectangle((i * k, i * k, (63 - i) * k + k - 1, (63 - i) * k + k - 1), outline=col, width=w * k)
    def over(base, f): img = base.resize((256, 256), Image.BICUBIC); f(ImageDraw.Draw(img), 4); return img.resize((64, 64), Image.LANCZOS)
    red, wood, stone, jade = ground(64, (104, 14, 18), (176, 32, 30), 31, 24), ground(64, (48, 30, 22), (112, 74, 46), 32, 10), ground(64, (70, 72, 70), (128, 128, 120), 33, 9), ground(64, (62, 142, 108), (190, 232, 200), 34, 22)
    def corners(d, k, c, s=12):
        for sx in (0, 1):
            for sy in (0, 1): X = lambda v: (63 - v if sx else v) * k; Y = lambda v: (63 - v if sy else v) * k; d.polygon([(X(0), Y(0)), (X(s), Y(0)), (X(s * .75), Y(s * .35)), (X(s * .35), Y(s * .75)), (X(0), Y(s))], fill=c); d.ellipse([X(3) - k, Y(3) - k, X(3) + k, Y(3) + k], fill=G2)
    def lac(front):
        def f(d, k):
            frame(d, k, G, 2); d.rectangle((6 * k, 6 * k, 58 * k, 58 * k), outline=G2, width=k); corners(d, k, G)
            if front: cloud(d, 15, 34, 4.4, k, G); cloud(d, 49, 34, 4.4, k, G); cloud(d, 18, 48, 3, k, G, .8); cloud(d, 46, 48, 3, k, G, .8); cloud(d, 18, 18, 3, k, G, .8); cloud(d, 46, 18, 3, k, G, .8)
            else: cloud(d, 32, 28, 7, k, G); cloud(d, 18, 46, 3.4, k, G, .8); cloud(d, 46, 46, 3.4, k, G, .8); cloud(d, 18, 14, 3, k, G, .8); cloud(d, 46, 14, 3, k, G, .8)
        return f
    save(over(red, lac(True)), "chest_lacquer_front"); save(over(red, lac(False)), "chest_lacquer_side")
    IR, IR2 = (92, 96, 106, 255), (44, 46, 54, 255)
    def iron(front):
        def f(d, k):
            for y in (16, 32, 48): d.line((0, y * k, 64 * k, y * k), fill=(30, 18, 14, 255), width=k)
            for x in (8, 32, 56): d.rectangle(((x - 4) * k, 0, (x + 4) * k, 64 * k), fill=IR, outline=IR2, width=k // 2); [d.ellipse(((x - 1.4) * k, (y - 1.4) * k, (x + 1.4) * k, (y + 1.4) * k), fill=(168, 172, 182, 255), outline=IR2) for y in range(6, 64, 13)]
            for y in (3, 61): d.rectangle((0, (y - 3) * k, 64 * k, (y + 3) * k), fill=IR, outline=IR2, width=k // 2)
        return f
    save(over(wood, iron(True)), "chest_iron_front"); save(over(wood, iron(False)), "chest_iron_side")
    def tomb(front):
        def f(d, k):
            br = (122, 150, 124, 255); d.rectangle((2 * k, 2 * k, 62 * k, 62 * k), outline=(52, 54, 52, 255), width=2 * k); d.rectangle((5 * k, 5 * k, 59 * k, 59 * k), outline=br, width=k)
            for x in range(8, 56, 12): W.meander(d, x * k, 8 * k, 7 * k, br, k); W.meander(d, x * k, 48 * k, 7 * k, br, k)
            if front:                                        # the glutton mask
                for s in (-1, 1): p = lambda x, y: ((32 + s * x) * k, (y + 14) * k); d.line([p(0, 6), p(3, 10), p(3, 24)], fill=br, width=2 * k); d.line([p(5, 9), p(12, 6), p(20, 8), p(24, 3)], fill=br, width=2 * k); d.line([p(6, 26), p(12, 28), p(20, 26), p(23, 20)], fill=br, width=2 * k); d.ellipse((*(p(9, 12) if s > 0 else p(17, 12)), *(p(17, 20) if s > 0 else p(9, 20))), fill=(28, 34, 32, 255), outline=br, width=k); d.ellipse((*(p(11.4, 14.4) if s > 0 else p(14.6, 14.4)), *(p(14.6, 17.6) if s > 0 else p(11.4, 17.6))), fill=(150, 236, 190, 255))
            else: d.ellipse((20 * k, 20 * k, 44 * k, 44 * k), outline=br, width=2 * k); d.rectangle((28 * k, 28 * k, 36 * k, 36 * k), outline=br, width=k)
        return f
    save(over(stone, tomb(True)), "chest_bronze_front"); save(over(stone, tomb(False)), "chest_bronze_side")
    def jad(front):
        def f(d, k):
            frame(d, k, G, 2)
            for i in range(8): a = i * math.pi / 4; c = (32 + 13 * math.cos(a), 32 + 13 * math.sin(a)); d.ellipse(((c[0] - 6) * k, (c[1] - 6) * k, (c[0] + 6) * k, (c[1] + 6) * k), outline=G, width=k)
            d.ellipse((26 * k, 26 * k, 38 * k, 38 * k), fill=G, outline=G2, width=k); [cloud(d, x, y, 3, k, G, .8) for x in (11, 53) for y in (11, 51)]
        return f
    save(over(jade, jad(True)), "chest_jade_front"); save(over(jade, jad(False)), "chest_jade_side")
    save(ground(16, (40, 22, 16), (74, 44, 30), 35, 6), "chest_inside"); save(ground(16, (170, 112, 40), (246, 206, 118), 36, 5), "brass"); save(ground(16, (54, 56, 64), (120, 124, 134), 37, 5), "chest_iron"); save(ground(32, (96, 98, 96), (150, 150, 142), 38, 7), "tomb_stone")

def chests():
    chest_textures()
    for k, (en, de) in CHESTS.items():
        s, f, g = f"chest_{k}_side", f"chest_{k}_front", {"lacquer": "brass", "iron": "chest_iron", "bronze": "tomb_stone", "jade": "brass"}[k]; t = {"s": s, "f": f, "g": g, "i": "chest_inside"}; faces = {"north": "f", "side": "s"}
        # looks north, like the pictures; the lid turns around its back edge at z = 15, y = 9
        b, l = Mesh(), Mesh(); lo = 1.4 if k != "bronze" else .8
        b.box(faces, (1, lo, 1), (15, 9, 15), 0, skip=("up",)); b.box("i", (1.8, 8.4, 1.8), (14.2, 8.5, 14.2)); [b.box("g", p, q) for p, q in (((1, 8.2, 1), (15, 9, 1.8)), ((1, 8.2, 14.2), (15, 9, 15)), ((1, 8.2, 1.8), (1.8, 9, 14.2)), ((14.2, 8.2, 1.8), (15, 9, 14.2)))]
        if k == "bronze": b.box("g", (.2, 0, .2), (15.8, 1.2, 15.8))
        elif k == "iron": [b.box("g", (x, 0, z), (x + 2.4, 2, z + 2.4)) for x in (.6, 13) for z in (.6, 13)]
        else: [b.box("g", (x, 0, z), (x + 2.6, 1.8, z + 2.6)) for x in (.6, 12.8) for z in (.6, 12.8)]; [b.box("g", (x, lo, z), (x + .9, 8.2, z + .9)) for x in (.8, 14.3) for z in (.8, 14.3)]
        if k in ("lacquer", "jade"):                        # a lid with an arch, or one like a small roof
            arch = [(0, 0), (0, 2.0), (1.6, 3.9), (4.4, 4.9), (7, 5.2), (9.6, 4.9), (12.4, 3.9), (14, 2.0), (14, 0)] if k == "lacquer" else [(0, 0), (0, 1.8), (3.2, 4.6), (10.8, 4.6), (14, 1.8), (14, 0)]
            P = [(z + 1, y + 9) for z, y in arch]; L = 0; total = sum(math.dist(p, q) for p, q in zip(P, P[1:]))
            for (z1, y1), (z2, y2) in zip(P, P[1:]): q = math.dist((z1, y1), (z2, y2)); l.face("s", [(15, y2, z2), (15, y1, z1), (1, y1, z1), (1, y2, z2)], [(0, (L + q) / total), (0, L / total), (1, L / total), (1, (L + q) / total)]); L += q
            for x, sg in ((15, 1), (1, -1)):
                c = (x, 9, 8)
                for p, q in zip(P, P[1:]): tri = [(x, 9, 8), (x, q[1], q[0]), (x, p[1], p[0])]; uv = [((v[2] - 1) / 14, 1 - (v[1] - 9) / 7) for v in tri]; l.face("s", tri if sg < 0 else tri[::-1], uv if sg < 0 else uv[::-1])
            for x in (.8, 7.2, 13.6) if k == "lacquer" else (.8, 13.6):
                for p, q in zip(P, P[1:]): n = (q[0] - p[0], q[1] - p[1]); ln = math.hypot(*n); o = (-n[1] / ln * .35, n[0] / ln * .35); a_, b_ = (p[0] + o[0], p[1] + o[1]), (q[0] + o[0], q[1] + o[1]); l.face("g", [(x + 1.6, b_[1], b_[0]), (x + 1.6, a_[1], a_[0]), (x, a_[1], a_[0]), (x, b_[1], b_[0])], [(0, 1), (0, 0), (1, 0), (1, 1)])
            if k == "jade": l.ball("g", 8, 13.4, 8, 1.6, 1.8, n=8, rows=4)
        elif k == "iron": l.box(faces, (.8, 9, .8), (15.2, 12.4, 15.2), 0); l.box("g", (.5, 9, .5), (15.5, 10, 15.5)); l.box("g", (6.6, 12.4, 1.2), (9.4, 12.9, 14.8))
        else: l.box("g", (.2, 9, .2), (15.8, 10.4, 15.8)); l.box("s", (1.4, 10.4, 1.4), (14.6, 12, 14.6), 0); l.ball("g", 8, 12, 8, 3, 1.4, n=8, rows=2, top=True)
        l.box("i", (1.2, 9.0, 1.2), (14.8, 9.05, 14.8), skip=("up",))
        if k == "iron": l.box("g", (6, 6.4, .1), (10, 10.6, .9)); l.box("i", (7.5, 7.6, 0), (8.5, 9.2, .2))
        elif k != "bronze": l.add(Mesh().lathe("g", [(2.3, 0), (2.5, .5), (1.2, .9)], 12, cap_top="g").turn("x", -90).move(8, 9, 1.1)); l.box("i", (7.7, 8.2, 0), (8.3, 9.6, .25)); l.tube("g", (6.6, 7.2, .4), (9.4, 7.2, .4), .35)
        name = k + "_chest"; b.write(name + "_body", t, item=False); l.write(name + "_lid", t, item=False)
        w = Mesh().add(b).add(l).write(name, t); states(name, {"": {"model": B + name}}); named(name, en, de, PICK if k in ("bronze", "jade") else AXE)

# --- Bells, gongs and drums --------------------------------------------------------------------
def bronze_textures():
    n = 64; v = W.noise(n, n, 16, 41); patina = np.clip((W.noise(n, n, 14, 42) - .52) * 4, 0, .7)[..., None]
    def base(): return W.picture(W.ramp(.35 + .45 * v, *W.BRONZE) * (1 - patina) + np.array(W.JADE) * (.7 + .5 * v[..., None]) * patina).resize((256, 256), Image.BICUBIC)
    G, K = (232, 190, 112, 255), (40, 30, 20, 255); img = base(); d = ImageDraw.Draw(img); k = 4
    for y in (6, 24, 40, 56): d.rectangle((0, y * k, 256, (y + 1) * k), fill=G); d.rectangle((0, (y + 1) * k, 256, (y + 1.6) * k), fill=K)
    for x in range(0, 64, 16): d.rectangle((x * k, 8 * k, (x + .8) * k, 40 * k), fill=G); W.meander(d, (x + 4) * k, 43 * k, 8 * k, G, k); [(d.ellipse(((x + 4.5 + i * 4 - 1.3) * k, (y - 1.3) * k, (x + 4.5 + i * 4 + 1.3) * k, (y + 1.3) * k), fill=G, outline=K)) for i in range(3) for y in (11.5, 16, 20.5)]; cloud(d, x + 8.4, 31, 2.6, k, G, .7)
    save(img.resize((64, 64), Image.LANCZOS), "bell_bronze")
    img = base(); d = ImageDraw.Draw(img)
    for r, c, w in ((31, K, 2), (28, G, 1), (12, G, 1), (10.5, K, .6)): d.ellipse(((32 - r) * k, (32 - r) * k, (32 + r) * k, (32 + r) * k), outline=c, width=int(w * k))
    for i in range(8): a = i * math.pi / 4; cloud(d, 32 + 20 * math.cos(a), 32 + 20 * math.sin(a), 2.8, k, G, .7)
    d.ellipse((24 * k, 24 * k, 40 * k, 40 * k), fill=(236, 196, 116, 255)); d.ellipse((27 * k, 26 * k, 34 * k, 32 * k), fill=(255, 232, 170, 255)); save(img.resize((64, 64), Image.LANCZOS), "gong_bronze")
    img = ground(64, (224, 206, 168), (246, 236, 208), 43, 20).resize((256, 256)); d = ImageDraw.Draw(img); d.ellipse((3 * k, 3 * k, 61 * k, 61 * k), outline=(150, 40, 34, 255), width=2 * k); d.ellipse((18 * k, 18 * k, 46 * k, 46 * k), fill=(158, 36, 32, 255))
    d.pieslice((21 * k, 21 * k, 43 * k, 43 * k), 90, 270, fill=(238, 224, 190, 255)); d.pieslice((21 * k, 21 * k, 43 * k, 43 * k), -90, 90, fill=(52, 34, 34, 255)); d.ellipse((26.5 * k, 21 * k, 37.5 * k, 32 * k), fill=(238, 224, 190, 255)); d.ellipse((26.5 * k, 32 * k, 37.5 * k, 43 * k), fill=(52, 34, 34, 255)); d.ellipse((30.6 * k, 25 * k, 33.4 * k, 27.8 * k), fill=(52, 34, 34, 255)); d.ellipse((30.6 * k, 36 * k, 33.4 * k, 38.8 * k), fill=(238, 224, 190, 255)); save(img.resize((64, 64), Image.LANCZOS), "drum_skin")
    img = ground(64, (118, 20, 22), (178, 38, 32), 44, 18).resize((256, 256)); d = ImageDraw.Draw(img)
    for y in (3, 58): d.rectangle((0, y * k, 256, (y + 2) * k), fill=(226, 180, 90, 255)); [d.ellipse(((x - 1.2) * k, (y + (6 if y < 9 else -5)) * k, (x + 1.2) * k, (y + (8.4 if y < 9 else -2.6)) * k), fill=(246, 210, 120, 255), outline=(110, 70, 26, 255)) for x in range(2, 64, 4)]
    for x in range(8, 64, 16): cloud(d, x, 31, 4, k, (230, 184, 94, 255), .9)
    save(img.resize((64, 64), Image.LANCZOS), "drum_body")

def frame(m, h=27):
    """Two posts on stone feet and a beam with raised ends. It stays inside its own block, seen from above."""
    for x in (0, 13.4): m.box("s", (x, 0, 4.4), (x + 2.6, 2, 11.6)); m.box("w", (x + .4, 2, 7.1), (x + 2.2, h, 8.9)); m.box("w", (x + .6, 2, 5.4), (x + 2, 5, 10.6)); m.box("g", (x + .2, h - 3, 6.9), (x + 2.4, h - 2, 9.1))
    m.box("c", (-1.4, h - 1, 6.8), (17.4, h + 1.4, 9.2)); m.box("w", (1.6, h - 4.6, 7.5), (14.4, h - 3.4, 8.5))
    for s in (0, 1): m.box("g", (-2.4 if s == 0 else 16.4, h - .6, 6.6), (-.4 if s == 0 else 18.4, h + 2.6, 9.4))
    return m
def bells():
    bronze_textures(); t = {"w": "wood_red", "c": "carved_red", "g": "gilding", "s": "stone_gray"}
    bell = Mesh().lathe("b", [(5.0, 0), (5.3, .4), (4.9, 1.4), (4.5, 4), (4.3, 8), (4.0, 11), (3.1, 12.6), (1.2, 13.4)], 18, wrap=1, cap_top="b"); bell.lathe("k", [(1.0, 12.8), (4.3, .9)][::-1], 18); bell.faces += [(tx, [(p, u, tuple(-q for q in n), (.35, .32, .3)) for p, u, n, c in reversed(pts)]) for tx, pts in Mesh().lathe("b", [(4.7, .1), (4, 8), (1, 12)], 18).faces]
    bell.tube("k", (-1.2, 13, 0), (-1.2, 15, 0), .5).tube("k", (1.2, 13, 0), (1.2, 15, 0), .5).tube("k", (-1.6, 15, 0), (1.6, 15, 0), .6)
    gong = Mesh(); gong.add(Mesh().lathe("k", [(5.6, 0), (5.8, 1.4)], 24).turn("x", 90)); disc = [(5.8 * math.cos(2 * math.pi * j / 24), 5.8 * math.sin(2 * math.pi * j / 24)) for j in range(24)]
    for z, s, dome in ((1.4, 1, .9), (0, -1, -.5)):
        for j in range(24):
            a, b = disc[j], disc[(j + 1) % 24]; ia, ib = tuple(v * .3 for v in a), tuple(v * .3 for v in b); w = lambda p: (.5 + s * p[0] / 11.6, .5 - p[1] / 11.6); quad = [(*a, z), (*b, z), (*ib, z), (*ia, z)]; tri = [(*ia, z), (*ib, z), (0, 0, z + dome)]
            for f in (quad, tri): f = f if s > 0 else f[::-1]; gong.face("o", f, [w(p) for p in f])
    gong = gong.move(0, -6.8, -.7)
    x = {"b": "bell_bronze", "k": "brass", "o": "gong_bronze"}
    frame(Mesh()).tube("k", (8, 22, 8), (8, 24, 8), .7).write("bronze_bell", {**t, "k": "brass"}); bell.move(8, 0, 8).write("bronze_bell_hanging", x, item=False)
    Mesh().add(frame(Mesh())).add(bell.move(8, 8, 8)).write("bronze_bell_whole", {**t, **x}, item=False); Mesh().add(frame(Mesh(), 22)).add(gong.move(8, 17.6, 8)).write("bronze_gong_whole", {**t, **x}, item=False)
    f = frame(Mesh(), 22); [f.tube("r", (xx, 17.8, 8), (8 + (xx - 8) * .7, 15.4, 8), .22) for xx in (4.6, 11.4)]; f.write("bronze_gong", {**t, "r": "silk_red"}); gong.move(8, 17.6, 8).write("bronze_gong_hanging", x, item=False)
    for n, en, de in (("bronze_bell", "Bronze Bell", "Bronzeglocke"), ("bronze_gong", "Bronze Gong", "Bronzegong")): turned(n); named(n, en, de, PICK); write_json(A + f"models/item/{n}.json", {"parent": B + n + "_whole", "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -2.6 if n.endswith("bell") else -1.6, 0], "scale": [.38 if n.endswith("bell") else .44] * 3}}})
    m = Mesh(); drum = Mesh().lathe("d", [(6.4, 0), (7.4, 3), (7.8, 6.5), (7.4, 10), (6.4, 13)], 20)
    for r, y, up in ((6.4, 13.02, 1), (6.4, -.02, -1)): R = [(r * math.cos(2 * math.pi * j / 20), y, -r * math.sin(2 * math.pi * j / 20)) for j in range(20)]; [drum.face("q", ((0, y, 0), R[j], R[(j + 1) % 20])[::up], [(.5 + p[0] / 12.8, .5 + p[2] / 12.8 * up) for p in ((0, y, 0), R[j], R[(j + 1) % 20])][::up]) for j in range(20)]
    m.add(drum.turn("x", 90).move(8, 15.4, 1.5))
    for x0 in (.2, 13.8): m.box("w", (x0, 0, 3), (x0 + 2, 11, 5)); m.box("w", (x0, 0, 11), (x0 + 2, 11, 13)); m.box("c", (x0 - .1, 0, 1.6), (x0 + 2.1, 1.8, 14.4)); m.box("w", (x0, 6, 5), (x0 + 2, 7.6, 11))
    m.box("w", (2.2, 3, 3.4), (13.8, 4.6, 4.8)); m.box("w", (2.2, 3, 11.2), (13.8, 4.6, 12.6)); m.box("c", (2.2, 5.2, 4), (13.8, 7.6, 12)); m.tube("w", (4, 0, .6), (9, 11, 1.1), .35).ball("s", 9.2, 11.6, 1.1, .9, n=8, rows=4)
    m.write("war_drum", {**t, "d": "drum_body", "q": "drum_skin", "s": "silk_red"}); turned("war_drum"); named("war_drum", "War Drum", "Kriegstrommel", AXE)

# --- The dead ----------------------------------------------------------------------------------
def bones_textures():
    save(ground(32, (164, 146, 110), (236, 224, 194), 51, 8), "old_bone")
    img = ground(64, (176, 158, 122), (238, 226, 198), 52, 18).resize((256, 256)); d = ImageDraw.Draw(img); k = 4; dark = (34, 24, 20, 255)      # the face looks along +x in the middle of the picture
    for s in (-1, 1): c = 32 + s * 5.4; d.ellipse(((c - 3.8) * k, 27 * k, (c + 3.8) * k, 36 * k), fill=dark); d.ellipse(((c - 4.6) * k, 25.6 * k, (c + 4.6) * k, 37 * k), outline=(140, 120, 88, 255), width=k // 2)
    d.polygon([(32 * k, 36 * k), (29.8 * k, 42 * k), (34.2 * k, 42 * k)], fill=dark)
    d.line([(20 * k, 18 * k), (24 * k, 22 * k), (22 * k, 27 * k)], fill=(120, 100, 74, 255), width=k // 2); save(img.resize((64, 64), Image.LANCZOS), "skull")
    img = ground(16, (196, 182, 148), (244, 236, 212), 53, 5).resize((64, 64)); d = ImageDraw.Draw(img); [d.line((x * 4, 0, x * 4, 64), fill=(70, 54, 42, 255), width=2) for x in range(0, 17, 2)]; d.line((0, 32, 64, 32), fill=(50, 38, 32, 255), width=5); save(img.resize((32, 32), Image.LANCZOS), "teeth")
    save(ground(32, (44, 38, 48), (96, 82, 92), 54, 6), "old_robe")

def skull(s=1.0):
    """Looks north. The middle of the picture, where the face is, points there."""
    m = Mesh(); q = Mesh().ball("k", 0, 3.4, 0, 2.7, 2.6, 3.1, n=14, rows=7); q.faces = [(t, [(p, uv, n, c) for p, uv, n, c in pts]) for t, pts in q.faces]
    m.add(q.turn("y", -90)); m = m.map(lambda p: (p[0] * (1 - .12 * max(0, 2.4 - p[1]) / 2.4), p[1], p[2])); m.box("t", (-1.5, .1, -2.7), (1.5, 1.6, -1.4)); m.box("o", (-1.8, -.5, -2.5), (1.8, .3, -.2)); [m.box("o", (x, -.4, -.8), (x + .5, 2, .4)) for x in (-2, 1.5)]; return m.scale(s)

def ribs(m, x, y, z, s=1.0):
    """A rib cage that lies on its back, the head to the north."""
    m.tube("o", (x, y + .4, z), (x, y + .4, z + 8 * s), .45)
    for i in range(5):
        w = (2.2, 2.6, 2.7, 2.5, 2.0)[i] * s; zz = z + (1 + i * 1.25) * s
        for sx in (-1, 1): P = [(x, y + .5, zz), (x + sx * w, y + .9, zz + .2), (x + sx * w * 1.02, y + 2.2, zz + .5), (x + sx * w * .35, y + 3.0, zz + .7)]; [m.tube("o", a, b, .28, n=5) for a, b in zip(P, P[1:])]
    m.box("o", (x - .5, y + 2.8, z + 1.2 * s), (x + .5, y + 3.3, z + 6.4 * s)); return m

def bones():
    bones_textures(); t = {"o": "old_bone", "k": "skull", "t": "teeth", "r": "old_robe"}
    m = ribs(Mesh(), 8, 0, 0); m.add(skull(.95).turn("x", -70).turn("y", 14).move(7.6, 2.4, -3.2)); m.ball("o", 8, .9, 9.6, 2.6, .9, 1.4, n=8, rows=4)                                                    # lying: two blocks long, the head to the north
    for s in (-1, 1): m.tube("o", (8 + s * 2.6, .7, 1), (8 + s * 5, .6, 5.6), .42, bulge=.25); m.tube("o", (8 + s * 5, .6, 5.8), (8 + s * (3.2 if s > 0 else 6.4), .6, 10.6), .36, bulge=.22); m.tube("o", (8 + s * 1.6, .8, 10), (8 + s * 2.6, .7, 17), .5, bulge=.35); m.tube("o", (8 + s * 2.6, .7, 17.4), (8 + s * 2.2, .6, 24), .42, bulge=.28); m.box("o", (8 + s * 2.2 - .7, 0, 24), (8 + s * 2.2 + .7, 1.8, 25.2)); [m.tube("o", (8 + s * (3.2 if s > 0 else 6.4) + q, .4, 10.8), (8 + s * (3.2 if s > 0 else 6.4) + q * 1.7, .3, 12.4), .18, n=4) for q in (-.6, 0, .6)]
    m.box("r", (5, 0, .4), (11, .35, 12)); m.write("skeleton_remains", t); turned("skeleton_remains"); named("skeleton_remains", "Remains of a Cultivator", "Überreste eines Kultivators", PICK)
    m = Mesh(); body = ribs(Mesh(), 0, 0, 0).turn("x", 82).move(8, 11.4, 12.6); m.add(body); m.add(skull().turn("x", 16).turn("z", 9).move(8.2, 11.2, 9.6)); m.ball("o", 8, 2.2, 12, 2.8, 1.5, 1.6, n=8, rows=4); m.box("r", (4.6, .05, 8.6), (11.4, 1.3, 14.6)); m.box("r", (6.2, .1, 5), (9.8, .5, 9))          # sitting against a wall behind it
    for s in (-1, 1): m.tube("o", (8 + s * 2.8, 10.4, 11.6), (8 + s * 4.4, 5.6, 10), .42, bulge=.25); m.tube("o", (8 + s * 4.4, 5.6, 10), (8 + s * 2.4, 4.4, 5.6), .36, bulge=.22); m.tube("o", (8 + s * 1.6, 2.2, 11), (8 + s * 3.2, 5.8 if s > 0 else 2, 5.2), .5, bulge=.35); m.tube("o", (8 + s * 3.2, 5.8 if s > 0 else 2, 5.2), (8 + s * 3, .8, 1 if s > 0 else -.6), .42, bulge=.28); m.box("o", (8 + s * 3 - .7, 0, (0 if s > 0 else -2)), (8 + s * 3 + .7, .9, (2 if s > 0 else 0)))
    m.write("sitting_skeleton", t); turned("sitting_skeleton"); named("sitting_skeleton", "Seated Skeleton", "Sitzendes Skelett", PICK)
    m = Mesh(); r = random.Random(8); m.add(skull(.9).turn("z", 18).turn("y", 24).move(5, .8, 6)); m.add(skull(.85).turn("y", -40).move(11, .5, 9.6)); m.add(skull(.8).turn("x", 20).turn("y", 170).move(7.6, 3.6, 10))
    for i in range(16): a = r.uniform(0, 6.3); x, z = 8 + r.uniform(-4, 4), 8 + r.uniform(-4, 4); l = r.uniform(2, 4.4); y = .5 + (i // 6) * .8; m.tube("o", (x - math.cos(a) * l, y, z - math.sin(a) * l), (x + math.cos(a) * l, y + r.uniform(0, .8), z + math.sin(a) * l), .4, bulge=.24, n=5)
    m.write("bone_pile", t); turned("bone_pile"); named("bone_pile", "Pile of Bones", "Knochenhaufen", PICK)
    # A stone coffin over two blocks: the head to the north
    save(ground(64, (92, 90, 88), (150, 146, 138), 55, 12), "coffin_plain"); img = ground(64, (92, 90, 88), (150, 146, 138), 55, 12).resize((256, 256)); d = ImageDraw.Draw(img); k = 4
    for c, o in (((58, 56, 56, 255), 1), ((178, 172, 158, 255), 0)): d.rectangle((3 * k + o * 3, 3 * k + o * 3, 61 * k + o * 3, 61 * k + o * 3), outline=c, width=k); [cloud(d, x + o * .8, y + o * .8, 4, k, c, .9) for x, y in ((18, 20), (46, 20), (32, 40))]; [W.meander(d, x * k + o * 3, 52 * k + o * 3, 6 * k, c, k) for x in range(8, 56, 10)]
    save(img.resize((64, 64), Image.LANCZOS), "coffin_side"); m = Mesh(); m.box("p", (-1, 0, -.6), (17, 2, 32.6)); m.box("s", (0, 2, .4), (16, 11, 31.6), 0, skip=("up",)); lid = Mesh().box("p", (-.8, 11, -.6), (16.8, 13, 32.4)); lid.box("s", (1.4, 13, 1.6), (14.6, 14.6, 30.4), 0); m.add(lid.move(1.6, 0, 1.2)); m.box("i", (1, 10.6, 1), (15, 10.7, 31)); m.write("stone_coffin", {"p": "coffin_plain", "s": "coffin_side", "i": "chest_inside"}); turned("stone_coffin"); named("stone_coffin", "Stone Coffin", "Steinsarg", PICK)

TRAPS = {"spikes": ("Spike Trap", "Stachelfalle"), "arrows": ("Arrow Trap", "Pfeilfalle"), "gas": ("Poison Trap", "Giftfalle"), "bones": ("Restless Grave", "Ruheloses Grab"), "pit": ("Crumbling Floor", "Bröckelnder Boden")}
def traps():
    """Tiles that are nearly like the others: whoever looks closely sees the finer joint."""
    base = lambda seed: ground(32, (88, 88, 90), (134, 132, 128), seed, 7)
    def tile(f, seed=61): img = base(seed).resize((128, 128)); d = ImageDraw.Draw(img); d.rectangle((0, 0, 127, 127), outline=(58, 58, 60, 255), width=4); d.line((4, 5, 123, 5), fill=(160, 158, 152, 255), width=2); f and f(d); return img.resize((32, 32), Image.LANCZOS)
    save(tile(None), "tomb_floor"); dark, lit = (66, 64, 66, 255), (156, 150, 140, 255)
    def ring(d): d.rectangle((14, 14, 113, 113), outline=dark, width=3); d.rectangle((17, 17, 116, 116), outline=lit, width=1)
    marks = {"spikes": lambda d: [d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(30, 28, 30, 255)) for x in (34, 64, 94) for y in (34, 64, 94)], "arrows": lambda d: [d.line((64 + dx * 14, 64 + dy * 14, 64 + dx * 36, 64 + dy * 36), fill=dark, width=5) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))],
             "gas": lambda d: [d.arc((64 - r, 64 - r, 64 + r, 64 + r), 20, 330, fill=(84, 104, 74, 255), width=4) for r in (12, 24, 36)], "bones": lambda d: (d.ellipse((48, 42, 80, 72), outline=dark, width=4), d.rectangle((54, 70, 74, 84), outline=dark, width=4), d.ellipse((54, 52, 61, 60), fill=dark), d.ellipse((67, 52, 74, 60), fill=dark)),
             "pit": lambda d: [d.line(p, fill=(44, 42, 44, 255), width=3) for p in (((20, 24), (52, 58), (44, 100)), ((52, 58), (100, 40), (112, 18)), ((52, 58), (84, 88), (110, 100)))]}
    cube = lambda n, t: (model(n, {"particle": t, "down": "tomb_floor", "up": t, "north": "tomb_floor", "south": "tomb_floor", "east": "tomb_floor", "west": "tomb_floor"}, parent="minecraft:block/cube"))
    cube("tomb_floor", "tomb_floor"); states("tomb_floor", {"": {"model": B + "tomb_floor"}}); item("tomb_floor"); named("tomb_floor", "Tomb Floor", "Grabboden", PICK)
    for n, (en, de) in TRAPS.items():
        save(tile(lambda d: (ring(d), marks[n](d))), f"trap_{n}"); name = n + "_trap"; cube(name, f"trap_{n}"); v = {}
        flat = [box((0, 0, 0), (16, 16, 16), "#d", ("up",)), el((0, 15.98, 0), (16, 16, 16), {"up": {"texture": "#t", "uv": [0, 0, 16, 16]}})]
        model(name + "_armed", {"particle": "tomb_floor", "d": "tomb_floor", "t": f"trap_{n}"}, flat)
        if n == "spikes": m = Mesh().box({"up": "t", "side": "d"}, (0, 0, 0), (16, 16, 16), 0); [m.tube("i", (x, 16, z), (x, 27, z), .9, .08, n=5) for x in (3.5, 8, 12.5) for z in (3.5, 8, 12.5)]; m.write(name + "_out", {"t": f"trap_{n}", "d": "tomb_floor", "i": "chest_iron"}, item=False)
        else: m = Mesh().box({"up": "t", "side": "d"}, (0, 0, 0), (16, 15, 16), 0); m.write(name + "_out", {"t": f"trap_{n}", "d": "tomb_floor"}, item=False)
        states(name, {"sprung=false": {"model": B + name + "_armed"}, "sprung=true": {"model": B + name + "_out"}}); item(name, B + name + "_armed"); named(name, en, de, PICK)

# --- Boats -------------------------------------------------------------------------------------
def hull(m, length, width, height, rise, t="h", deck="p", n=13, thick=1.1):
    """A flat-bottomed boat whose ends rise. The bow points to -z."""
    def sect(u, inner=0):
        w = width / 2 * (1 - abs(u) ** 3.2 * .72) - inner; top = height + rise * abs(u) ** 2.6 - inner * .2; low = rise * .62 * abs(u) ** 2.4 + inner; z = u * length / 2 * (1 - inner * .02)
        return [(w, top, z), (w * .94, low + (top - low) * .5, z), (w * .66, low, z), (-w * .66, low, z), (-w * .94, low + (top - low) * .5, z), (-w, top, z)]
    U = [-1 + 2 * i / (n - 1) for i in range(n)]; outer, inner = [sect(u) for u in U], [sect(u, thick) for u in U]
    def skin(a, tx, flip):
        for i in range(n - 1):
            for j in range(5): q = [a[i][j], a[i + 1][j], a[i + 1][j + 1], a[i][j + 1]]; uv = [((i % 3) / 3, j / 5), ((i % 3 + 1) / 3, j / 5), ((i % 3 + 1) / 3, (j + 1) / 5), ((i % 3) / 3, (j + 1) / 5)]; m.face(tx, q[::-1] if flip else q, uv[::-1] if flip else uv)
    skin(outer, t, True); skin(inner, t, False)
    for i in range(n - 1):
        for j, f in ((0, True), (5, False)): q = [outer[i][j], outer[i + 1][j], inner[i + 1][j], inner[i][j]]; m.face("g", q if not f else q[::-1], [(0, 0), (1, 0), (1, 1), (0, 1)])
    for e, f in ((0, False), (n - 1, True)):
        for j in range(5): q = [outer[e][j], outer[e][j + 1], inner[e][j + 1], inner[e][j]]; m.face(t, q[::-1] if f else q, [(0, 0), (1, 0), (1, 1), (0, 1)])
    d = [((width / 2 * (1 - abs(u) ** 3.2 * .72) - thick) * .9, u * length / 2 * .93) for u in U[2:-2]]; y = height * .42
    for (w1, z1), (w2, z2) in zip(d, d[1:]): m.face(deck, [(-w1, y, z1), (-w2, y, z2), (w2, y, z2), (w1, y, z1)], [(0, 0), (0, 1), (1, 1), (1, 0)])
    return m

def boats():
    img = ground(64, (72, 42, 26), (136, 88, 52), 71, 9).resize((256, 256)); d = ImageDraw.Draw(img)
    for y in range(0, 256, 51): d.rectangle((0, y, 255, y + 4), fill=(38, 22, 16, 255)); [d.ellipse((x - 4, y + 10, x + 4, y + 18), fill=(190, 150, 90, 255)) for x in range(20, 256, 64)]
    save(img.resize((64, 64), Image.LANCZOS), "boat_planks"); img = img.rotate(90).resize((64, 64), Image.LANCZOS); save(img, "boat_deck")
    img = Image.new("RGBA", (64, 64), (150, 118, 66, 255)); d = ImageDraw.Draw(img)      # a woven reed mat
    for x in range(0, 64, 8):
        for y in range(0, 64, 4): o = 4 if y // 4 % 2 else 0; c = tuple(int(v * random.Random(x * 99 + y).uniform(.8, 1.15)) for v in (176, 142, 84)); d.rectangle((x + o, y, x + o + 6, y + 2), fill=c); d.line((x + o, y + 3, x + o + 7, y + 3), fill=(92, 66, 36))
    save(img, "reed_mat"); img = ground(64, (118, 16, 20), (186, 36, 32), 72, 16).resize((256, 256)); d = ImageDraw.Draw(img)
    for y in range(-1, 5):
        for x in range(-1, 6): cx, cy = x * 51 + (25 if y % 2 else 0), y * 51; d.pieslice((cx - 25, cy - 25, cx + 25, cy + 25), 0, 180, fill=(206, 60, 40, 255), outline=(244, 200, 96, 255), width=5)
    save(img.resize((64, 64), Image.LANCZOS), "dragon_scales"); t = {"h": "boat_planks", "g": "wood_dark", "p": "boat_deck", "m": "reed_mat", "w": "wood_red", "k": "brass", "l": "flame"}
    # The covered boat of the canals, 52 long and 22 wide; its middle is the origin
    m = hull(Mesh(), 58, 22, 7.5, 6); ang = [math.radians(a) for a in range(0, 181, 18)]; roof = lambda r, z: [(r * math.cos(a) * 1.0, 6.6 + r * .98 * math.sin(a), z) for a in ang]
    for r, fl in ((10.6, False), (10.1, True)):
        A_, B_ = roof(r, -7), roof(r, 15)
        for i in range(len(ang) - 1): q = [A_[i], B_[i], B_[i + 1], A_[i + 1]]; q = q[::-1] if not fl else q; m.face("m", q, [(p[2] / 22 + 7 / 22, (i + (p in (A_[i + 1], B_[i + 1]))) / 5 % 1.0001) for p in q], tint=(1, 1, 1) if not fl else (.7, .66, .6))
    for z in (-7, 4, 14.6):
        a, b = roof(10.9, z), roof(10.9, z + .8); c = roof(10, z), roof(10, z + .8)
        for i in range(len(ang) - 1): [m.face("w", q, [(0, 0), (1, 0), (1, 1), (0, 1)]) for q in ([a[i + 1], b[i + 1], b[i], a[i]], [a[i], c[0][i], c[0][i + 1], a[i + 1]], [b[i + 1], c[1][i + 1], c[1][i], b[i]])]
    m.box("w", (-8, 3.2, 5), (8, 6.4, 8)); m.box("g", (-7.4, 3.2, -12), (7.4, 5.6, -9.4)); m.tube("w", (0, 9, -25), (0, 19, -25), .5).tube("w", (0, 19, -25), (0, 18.4, -29), .4); m.box("k", (-1.4, 17, -30), (1.4, 17.6, -27.2)); m.box("l", (-1.1, 13.6, -29.7), (1.1, 17, -27.5)); m.box("k", (-1.4, 13, -30), (1.4, 13.6, -27.2)); m.tube("g", (5, 15, 31), (9, -1.5, 22), .45); m.box("g", (8.2, -5, 20.4), (9.4, 0, 23)); m.write("sampan", t, folder="entity", item=False)
    # The dragon boat: narrow and long, a head in front, a tail behind
    m = hull(Mesh(), 74, 17, 7, 6, "s"); m.tube("s", (0, 9, -33), (0, 18, -37), 2.6, 2.2, n=8).tube("s", (0, 18, -37), (0, 22, -38.6), 2.2, 2.6, n=8); head = Mesh().box("s", (-3, 0, -4), (3, 4.6, 4), 0); head.box("s", (-2.4, .4, -9), (2.4, 3, -4), 0); head.box("w", (-2.2, -1.2, -8.4), (2.2, 0, -1)); head.box("k", (-2.6, 2.6, -9.4), (2.6, 3.8, -7.6))
    for s in (-1, 1): head.ball("l", s * 2.5, 4.6, -3, 1.2, n=8, rows=4); head.tube("k", (s * 1.6, 4.4, 2), (s * 3.2, 8.4, 6), .7, .15); head.tube("k", (s * 2.6, 7, 4.6), (s * 4.8, 8, 4), .4, .1); head.tube("l", (s * 2.2, 2, -8.6), (s * 5.4, 1, -11), .22, .08); [head.tube("k", (s * 1.4 + s * i * .3, .4, -5 - i * 1.2), (s * 1.4 + s * i * .3, -.6, -5 - i * 1.2), .25, .06) for i in range(3)]; head.box("k", (s * 3 if s > 0 else -4.6, 1, 1), (s * 4.6 if s > 0 else -3, 4, 5))
    m.add(head.move(0, 20.6, -38.6)); m.tube("s", (0, 10, 34), (0, 17, 38), 2, 1.4, n=8).tube("s", (0, 17, 38), (0, 24, 35), 1.4, .8, n=8); [m.tube("k", (0, 22, 36), (0, y, z), .8, .1) for y, z in ((29, 31), (28, 37), (25, 41))]
    for z in (-18, -8, 2, 12, 22): m.box("w", (-7.4, 4.4, z), (7.4, 5.8, z + 2.6))
    for z in (-15, -5, 5, 15):
        for s in (-1, 1): m.tube("g", (s * 5, 9, z), (s * 14, -.6, z + 2), .35); m.box("g", (min(s * 13, s * 15.4), -3.4, z + 1.2), (max(s * 13, s * 15.4), 0, z + 3))
    m.add(Mesh().lathe("s", [(3.2, 0), (3.8, 2.6), (3.2, 5)], 12, cap_top="m").move(0, 5.6, -23)); m.write("dragon_boat", {**t, "s": "dragon_scales"}, folder="entity", item=False)
    for n, en, de, s, ty in (("sampan", "Covered Sampan", "Überdachter Sampan", .27, 1), ("dragon_boat", "Dragon Boat", "Drachenboot", .2, 0)):
        write_json(A + f"models/item/{n}.json", {"parent": M + "entity/" + n, "display": {"gui": {"rotation": [24, 128, 0], "translation": [2.6 if ty else 1.8, 1.4, 0], "scale": [s] * 3}, "ground": {"translation": [0, 3, 0], "scale": [.2] * 3}, "fixed": {"scale": [.3] * 3}, "thirdperson_righthand": {"translation": [0, 2, 0], "scale": [.16] * 3}, "firstperson_righthand": {"rotation": [0, 60, 0], "translation": [0, 2, 0], "scale": [.18] * 3}}})

# --- Boards for the games ----------------------------------------------------------------------
def boards():
    k = 4; wood = ground(128, (204, 152, 82), (238, 196, 124), 81, 30).resize((512, 512)); d = ImageDraw.Draw(wood)
    for i in range(9): p = (12 + i * 13) * k; d.line((12 * k, p, 116 * k, p), fill=(66, 42, 26, 255), width=3); d.line((p, 12 * k, p, 116 * k), fill=(66, 42, 26, 255), width=3)
    for x, y in ((2, 2), (6, 2), (4, 4), (2, 6), (6, 6)): d.ellipse(((12 + x * 13) * k - 8, (12 + y * 13) * k - 8, (12 + x * 13) * k + 8, (12 + y * 13) * k + 8), fill=(66, 42, 26, 255))
    d.rectangle((0, 0, 511, 511), outline=(120, 78, 40, 255), width=8); save(wood.resize((128, 128), Image.LANCZOS), "go_board")
    img = ground(128, (70, 34, 26), (112, 58, 40), 82, 20).resize((512, 512)); d = ImageDraw.Draw(img); d.rectangle((26, 26, 485, 485), outline=(226, 180, 92, 255), width=5); L, K = ground(128, (226, 200, 150), (246, 228, 186), 83, 16).resize((512, 512)), ground(128, (96, 48, 36), (142, 78, 54), 84, 16).resize((512, 512)); s = 56
    for x in range(8):
        for y in range(8): b_ = (32 + x * s, 32 + y * s, 32 + (x + 1) * s, 32 + (y + 1) * s); img.paste((L if (x + y) % 2 == 0 else K).crop(b_), b_[:2])
    save(img.resize((128, 128), Image.LANCZOS), "chess_board"); w = {"w": "wood_dark", "c": "carved_dark", "b": "porcelain"}
    legs = lambda t: [box((0, 6, 0), (16, 8, 16), t), box((1, 4, 1), (15, 6, 15), "#c"), *[box((x, 0, z), (x + 2.4, 4, z + 2.4), t) for x in (.6, 13) for z in (.6, 13)]]
    from furniture import put
    top = lambda: el((1.5, 8, 1.5), (14.5, 9, 14.5), {"up": {"texture": "#o", "uv": [0, 0, 16, 16]}, **{f: {"texture": "#w", "uv": [0, 0, 13, 1]} for f in ("north", "south", "east", "west")}})
    put("go_table", "Go Table", "Go-Tisch", legs("#w") + [top()], {**w, "o": "go_board"}); put("chess_table", "Chess Table", "Schachtisch", legs("#w") + [top()], {"w": "wood_red", "c": "carved_red", "o": "chess_board"})
    # Stones and pieces, standing on the origin; one square is one pixel and a half wide
    v = ground(16, (226, 222, 210), (255, 253, 246), 85, 6); save(v, "piece_white"); save(ground(16, (20, 18, 24), (62, 58, 70), 86, 6), "piece_black"); save(ground(16, (196, 214, 200), (246, 252, 244), 87, 5), "piece_jade"); save(ground(16, (92, 16, 24), (164, 36, 40), 88, 5), "piece_red")
    P = {"stone": [(.0, 0), (.42, .06), (.62, .2), (.42, .34), (0, .42)], "pawn": [(.5, 0), (.5, .18), (.24, .4), (.2, .9), (.34, 1.0), (.16, 1.08), (.3, 1.3), (.26, 1.5), (0, 1.62)], "rook": [(.56, 0), (.56, .22), (.34, .42), (.3, 1.2), (.46, 1.32), (.46, 1.7), (.3, 1.7), (.28, 1.55), (0, 1.55)], "bishop": [(.55, 0), (.55, .2), (.28, .45), (.2, 1.3), (.36, 1.4), (.18, 1.5), (.3, 1.8), (.2, 2.1), (.06, 2.25), (.1, 2.34), (0, 2.44)],
         "queen": [(.6, 0), (.6, .22), (.32, .5), (.22, 1.6), (.4, 1.7), (.2, 1.82), (.42, 2.3), (.26, 2.3), (.2, 2.42), (0, 2.6)], "king": [(.6, 0), (.6, .24), (.34, .52), (.24, 1.7), (.42, 1.8), (.24, 1.92), (.36, 2.35), (.2, 2.5), (0, 2.52)], "knight": [(.56, 0), (.56, .22), (.34, .42), (.3, .6), (0, .62)]}
    for n, prof in P.items():
        m = Mesh().lathe("c", [(max(r, .001) * 1.05, y) for r, y in prof], 10)
        if n == "king": m.box("c", (-.08, 2.5, -.08), (.08, 3.0, .08)); m.box("c", (-.22, 2.68, -.08), (.22, 2.84, .08))
        if n == "knight": m.add(Mesh().box("c", (-.2, .5, -.2), (.2, 1.5, .36)).box("c", (-.17, 1.25, -.72), (.17, 1.62, .2)).box("c", (-.17, 1.5, -.1), (.17, 1.95, .34)).box("c", (-.06, 1.2, .3), (.06, 1.95, .5)))
        for c in (("white", "black") if n == "stone" else ("jade", "red")): m.move(8, 0, 8).write(f"piece_{n}_{c}", {"c": "piece_" + c}, item=False)

def run(): stones(); gold(); chests(); bells(); bones(); traps(); boats(); boards()
