"""A small building kit that writes Minecraft structure files. y=0 is the ground layer that replaces the surface."""
import gzip, math, os, random, struct

# --- NBT ---
class Byte(int): pass
class Double(float): pass
def _s(x): b = x.encode("utf8"); return struct.pack(">H", len(b)) + b
def _t(v): return 1 if isinstance(v, (Byte, bool)) else 3 if isinstance(v, int) else 6 if isinstance(v, Double) else 5 if isinstance(v, float) else 8 if isinstance(v, str) else 9 if isinstance(v, (list, tuple)) else 10
def _p(v):
    t = _t(v)
    if t == 1: return struct.pack(">b", int(v))
    if t == 3: return struct.pack(">i", v)
    if t == 5: return struct.pack(">f", v)
    if t == 6: return struct.pack(">d", v)
    if t == 8: return _s(v)
    if t == 9: return bytes([_t(v[0]) if v else 0]) + struct.pack(">i", len(v)) + b"".join(_p(x) for x in v)
    return b"".join(bytes([_t(x)]) + _s(k) + _p(x) for k, x in v.items()) + b"\0"

AIR = ("air", ())
TURN = {"north": "east", "east": "south", "south": "west", "west": "north"}

class Build:
    def __init__(self, w, h, d, clear=True):
        self.size = (w, h, d)
        self.blocks, self.nbt, self.entities = {}, {}, []
        self.rng = random.Random(w * 31 + d)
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

    def chest(self, x, y, z, loot, facing="south"):
        self.set(x, y, z, "chest", {"id": "minecraft:chest", "LootTable": "endlessheavens:chests/" + loot}, facing=facing, type="single", waterlogged="false")

    def mob(self, x, y, z, id, **nbt):
        self.entities.append((x + .5, y, z + .5, {"id": id if ":" in id else "minecraft:" + id, "PersistenceRequired": Byte(1), **nbt}))

    def lantern(self, x, y, z, name="lantern", hanging=True): self.set(x, y, z, name, hanging=str(hanging).lower(), waterlogged="false")

    def stairs(self, x, y, z, name, facing, shape="straight", half="bottom"):
        self.set(x, y, z, name, facing=facing, shape=shape, half=half, waterlogged="false")

    def roof(self, x1, y, z1, x2, z2, name, ridge=None, layers=99, lamps=True):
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
        palette, index, out = [], {}, []
        for pos, (name, props) in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
            key = (name, props)
            if key not in index:
                index[key] = len(palette)
                entry = {"Name": name if ":" in name else "minecraft:" + name}
                if props: entry["Properties"] = {k: str(v) for k, v in props}
                palette.append(entry)
            b = {"pos": list(pos), "state": index[key]}
            if pos in self.nbt: b["nbt"] = self.nbt[pos]
            out.append(b)
        ents = [{"pos": [Double(x), Double(y), Double(z)], "blockPos": [int(x), int(y), int(z)], "nbt": n} for x, y, z, n in self.entities]
        root = {"DataVersion": 3955, "size": list(self.size), "palette": palette, "blocks": out, "entities": ents}
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as f: f.write(gzip.compress(b"\x0a\0\0" + _p(root), mtime=0))

# --- Parts used by many buildings ---
def full(name):
    """The full block that belongs to stairs and slabs of this name."""
    return name + "_planks" if name in ("dark_oak", "spruce", "oak", "crimson") else name + "s" if name.endswith(("brick", "tile")) else name

class Style:
    def __init__(self, roof, pillar, wall, trim, base="stone_brick", floor="spruce_planks", lamp="lantern", banner="red"):
        self.roof, self.pillar, self.wall, self.trim, self.base, self.floor, self.lamp, self.banner = roof, pillar, wall, trim, base, floor, lamp, banner

TOWN = Style("deepslate_tile", "stripped_mangrove_log", "white_terracotta", "dark_oak")
AZURE = Style("dark_prismarine", "stripped_warped_stem", "calcite", "spruce", floor="polished_andesite", banner="light_blue")
HERBS = Style("mossy_cobblestone", "stripped_cherry_log", "white_terracotta", "cherry", floor="cherry_planks", banner="green")
IRON = Style("polished_blackstone_brick", "stripped_dark_oak_log", "stone_bricks", "dark_oak", floor="polished_andesite", banner="gray")
CRIMSON = Style("nether_brick", "stripped_crimson_stem", "polished_blackstone_bricks", "crimson", base="blackstone", floor="polished_blackstone", lamp="soul_lantern", banner="black")

def hall(w, d, style, height=4, upper=None, furnish=None, lamps=True):
    """A hall on a raised base with its entrance to the south. w and d are the walls; the roof reaches 2 further out.
    upper=(inset, height) adds another storey. Inside coordinates start at (3, 2, 3)."""
    layers = (min(w, d) + 5) // 2
    b = Build(w + 4, height + layers + (upper[1] + 3 if upper else 0) + 6, d + 5, clear=False)
    x1, z1, x2, z2 = 2, 2, w + 1, d + 1
    b.fill(x1 - 1, 1, z1 - 1, x2 + 1, 1, z2 + 1, full(style.base))
    b.fill(x1, 1, z1, x2, 1, z2, style.floor)
    b.fill(x1, 2, z1, x2, height + 1, z2, "air")
    b.ring(x1, 2, z1, x2, z2, style.wall, height)
    b.ring(x1, height + 1, z1, x2, z2, "stripped_" + style.trim + ("_stem" if style.trim in ("crimson", "warped") else "_log"), axis="x")
    for x in list(range(x1, x2 + 1, 4)) + [x2]:
        for z in (z1, z2): b.fill(x, 2, z, x, height + 1, z, style.pillar, axis="y")
    for z in list(range(z1, z2 + 1, 4)) + [z2]:
        for x in (x1, x2): b.fill(x, 2, z, x, height + 1, z, style.pillar, axis="y")
    for x in range(x1 + 1, x2):                                         # paper windows
        for z in (z1, z2):
            if b.blocks[x, 3, z][0] == style.wall: b.fill(x, 3, z, x, min(4, height), z, "white_stained_glass_pane")
    mid = (x1 + x2) // 2
    b.fill(mid - 1, 2, z2, mid + 1, 4 if height > 3 else 3, z2, "air")
    b.stairs(mid - 1, 1, z2 + 2, style.base + "_stairs", "north"); b.stairs(mid, 1, z2 + 2, style.base + "_stairs", "north"); b.stairs(mid + 1, 1, z2 + 2, style.base + "_stairs", "north")
    top = height + 2
    if upper:
        inset, up = upper
        b.roof(x1 - 2, top, z1 - 2, x2 + 2, z2 + 2, style.roof, layers=inset + 1, lamps=lamps)
        a1, c1, a2, c2 = x1 + inset, z1 + inset, x2 - inset, z2 - inset
        y = top + 1
        b.fill(a1, y, c1, a2, y + up + 1, c2, "air")
        b.fill(a1, y - 1 + 1, c1, a2, y, c2, style.floor)
        b.ring(a1, y + 1, c1, a2, c2, style.wall, up)
        for x, z in ((a1, c1), (a2, c1), (a1, c2), (a2, c2)): b.fill(x, y + 1, z, x, y + up, z, style.pillar, axis="y")
        for x in range(a1 + 2, a2 - 1, 2): b.set(x, y + 2, c1, "white_stained_glass_pane"); b.set(x, y + 2, c2, "white_stained_glass_pane")
        b.roof(a1 - 2, y + up + 1, c1 - 2, a2 + 2, c2 + 2, style.roof, lamps=lamps)
    else:
        b.roof(x1 - 2, top, z1 - 2, x2 + 2, z2 + 2, style.roof, lamps=lamps)
    b.lantern(mid, height + 1, (z1 + z2) // 2, style.lamp)
    if furnish: furnish(b, x1 + 1, 2, z1 + 1, x2 - 1, z2 - 1)
    return b

def gate(style, width=9):
    """A paifang: a free-standing gate you walk through from south to north."""
    b = Build(width + 6, 13, 5, clear=False)
    c = (width + 6) // 2
    for x in (c - width // 2, c - 2, c + 2, c + width // 2):
        tall = 8 if abs(x - c) == 2 else 6
        b.fill(x, 1, 2, x, tall, 2, style.pillar, axis="y")
        b.set(x, 1, 1, style.base + "_stairs", facing="south", half="bottom", shape="straight", waterlogged="false")
        b.set(x, 1, 3, style.base + "_stairs", facing="north", half="bottom", shape="straight", waterlogged="false")
    b.fill(c - 2, 7, 2, c + 2, 8, 2, "stripped_" + style.trim + ("_stem" if style.trim in ("crimson", "warped") else "_log"), axis="x")
    b.fill(c - 1, 7, 2, c + 1, 7, 2, "gold_block")
    b.fill(c - width // 2, 5, 2, c - 3, 6, 2, style.wall); b.fill(c + 3, 5, 2, c + width // 2, 6, 2, style.wall)
    def cap(x1, x2, y):
        for x in range(x1, x2 + 1): b.stairs(x, y, 1, style.roof + "_stairs", "south"); b.stairs(x, y, 3, style.roof + "_stairs", "north"); b.set(x, y, 2, full(style.roof)); b.set(x, y + 1, 2, style.roof + "_slab", type="bottom", waterlogged="false")
    cap(c - 4, c + 4, 9); cap(c - width // 2 - 2, c - 4, 7); cap(c + 4, c + width // 2 + 2, 7)
    for x in (c - 4, c + 4): b.lantern(x, 4, 2, style.lamp); b.set(x, 5, 2, "chain", axis="y", waterlogged="false")
    return b

def lamp_post(b, x, z, lamp="lantern"):
    b.set(x, 1, z, "polished_andesite"); b.fill(x, 2, z, x, 3, z, "dark_oak_fence"); b.lantern(x, 4, z, lamp, hanging=False)

def cherry(b, x, z, log="cherry_log", leaves="cherry_leaves"):
    b.set(x, 0, z, "grass_block", snowy="false")
    b.fill(x, 1, z, x, 4, z, log, axis="y")
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for dy in range(4, 7):
                r = abs(dx) + abs(dz) + (dy - 4)
                if r <= 3 and (dx, dz) != (0, 0) or (dx, dz) == (0, 0) and dy > 4: b.set(x + dx, dy, z + dz, leaves, distance="1", persistent="true", waterlogged="false")
