"""Whole settlements: villages, towns, great cities and the homes of the sects. Each one is a plan of its land plus tiles of buildings.
Run through gen_assets.py, or alone: python tools/sites.py [name...]"""
import glob, gzip, hashlib, os, struct, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from scipy import ndimage
from murim import *
from estates import board, to_road, estate, manor, great_manor
from common import D, write_json
from interiors import throne, library, dormitory, residence, treasury, tower, THRONE, SECT_COLOR, BLADE
from structures import person, dummy
import mappic

MARGIN, TILE = 16, 32
HEAVEN = Style(E + "gold_tile", "quartz_pillar", E + "white_marble", "birch", base=MARBLE, floor="polished_diorite", lamp=E + "palace_lantern", banner="yellow", pave=["polished_diorite", "smooth_quartz", E + "white_marble", "polished_diorite"])
SKY = Style(E + "jade_tile", E + "vermilion_pillar", E + "white_plaster", "birch", base=MARBLE, floor="polished_diorite", lamp=E + "palace_lantern", banner="white", pave=HEAVEN.pave)
SHADOW = Style(E + "gray_tile", E + "lacquer_pillar", "dark_oak_planks", "dark_oak", base="polished_blackstone_brick", floor="dark_oak_planks", lamp="soul_lantern", banner="purple", beam="stripped_dark_oak_log", pave=["polished_deepslate", "deepslate_tiles", "cracked_deepslate_tiles", "polished_deepslate"])

FORT = Style(E + "gray_tile", E + "lacquer_pillar", E + "city_bricks", "dark_oak", base="polished_blackstone_brick", floor="dark_oak_planks", banner="gray", beam="stripped_dark_oak_log")
FORT_RICH = Style(E + "crimson_tile", E + "lacquer_pillar", E + "city_bricks", "dark_oak", base="polished_blackstone_brick", floor="polished_andesite", banner="red", beam="polished_blackstone_bricks")
JADE_RICH = Style(E + "jade_tile", E + "vermilion_pillar", E + "white_plaster", "cherry", base=MARBLE, floor="cherry_planks", banner="green")
AZURE_RICH = Style(E + "azure_tile", E + "vermilion_pillar", E + "white_plaster", "dark_oak", base=MARBLE, floor="polished_andesite", banner="light_blue")
MARSH = Style(E + "gray_tile", "stripped_mangrove_log", "mangrove_planks", "mangrove", base="mud_brick", floor="mangrove_planks", lamp="soul_lantern", banner="red", beam="stripped_dark_oak_log")

STAR = Style(E + "azure_tile", E + "gilded_pillar", E + "white_plaster", "dark_oak", base=MARBLE, floor="polished_andesite", lamp=E + "palace_lantern", banner="blue", beam="stripped_warped_hyphae", pave=[E + "white_marble", E + "white_marble", E + "white_marble", "polished_diorite", "polished_andesite"])
DAWN = Style(E + "crimson_tile", E + "gilded_pillar", E + "white_marble", "cherry", base=MARBLE, floor="polished_diorite", lamp=E + "palace_lantern", banner="orange", pave=HEAVEN.pave)
JADE_DAWN = Style(E + "jade_tile", E + "gilded_pillar", E + "white_plaster", "cherry", base=MARBLE, floor="cherry_planks", lamp=E + "palace_lantern", banner="orange", pave=HEAVEN.pave)

class Look:
    """What a settlement is built of. st: the best houses, wall: walls and gates, mix: everybody else, trees: replaces willow and blossom."""
    def __init__(self, st, wall, mix, trees=None, palace=PALACE): self.st, self.wall, self.mix, self.trees, self.palace = st, wall, mix, trees or {}, palace
LOOKS = {"plain": Look(RICH, TOWN, [TOWN, HOUSE, TOWN, RICH, HOUSE]), "jade": Look(JADE_RICH, TOWN, [HERBS, JADE_RICH, HERBS, HOUSE], {"willow": "blossom"}), "azure": Look(AZURE_RICH, TOWN, [AZURE, AZURE_RICH, HOUSE, AZURE], {"blossom": "maple"}),
         "fort": Look(FORT_RICH, FORT, [FORT, FORT, FORT_RICH, HOUSE], {"willow": "pine", "blossom": "pine"}), "marsh": Look(MARSH, FORT, [MARSH, MARSH, HOUSE], {"willow": "ghost", "blossom": "blood"}),
         "sky": Look(HEAVEN, HEAVEN, [SKY, SKY, HEAVEN, SKY], palace=HEAVEN), "sky_gold": Look(HEAVEN, HEAVEN, [HEAVEN, HEAVEN, SKY], {"willow": "maple", "blossom": "maple"}, HEAVEN),
         "dawn": Look(DAWN, DAWN, [DAWN, HEAVEN, JADE_DAWN, DAWN, AZURE_RICH], {"willow": "blossom"}, HEAVEN),
         "star": Look(STAR, STAR, [STAR, AZURE_RICH, STAR, SKY], {"willow": "blossom"}, HEAVEN)}

class Site(Build):
    """w and d are odd. Coordinates are those of the inner area; the land blends into the world outside of it."""
    def __init__(self, w, d, ground="grass_block", seed=1):
        self.size = (w, 256, d); self.blocks, self.nbt, self.entities = {}, {}, []
        self.rng = random.Random(seed); self.palette = []
        self.h = np.zeros((d, w), np.int16); self.m = np.zeros((d, w), np.int8); self.used = np.zeros((d, w), bool); self.thick = np.zeros((d, w), np.int32); self.floating = False; self.swap = {}; self.marks = []
        self.m[:] = self.mat(ground)
    def mark(self, kind, x, z):
        """Something that people look for. The map shows it."""
        self.marks.append((kind, int(x), int(z)))
    def mat(self, n):
        n = n if ":" in n else "minecraft:" + n
        if n not in self.palette: self.palette.append(n)
        return self.palette.index(n)
    def set(self, x, y, z, name, nbt=None, **props):
        if not (0 <= x < self.size[0] and 0 <= z < self.size[2] and -20 <= y < 200): return
        self.blocks[x, y, z] = (name, tuple(sorted(props.items()))); self.nbt.pop((x, y, z), None)
        if nbt: self.nbt[x, y, z] = nbt
    def land(self, x1, z1, x2, z2, mat=None, h=None, use=False):
        x1, x2, z1, z2 = max(0, x1), min(self.size[0] - 1, x2), max(0, z1), min(self.size[2] - 1, z2)
        if x2 < x1 or z2 < z1: return
        if h is not None: self.h[z1:z2 + 1, x1:x2 + 1] = h
        if mat:
            ids = np.array([self.mat(n) for n in (mat if isinstance(mat, list) else [mat])], np.int8)
            r = np.random.default_rng(self.rng.randrange(1 << 30)); self.m[z1:z2 + 1, x1:x2 + 1] = ids[r.integers(0, len(ids), (z2 - z1 + 1, x2 - x1 + 1))]
        if use: self.used[z1:z2 + 1, x1:x2 + 1] = True
    def free(self, x, z, w, d): return x >= 0 and z >= 0 and x + w <= self.size[0] and z + d <= self.size[2] and not self.used[z:z + d, x:x + w].any()
    def tight(self, x, z, w, d):
        """Whether the eaves of another building would touch this one. Two blocks of air belong between two roofs."""
        around = {(p, q) for p in range(x - 2, x + w + 2) for q in (z - 2, z - 1, z + d, z + d + 1)} | {(p, q) for q in range(z, z + d) for p in (x - 2, x - 1, x + w, x + w + 1)}
        for p, q in around:
            if not (0 <= p < self.size[0] and 0 <= q < self.size[2]): continue
            h = int(self.h[q, p])
            if any(self.blocks.get((p, h + k, q), ("air",))[0].endswith(("_eaves", "_tile_stairs", "_tile_slab")) for k in range(4, 9)): return True
        return False
    def put(self, b, x, z, turns=0, y=None, pad=0, force=False, apart=False):
        """Places a building if the ground is still free. apart: only where it does not touch the roof next to it."""
        w, d = (b.size[0], b.size[2]) if turns % 2 == 0 else (b.size[2], b.size[0])
        if not force and not self.free(x, z, w, d) or apart and self.tight(x, z, w, d): return False
        y = int(self.h[min(z + d // 2, self.size[2] - 1), min(x + w // 2, self.size[0] - 1)]) if y is None else y
        self.paste(b, x, y, z, turns); self.used[max(0, z - pad):z + d + pad, max(0, x - pad):x + w + pad] = True
        if hasattr(b, "sign"): self.mark(b.sign, x + w // 2, z + d // 2)
        return True
    def place(self, b, x, z, turns=0):
        """For landmarks: it is an error if they do not fit."""
        if not self.put(b, x, z, turns): raise ValueError(f"no room for a building of {b.size} at {x}, {z}")
    def tree(self, kind, x, z):
        kind = self.swap.get(kind, kind)
        if 3 <= x < self.size[0] - 3 and 3 <= z < self.size[2] - 3: self.land(x, z, x, z, "grass_block"); TREES[kind](self, x, int(self.h[z, x]), z); self.used[z - 1:z + 2, x - 1:x + 2] = True
    def lamp(self, x, z, style): lamp_post(self, x, z, style.lamp, int(self.h[z, x])); self.used[z, x] = True
    def noise(self, scale, seed=0):
        r = np.random.default_rng(seed + self.size[0]); d, w = self.h.shape; g = r.random((d // scale + 3, w // scale + 3)); return ndimage.zoom(g, scale, order=3)[:d, :w]

    def save(self, name):
        for (x, y, z), b in self.blocks.items():                    # no wild grass on fields and pavement
            if y == self.h[z, x] and "grass_block" not in b[0]: self.m[z, x] = self.mat("coarse_dirt")
        w, d = self.size[0], self.size[2]; M_ = MARGIN; W, Z = w + 2 * M_, d + 2 * M_
        inside = np.zeros((Z, W), bool); inside[M_:-M_, M_:-M_] = self.m >= 0
        h = np.zeros((Z, W), np.int16); h[M_:-M_, M_:-M_] = self.h; m = np.full((Z, W), -1, np.int8); m[M_:-M_, M_:-M_] = self.m
        dist, (iz, ix) = ndimage.distance_transform_edt(~inside, return_indices=True); h = h[iz, ix]; blend = np.minimum(99, np.ceil(dist)).astype(int)
        near = (blend > 0) & (blend < 16) ; m[near] = self.mat("grass_block"); m[blend >= 16] = -1; blend[blend >= 16] = 15
        t = np.zeros((Z, W), np.int32)
        if self.floating:
            deep = ndimage.distance_transform_edt(inside); r = ndimage.zoom(np.random.default_rng(5).random((Z // 7 + 3, W // 7 + 3)), 7, order=1)[:Z, :W]
            t = np.clip(5 + np.minimum(deep * .75, 48) * (.55 + .8 * r) + np.maximum(0, h), 5, 250).astype(np.int32); t[~inside] = 0
        folder = D + f"structure/site/{name}/"; os.makedirs(folder, exist_ok=True)
        for f in glob.glob(folder + "*.nbt"): os.remove(f)
        self.blocks = connect(self.blocks); tiles, info = {}, []
        for (x, y, z), b in self.blocks.items():
            if b[0] == "air": continue
            if b[0].startswith("minecraft:"): b = (b[0][10:], b[1])
            tiles.setdefault((x // TILE, z // TILE), {})[x, y, z] = b
        people = {}
        for e in self.entities: people.setdefault((int(e[0]) // TILE, int(e[2]) // TILE), []).append(e)
        for (tx, tz), blocks in sorted(tiles.items()):
            ents = people.get((tx, tz), []); lo = min(min(p[1] for p in blocks), *(int(e[1]) for e in ents)) if ents else min(p[1] for p in blocks); hi = max(max(p[1] for p in blocks), *(int(e[1]) + 2 for e in ents)) if ents else max(p[1] for p in blocks)
            ox, oz = tx * TILE, tz * TILE; b = Build(min(TILE, w - ox), hi - lo + 1, min(TILE, d - oz), clear=False)
            b.blocks = {(x - ox, y - lo, z - oz): v for (x, y, z), v in blocks.items()}; b.nbt = {(x - ox, y - lo, z - oz): v for (x, y, z), v in self.nbt.items() if x // TILE == tx and z // TILE == tz}
            b.entities = [(x - ox, y - lo, z - oz, n) for x, y, z, n in ents]; n = f"{tx}_{tz}"; b.save(folder + n + ".nbt"); info.append((n, ox + M_, lo, oz + M_, *b.size))
        s = lambda q: struct.pack(">H", len(q.encode())) + q.encode()
        top = max(max(p[1] for p in self.blocks), int(h.max())) + 2
        data = struct.pack(">iii?i", W, Z, top, True, len(self.palette)) + b"".join(s(p) for p in self.palette) + struct.pack(">i", len(info)) + b"".join(s(i[0]) + struct.pack(">6i", *i[1:]) for i in info)
        gate = next((p for p, b in self.blocks.items() if b[0].endswith(":array") and dict(b[1]).get("kind") == "teleport"), None)
        end = struct.pack(">?3i", True, gate[0] + M_, gate[1], gate[2] + M_) if gate else struct.pack(">?", False)
        for (x, y, z), b in self.blocks.items():                     # these stand alone and speak for themselves
            q = b[0].split(":")[-1]
            if q in ("notice_board", "house_plaque") or q in ("testing_stone", "chronicle_stele") and dict(b[1]).get("half") == "lower": q != "house_plaque" and self.mark({"notice_board": "board", "testing_stone": "testing", "chronicle_stele": "chronicle"}[q], x, z)
            elif q == "array": self.mark("array", x, z)
            elif q.startswith("statue_"): self.mark("statue", x, z)
        marks = sorted(set(self.marks)); end += struct.pack(">i", len(marks)) + b"".join(s(k) + struct.pack(">2i", x + M_, z + M_) for k, x, z in marks); mappic.draw(name, self, M_)
        data += h.astype(">i2").tobytes() + m.tobytes() + blend.astype(np.uint8).tobytes() + t.astype(np.uint8).tobytes() + end
        os.makedirs(D + "site", exist_ok=True); open(D + f"site/{name}.bin", "wb").write(gzip.compress(data, mtime=0))
        return f"{name}: {w}x{d}, {len(self.blocks)} blocks, {len(self.entities)} people, {len(info)} tiles"

# --- Filling a quarter with houses -------------------------------------------------------------
def quarter(s, x1, z1, x2, z2, styles, shops=.25, pitch=31, rich=0.0, trees=("willow", "blossom")):
    """Rows of houses along narrow lanes. Whatever stays free becomes gardens."""
    r = s.rng
    for z0 in range(z1, z2 - 12, pitch):
        lane = min(z0 + 14, z2 - 3); s.land(x1, lane, x2, lane + 2, styles[0].pave); s.used[lane:lane + 3, x1:x2 + 1] = True
        for front in (0, 2):
            x = x1
            while x < x2 - 9:
                st = r.choice(styles); kind = r.random(); done = False
                for w in sorted((7, 9, 11, 13), key=lambda _: r.random()):
                    d = r.choice((6, 7, 8))
                    if kind < shops: b = shop(w, max(6, d - 1), st, r.choice(SHOPS), r.random() < .3)
                    elif kind < shops + .25: b = hall(w, d + 1, st, 4, upper=(2, 2), furnish=home, lamps=r.random() < .5)
                    else: b = hall(w, d, st, 3 + (r.random() < .5), furnish=home, lamps=r.random() < .5)
                    if x + b.size[0] > x2 + 1: continue
                    z = lane - b.size[2] if front == 0 else lane + 3
                    if z >= z1 and z + b.size[2] <= z2 + 1 and s.put(b, x, z, front, apart=True):
                        x += b.size[0] + 2; done = True
                        if r.random() < .3: citizen(s, x - 2 - b.size[0] // 2, int(s.h[lane, x - 3]) + 1, lane + 1, 3 if r.random() < .2 else 0, 0)
                        break
                if not done: x += 1
        for x in range(x1 + 5, x2 - 2, 14):
            if s.rng.random() < .8: s.lamp(x, lane + (x // 14 % 2) * 2, styles[0])
    for x in range(x1 + 3, x2 - 2, 3):
        for z in range(z1 + 3, z2 - 2, 3):
            if s.free(x - 2, z - 2, 5, 5) and r.random() < .5: s.tree(r.choice(trees), x, z)

def row(s, x, z1, z2, face, styles, shops=.7):
    """Shops along the edge of an avenue. face: the side the doors look to, east or west."""
    z = z1; r = s.rng
    while z < z2 - 9:
        st = r.choice(styles)
        for w in sorted((9, 11, 13, 7), key=lambda _: r.random()):
            b = shop(w, 7, st, r.choice(SHOPS), r.random() < .6) if r.random() < shops else hall(w, 8, st, 4, upper=(2, 3), furnish=tavern)
            if z + b.size[0] > z2 + 1: continue
            if s.put(b, x if face == "west" else x - b.size[2] + 1, z, 1 if face == "west" else 3, apart=True): z += b.size[0] + 2; break
        else: z += 1

def crowd(s, x1, z1, x2, z2, n, realm=0):
    for _ in range(n * 6):
        if n <= 0: return
        x, z = s.rng.randint(x1, x2), s.rng.randint(z1, z2); y = int(s.h[z, x])
        if any((x, y + k, z) in s.blocks for k in (1, 2)): continue
        citizen(s, x, y + 1, z, s.rng.choice((0, 0, 0, 0, 0, 0, 2, 3)), realm + (s.rng.random() < .15)); n -= 1

def testing_stone(s, x, y, z):
    """Where the young find out what heaven gave them. y is the ground."""
    for a in range(x - 2, x + 3):
        for b in range(z - 2, z + 3):
            if (a, y + 1, b) in s.blocks or (a, y + 2, b) in s.blocks: raise ValueError(f"something stands where the testing stone belongs: {a}, {b}")
    s.fill(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, E + "carved_marble"); s.used[z - 2:z + 3, x - 2:x + 3] = True
    for t in range(-2, 3):                                          # one step all around, a stone lantern on every corner
        for a, b, f in ((x + t, z - 2, "south"), (x + t, z + 2, "north"), (x - 2, z + t, "east"), (x + 2, z + t, "west")): s.set(a, y + 1, b, E + "stone_lantern", facing="south") if abs(t) == 2 else s.stairs(a, y + 1, b, MARBLE + "_stairs", f)
    for i, half in enumerate(("lower", "upper")): s.set(x, y + 2 + i, z, E + "testing_stone", half=half, element="none", lit="0")

def canal(s, x1, z1, x2, z2, style, depth=4):
    s.land(x1, z1, x2, z2, ["gravel", "sand", "clay"], -depth, True)
    s.fill(x1, -depth + 1, z1, x2, -1, z2, "water", level="0")
    b = full(style.base)
    for z in (z1 - 1, z2 + 1): s.fill(x1 - 1, -depth, z, x2 + 1, 0, z, b); s.fill(x1 - 1, 1, z, x2 + 1, 1, z, rail(style))
    for x in (x1 - 1, x2 + 1): s.fill(x, -depth, z1, x, 0, z2, b); s.fill(x, 1, z1, x, 1, z2, rail(style))
    for _ in range((x2 - x1) * (z2 - z1) // 26):
        x, z = s.rng.choice((s.rng.randint(x1, x2), s.rng.randint(x1, x2))), s.rng.choice((z1, z1 + 1, z2 - 1, z2)); s.set(x, 0, z, "lily_pad")

def chronicle(s, x, z, reach=14):
    """A stone that tells the history of the place, on the free spot next to x, z."""
    W, D_ = s.size[0], s.size[2]
    for a, b in sorted(((a, b) for a in range(max(2, x - reach), min(W - 2, x + reach + 1)) for b in range(max(2, z - reach), min(D_ - 2, z + reach + 1))), key=lambda q: (q[0] - x) ** 2 + (q[1] - z) ** 2):
        y = int(s.h[b, a])
        if np.ptp(s.h[b - 1:b + 3, a - 1:a + 2]) == 0 and not any((a + i, y + k, b + j) in s.blocks for i in (-1, 0, 1) for j in (-1, 0, 1, 2) for k in range(1, 5)) and not any(s.blocks.get((a, y + k, b), ("air",))[0] != "air" for k in range(1, 9)):
            side = to_road(s, a, b)
            for i in (-1, 0, 1):
                for j in (-1, 0, 1): s.set(a + i, y, b + j, E + "carved_flagstones")
            for i, half in enumerate(("lower", "upper")): s.set(a, y + 1 + i, b, E + "chronicle_stele", half=half, facing=side)
            s.used[b - 1:b + 2, a - 1:a + 2] = True; return
    raise ValueError(f"no room for a chronicle near {x}, {z}")

# --- Settlements -------------------------------------------------------------------------------
def village(HOUSE=HOUSE, trees=None, seed=4):
    s = Site(65, 65, seed=seed); s.swap = trees or {}; c = 32; path = ["dirt_path", "dirt_path", "coarse_dirt", "gravel"]
    s.land(c - 1, 0, c + 1, 64, path, use=True); s.land(0, 34, 64, 36, path, use=True)
    s.paste(gate(HOUSE, 7), c - 6, 0, 60); s.land(c - 6, 60, c + 6, 64, use=True)
    for (x, z, t) in ((14, 19, 0), (37, 18, 0), (14, 38, 2), (37, 38, 2), (52, 18, 0)): s.place(hall(s.rng.choice((7, 9)), 7, HOUSE, 3, furnish=home, lamps=False), x, z, t)
    s.place(shop(9, 7, HOUSE, "food"), 37, 0, 1)
    pavilion(s, c - 8, 0, 56, 3, HOUSE); s.used[50:62, 18:30] = True
    for x0, z0, w, d in ((2, 1, 24, 13), (1, 40, 11, 21), (51, 39, 12, 22), (50, 1, 13, 14)):      # fields with a ditch
        for x in range(x0, x0 + w):
            for z in range(z0, z0 + d):
                if x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1): s.set(x, 0, z, "coarse_dirt"); continue
                if (z - z0) % 5 == 2: s.set(x, 0, z, "water", level="0"); continue
                s.set(x, 0, z, "farmland", moisture="7"); crop = ("wheat", "carrots", "beetroots", "potatoes")[(x0 + (z - z0) // 5) % 4]; s.set(x, 1, z, crop, age="3" if crop == "beetroots" else "7")
        s.used[z0:z0 + d, x0:x0 + w] = True; dummy(s, x0 + w // 2, 1, z0 + d // 2 - 1)
    for x, z in ((29, 30), (35, 40), (29, 12), (35, 52), (20, 33), (46, 37)): s.lamp(x, z, HOUSE)
    for x, z in ((46, 52), (14, 33), (30, 5), (44, 58), (27, 45)): s.tree("willow" if x % 2 else "blossom", x, z)
    for x, z in ((40, 31), (13, 38)): s.fill(x, 1, z, x + 1, 1, z, "hay_block", axis="y"); s.set(x, 2, z, "hay_block", axis="y")
    statue(s, c - 4, 42, "marsh" if HOUSE is MARSH else "fort" if HOUSE is FORT else "jade" if HOUSE is HERBS else "plain", 0, "east"); chronicle(s, c - 4, 31); board(s, c + 5, 40); crowd(s, 6, 32, 58, 38, 9); citizen(s, c, 1, 57, 1, 0); [s.mob(x, 1, 44, k) for x, k in ((28, "pig"), (36, "chicken"), (29, "chicken"))]
    return s

def town(heaven=False, look=None, seed=8, realm=None):
    name_ = look or ("sky" if heaven else "plain")
    W = 105; s = Site(W, W, seed=seed); s.floating = heaven; c = W // 2
    st = SKY if heaven else TOWN; mix = [SKY, SKY, HEAVEN] if heaven else [TOWN, HOUSE, HOUSE]; realm = realm if realm is not None else 2 if heaven else 0
    if look: st, mix, s.swap = LOOKS[look].st, LOOKS[look].mix, LOOKS[look].trees
    canal(s, 6, 27, W - 7, 33, st)
    low_wall(s, 1, 1, W - 2, W - 2, 0, st, 4)
    s.land(c - 4, 0, c + 4, 26, st.pave, use=True); s.land(c - 4, 34, c + 4, W - 1, st.pave, use=True); s.land(0, 60, W - 1, 66, st.pave, use=True); s.land(36, 50, 68, 76, st.pave, use=True)
    for x, z in ((c, W - 2), (c, 1)): s.fill(x - 4, 1, z, x + 4, 6, z, "air"); s.paste(gate(st, 9), x - 7, 0, z - 2)
    for x in (1, W - 2): s.fill(x, 1, 60, x, 6, 66, "air"); s.paste(gate(st, 9), x - 2, 0, 63 - 7, 1)
    bridge(s, c, 27, 33, 0, 4, st); bridge(s, 18, 27, 33, 0, 2, st); bridge(s, 86, 27, 33, 0, 2, st)
    boat(s, 28, -1, 29, "red"); boat(s, 66, -1, 30, "light_blue")
    if heaven: s.place(auction_house(2, HEAVEN, small=True), 72, 67, 2)
    s.place(inn(17, 13, 3, st), 70, 35, 1)
    s.place(inn(13, 11, 3, mix[1]), 15, 36, 0)
    if name_ in ("plain", "azure", "sky", "sky_gold"): s.place(hall(11, 7, st, 5, furnish=treasury(1 if heaven else 0, None, st, "azure" if heaven else "red"), plaque=True), 72, 4); s.mark("treasury", 79, 9)
    elif name_ == "jade": s.place(hall(11, 7, st, 5, furnish=library("sect_library", "jade"), plaque=True), 72, 4); s.mark("library", 79, 9)
    elif name_ == "fort": s.place(hall(11, 7, st, 5, furnish=dormitory("red"), plaque=True), 72, 4); s.mark("barracks", 79, 9)
    px = 18 if heaven else 86; pagoda(s, px, 0, 86, 5, 5, st); s.used[76:97, px - 10:px + 11] = True; s.land(px - 9, 77, px + 9, 95, st.pave); s.mark("temple", px, 86)
    s.set(px, 1, 97, E + "incense_burner", facing="south"); citizen(s, px - 2, 1, 96, 2, 1 + realm); citizen(s, px + 2, 1, 96, 2, realm)
    for i, (x, z) in enumerate(((37, 51), (43, 51), (58, 51), (64, 51), (37, 71), (43, 71), (58, 71), (64, 71))): stall(s, x, 0, z, CLOTH[i % 7], i, z > 63); s.used[z:z + 3, x:x + 4] = True; (merchant if i % 3 == 0 else citizen)(s, x + 1, 1, z + 1)
    statue(s, c, 63, name_, 1); s.mark("market", c, 61)
    testing_stone(s, c, 0, 55); chronicle(s, c + 7, 74); board(s, c - 7, 57); portal(s, c - 11, 0, 63)
    s.place(estate(0, mix[1]), 2, 40)
    if not heaven: s.place(estate(1, st), 5, 67, 2)
    s.place(manor(30, st), 17, 3, 3)
    row(s, c + 5, 3, 25, "west", mix); row(s, c - 5, 3, 25, "east", mix); row(s, c + 5, 77, W - 4, "west", mix); row(s, c - 5, 77, W - 4, "east", mix)
    quarter(s, 3, 3, c - 18, 25, mix, pitch=40); quarter(s, c + 18, 3, W - 4, 25, mix, pitch=40); quarter(s, 3, 67, c - 18, W - 4, mix, .3); quarter(s, 3, 36, 34, 59, mix, pitch=40)
    for z in (10, 20, 40, 48, 80, 90, 98): s.lamp(c - 4, z, st); s.lamp(c + 4, z, st)
    for x in range(10, W - 8, 13):
        if abs(x - c) > 8 and s.free(x - 1, 35, 3, 3): s.tree("willow", x, 36)
    crowd(s, 37, 50, 67, 76, 16, realm); crowd(s, c - 3, 36, c + 3, W - 5, 9, realm); crowd(s, 4, 60, W - 5, 66, 6, realm)
    for x, z in ((c - 5, W - 5), (c + 5, W - 5), (4, 59), (W - 5, 67)): citizen(s, x, 1, z, 1, 1 + realm)
    return s

def palace(s, cx, z1, z2, half, st, y=0, realm=0):
    """A walled palace: three marble steps, the great hall on top, side halls and a garden behind."""
    s.land(cx - half, z1, cx + half, z2, st.pave, y, True); low_wall(s, cx - half, z1, cx + half, z2, y, PALACE if st is not HEAVEN else HEAVEN, 6)
    s.fill(cx - 5, y + 1, z2, cx + 5, y + 8, z2, "air"); g = hall(17, 5, st, 5, upper=(1, 2), back=True, plaque=True); s.paste(g, cx - g.size[0] // 2, y, z2 - 5)
    for x in range(cx - 1, cx + 2): s.fill(x, y + 2, z2 - 4, x, y + 4, z2 + 1, "air")
    great = hall(33, 15, st, 8, upper=(5, 4), furnish=throne("", 3 + realm, st, "dragon", "gold", "city", master=False), porch=2, plaque=True, emblem="city")
    gw, gd = great.size[0], great.size[2]; gz = z1 + 9
    for i in range(3):
        k = 8 - i * 3; s.fill(cx - gw // 2 - k, y + 1 + i * 2, gz - k + 2, cx + gw // 2 + k, y + 2 + i * 2, gz + gd + k, E + "white_marble"); s.ring(cx - gw // 2 - k, y + 3 + i * 2, gz - k + 2, cx + gw // 2 + k, gz + gd + k, E + "marble_balustrade")
        s.fill(cx - 6, y + 3 + i * 2, gz + gd + k, cx + 6, y + 3 + i * 2, gz + gd + k, "air")
    s.fill(cx - 7, y + 3, gz + gd + 1, cx + 7, y + 7, gz + gd + 9, "air"); 
    for i in range(3): k = 8 - i * 3; s.fill(cx - 7, y + 1, gz + gd, cx + 7, y + 2 + i * 2, gz + gd + k - 1, E + "white_marble") if i else s.fill(cx - 7, y + 1, gz + gd, cx + 7, y + 2, gz + gd + 8, E + "white_marble")
    stairs_up(s, cx - 6, cx + 6, gz + gd + 3, y, 6, HEAVEN); s.fill(cx - 6, y + 2, gz + gd + 8, cx + 6, y + 2, gz + gd + 8, "air"); s.fill(cx - 7, y + 5, gz + gd + 2, cx + 7, y + 6, gz + gd + 2, E + "white_marble")   # closes the gap between the stairs and the hall
    s.paste(great, cx - gw // 2, y + 6, gz)
    for x, t in ((cx - half + 2, 3), (cx + half - 2, 1)):
        for z in range(gz + 2, z2 - 22, 21):
            north = z == gz + 2; b = hall(15, 7, st, 5, furnish=(treasury(2, None, st, "gold") if north else library("auction", "gold")) if t == 3 else residence("gold", "city") if north else dormitory("yellow"), plaque=True); s.paste(b, x if t == 3 else x - b.size[2] + 1, y, z, t)
    for x in (cx - 12, cx + 12):
        s.set(x, y + 1, z2 - 14, E + "incense_burner", facing="south"); s.lamp(x, z2 - 18, st); lions(s, x, x, y + 1, z2 + 2)
    for x, z in ((cx - half + 5, z2 - 7), (cx + half - 5, z2 - 7), (cx - half + 5, z1 + 5), (cx + half - 5, z1 + 5)): s.tree("blossom", x, z)
    for x, z in ((cx - 7, z2 + 2), (cx + 7, z2 + 2), (cx - 4, z2 - 12), (cx + 4, z2 - 12), (cx - 9, z2 - 20), (cx + 9, z2 - 20)): citizen(s, x, y + 1, z, 1, 2 + realm)

def portal(s, x, y, z):
    """A teleportation array that belongs to everybody, on a round floor of its own."""
    for a in range(-3, 4):
        for b in range(-3, 4):
            q = math.hypot(a, b)
            if q < 3.7: s.set(x + a, y, z + b, E + "white_marble" if 2.7 < q else "polished_deepslate"); s.used[z + b, x + a] = True
    s.set(x, y + 1, z, E + "array", {"id": E + "array", "Public": Byte(1), "Quality": "fine"}, kind="teleport", lit="true")

def city(heaven=False, look=None, seed=12, realm=None):
    W = 209; s = Site(W, W, seed=seed); c = W // 2; s.floating = heaven; realm = (3 if heaven else 0) if realm is None else realm
    name_ = look or ("sky" if heaven else "plain"); look = LOOKS[name_]; st, wall_, mix, s.swap = look.st, look.wall, look.mix, look.trees
    pave = st.pave
    city_wall(s, 2, 2, W - 3, W - 3, 0, wall_)
    s.used[:9] = s.used[-9:] = True; s.used[:, :9] = s.used[:, -9:] = True; s.used[:16, :16] = s.used[:16, -16:] = s.used[-16:, :16] = s.used[-16:, -16:] = True
    s.land(6, 6, W - 7, W - 7, pave + ["grass_block"] * 3)
    g = Build(29, 40, 11, clear=False); gatehouse(g, 14, 7, 0, wall_)
    for x, z, t in ((c - 14, W - 9, 0), (W - 10, 141 - 14, 3), (-1, 141 - 14, 1)): s.paste(g, x, 0, z, t)
    # streets
    s.land(c - 6, 95, c + 6, W - 1, pave, use=True); s.land(0, 137, W - 1, 145, pave, use=True); s.land(28, 10, 32, W - 10, pave, use=True); s.land(176, 10, 180, W - 10, pave, use=True); s.land(c - 27, 118, c + 27, 164, pave + [E + "carved_flagstones"], use=True)
    s.land(10, 77, W - 11, 82, pave, use=True); s.land(10, 94, W - 11, 97, pave, use=True)
    canal(s, 10, 84, W - 11, 92, st)
    if heaven:                                                      # a tower that touches the clouds
        s.land(c - 40, 10, c + 40, 76, pave, use=True); s.fill(c - 24, 1, 14, c + 24, 3, 62, E + "white_marble"); s.ring(c - 24, 4, 14, c + 24, 62, E + "marble_balustrade"); s.fill(c - 6, 4, 62, c + 6, 4, 62, "air"); stairs_up(s, c - 6, c + 6, 63, 0, 3, HEAVEN)
        seat, rooms = throne("", 5, HEAVEN, "dragon", "gold", "city", master=False), tower("gold", "city", True)
        def lord(h, f, n, x1, y, z1, x2, z2):                       # the lord of the city receives below and lives above; the northern door is walled up for the throne
            if f: return rooms(h, f, n, x1, y, z1, x2, z2)
            m = (x1 + x2) // 2; h.fill(m - 1, y, z1 - 1, m + 1, y + 2, z1 - 1, E + "white_plaster"); seat(h, x1, y, z1, x2, z2)
        pagoda(s, c, 3, 38, 13, 11, HEAVEN, high=7, furnish=lord)
        for x in (c - 33, c + 33):
            for z in (20, 58): pagoda(s, x, 0, z, 4, 5, SKY)
        lions(s, c - 9, c + 9, 1, 68)
        for x, z in ((c - 8, 60), (c + 8, 60), (c - 5, 70), (c + 5, 70)): citizen(s, x, 4 if z < 63 else 1, z, 1, 5)
    else: palace(s, c, 11, 74, 42, look.palace)
    for x, h in ((c, 6), (30, 2), (178, 2), (66, 2), (142, 2)): bridge(s, x, 84, 92, 0, h, st, 3 if h > 3 else 2)
    boat(s, 58, -1, 86, "dragon"); boat(s, 128, -1, 86, "dragon")
    for i, x in enumerate((40, 78, 118, 152, 190)): boat(s, x if x < 190 else 182, -1, 85 + i * 3 % 6, CLOTH[i])
    # landmarks around the market
    # Not every city has everything: that is what the roads and the arrays are for
    if name_ == "jade": s.place(hall(27, 17, st, 7, upper=(5, 4), furnish=library("sect_library", "jade"), porch=2, plaque=True), c + 28, 99); s.mark("library", c + 46, 110)
    elif name_ == "azure": s.place(inn(25, 17, 4, st), c + 28, 98)
    elif name_ == "fort": s.place(hall(27, 17, st, 6, upper=(4, 3), furnish=dormitory("red"), porch=2, plaque=True), c + 28, 99); s.mark("barracks", c + 46, 110)
    else: s.place(auction_house(2 if heaven else 1, st), c + 28, 98)
    s.place(inn(21, 13, 4, SKY if heaven else TOWN), c - 28 - 22, 108, 3); s.place(shop(13, 9, st, "herbs", True), c - 28 - 15, 152, 3)
    rich = name_ not in ("jade", "fort")
    s.place(hall(19, 15, st, 7, upper=(4, 4), furnish=treasury(2 if heaven else 1, None, st, "gold" if heaven else "red") if rich else goods("herbs" if name_ == "jade" else "smith"), porch=2, plaque=True, **({"emblem": "treasure"} if rich else {})), 33, 147, 2); s.mark("treasury" if rich else "herbs" if name_ == "jade" else "smith", 45, 158)
    px, pz = 158, 184                                                # temple quarter with the great pagoda
    s.land(px - 14, pz - 14, px + 14, pz + 14, pave, use=True); s.mark("temple", px, pz); s.mark("garden", 161, 42); s.mark("palace", c, 40); s.mark("market", c, 134); pagoda(s, px, 0, pz, 7, 7 if not heaven else 9, st, high=6); low_wall(s, px - 14, pz - 14, px + 14, pz + 14, 0, st); s.fill(px - 14, 1, pz - 2, px - 14, 5, pz + 2, "air")
    s.set(px - 11, 1, pz, E + "incense_burner", facing="west"); [citizen(s, px - 11, 1, pz + k, 2, 1 + realm) for k in (-4, 4)]
    if not heaven or True:                                          # garden with a lake
        gx, gz = 163, 42; s.land(148, 11, 175, 75, "grass_block", use=True)
        for x in range(149, 175):
            for z in range(16, 70):
                q = math.hypot((x - 161.5) / 11, (z - 42) / 24) + .08 * math.sin(x * .8) * math.cos(z * .5)
                if q < 1: s.land(x, z, x, z, "clay", -3); s.fill(x, -2, z, x, 0, z, "water", level="0"); (s.rng.random() < .05) and s.set(x, 1, z, "lily_pad")
        pavilion(s, 161, 1, 42, 4, st); s.fill(158, -3, 39, 164, 0, 45, full(st.base)); s.fill(149, 1, 41, 157, 1, 43, "dark_oak_planks"); s.fill(149, 2, 40, 157, 2, 40, E + "vermilion_railing"); s.fill(149, 2, 44, 157, 2, 44, E + "vermilion_railing")
        for x, z in ((151, 14), (171, 14), (150, 68), (172, 70), (173, 30), (150, 56), (160, 13), (161, 73)): s.tree("willow" if z % 4 else "blossom", x, z)
    ax, az = 47, 62; s.land(ax - 13, az - 13, ax + 13, az + 13, pave, use=True); arena(s, ax, 0, az, 8, st); s.mark("arena", ax, az)          # fighting stage
    for i, x in enumerate(range(c - 25, c + 22, 7)):
        for z in (120, 129, 150, 159):
            if abs(x + 1 - c) > 6: stall(s, x, 0, z, CLOTH[(i + z) % 7], i + z, z > 141, 5 if i % 3 == 1 else 4); (merchant if (i + z) % 5 == 0 else citizen)(s, x + 1, 1, z + 1, *(() if (i + z) % 5 == 0 else (0, realm)))
    row(s, c + 7, 98, 117, "west", mix); row(s, c - 7, 98, 117, "east", mix); row(s, c + 7, 165, W - 14, "west", mix); row(s, c - 7, 165, W - 14, "east", mix)
    s.place(estate(2, st), 33, 12, 1); s.place(estate(1, st), 33, 109)            # houses for sale, with their gates to the streets
    s.place(great_manor(st), 33, 172, 1)
    for x, z, t in ((10, 100, 3), (181, 100, 1), (10, 150, 3)): s.place(estate(0, mix[-1]), x, z, t)
    for a, b_, p, q in ((10, 10, 27, 76), (33, 10, 61, 48), (181, 10, 198, 76), (10, 98, 27, 136), (33, 98, c - 8, 136), (c + 8, 98, 175, 119), (181, 98, 198, 136), (10, 146, 27, 198), (33, 146, c - 22, 198), (c + 22, 164, 143, 198), (146, 146, 175, 169), (181, 146, 198, 198)): 
        for x, z in ((a + 1, b_ + 1), (a + 1, b_ + 32)):
            if p - a > 26 and s.rng.random() < .7: k = compound(21, 27, s.rng.choice(mix)); z + 27 < q and s.put(k, x, z)
        quarter(s, a, b_, p, q, mix, .3)
    for z in range(100, W - 12, 9):
        for x in (c - 6, c + 6):
            if not 117 < z < 165: s.lamp(x, z, st)
    for x in range(14, W - 12, 11):
        for z in (81, 95):
            if s.blocks.get((x, 1, z)) is None and min(abs(x - v) for v in (c, 30, 178, 66, 142)) > 7: s.tree("willow" if not heaven else "blossom", x, z)
    statue(s, c, 141, name_, 3)
    testing_stone(s, c, 0, 125); chronicle(s, c + 9, 141); board(s, c - 9, 135); portal(s, c - 17, 0, 141)
    crowd(s, c - 26, 118, c + 26, 164, 34, realm); crowd(s, c - 5, 97, c + 5, W - 12, 14, realm); crowd(s, 12, 138, W - 13, 144, 14, realm); crowd(s, 12, 94, W - 13, 97, 8, realm)
    for x, z in ((c - 5, W - 14), (c + 5, W - 14), (14, 137), (14, 145), (W - 15, 137), (W - 15, 145), (c - 20, 118), (c + 20, 164), (c - 5, 100), (c + 5, 100)): citizen(s, x, 1, z, 1, 2 + realm)
    return s

def embed(s, inner, ox, oz):
    """Puts a finished settlement into the middle of a larger one."""
    d, w = inner.h.shape; ids = np.array([s.mat(n) for n in inner.palette], np.int8)
    s.h[oz:oz + d, ox:ox + w] = inner.h; s.m[oz:oz + d, ox:ox + w] = ids[inner.m]; s.used[oz:oz + d, ox:ox + w] = True
    for (x, y, z), b in inner.blocks.items(): s.blocks[x + ox, y, z + oz] = b
    for (x, y, z), n in inner.nbt.items(): s.nbt[x + ox, y, z + oz] = n
    s.entities += [(x + ox, y, z + oz, n) for x, y, z, n in inner.entities]; s.marks += [(k, x + ox, z + oz) for k, x, z in inner.marks]

def cross_bridge(s, x1, x2, cz, half, style, arch):
    """Like bridge, from west to east."""
    n = x2 - x1; t = Build(2 * half + 1, 16, n + 7, clear=False); bridge(t, half, 3, 3 + n, 4, half, style, arch); s.paste(t, x1 - 3, -4, cz - half, 1)

def temple(s, cx, cz, r, floors, st, realm):
    s.mark("temple", cx, cz)
    s.land(cx - r - 7, cz - r - 7, cx + r + 7, cz + r + 7, st.pave, use=True); pagoda(s, cx, 0, cz, r, floors, st, high=6); low_wall(s, cx - r - 7, cz - r - 7, cx + r + 7, cz + r + 7, 0, st)
    for z in (cz - r - 7, cz + r + 7): s.fill(cx - 2, 1, z, cx + 2, 5, z, "air")
    s.set(cx, 1, cz + r + 5, E + "incense_burner", facing="south"); [citizen(s, cx + k, 1, cz + r + 5, 2, realm) for k in (-3, 3)]

def pond(s, x1, z1, x2, z2, st, rich=False):
    """A garden around a lake with a pavilion on it."""
    s.mark("garden", (x1 + x2) // 2, (z1 + z2) // 2)
    s.land(x1, z1, x2, z2, "grass_block", use=True); cx, cz, rx, rz = (x1 + x2) // 2, (z1 + z2) // 2, (x2 - x1) / 2 - 2, (z2 - z1) / 2 - 2
    for x in range(x1 + 1, x2):
        for z in range(z1 + 1, z2):
            if math.hypot((x - cx) / rx, (z - cz) / rz) + .08 * math.sin(x * .8) * math.cos(z * .5) < .9: s.land(x, z, x, z, "clay", -3); s.fill(x, -2, z, x, 0, z, "water", level="0"); (s.rng.random() < .05) and s.set(x, 1, z, "lily_pad")
    s.fill(cx - 3, -3, cz - 3, cx + 3, 0, cz + 3, full(st.base)); pavilion(s, cx, 1, cz, 4, st); s.fill(cx - 1, 1, cz + 4, cx + 1, 1, z2, "dark_oak_planks")
    for x in (cx - 2, cx + 2): s.fill(x, 2, cz + 5, x, 2, z2 - 1, E + "vermilion_railing")
    for x, z in ((x1 + 3, z1 + 3), (x2 - 3, z1 + 3), (x1 + 3, z2 - 3), (x2 - 3, z2 - 3)): s.tree("blossom" if x < cx else "willow", x, z)

def academy(s, x, z, st, color, realm):
    """Where the officials and scholars of a capital are trained: a library between two rows of rooms."""
    s.mark("library", x + 32, z + 14)
    s.land(x, z, x + 66, z + 32, st.pave, use=True); s.paste(hall(19, 13, st, 6, upper=(4, 4), furnish=library("sect_library", color), plaque=True, porch=2), x + 20, 0, z)
    for k, a in enumerate((x, x + 48)):
        for b in (z, z + 16): s.paste(hall(15, 9, st, 4, upper=(2, 2), furnish=dormitory(color), plaque=k == 0), a, 0, b)
    for i in range(5): dummy(s, x + 25 + i * 4, 1, z + 22)
    s.set(x + 33, 1, z + 28, E + "incense_burner", facing="south"); crowd(s, x + 20, z + 19, x + 46, z + 31, 8, realm)

def metropolis(inner, W, look, seed, realm, gate_z=141, wall=12):
    """A great city inside an even greater one: moat, outer town, landmarks at the corners and an outer wall."""
    s = Site(W, W, seed=seed); name_ = look; look = LOOKS[look]; st, wall_, mix, s.swap = look.st, look.wall, look.mix, look.trees; s.floating = inner.floating; pave = st.pave
    n = inner.size[0]; R = (W - n) // 2; c = W // 2; gz = gate_z + R; embed(s, inner, R, R); far = W - 1
    city_wall(s, 2, 2, W - 3, W - 3, 0, wall_, high=wall)
    s.used[:9] = s.used[-9:] = True; s.used[:, :9] = s.used[:, -9:] = True
    for a in (slice(0, 16), slice(-16, None)):
        for b in (slice(0, 16), slice(-16, None)): s.used[a, b] = True
    g = Build(33, 44, 11, clear=False); gatehouse(g, 16, 7, 0, wall_, high=wall, opening=7)
    for x, z, t in ((c - 16, W - 9, 0), (c - 16, -1, 2), (W - 10, gz - 16, 3), (-1, gz - 16, 1)): s.paste(g, x, 0, z, t)
    # avenues from the outer to the inner gates
    # Nobody comes into the inner city from the north, the palace stands there: that road ends at the one around the moat.
    for z1, z2 in ((0, R - 11), (R + n, far)): s.land(c - 6, z1, c + 6, z2, pave, use=True)
    for x1, x2 in ((0, R - 1), (R + n, far)): s.land(x1, gz - 5, x2, gz + 5, pave, use=True)
    # the moat, and a road along it
    a, b = R - 9, R + n + 8                                         # its outer edge
    for x1, z1, x2, z2 in ((a, a, b, a + 5), (a, b - 5, b, b), (a, a + 8, a + 5, b - 8), (b - 5, a + 8, b, b - 8)): canal(s, x1, z1, x2, z2, wall_)
    bridge(s, c, b - 5, b, 0, 6, wall_, 2)
    for x in (a, b - 5): cross_bridge(s, x, x + 5, gz, 5, wall_, 2)
    rings = [a - 6] + ([a - 44] if R > 80 else [])
    for q in rings:
        e = far - q
        for x1, z1, x2, z2 in ((q, q, e, q + 4), (q, e - 4, e, e), (q, q, q + 4, e), (e - 4, q, e, e)): s.land(x1, z1, x2, z2, pave, use=True)
        for t in range(q + 6, e - 5, 13):
            for x, z in ((t, q), (t, e), (q, t), (e, t)):
                if min(abs(x - c), abs(z - gz)) > 8 and (x, 1, z) not in s.blocks: s.lamp(x, z, st)
    # something worth the walk at every corner
    lo, k = 11, rings[-1] - 2 if R > 80 else rings[0] - 2; m = (lo + k) // 2; hi = far - m
    if R > 80:
        i = rings[-1] + 6; j = rings[0] - 2; size = j - i               # the large blocks between the two roads
        temple(s, i + size // 2, far - i - size // 2, 8, 9, st, realm); pond(s, far - j, i, far - i, j, st)
        ax = far - i - size // 2; s.land(ax - 15, ax - 15, ax + 15, ax + 15, pave, use=True); arena(s, ax, 0, ax, 11, st); s.mark("arena", ax, ax)
        academy(s, c - 76, i, st, "yellow" if s.floating else "red", realm); s.place(auction_house(2 if s.floating else 1, st, small=True), c + 14, i)
        for x, z in ((c + 26, far - i - 24), (c - 26 - 30, far - i - 24)): s.place(inn(21, 13, 4, st), x, z)
        for x, z in ((m, m), (hi, m), (m, hi), (hi, hi)): pagoda(s, x, 0, z, 5, 7, st); s.used[z - 8:z + 9, x - 8:x + 9] = True
    else:
        temple(s, m, hi, 4, 6, st, realm); s.land(hi - 11, hi - 11, hi + 11, hi + 11, pave, use=True); arena(s, hi, 0, hi, 8, st); s.mark("arena", hi, hi); pond(s, hi - 11, lo + 1, hi + 11, k - 1, st); temple(s, m, m, 4, 6, st, realm)
    for v, f in ((c + 7, "west"), (c - 7, "east")):
        for z1, z2 in ((14, a - 8), (b + 8, far - 14)): row(s, v, z1, z2, f, mix, .8)
    deep = min(31, rings[-1] - 10); s.place(manor(deep - 1, st, second=True), rings[-1] - deep, gz + 12, 3)       # the family that hates the one inside
    edges = [(10, rings[-1] - 1)] + ([(rings[1] + 5, rings[0] - 1)] if R > 80 else [])
    for u, v in edges:                                              # quarters on all four sides
        for z1, z2 in ((u, v), (far - v, far - u)):
            for x1, x2 in ((u, c - 8), (c + 8, far - u)):
                for x in range(x1 + 2, x2 - 24, 47):
                    if v - u > 28 and s.rng.random() < .6: s.put(compound(21, 27, s.rng.choice(mix)), x, z1)
                quarter(s, x1, z1, x2, z2, mix, .25)
        for x1, x2 in ((u, v), (far - v, far - u)):
            for z1, z2 in ((v + 6, gz - 7), (gz + 7, far - v - 6)): quarter(s, x1, z1, x2, z2, mix, .25)
    for z in range(13, W - 12, 9):
        for x in (c - 6, c + 6):
            if not a - 6 < z < b + 6 and (x, 1, z) not in s.blocks: s.lamp(x, z, st)
    big = R // 6; statue(s, c, (b + 6 + far) // 2, name_, 4)
    for z1, z2 in ((12, a - 6), (b + 6, far - 12)): crowd(s, c - 5, z1, c + 5, z2, big, realm)
    for x1, x2 in ((12, a - 6), (b + 6, far - 12)): crowd(s, x1, gz - 4, x2, gz + 4, big, realm)
    for q in rings:
        for x1, z1, x2, z2 in ((q, q, far - q, q + 4), (q, far - q - 4, far - q, far - q), (q, q, q + 4, far - q), (far - q - 4, q, far - q, far - q)): crowd(s, x1, z1, x2, z2, big // 2, realm)
    for x, z in ((c - 5, W - 14), (c + 5, W - 14), (c - 5, 13), (c + 5, 13), (14, gz - 5), (14, gz + 5), (W - 15, gz - 5), (W - 15, gz + 5)): citizen(s, x, 1, z, 1, min(5, 2 + realm))
    chronicle(s, c + 10, far - 16)
    return s

def suburbs(inner, W, look, seed, realm):
    """A town with houses outside of its old wall and a new wall around them."""
    s = Site(W, W, seed=seed); look = LOOKS[look]; st, mix, s.swap = look.st, look.mix, look.trees; s.floating = inner.floating; n = inner.size[0]; R = (W - n) // 2; c = W // 2; gz = 63 + R; far = W - 1
    embed(s, inner, R, R); low_wall(s, 1, 1, W - 2, W - 2, 0, st, 4)
    for z1, z2 in ((0, R), (R + n - 1, far)): s.land(c - 4, z1, c + 4, z2, st.pave, use=True)
    for x1, x2 in ((0, R), (R + n - 1, far)): s.land(x1, gz - 3, x2, gz + 3, st.pave, use=True); s.land(x1 if x1 > 2 else R - 4, 4, x1 + 4 if x1 > 2 else R, far - 4, st.pave, use=True)
    for x, z in ((c, W - 2), (c, 1)): s.fill(x - 4, 1, z, x + 4, 6, z, "air"); s.paste(gate(st, 9), x - 7, 0, z - 2)
    for x in (1, W - 2): s.fill(x, 1, gz - 3, x, 6, gz + 3, "air"); s.paste(gate(st, 9), x - 2, 0, gz - 7, 1)
    for x in (11, far - 11): pagoda(s, x, 0, 12, 3, 5, st); s.used[5:20, x - 7:x + 8] = True
    for z1, z2 in ((3, R - 1), (R + n, far - 3)): quarter(s, 3, z1, c - 6, z2, mix, .35); quarter(s, c + 6, z1, far - 3, z2, mix, .35)
    for x1, x2 in ((3, R - 5), (R + n + 4, far - 3)): quarter(s, x1, R + 2, x2, gz - 5, mix); quarter(s, x1, gz + 5, x2, R + n - 2, mix)
    for z in (8, 16, far - 8, far - 16): s.lamp(c - 4, z, st); s.lamp(c + 4, z, st)
    for z1, z2 in ((4, R - 2), (R + n + 2, far - 4)): crowd(s, c - 3, z1, c + 3, z2, 5, realm); crowd(s, 6, z1, far - 6, z2, 10, realm)
    for x, z in ((c - 5, far - 4), (c + 5, far - 4), (4, gz - 4), (far - 4, gz + 4)): citizen(s, x, 1, z, 1, 1 + realm)
    return s

# --- Sects -------------------------------------------------------------------------------------
def faces(s, style, keep=()):
    """Where paved land drops, the edge gets a wall and a balustrade."""
    paved = {s.mat(n) for n in style.pave}; b, d_, w = full(style.base), *s.h.shape
    for z in range(d_):
        for x in range(w):
            if s.m[z, x] not in paved or not s.paved[z, x]: continue
            h = int(s.h[z, x]); low = min(int(s.h[q, p]) for p, q in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)) if 0 <= p < w and 0 <= q < d_)
            if h - low < 2: continue
            for y in range(max(low - 1, h - 40), h + 1): s.set(x, y, z, b if (h - y) % 8 != 1 else E + "carved_marble" if style.base == MARBLE else b)
            if s.blocks.get((x, h + 1, z)) is None and not any(k(x, z) for k in keep): s.set(x, h + 1, z, rail(style))

def mountain(s, flat, steep, seed, rock=("stone", "tuff", "stone", "cobblestone", "stone"), grass="grass_block", rough=7):
    """Everything outside of the flat areas falls away as rock and scree. flat: mask of terraces whose height is set."""
    dist, (iz, ix) = ndimage.distance_transform_edt(~flat, return_indices=True); n = s.noise(9, seed) * rough + s.noise(4, seed + 1) * rough * .5
    h = s.h[iz, ix] - np.maximum(0, dist - 1) * steep + (n - rough * .7) * np.minimum(1, dist / 4); h = np.maximum(h, 0); s.h = np.where(flat, s.h, h).astype(np.int16)
    gz, gx = np.gradient(s.h.astype(float)); slope = np.hypot(gx, gz); r = np.random.default_rng(seed).random(s.h.shape)
    ids = np.array([s.mat(q) for q in rock], np.int8)[(r * len(rock)).astype(int)]; s.m = np.where(flat, s.m, np.where((slope < 1.3) | (slope < 2.4) & (r < .35), s.mat(grass), ids)).astype(np.int8)

def monument(b, x, y, z, what, size, solid=0, facing="south"):
    """One of the mod's great signs and blades. solid: how many blocks of it nobody can walk through."""
    b.set(x, y, z, E + what, facing=facing, size=str(size)); solid and b.fill(x, y + 1, z, x, y + solid, z, E + "monument_core")

STATUES = {"plain": "sword", "jade": "sage", "azure": "lotus", "fort": "general", "marsh": "sage", "sky": "lotus", "sky_gold": "dragon", "dawn": "dragon", "star": "general"}
def statue(s, x, z, look, size, facing="south", base=None):
    """Somebody who is remembered here, as tall as the place can afford: 2, 4, 7, 11, 16 or 24 blocks."""
    y = int(s.h[z, x]); r = (1, 1, 2, 3, 4, 6)[size]; base = base or LOOKS[look].st.base; tall = (2, 4, 7, 11, 16, 24)[size]; b = (0, 0, 1, 2, 3, 4)[size]; k = (0, 0, 0, 1, 1, 2)[size]
    s.fill(x - r, y + 1, z - r, x + r, y + 1, z + r, full(base)); s.used[z - r - 1:z + r + 2, x - r - 1:x + r + 2] = True
    if size > 1:
        for t in range(-r, r + 1):
            for a, c, f in ((x + t, z - r, "south"), (x + t, z + r, "north"), (x - r, z + t, "east"), (x + r, z + t, "west")):
                if abs(t) < r: s.stairs(a, y + 1, c, base + "_stairs", f)
        for a in (x - r, x + r):
            for c in (z - r, z + r): s.set(a, y + 1, c, E + "carved_flagstones"); s.set(a, y + 2, c, E + "stone_lantern", facing="south")
    s.fill(x - b, y + 2, z - b, x + b, y + 2 + tall // 14, z + b, E + "monument_core"); s.fill(x - k, y + 2, z - k, x + k, y + 1 + int(tall * .82), z + k, E + "monument_core")
    s.set(x, y + 2, z, E + "statue_" + STATUES[look], facing=facing, size=str(size))

def brazier(s, x, z, style):
    y = int(s.h[z, x]); soul = "soul" in style.lamp; s.fill(x, y + 1, z, x, y + 2, z, full(style.base)); s.set(x, y + 3, z, "soul_campfire" if soul else "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")

def sect(name, W, style, levels, tree, centre, realm=0, wall=None, seed=3, extra=None, mountains=None, floating=False, bed_color="white", people=24):
    """The common plan: gate, outer court with halls on both sides, stairs, inner court, great hall, and the master's tower.
    levels: heights of outer court, inner court, hall terrace and tower terrace."""
    D_ = W + 20 if mountains else W; s = Site(W, D_, seed=seed); s.floating = floating; c = W // 2; a, b, h3, h4 = levels; in_ = 24 if mountains else 5
    z4, z3, z2, z1 = D_ - in_, D_ - in_ - int((D_ - 2 * in_) * .37), in_ + int((D_ - 2 * in_) * .40), in_ + int((D_ - 2 * in_) * .15)
    pave = style.pave; garden = ["grass_block", "grass_block", "moss_block"]; flat = np.zeros(s.h.shape, bool)
    def terrace(x1, z_1, x2, z_2, h): s.land(x1, z_1, x2, z_2, pave, h); flat[z_1:z_2 + 1, x1:x2 + 1] = True
    n2, n3, n4 = (0, 6, 16) if mountains else (0, 4, 10)
    terrace(in_, z3, W - 1 - in_, z4, a); terrace(in_ + n2, z2, W - 1 - in_ - n2, z3 - 1, b); terrace(in_ + n3, z1, W - 1 - in_ - n3, z2 - 1, h3); terrace(in_ + n4, in_, W - 1 - in_ - n4, z1 - 1, h4)
    path = 5
    for zz, lo, hi in ((z3, a, b), (z2, b, h3)):
        if hi > lo: stairs_up(s, c - path, c + path, zz, lo, hi - lo, style)
    s.paved = flat.copy()
    if mountains: mountains(s, flat, dict(c=c, z1=z1, z2=z2, z3=z3, z4=z4, a=a, b=b, h3=h3, h4=h4, in_=in_))
    if a and mountains: stairs_up(s, c - path, c + path, z4 + 1, 0, a, style); s.h[z4 + 1:z4 + 1 + a + 4, c - path - 1:c + path + 2] = 0; s.m[z4 + 1:, c - path - 1:c + path + 2] = s.mat(pave[0])
    # gate and walls
    if wall: city_wall(s, 2, 2, W - 3, D_ - 3, 0, style, high=wall); g = Build(29, 40, 11, clear=False); gatehouse(g, 14, 7, 0, style, high=wall); s.paste(g, c - 14, 0, D_ - 9)
    else:
        s.paste(gate(style, 13), c - 9, a, z4 - 4)
        if not mountains and not floating: low_wall(s, 1, 1, W - 2, D_ - 2, 0, style, 4); s.fill(c - 6, 1, D_ - 2, c + 6, 6, D_ - 2, "air")
    # outer court: dormitories in rows, a training ground, the fighting stage
    i0 = in_ + (4 if wall else 1); room = z4 - z3; r = s.rng
    for side in (0, 1):
        for k, z in enumerate(range(z3 + int(b - a) // 3 + 1, z4 - 14, 17)):
            for depth in range(2):
                q = hall(11, 8, style, 4, upper=(2, 2) if depth == 0 else None, furnish=dormitory(bed_color) if (k + depth) % 3 else tavern, plaque=depth == 1); x = i0 + depth * (q.size[2] + 2) if side == 0 else W - 1 - i0 - depth * (q.size[2] + 2) - q.size[2] + 1
                if (x + q.size[2] < c - 14 if side == 0 else x > c + 14): s.paste(q, x, a, z, 3 if side == 0 else 1); s.used[z:z + q.size[0], x:x + q.size[2]] = True
    zc = (z3 + max(b - a, 0) + z4) // 2
    for x in (c - 11, c + 11):
        for z in range(zc - 8, zc + 12, 5): s.lamp(x, z, style) if z % 2 else brazier(s, x, z, style)
    for i, x in enumerate((c - 9, c - 7, c + 7, c + 9)): dummy(s, x, a + 1, zc - 6)
    testing_stone(s, c, a, zc); portal(s, c + 9, a, z4 - 11); s.mark("gate", c, z4 - 4); s.mark("court", c, zc)
    # inner court: the heart of the sect, library and treasury on both sides
    zi = (z2 + max(h3 - b, 0) + z3) // 2; centre(s, c, b, zi, style)
    lib = hall(17, 11, style, 5, upper=(3, 3), furnish=library("sect_library"), plaque=True, porch=2); s.paste(lib, in_ + n2 + (6 if wall else 2), b, zi - 10, 3)
    mess = hall(25 if W > 180 else 17, 13 if W > 180 else 11, style, 5, upper=(4, 4), furnish=treasury(2 if floating else 1, name, style, SECT_COLOR[name], keeper=4 if floating else 2), plaque=True, porch=2, emblem="treasure"); s.paste(mess, W - 1 - in_ - n2 - (6 if wall else 2) - mess.size[2] + 1, b, zi - 10, 1)
    for x in (c - 14, c + 14): brazier(s, x, z3 - 4, style); s.set(x, b + 1, zi, E + "incense_burner", facing="south")
    # the great hall and two pagodas
    gd = z2 - z1; big = W > 140
    hall_ = hall(35 if big else 27, min(17, gd - 12 - max(0, h4 - h3) // 2) | 1, style, 9 if big else 7, upper=(5, 5) if big else (4, 4), furnish=throne(name, 5 if floating else 2, style, THRONE[name], SECT_COLOR[name], name), porch=2, plaque=True, emblem=name)
    hz = z2 - 5 - hall_.size[2]; s.paste(hall_, c - hall_.size[0] // 2, h3, hz); lions(s, c - 7, c + 7, h3 + 1, z2 - 3)
    for x in (in_ + n3 + 8, W - 1 - in_ - n3 - 8):
        if abs(x - c) > hall_.size[0] // 2 + 7: pagoda(s, x, h3, hz + hall_.size[2] // 2, 4, 5 if big else 4, style)
    # the master's tower
    s.mark("palace", c, (z1 + z2) // 2); s.mark("library", in_ + n2 + 8, zi); s.mark("treasury", W - 10 - in_ - n2, zi); zt = (in_ + z1) // 2; s.mark("tower", c, zt); pagoda(s, c, h4, zt, 6 if big else 5, 7 if big else 5, style, high=6, furnish=tower(SECT_COLOR[name], name, True, "sect_library"))
    # the way up to it: behind the hall if there is room to walk, otherwise one flight on each side of the hall
    flights = [(c, path)] if hz - z1 >= h4 - h3 + 2 else [(c + k * (hall_.size[0] // 2 + 6), 3) for k in (-1, 1)]
    for x, half in flights: stairs_up(s, x - half, x + half, z1, h3, h4 - h3, style); s.used[z1 - 3:z1 + h4 - h3 + 3, x - half - 1:x + half + 2] = True
    # the master's house and a garden pavilion next to the tower, where the terrace is wide enough
    left, right = in_ + n4 + (5 if wall else 1), min(x - half for x, half in flights) - 2
    if (w := min(21, right - left - 4) - (1 - min(21, right - left - 4) % 2)) >= 11 and z1 - in_ >= 16:
        s.paste(hall(w, min(9, z1 - in_ - 7) | 1 if (z1 - in_) > 16 else 9, style, 5, furnish=residence(SECT_COLOR[name], name, bed_color), plaque=True), left, h4, in_ + (4 if wall else 1)); s.used[in_:z1, left:left + w + 4] = True
        pavilion(s, W - 1 - left - 7, h4, zt, 4, style); s.used[zt - 5:zt + 6, W - 1 - left - 12:W - left] = True
    clear = lambda x, z: abs(x - c) <= path + 1 and any(abs(z - q) <= 1 for q in (z2 - 1, z3 - 1, z4)) or abs(z - z1 + 1) <= 1 and any(abs(x - q) <= half + 1 for q, half in flights)
    faces(s, style, (clear,))
    if extra: extra(s, dict(c=c, z1=z1, z2=z2, z3=z3, z4=z4, a=a, b=b, h3=h3, h4=h4, in_=in_, zc=zc, zi=zi))
    # trees where nothing stands
    for _ in range(W * 2):
        x, z = r.randrange(4, W - 4), r.randrange(4, D_ - 4); y = int(s.h[z, x])
        if s.used[z - 1:z + 2, x - 1:x + 2].any() or abs(x - c) < 9 or np.ptp(s.h[z - 2:z + 3, x - 2:x + 3]) > 3 or any((x + p, y + k, z + q) in s.blocks for p in (-2, -1, 0, 1, 2) for q in (-2, -1, 0, 1, 2) for k in (1, 2, 5)): continue
        s.tree(tree, x, z)
    # people
    lift = 3 if floating else 0
    person(s, c + 3, b + 1, zi + 11, name, 1, 2 + (lift and 2))
    spots = [(c + r.randint(-12, 12), a, zc + r.randint(-9, 9)) for _ in range(people // 2)] + [(c + r.randint(-13, 13), b, zi + r.randint(6, 12)) for _ in range(people // 4)] + [(c + r.choice((-5, 5)), h3, z2 - 4), (c + r.choice((-4, 4)), a, z4 - 6)] * (people // 12)
    for x, y, z in spots:
        if not any((x, y + k, z) in s.blocks for k in (1, 2)): person(s, x, y + 1, z, name, 0, lift + r.randrange(2))
    return s

def azure_cloud():
    def peaks(s, flat, p):
        W, D_ = s.size[0], s.size[2]; yy, xx = np.mgrid[0:D_, 0:W]; pillars = [(12, p["zc" if "zc" in p else "z4"] - 20, 10, p["a"]), (W - 13, p["z3"] + 14, 10, p["a"]), (13, p["z2"] + 8, 11, p["b"]), (W - 14, p["z2"] + 4, 11, p["b"]), (W - 15, p["z1"] + 7, 12, p["h3"])]
        near = flat.copy(); mountain(s, near, 2.6, 5)
        for x, z, r, h in pillars:                                   # needles of rock with a building on each
            q = np.hypot(xx - x, zz_ := yy - z); m = (q < r + .8 * np.sin(np.arctan2(zz_, xx - x) * 5)) & ~flat; s.h[m] = h; s.m[m] = s.mat("grass_block")
            ring = (q >= r) & (q < r + 3) & ~flat & ~m; s.h[ring] = np.maximum(s.h[ring], (h * (1 - (q[ring] - r) / 3) * .8).astype(int)); s.m[ring] = s.mat("stone")
        s.pillars = pillars
        # the peak behind the tower
        q = np.hypot((xx - p["c"]) / 1.5, yy - 6); cone = p["h4"] + 46 * np.clip(1 - q / 17, 0, 1) ** .7 + 5 * s.noise(6, 9); top = (q < 17) & ~flat; s.h[top] = np.maximum(s.h[top], cone[top]); s.m[top] = np.where(cone[top] > p["h4"] + 30, s.mat("snow_block"), s.mat("stone"))
    def more(s, p):
        W = s.size[0]
        for i, (x, z, r, h) in enumerate(s.pillars):
            if i % 2: pavilion(s, x, h, z, 4, AZURE)
            else: pagoda(s, x, h, z, 3, 3, AZURE)
            s.used[max(0, z - 6):z + 7, max(0, x - 6):x + 7] = True
            edge = p["in_"] + (6 if i == 4 else 0) if x < W // 2 else W - 1 - p["in_"] - (6 if i == 4 else 0); lo, hi = sorted((x + (5 if x < W // 2 else -5), edge)); target = z
            for x_ in range(lo, hi + 1):                            # hanging bridges
                sag = -1 if lo + 3 < x_ < hi - 3 else 0
                for k in (-1, 0, 1): s.set(x_, h + sag, target + k, "spruce_planks") if s.h[target, x_] < h + sag else None
                for k in (-2, 2): s.set(x_, h + 1 + sag, target + k, "spruce_fence") if s.h[target, x_] < h else None; s.set(x_, h + sag, target + k, "spruce_planks") if s.h[target, x_] < h + sag else None
                s.fill(x_, h + 1, target - 2, x_, h + 1, target + 2, "air") if s.h[target, x_] >= h else None
        n = s.noise(11, 77)                                          # a sea of clouds below the terraces
        for z in range(0, s.size[2]):
            for x in range(0, W):
                for y, k in ((int(p["a"] * .45), .60), (int(p["a"] * .45) + 1, .72)):
                    if n[z, x] > k and s.h[z, x] < y and (x, y, z) not in s.blocks and abs(x - p["c"]) > 9: s.set(x, y, z, E + "cloud")
    def founder(s, c, y, z, st): s.fill(c - 4, y + 1, z - 4, c + 4, y + 1, z + 4, E + "white_marble"); s.fill(c - 3, y + 2, z - 3, c + 3, y + 2, z + 3, E + "carved_marble"); monument(s, c, y + 3, z, "great_cloud_sword", 5, 18)
    return sect("azure_cloud", 157, AZURE, (18, 26, 36, 46), "pine", founder, mountains=peaks, extra=more, bed_color="light_blue", people=30)

def thousand_shadows():
    def blade(s, c, y, z, st):
        for x in range(c - 9, c + 10):
            for zz in range(z - 9, z + 10):
                q = math.hypot(x - c, zz - z)
                if 5 < q < 8.6: s.land(x, zz, x, zz, "deepslate", y - 2); s.fill(x, y - 1, zz, x, y, zz, "water", level="0")
        s.fill(c - 1, y, z + 5, c + 1, y, z + 9, "polished_deepslate"); s.fill(c - 3, y + 1, z - 3, c + 3, y + 1, z + 3, "polished_blackstone_bricks"); monument(s, c, y + 2, z, "great_shadow_fang", 5, 18); [s.set(c + a, y + 2, z + b, E + "candle_stand", facing="south") for a in (-3, 3) for b in (-3, 3)]
    return sect("thousand_shadows", 129, SHADOW, (0, 3, 8, 14), "ghost", blade, bed_color="purple", seed=5)

def crimson_moon():
    def moon(s, c, y, z, st):
        for x in range(c - 12, c + 13):
            for zz in range(z - 11, z + 12):
                q = math.hypot(x - c, zz - z)
                if q < 8: s.land(x, zz, x, zz, "blackstone", y - 2); s.set(x, y - 1, zz, "crying_obsidian" if q < 2 else "shroomlight"); s.set(x, y, zz, "red_stained_glass")
                elif q < 9.5: s.set(x, y + 1, zz, "polished_blackstone_brick_slab", type="bottom", waterlogged="false")
        s.fill(c - 1, y - 1, z - 1, c + 1, y + 1, z + 1, "polished_blackstone_bricks"); s.set(c, y + 2, z, E + "bronze_brazier", facing="south"); monument(s, c, y + 11, z, "floating_crimson_moon", 5)
        for x, zz in ((c - 10, z - 9), (c + 10, z - 9), (c - 10, z + 9), (c + 10, z + 9)): s.fill(x, y + 1, zz, x, y + 5, zz, "polished_basalt", axis="y"); s.set(x, y + 6, zz, E + "bronze_brazier", facing="south")
    def cages(s, p):
        for x0 in (p["c"] - 40, p["c"] + 32):
            z0 = p["z4"] - 12; s.fill(x0, 1, z0, x0 + 8, 5, z0 + 8, "air"); s.ring(x0, 1, z0, x0 + 8, z0 + 8, "iron_bars", 4); s.fill(x0, 5, z0, x0 + 8, 5, z0 + 8, "blackstone_slab", type="bottom", waterlogged="false")
    return sect("crimson_moon", 145, CRIMSON, (0, 5, 11, 18), "blood", moon, wall=10, extra=cages, bed_color="red", seed=6, people=30)

def iron_mountain():
    def forge(s, c, y, z, st):
        s.fill(c - 9, y + 1, z - 9, c + 9, y + 1, z + 9, "polished_blackstone_bricks"); s.fill(c - 8, y + 2, z - 8, c + 8, y + 10, z + 8, "air")
        for x in (c - 7, c, c + 7):
            for zz in (z - 7, z, z + 7):
                if (x, zz) != (c, z): s.fill(x, y + 2, zz, x, y + 7, zz, st.pillar, axis="y")
        s.ring(c - 7, y + 8, z - 7, c + 7, z + 7, "polished_blackstone_bricks"); s.roof(c - 10, y + 9, z - 10, c + 10, z + 10, st.roof, layers=6, lamps=st.lamp); s.roof(c - 6, y + 15, z - 6, c + 6, z + 6, st.roof, lamps=False)
        for x, zz in ((c - 4, z - 4), (c + 3, z - 4), (c + 3, z + 4), (c - 4, z + 4)): s.fill(x, y + 13, zz, x, y + 15, zz, st.pillar, axis="y")
        s.fill(c - 2, y + 2, z - 2, c + 2, y + 2, z + 2, "polished_blackstone_bricks"); s.fill(c - 1, y + 2, z - 1, c + 1, y + 2, z + 1, "lava", level="0")
        for x, zz in ((c - 5, z), (c + 5, z)): s.set(x, y + 2, zz, E + "spirit_forge"); s.set(x, y + 2, zz + 3, "anvil", facing="north"); s.set(x, y + 2, zz - 3, "blast_furnace", facing="south", lit="true")
        for x in (c - 13, c + 13): s.fill(x - 1, y + 1, z + 8, x + 1, y + 1, z + 10, "polished_blackstone_bricks"); monument(s, x, y + 2, z + 9, "great_mountain_hammer", 3, 8)
    return sect("iron_mountain", 137, IRON, (0, 4, 9, 16), "pine", forge, wall=12, bed_color="gray", seed=7, people=30)

def hundred_herbs():
    def cauldron(s, c, y, z, st):
        pavilion(s, c, y + 1, z, 6, st, 6); s.set(c, y + 2, z, E + "alchemy_cauldron")
        for x, zz in ((c - 3, z), (c + 3, z), (c, z - 3)): s.set(x, y + 2, zz, E + "alchemy_cauldron")
    def gardens(s, p):
        c, r = p["c"], s.rng; herbs = ("spirit_grass", "moon_orchid", "jade_shoot", "cloud_ginseng", "fire_lily")
        for i, (x0, z0) in enumerate((x, z) for z in (p["zc"] - 10, p["zc"] + 1) for x in (c - 22, c + 14)):
            y = p["a"]; s.fill(x0 - 1, y + 1, z0 - 1, x0 + 9, y + 1, z0 + 8, "air"); s.ring(x0 - 1, y + 1, z0 - 1, x0 + 9, z0 + 8, E + "city_brick_slab", type="bottom", waterlogged="false"); s.land(x0, z0, x0 + 8, z0 + 7, "moss_block")
            for x in range(x0, x0 + 9):
                for z in range(z0, z0 + 8):
                    if z == z0 + 3: s.set(x, y, z, "water", level="0")
                    elif r.random() < .6: s.set(x, y + 1, z, E + herbs[i % 5])
    return sect("hundred_herbs", 129, HERBS, (0, 3, 7, 12), "blossom", cauldron, extra=gardens, bed_color="green", seed=9)

def nine_heavens():
    def well(s, c, y, z, st):
        for x in range(c - 11, c + 12):
            for zz in range(z - 11, z + 12):
                q = math.hypot(x - c, zz - z)
                if q < 10: s.land(x, zz, x, zz, "smooth_quartz", y - 3); s.fill(x, y - 2, zz, x, y, zz, "water", level="0"); (s.rng.random() < .06) and s.set(x, y + 1, zz, "lily_pad")
                elif q < 11: s.set(x, y + 1, zz, E + "marble_balustrade")
        s.fill(c - 2, y - 2, z - 2, c + 2, y + 1, z + 2, E + "white_marble"); monument(s, c, y + 2, z, "great_dawn_sword", 5, 18)
    def falls(s, p):                                                # water runs down from terrace to terrace on both sides
        W = s.size[0]
        for z, hi, lo in ((p["z1"], p["h4"], p["h3"]), (p["z2"], p["h3"], p["b"]), (p["z3"], p["b"], p["a"])):
            for m in (p["c"] - 26, p["c"] + 26):
                for x in range(m - 2, m + 3):
                    s.set(x, hi + 1, z - 1, "air"); s.set(x, hi, z - 1, "water", level="0"); s.set(x, hi, z - 2, "water", level="0"); s.set(x, hi - 1, z - 1, E + "white_marble"); s.set(x, hi - 1, z - 2, E + "white_marble")
                    for y in range(lo + 1, hi + 1): s.set(x, y, z, "water", level="8")
                    for k in range(5): s.land(x, z + k, x, z + k, "smooth_quartz", lo - 2); s.fill(x, lo - 1, z + k, x, lo, z + k, "water", level="0"); s.fill(x, lo + 1, z + k, x, lo + 3, z + k, "air") if k else None
                s.set(m - 3, hi + 1, z - 1, E + "carved_marble"); s.set(m + 3, hi + 1, z - 1, E + "carved_marble")
        for x in (p["c"] - 52, p["c"] + 52): pagoda(s, x, p["a"], p["z4"] - 14, 5, 7, SKY)
    return sect("nine_heavens", 201, HEAVEN, (0, 10, 22, 34), "blossom", well, floating=True, extra=falls, bed_color="yellow", seed=10, people=54)

def fallen_palace():
    """The home of a sect that somebody ended long ago."""
    s = sect("nine_heavens", 129, HEAVEN, (0, 6, 14, 22), "pine", lambda s, c, y, z, st: monument(s, c + 2, y + 1, z, "great_dawn_sword", 5, 18), floating=True, seed=13, people=0)
    for q in [q for q, b in s.blocks.items() if "testing_stone" in b[0]]: del s.blocks[q]
    s.entities = []; W, Z = s.size[0], s.size[2]; r = np.random.default_rng(3); n = [ndimage.zoom(r.random((Z // 9 + 3, W // 9 + 3)), 9, order=1)[:Z, :W] for _ in range(2)]
    gone = ("tile_", "lattice", "bracket", "painted", "lantern", "planks", "bed", "bookshelf", "chest", "barrel", "plaque", "railing", "door", "lightning", "carpet", "candle", "lectern", "table", "ladder", "curtain", "scroll", "shelf", "cushion", "chair", "bench", "desk", "vase", "bonsai", "screen", "heap", "pedestal", "canopy", "emblem", "brazier", "candle", "drum", "bell", "throne", "rug")
    for (x, y, z), (name, props) in list(s.blocks.items()):
        above = y - int(s.h[z, x])
        if (x, y, z) in s.nbt or any(g in name for g in gone) or above > 1 and "great_" not in name and "monument" not in name and "gold_block" not in name and "leaves" not in name and "log" not in name and n[0][z, x] * 1.15 + (.25 if "pillar" in name else 0) < .30 + above * .035 + s.rng.random() * .07: s.blocks.pop((x, y, z)); s.nbt.pop((x, y, z), None)
        elif name.endswith("white_marble") and s.rng.random() < .3: s.blocks[x, y, z] = (s.rng.choice(("mossy_cobblestone", "cracked_stone_bricks", "calcite", "diorite")), ())
    c = W // 2
    for _ in range(26):                                             # torn cloth, still waving
        x, z = s.rng.randrange(20, W - 20), s.rng.randrange(20, Z - 20); y = int(s.h[z, x]) + 1
        if (x, y, z) not in s.blocks:
            t = s.rng.randrange(4, 9); s.fill(x, y, z, x, y + t, z, "quartz_pillar", axis="y")
            for k in range(1, s.rng.randrange(4, 8)): s.set(x + k, y + t - k // 2 - (k > 4), z, "orange_wool" if k < 4 else "orange_carpet")
    ids = [s.mat(q) for q in ("grass_block", "moss_block", "mossy_cobblestone")]; w = n[1] > .52; s.m[w] = np.array(ids, np.int8)[r.integers(0, 3, int(w.sum()))]
    for x, z in ((c - 9, 24), (c + 9, 24), (c, 50), (c - 30, 60), (c + 30, 60), (c - 16, 100)): y = int(s.h[z, x]); s.fill(x, y + 1, z, x, y + 2, z, "air"); s.chest(x, y + 1, z, "spirit_ruin", seal=3 if abs(x - c) == 30 or z == 100 else 0)
    for x, z, q in ((c, 47, 5), (c - 12, 62, 4), (c + 12, 62, 3), (c - 8, 95, 4), (c + 8, 95, 3), (c, 110, 3), (c, 27, 5)): y = int(s.h[z, x]); s.fill(x, y + 1, z, x, y + 3, z, "air"); s.mob(x, y + 1, z, E + "rogue_cultivator", Realm=q)
    return s

# name: (builder, weight, biomes here, normal biomes, how rough the land may be, what kind of settlement: names and histories depend on it)
MEADOWS = ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:cherry_grove"]; DRY = ["#minecraft:is_savanna", "minecraft:desert"]; WET = ["minecraft:swamp", "minecraft:mangrove_swamp"]
def new(name): import places; return places.PLANS[name]()
PLACES = {"village": (village, 5, ["plum_valley", "jade_lakes", "bamboo_sea"], ["#minecraft:is_taiga", "minecraft:plains", "minecraft:meadow"], 16, "village"),
          "village_jade": (lambda: village(HERBS, {"willow": "blossom"}, 21), 4, ["plum_valley", "bamboo_sea"], ["minecraft:forest", "minecraft:birch_forest", "minecraft:flower_forest"], 18, "village"),
          "village_fort": (lambda: village(FORT, LOOKS["fort"].trees, 22), 4, ["ashen_wasteland"], DRY + ["minecraft:windswept_gravelly_hills"], 24, "village"),
          "village_marsh": (lambda: village(MARSH, LOOKS["marsh"].trees, 23), 4, ["blood_marsh"], WET, 18, "village"),
          "town": (town, 4, ["plum_valley", "jade_lakes", "bamboo_sea"], MEADOWS, 24, "town"),
          "town_jade": (lambda: town(look="jade", seed=31), 4, ["plum_valley", "bamboo_sea"], ["minecraft:forest", "minecraft:birch_forest", "minecraft:flower_forest"], 24, "town"),
          "town_azure": (lambda: town(look="azure", seed=32), 4, ["jade_lakes"], ["#minecraft:is_taiga", "minecraft:snowy_plains"], 24, "town"),
          "town_fort": (lambda: town(look="fort", seed=33), 4, ["ashen_wasteland"], DRY, 28, "town"),
          "town_marsh": (lambda: town(look="marsh", seed=34), 4, ["blood_marsh"], WET, 24, "town"),
          "great_city": (city, 3, ["plum_valley", "jade_lakes"], ["minecraft:plains", "minecraft:savanna"], 34, "city"),
          "great_city_jade": (lambda: city(look="jade", seed=41), 3, ["plum_valley", "bamboo_sea"], ["minecraft:forest", "minecraft:birch_forest"], 34, "city"),
          "great_city_azure": (lambda: city(look="azure", seed=42), 3, ["jade_lakes"], ["#minecraft:is_taiga", "minecraft:snowy_plains"], 34, "city"),
          "great_city_fort": (lambda: city(look="fort", seed=43), 3, ["ashen_wasteland"], DRY, 40, "city"),
          "lake_village": (lambda: new("lake_village"), 4, ["jade_lakes", "plum_valley"], ["minecraft:plains", "minecraft:forest", "#minecraft:is_taiga"], 18, "village"),
          "hill_village": (lambda: new("hill_village"), 4, ["plum_valley", "ashen_wasteland"], ["minecraft:meadow", "#minecraft:is_savanna", "minecraft:sunflower_plains"], 20, "village"),
          "river_town": (lambda: new("river_town"), 4, ["jade_lakes", "plum_valley"], ["minecraft:plains", "#minecraft:is_taiga", "minecraft:birch_forest"], 24, "town"),
          "temple_town": (lambda: new("temple_town"), 4, ["bamboo_sea", "plum_valley"], ["minecraft:forest", "minecraft:meadow", "minecraft:sunflower_plains"], 24, "town"),
          "harbour_city": (lambda: new("harbour_city"), 3, ["jade_lakes", "plum_valley"], ["minecraft:plains", "#minecraft:is_taiga"], 34, "city"),
          "garrison_city": (lambda: new("garrison_city"), 3, ["ashen_wasteland"], DRY + ["minecraft:plains"], 38, "city"),
          "garden_city": (lambda: new("garden_city"), 3, ["bamboo_sea", "plum_valley"], ["minecraft:forest", "minecraft:birch_forest", "minecraft:sunflower_plains"], 34, "city"),
          "azure_cloud": (azure_cloud, 4, ["cloud_pillars"], ["minecraft:windswept_hills", "minecraft:meadow", "minecraft:stony_peaks", "minecraft:windswept_forest"], 170, ""),
          "thousand_shadows": (thousand_shadows, 4, ["bamboo_sea"], ["minecraft:bamboo_jungle", "minecraft:jungle", "minecraft:dark_forest"], 34, ""),
          "crimson_moon": (crimson_moon, 4, ["blood_marsh"], ["minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:badlands"], 34, ""),
          "iron_mountain": (iron_mountain, 4, ["ashen_wasteland"], ["#minecraft:is_savanna", "minecraft:desert", "minecraft:windswept_gravelly_hills"], 45, ""),
          "hundred_herbs": (hundred_herbs, 4, ["jade_lakes", "plum_valley"], ["minecraft:flower_forest", "minecraft:birch_forest"], 34, "")}
SKY_LAND = ["heavenly_plains", "maple_sea", "star_forest", "thunder_peaks"]
ABOVE = {"nine_heavens": (nine_heavens, 3, SKY_LAND, [], 90, ""), "sky_market": (lambda: suburbs(town(True), 153, "sky", 51, 2), 4, SKY_LAND, [], 90, "town"),
         "sky_market_gold": (lambda: suburbs(town(True, "sky_gold", 35), 153, "sky_gold", 52, 2), 4, ["maple_sea", "thunder_peaks"], [], 90, "town"), "fallen_palace": (fallen_palace, 2, SKY_LAND, [], 80, "")}
# Too large for one building of the game, so they are built from nine starts. name: (as above, spacing, separation, distance of the starts in chunks)
GIANTS = {"imperial_capital": ((lambda: metropolis(city(seed=61), 305, "plain", 62, 0), 1, ["plum_valley", "jade_lakes", "bamboo_sea"], MEADOWS + ["minecraft:savanna"], 60, "capital"), 84, 44, 7),
          "sky_city": ((lambda: metropolis(city(True, seed=63), 305, "sky", 64, 3), 1, SKY_LAND, [], 120, "city"), 58, 40, 7),
          "sky_capital": ((lambda: metropolis(city(True, "sky_gold", 65, 3), 401, "sky_gold", 66, 4, wall=16), 1, SKY_LAND, [], 140, "capital"), 104, 60, 9),
          # in Open Heaven, always in the middle of its land, see open/HeavenMap.java
          "open_capital": ((lambda: metropolis(city(look="dawn", seed=81, realm=4), 305, "dawn", 82, 4), 1, ["heaven_city"], [], 60, "capital"), 160, 159, 7)}
# In the Star Sea. One star in every 64 chunks, always in the middle of its square, so the grid leaves nothing to chance. name: (as above, site file, floating)
STARS = {"star_harbour": ((lambda: city(look="star", seed=71, realm=3), 1, ["star_harbour"], [], 40, "city"), "star_harbour", False), "star_ruin": ((None, 1, ["star_broken"], [], 90, ""), "fallen_palace", True)}
BUILT = {n: v[0] for n, v in STARS.items() if v[0][0]}
ALL = {**PLACES, **ABOVE, **{n: v[0] for n, v in STARS.items()}, **{n: v[0] for n, v in GIANTS.items()}}

def make(name):
    Build.made = 0
    if name.startswith("hidden_"): import hidden; return hidden.PLANS[name]().save(name)
    return ALL[name][0]().save(name)
def hidden_names(): return ["hidden_" + n for n in ("garden", "swords", "moon", "star")]

def data(salt):
    def structure(n, floating, grid=None, site=None, world=None):
        _, _, ours, normal, rough, kind = ALL[n]
        write_json(D + f"tags/worldgen/biome/has_structure/{n}.json", {"values": [E + b for b in ours] + normal})
        write_json(D + f"worldgen/structure/{n}.json", {"type": E + "site", "biomes": f"#{E}has_structure/{n}", "step": "top_layer_modification", "terrain_adaptation": "none", "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}},
                   "site": site or n, "rough": rough, "lowest": 100 if floating else 64, "floating": floating, "kind": kind, **({"world": world} if world else {}), **({"grid": grid} if grid else {})})
    def places(name, grid, avoid, entries):
        write_json(D + f"worldgen/structure_set/{name}.json", {"placement": {"type": E + "spread", **grid, "avoid": [{"other_set": E + o, "chunk_count": n} for o, n in avoid]}, "structures": [{"structure": E + n, "weight": w} for n, w in entries]})
    # large ones first: whatever is smaller keeps out of their way
    giants = {}
    for n, (_, spacing, separation, step) in GIANTS.items(): giants[n] = {"spacing": spacing, "separation": separation, "salt": salt(n), "step": step}; structure(n, n.startswith("sky"), giants[n], world="heaven" if n.startswith("open") else None)
    places("imperial_capital", giants["imperial_capital"], [], [("imperial_capital", 1)]); places("sky_capital", giants["sky_capital"], [], [("sky_capital", 1)]); places("sky_city", giants["sky_city"], [("sky_capital", 26)], [("sky_city", 1)]); places("open_capital", giants["open_capital"], [], [("open_capital", 1)])
    for group, extra, spacing, separation, around, floating in (("great_places", [("sealed_gate", 3)], 24, 16, [("imperial_capital", 20)], False), ("spirit_places", [], 25, 16, [("sky_capital", 23), ("sky_city", 20)], True)):
        group_ = ABOVE if floating else PLACES
        for n in group_: structure(n, floating)
        places(group, {"spacing": spacing, "separation": separation, "salt": salt(group)}, around, [(n, v[1]) for n, v in group_.items()] + extra)

    for n, (_, site, floating) in STARS.items(): structure(n, floating, site=site, world="stars"); places(n, {"spacing": 64, "separation": 63, "salt": salt(n)}, [], [(n, 1)])

def run(only=()):
    """Builds only what has changed since the last time."""
    here = os.path.dirname(os.path.abspath(__file__)); key = hashlib.sha1(b"".join(open(os.path.join(here, f), "rb").read() for f in ("sites.py", "murim.py", "estates.py", "build.py", "structures.py", "interiors.py", "hidden.py", "places.py", "mappic.py"))).hexdigest(); stamp = "build/sites.txt"
    names = list(only) or [*(n for n in ALL if ALL[n][0]), *hidden_names()]
    if not only and os.path.exists(stamp) and open(stamp).read() == key and all(os.path.exists(D + f"site/{n}.bin") for n in names): return
    with ProcessPoolExecutor(min(8, len(names))) as pool:
        for line in pool.map(make, names): print(line)
    if not only: os.makedirs("build", exist_ok=True); open(stamp, "w").write(key)

if __name__ == "__main__": run(sys.argv[1:])
