"""A small building kit that writes Minecraft structure files. y=0 is the ground layer that replaces the surface."""
import gzip, math, os, random, struct

# --- NBT ---
class Byte(int): pass
class Double(float): pass
class IntArray(tuple): pass
def _s(x): b = x.encode("utf8"); return struct.pack(">H", len(b)) + b
def _t(v): return 11 if isinstance(v, IntArray) else 1 if isinstance(v, (Byte, bool)) else 3 if isinstance(v, int) else 6 if isinstance(v, Double) else 5 if isinstance(v, float) else 8 if isinstance(v, str) else 9 if isinstance(v, (list, tuple)) else 10
def _p(v):
    t = _t(v)
    if t == 1: return struct.pack(">b", int(v))
    if t == 3: return struct.pack(">i", v)
    if t == 5: return struct.pack(">f", v)
    if t == 6: return struct.pack(">d", v)
    if t == 8: return _s(v)
    if t == 11: return struct.pack(f">i{len(v)}i", len(v), *v)
    if t == 9: return bytes([_t(v[0]) if v else 0]) + struct.pack(">i", len(v)) + b"".join(_p(x) for x in v)
    return b"".join(bytes([_t(x)]) + _s(k) + _p(x) for k, x in v.items()) + b"\0"

AIR = ("air", ())
M = "endlessheavens:"
TURN = {"north": "east", "east": "south", "south": "west", "west": "north"}

class Build:
    made = 0   # so that two houses of the same size are not furnished alike
    def __init__(self, w, h, d, clear=True):
        self.size = (w, h, d)
        self.blocks, self.nbt, self.entities = {}, {}, []
        Build.made += 1; self.rng = random.Random(w * 31 + d + Build.made * 7919)
        if clear: self.fill(0, 1, 0, w - 1, h - 1, d - 1, "air")

    def set(self, x, y, z, name, nbt=None, **props):
        if not all(0 <= c < s for c, s in zip((x, y, z), self.size)): return
        self.blocks[x, y, z] = (name, tuple(sorted(props.items())))
        self.nbt.pop((x, y, z), None)
        if nbt: self.nbt[x, y, z] = nbt

    def fill(self, x1, y1, z1, x2, y2, z2, name, **props):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, self.rng.choice(name) if isinstance(name, list) else name, **props)

    def ring(self, x1, y, z1, x2, z2, name, height=1, **props):
        self.fill(x1, y, z1, x2, y + height - 1, z1, name, **props); self.fill(x1, y, z2, x2, y + height - 1, z2, name, **props)
        self.fill(x1, y, z1, x1, y + height - 1, z2, name, **props); self.fill(x2, y, z1, x2, y + height - 1, z2, name, **props)

    def chest(self, x, y, z, loot, facing="south", seal=0):
        kind = "bronze" if loot == "tomb" else "iron" if loot in ("bandit", "battlefield", "smith") else "jade" if loot.startswith("spirit_") else "lacquer"
        self.set(x, y, z, M + kind + "_chest", {"id": M + "treasure_chest", "LootTable": "endlessheavens:chests/" + loot, **({"Seal": seal} if seal else {})}, facing=facing, type="single", waterlogged="false")

    def mob(self, x, y, z, id, **nbt):
        self.entities.append((x + .5, y, z + .5, {"id": id if ":" in id else "minecraft:" + id, "PersistenceRequired": Byte(1), **nbt}))

    def lantern(self, x, y, z, name="lantern", hanging=True): self.set(x, y, z, name, hanging=str(hanging).lower(), waterlogged="false")

    def stairs(self, x, y, z, name, facing, shape="straight", half="bottom"):
        self.set(x, y, z, name, facing=facing, shape=shape, half=half, waterlogged="false")

    def roof(self, x1, y, z1, x2, z2, name, ridge=None, layers=99, lamps=True, gable=True):
        """A curved roof: two flat rows of eaves, then the steep part. Long roofs end in a gable with a ridge, square ones in a point.
        The coordinates are the outer edge of the eaves."""
        if ":" not in name: return self.plain_roof(x1, y, z1, x2, z2, name, ridge, layers, lamps)
        s, e = name + "_stairs", name + "_eaves"
        w, d = x2 - x1 + 1, z2 - z1 + 1
        n = (min(w, d) + 1) // 2; along_x = w >= d
        g = max(3, n // 2 + 1) if gable and abs(w - d) >= 2 and n >= 4 and layers >= n else 99
        def slope(i, x, z, facing, shape="straight"):
            yy = y + max(0, i - 1)
            self.stairs(x, yy, z, e if i < 2 else s, facing, shape, "top" if i == 1 else "bottom")
        def top_line(ax, az, bx, bz, yy, ends, open_=False):
            """Closes the roof with a ridge."""
            for x in range(ax, bx + 1):
                for z in range(az, bz + 1):
                    if open_ and (x in (ax, bx) if bx > ax else z in (az, bz)): self.set(x, yy - 1, z, "stripped_dark_oak_log", axis="x" if bx > ax else "z")   # the end of the ridge beam shows below the gable
                    else: self.set(x, yy - 1, z, full(name))
                    self.set(x, yy, z, name + "_ridge", facing="north" if bx > ax else "east")
            if ends and bx > ax: self.set(ax, yy, az, name + "_ridge_end", facing="west"); self.set(bx, yy, bz, name + "_ridge_end", facing="east")
            elif ends and bz > az: self.set(ax, yy, az, name + "_ridge_end", facing="north"); self.set(bx, yy, bz, name + "_ridge_end", facing="south")
            elif ends: self.set(ax, yy, az, "gold_block" if n > 6 or "gold" in name else M + "city_brick_wall"); n > 6 and self.set(ax, yy + 1, az, "lightning_rod", facing="up", powered="false", waterlogged="false")
        for i in range(min(layers, n)):
            yy = y + max(0, i - 1); a, b, c, f = x1 + i, z1 + i, x2 - i, z2 - i
            if i >= g:
                lo, hi = (x1 + g - 1, x2 - g + 1) if along_x else (z1 + g - 1, z2 - g + 1)
                p, q = (b, f) if along_x else (a, c)
                if p == q: top_line(*((lo, p, hi, p) if along_x else (p, lo, p, hi)), yy, True, True); break
                for t in range(lo, hi + 1):
                    if along_x: slope(i, t, p, "south"); slope(i, t, q, "north")
                    else: slope(i, p, t, "east"); slope(i, q, t, "west")
                for r in range(p + 1, q):
                    for t in (lo + 1, hi - 1): self.set(*((t, yy, r) if along_x else (r, yy, t)), M + "vermilion_wall")
                if q == p + 1:
                    for t in range(lo, hi + 1):
                        for r in (p, q): self.set(*((t, yy + 1, r) if along_x else (r, yy + 1, t)), name + "_slab", type="bottom", waterlogged="false")
                continue
            if a == c or b == f: top_line(a, b, c, f, yy, True); break
            for x in range(a + 1, c): slope(i, x, b, "south"); slope(i, x, f, "north")
            for z in range(b + 1, f): slope(i, a, z, "east"); slope(i, c, z, "west")
            slope(i, a, b, "south", "outer_left"); slope(i, c, b, "south", "outer_right"); slope(i, a, f, "north", "outer_right"); slope(i, c, f, "north", "outer_left")
        if lamps:
            for x, z in ((x1 + 1, z1 + 1), (x2 - 1, z1 + 1), (x1 + 1, z2 - 1), (x2 - 1, z2 - 1)): self.lantern(x, y - 1, z, lamps if isinstance(lamps, str) else M + "paper_lantern")

    def plain_roof(self, x1, y, z1, x2, z2, name, ridge=None, layers=99, lamps=True):
        """A hipped roof with raised corners. The coordinates are the outer edge of the eaves."""
        s = name + "_stairs"
        for i in range(layers):
            a, b, c, d = x1 + i, z1 + i, x2 - i, z2 - i
            if a > c or b > d: break
            if a == c or b == d or (c - a < 2 or d - b < 2):
                self.fill(a, y + i, b, c, y + i, d, (ridge or name) + "_slab", type="bottom", waterlogged="false")
                break
            for x in range(a + 1, c): self.stairs(x, y + i, b, s, "south"); self.stairs(x, y + i, d, s, "north")
            for z in range(b + 1, d): self.stairs(a, y + i, z, s, "east"); self.stairs(c, y + i, z, s, "west")
            self.stairs(a, y + i, b, s, "south", "outer_left"); self.stairs(c, y + i, b, s, "south", "outer_right")
            self.stairs(a, y + i, d, s, "north", "outer_right"); self.stairs(c, y + i, d, s, "north", "outer_left")
            self.fill(a + 1, y + i, b + 1, c - 1, y + i, d - 1, "spruce_planks" if i == 0 else "air")
        for x, z in ((x1, z1), (x2, z1), (x1, z2), (x2, z2)):   # the upturned corners
            self.set(x, y + 1, z, name + "_slab", type="bottom", waterlogged="false")
            if lamps: self.set(x, y - 1, z, "chain", axis="y", waterlogged="false"); self.lantern(x, y - 2, z)

    def paste(self, other, x, y, z, turns=0):
        """Copies another building in, turned clockwise by quarter turns."""
        w, _, d = other.size
        def place(px, pz):
            for _ in range(turns % 4): px, pz = None, None
        def rot(px, pz):
            cw, cd = w, d
            for _ in range(turns % 4): px, pz = cd - 1 - pz, px; cw, cd = cd, cw
            return px, pz
        def rotf(px, pz):
            cw, cd = w, d
            for _ in range(turns % 4): px, pz = cd - pz, px; cw, cd = cd, cw
            return px, pz
        for (px, py, pz), (name, props) in other.blocks.items():
            props = dict(props)
            for _ in range(turns % 4):
                if props.get("facing") in TURN: props["facing"] = TURN[props["facing"]]
                if props.get("axis") in ("x", "z"): props["axis"] = "z" if props["axis"] == "x" else "x"
                if "rotation" in props: props["rotation"] = str((int(props["rotation"]) + 4) % 16)
            rx, rz = rot(px, pz)
            self.set(x + rx, y + py, z + rz, name, other.nbt.get((px, py, pz)), **props)
        for ex, ey, ez, nbt in other.entities:
            rx, rz = rotf(ex, ez)
            self.entities.append((x + rx, y + ey, z + rz, nbt))

    def save(self, path):
        palette, index, out = [], {}, []; self.blocks = connect(self.blocks)
        for pos, (name, props) in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
            key = (name, props)
            if key not in index:
                index[key] = len(palette)
                entry = {"Name": name if ":" in name else "minecraft:" + name}
                if props: entry["Properties"] = {k: str(v) for k, v in props}
                palette.append(entry)
            out.append(b"\x09\0\3pos\3\0\0\0\3" + struct.pack(">3i", *pos) + b"\3\0\5state" + struct.pack(">i", index[key]) + (b"\x0a\0\3nbt" + _p(self.nbt[pos]) if pos in self.nbt else b"") + b"\0")
        ents = [{"pos": [Double(x), Double(y), Double(z)], "blockPos": [int(x), int(y), int(z)], "nbt": n} for x, y, z, n in self.entities]
        root = {"DataVersion": 3955, "size": list(self.size), "palette": palette, "entities": ents}
        body = _p(root)[:-1] + b"\x09\0\6blocks\x0a" + struct.pack(">i", len(out)) + b"".join(out) + b"\0"
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as f: f.write(gzip.compress(b"\x0a\0\0" + body, mtime=0))

# --- What depends on the neighbours: structures are placed without asking them ---
SIDES = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
WALLS = ("city_brick_wall", "marble_balustrade")
def _short(n): return n.split(":")[-1]
def _fence(n): return n.endswith("fence") or n == "vermilion_railing"
def _wall(n): return n in WALLS or n.endswith("_wall") and n not in ("vermilion_wall",) and "torch" not in n
def _window(n): return n in ("lattice_window", "dark_lattice_window")
def _sturdy(n): return n.endswith(("planks", "bricks", "_log", "_wood", "pillar", "plaster", "_block", "tiles", "beam", "marble", "stone", "andesite", "diorite", "granite", "deepslate", "vermilion_wall", "_wool", "terracotta", "concrete", "basalt", "blackstone", "bookshelf", "tuff", "obsidian"))
def connect(blocks):
    """Joins fences, walls and bars, and turns windows along the wall they stand in. Only blocks that say nothing about it themselves."""
    out, at = {}, lambda x, y, z: _short(blocks.get((x, y, z), ("air", ()))[0])
    for (x, y, z), (name, props) in blocks.items():
        n = _short(name)
        if _window(n) and not any(k == "axis" for k, _ in props):
            def score(dx, dz):
                sum_ = 0
                for s in (-1, 1):                                  # past other windows until something else comes
                    for i in range(1, 8):
                        q = at(x + dx * s * i, y, z + dz * s * i)
                        if not _window(q): sum_ += 3 + (i > 1) if _sturdy(q) else (i > 1); break
                return sum_
            props = (("axis", "x" if score(1, 0) >= score(0, 1) else "z"),)
        elif not props and (_fence(n) or n.endswith("_pane") or n == "iron_bars" or _wall(n)):
            wall, p = _wall(n), {}
            for side, (dx, dz) in SIDES.items():
                q = at(x + dx, y, z + dz); joined = _sturdy(q) or (_fence(q) if _fence(n) else _wall(q) or q == "iron_bars" or q.endswith("_pane")) or "fence_gate" in q
                over = at(x, y + 1, z); p[side] = str(joined).lower() if not wall else "none" if not joined else "tall" if _sturdy(over) or _wall(over) and _wall(at(x + dx, y + 1, z + dz)) else "low"
            if wall: a = [p[s] != "none" for s in ("north", "south", "west", "east")]; p["up"] = str(not (a[0] == a[1] and a[2] == a[3] and a[0] != a[2]) or at(x, y + 1, z) != "air").lower()
            props = tuple(sorted({**p, "waterlogged": "false"}.items()))
        out[x, y, z] = (name, props)
    return out

# --- Parts used by many buildings ---
def full(name):
    """The full block that belongs to stairs and slabs of this name."""
    return name + "_planks" if name in ("dark_oak", "spruce", "oak", "crimson") else name + "s" if name.endswith(("brick", "tile")) else name

class Style:
    def __init__(self, roof, pillar, wall, trim, base="stone_brick", floor="spruce_planks", lamp=M + "paper_lantern", banner="red", window=M + "lattice_window", beam=M + "painted_beam", accent=None, pave=None):
        self.roof, self.pillar, self.wall, self.trim, self.base, self.floor, self.lamp, self.banner = roof, pillar, wall, trim, base, floor, lamp, banner
        self.window, self.beam, self.accent = window, beam, accent or wall
        self.pave = pave or [M + "flagstones", M + "flagstones", M + "flagstones", "andesite"]

CITY, MARBLE = M + "city_brick", M + "white_marble"
TOWN = Style(M + "gray_tile", M + "vermilion_pillar", M + "white_plaster", "dark_oak", base=CITY)
RICH = Style(M + "gray_tile", M + "vermilion_pillar", M + "vermilion_wall", "dark_oak", base=MARBLE, floor="dark_oak_planks")
PALACE = Style(M + "gold_tile", M + "gilded_pillar", M + "vermilion_wall", "dark_oak", base=MARBLE, floor="polished_andesite", lamp=M + "palace_lantern", banner="yellow")
HOUSE = Style(M + "gray_tile", M + "lacquer_pillar", M + "timbered_plaster", "spruce", base=CITY, beam="stripped_dark_oak_log")
AZURE = Style(M + "azure_tile", M + "lacquer_pillar", M + "white_plaster", "spruce", base=MARBLE, floor="polished_andesite", banner="light_blue")
HERBS = Style(M + "jade_tile", "stripped_cherry_log", M + "white_plaster", "cherry", base=CITY, floor="cherry_planks", banner="green")
IRON = Style(M + "gray_tile", M + "lacquer_pillar", M + "city_bricks", "dark_oak", base="polished_blackstone_brick", floor="polished_andesite", banner="gray", beam="polished_blackstone_bricks")
CRIMSON = Style(M + "crimson_tile", M + "lacquer_pillar", "polished_blackstone_bricks", "crimson", base="blackstone", floor="polished_blackstone", lamp="soul_lantern", banner="black", beam="stripped_crimson_stem", pave=["polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "polished_blackstone", "polished_blackstone_bricks"])

def hall(w, d, style, height=4, upper=None, furnish=None, lamps=True, porch=0, back=False, plaque=False, open_front=False, emblem=None):
    """A hall on a raised base with its entrance to the south. w and d are the walls; the roof reaches 2 further out.
    upper=(inset, height) adds another storey. porch=2 puts a row of columns around the walls.
    Inside coordinates start at (3 + porch, 2, 3 + porch)."""
    o = 2 + porch
    b = Build(w + 2 * o, 2 * height + (min(w, d) + 2 * o) // 2 + (upper[1] * 2 + 4 if upper else 0) + 12, d + 2 * o + 1, clear=False)
    x1, z1, x2, z2 = o, o, w + o - 1, d + o - 1
    b.fill(1, 1, 1, w + 2 * o - 2, 1, d + 2 * o - 2, full(style.base))
    b.fill(x1, 1, z1, x2, 1, z2, style.floor)
    b.fill(x1, 2, z1, x2, height + 1, z2, "air")
    b.ring(x1, 2, z1, x2, z2, style.wall, height)
    b.ring(x1, height + 1, z1, x2, z2, style.beam)
    mid = (x1 + x2) // 2
    def posts(a, c, step=4):
        """The same distances from both ends, so that every front is symmetric."""
        half = [a + i for i in range(0, (c - a) // 2 - 1, step)]
        return sorted({*half, *(c + a - v for v in half)})
    px, pz = posts(x1, x2), posts(z1, z2)
    for x in px:
        for z in (z1, z2): b.fill(x, 2, z, x, height, z, style.pillar, axis="y")
    for z in pz:
        for x in (x1, x2): b.fill(x, 2, z, x, height, z, style.pillar, axis="y")
    for x in range(x1 + 1, x2):
        for z in (z1, z2):
            if x not in px and (x - 1 not in px or x + 1 not in px): b.fill(x, 3, z, x, height, z, style.window)
    for z in range(z1 + 1, z2):
        for x in (x1, x2):
            if z not in pz and (z - z1) % 4 == 2: b.fill(x, 3, z, x, min(4, height), z, style.window)
    b.fill(mid - 1, 2, z2, mid + 1, 4 if height > 3 else 3, z2, "air")
    if back: b.fill(mid - 1, 2, z1, mid + 1, 4 if height > 3 else 3, z1, "air")
    if open_front:
        b.fill(x1 + 1, 2, z2, x2 - 1, height, z2, "air")
        for x in px: b.fill(x, 2, z2, x, height, z2, style.pillar, axis="y")
    for x in range(mid - 1, mid + 2): b.stairs(x, 1, z2 + o, style.base + "_stairs", "north")
    if back:
        for x in range(mid - 1, mid + 2): b.stairs(x, 1, 0, style.base + "_stairs", "south")
    top = height + 2
    if porch:                                                        # columns, a beam on top of them, and a railing between
        c1, c2, e1, e2 = 1, w + 2 * o - 2, 1, d + 2 * o - 2
        b.ring(c1, height + 1, e1, c2, e2, style.beam)
        cols = [(x, z) for x in posts(c1, c2) for z in (e1, e2)] + [(x, z) for z in posts(e1, e2) for x in (c1, c2)]
        for x, z in cols: b.fill(x, 2, z, x, height, z, style.pillar, axis="y"); b.set(x, 1, z, M + "carved_flagstones")
        if plaque:
            for x in (mid - 2, mid + 2): b.lantern(x, height, e2, style.lamp)
    else:
        for x in px:                                                 # brackets carry the eaves
            for z, f in ((z1 - 1, "north"), (z2 + 1, "south")): b.set(x, height + 1, z, M + "bracket_set", facing=f)
        for z in pz:
            for x, f in ((x1 - 1, "west"), (x2 + 1, "east")): b.set(x, height + 1, z, M + "bracket_set", facing=f)
    if plaque: b.set(mid, height + 1, d + 2 * o - 1 if porch else z2 + 1, M + "hall_plaque", facing="south")
    X1, Z1, X2, Z2 = 0, 0, w + 2 * o - 1, d + 2 * o - 1
    b.fill(x1, top, z1, x2, top, z2, "dark_oak_planks" if upper or w > 12 else "spruce_planks")
    if upper:
        inset, up = upper
        b.roof(X1, top, Z1, X2, Z2, style.roof, layers=o + inset, lamps=lamps and style.lamp)
        a1, c1, a2, c2 = x1 + inset, z1 + inset, x2 - inset, z2 - inset
        y, high = top + 1, inset + porch + up
        b.ring(a1, y, c1, a2, c2, style.wall, high); b.ring(a1, y + high - 1, c1, a2, c2, style.beam)
        b.fill(a1 + 1, y, c1 + 1, a2 - 1, y + high - 1, c2 - 1, "air")
        for x in posts(a1, a2):
            for z in (c1, c2): b.fill(x, y, z, x, y + high - 2, z, style.pillar, axis="y")
            b.set(x, y + high - 1, c1 - 1, M + "bracket_set", facing="north"); b.set(x, y + high - 1, c2 + 1, M + "bracket_set", facing="south")
        for z in posts(c1, c2):
            for x in (a1, a2): b.fill(x, y, z, x, y + high - 2, z, style.pillar, axis="y")
        for x in range(a1 + 1, a2):
            if x not in posts(a1, a2):
                for z in (c1, c2): b.fill(x, y + high - 1 - max(1, up - 1), z, x, y + high - 2, z, style.window)
        if emblem: b.set(mid, y + high - 2, c2 + 1, M + emblem + "_emblem", facing="south", size="2"); b.blocks.pop((mid, y + high - 1, c2 + 1), None)
        b.fill(a1, y + high, c1, a2, y + high, c2, "dark_oak_planks")
        b.roof(a1 - 2, y + high, c1 - 2, a2 + 2, c2 + 2, style.roof, lamps=lamps and style.lamp)
    else:
        b.roof(X1, top, Z1, X2, Z2, style.roof, lamps=lamps and style.lamp)
    lamp = M + "paper_lantern" if "soul" in style.lamp else style.lamp   # rooms are lit warmly everywhere
    nx, nz = max(1, round((w - 2) / 6)), max(1, round((d - 2) / 6))
    for i in range(nx):
        for k in range(nz):
            x, z = x1 + 1 + round((w - 2) * (i + .5) / nx - .5), z1 + 1 + round((d - 2) * (k + .5) / nz - .5); b.lantern(x if nx > 1 else mid, height + 1, z, lamp)
    if furnish: furnish(b, x1 + 1, 2, z1 + 1, x2 - 1, z2 - 1)
    return b

def gate(style, width=9):
    """A paifang: a free-standing gate you walk through from south to north."""
    b = Build(width + 6, 15, 5, clear=False)
    c = (width + 6) // 2; h = width // 2
    for x in (c - h, c - 2, c + 2, c + h):
        tall = 8 if abs(x - c) == 2 else 6
        b.fill(x, 1, 2, x, tall, 2, style.pillar, axis="y")
        for z, f in ((1, "south"), (3, "north")): b.stairs(x, 1, z, style.base + "_stairs", f)
    b.fill(c - 1, 7, 2, c + 1, 8, 2, style.beam); b.fill(c - h + 1, 5, 2, c - 3, 6, 2, style.beam); b.fill(c + 3, 5, 2, c + h - 1, 6, 2, style.beam)
    b.set(c, 7, 3, M + "hall_plaque", facing="south"); b.set(c, 7, 1, M + "hall_plaque", facing="north")
    def cap(x1, x2, y):
        """A narrow roof with two slopes and a ridge."""
        for x in range(x1, x2 + 1):
            b.stairs(x, y, 0, style.roof + "_eaves", "south"); b.stairs(x, y, 4, style.roof + "_eaves", "north"); b.stairs(x, y, 1, style.roof + "_eaves", "south", half="top"); b.stairs(x, y, 3, style.roof + "_eaves", "north", half="top")
            b.set(x, y, 2, full(style.roof)); b.set(x, y + 1, 2, style.roof + "_ridge", facing="north")
        b.set(x1, y + 1, 2, style.roof + "_ridge_end", facing="west"); b.set(x2, y + 1, 2, style.roof + "_ridge_end", facing="east")
    cap(c - h - 2, c - 3, 7); cap(c + 3, c + h + 2, 7); cap(c - 4, c + 4, 9)
    for x in (c - 1, c + 1): b.lantern(x, 6, 2, style.lamp)
    return b

def lamp_post(b, x, z, lamp=M + "paper_lantern", y=0):
    b.set(x, y + 1, z, M + "carved_flagstones"); b.fill(x, y + 2, z, x, y + 3, z, "dark_oak_fence"); b.lantern(x, y + 4, z, lamp, hanging=False)

def cherry(b, x, z, log="cherry_log", leaves="cherry_leaves"):
    b.set(x, 0, z, "grass_block", snowy="false")
    b.fill(x, 1, z, x, 4, z, log, axis="y")
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for dy in range(4, 7):
                r = abs(dx) + abs(dz) + (dy - 4)
                if r <= 3 and (dx, dz) != (0, 0) or (dx, dz) == (0, 0) and dy > 4: b.set(x + dx, dy, z + dz, leaves, distance="1", persistent="true", waterlogged="false")
