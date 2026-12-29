"""Large parts of settlements: pagodas, terraces, walls, bridges, shops and trees. Everything can be put on a Site (sites.py) at any height."""
from build import *
import interiors
from interiors import home, tavern, goods_shop as goods, tower, tea, put
E = "endlessheavens:"
CLOTH = ("red", "orange", "yellow", "light_blue", "lime", "white", "purple")

def citizen(b, x, y, z, kind=0, realm=0): b.mob(x, y, z, E + "citizen", Kind=kind, Realm=realm)
def merchant(b, x, y, z, auctioneer=False, grade=0): b.mob(x, y, z, E + "merchant", Auctioneer=Byte(auctioneer), Grade=grade)
def barrel(b, x, y, z, loot="town"): b.set(x, y, z, "barrel", {"id": "minecraft:barrel", "LootTable": E + "chests/" + loot}, facing="up", open="false")
def lions(b, xa, xb, y, z, facing="south"):
    for x in (xa, xb): b.set(x, y, z, E + "carved_flagstones"); b.set(x, y + 1, z, E + "stone_lion", facing=facing)
def leaves(b, x, y, z, kind):
    if b.blocks.get((x, y, z), ("air",))[0] == "air": b.set(x, y, z, kind, **({"distance": "1", "persistent": "true", "waterlogged": "false"} if "leaves" in kind else {}))

def pagoda(b, cx, y, cz, r, floors, style, shrink=1, high=5, spire=True, furnish=None):
    """A square tower. Every storey has its own curved roof and is a little smaller than the one below."""
    b.fill(cx - r - 2, y + 1, cz - r - 2, cx + r + 2, y + 1, cz + r + 2, full(style.base))
    for x in range(cx - 1, cx + 2):
        for z, f in ((cz + r + 3, "north"), (cz - r - 3, "south")): b.stairs(x, y + 1, z, style.base + "_stairs", f)
    y += 1; hole = None; furnish = furnish or tower(interiors.COLOR.get(style.banner, "red"))
    for f in range(floors):
        a, c, e, g = cx - r, cx + r, cz - r, cz + r
        b.fill(a, y, e, c, y, g, style.floor)
        if hole: b.set(hole[0], y, hole[1], "ladder", facing=hole[2], waterlogged="false")
        b.fill(a + 1, y + 1, e + 1, c - 1, y + high - 1, g - 1, "air")
        b.ring(a, y + 1, e, c, g, style.wall, high - 1); b.ring(a, y + high - 1, e, c, g, style.beam)
        for t in range(-r, r + 1):
            edge = abs(t) == r or r > 4 and abs(t) == 2
            for x, z in ((cx + t, e), (cx + t, g), (a, cz + t), (c, cz + t)):
                if edge: b.fill(x, y + 1, z, x, y + high - 2, z, style.pillar, axis="y")
                elif f and abs(t) < r: b.fill(x, y + 2, z, x, y + high - 2, z, style.window)
                elif abs(t) > 2 and abs(t) < r: b.fill(x, y + 2, z, x, y + high - 2, z, style.window)
        if f == 0:
            for z in (e, g): b.fill(cx - 1, y + 1, z, cx + 1, y + 3, z, "air")
        for t in {-r, 0, r} | ({-2, 2} if r > 4 else set()):
            for x, z, k in ((cx + t, e - 1, "north"), (cx + t, g + 1, "south"), (a - 1, cz + t, "west"), (c + 1, cz + t, "east")): b.set(x, y + high - 1, z, E + "bracket_set", facing=k)
        b.lantern(cx, y + high - 1, cz, E + "paper_lantern" if "soul" in style.lamp else style.lamp)
        # A ladder leads up, on the left and on the right in turn. It stands on a post where the wall of the smaller storey above will be,
        # so it comes out inside that room. The storeys at the very top are too small for anyone.
        came, hole = hole, None
        if f < floors - 1 and r - shrink >= 2:
            west = f % 2 == 0; x, z = a + shrink + 1 if west else c - shrink - 1, e + shrink + 1; hole = (x, z, "east" if west else "west")
            b.fill(x - 1 if west else x + 1, y + 1, z, x - 1 if west else x + 1, y + high - 1, z, style.pillar, axis="y"); b.fill(x, y + 1, z, x, y + high - 1, z, "ladder", facing=hole[2], waterlogged="false")
        b.keep = set()
        for l in (came, hole):                                      # the ladders and the steps in front of them stay free
            if l: k = 1 if l[2] == "east" else -1; b.keep |= {(l[0], l[1]), (l[0] + k, l[1]), (l[0] + k, l[1] + 1), (l[0], l[1] + 1)}
        furnish(b, f, floors, a + 1, y + 1, e + 1, c - 1, g - 1); b.keep = ()
        top = y + high; last = f == floors - 1
        if last: b.fill(a, top, e, c, top, g, "dark_oak_planks")
        b.roof(a - 2, top, e - 2, c + 2, g + 2, style.roof, layers=99 if last else 2 + shrink, lamps=style.lamp if f % 2 == 0 else False, gable=False)
        if last: break
        for x in range(a, c + 1):                                   # close the gap between skirt and next wall
            for z in range(e, g + 1):
                if (x, top, z) not in b.blocks and max(abs(x - cx), abs(z - cz)) >= r - shrink: b.set(x, top, z, "dark_oak_planks")
        r -= shrink; y = top
    if spire:
        yy = max(p[1] for p in b.blocks if p[0] == cx and p[2] == cz and p[1] < y + 40)
        b.fill(cx, yy, cz, cx, yy + 1, cz, "gold_block"); b.set(cx, yy + 2, cz, E + "palace_lantern", hanging="false", waterlogged="false"); b.set(cx, yy + 3, cz, "lightning_rod", facing="up", powered="false", waterlogged="false")

def pavilion(b, cx, y, cz, r, style, high=4):
    """Open on all sides."""
    b.fill(cx - r, y, cz - r, cx + r, y, cz + r, full(style.base))
    for x in (cx - r + 1, cx + r - 1):
        for z in (cz - r + 1, cz + r - 1): b.fill(x, y + 1, z, x, y + high - 1, z, style.pillar, axis="y")
    b.ring(cx - r + 1, y + high, cz - r + 1, cx + r - 1, cz + r - 1, style.beam); b.roof(cx - r - 1, y + high + 1, cz - r - 1, cx + r + 1, cz + r + 1, style.roof, lamps=style.lamp)
    b.lantern(cx, y + high, cz, style.lamp); b.set(cx, y + high + 1, cz, "dark_oak_planks")
    for t in range(-r + 2, r - 1):
        for x, z in ((cx - r + 1, cz + t), (cx + r - 1, cz + t)): b.set(x, y + 1, z, E + "vermilion_railing")

def stairs_up(b, x1, x2, z, y, height, style, ramp=True):
    """Leads north and up from ground y. z is the last row before the terrace."""
    m = (x1 + x2) // 2; w = x2 - x1 + 1
    for i in range(height):
        zz, yy = z + height - 1 - i, y + 1 + i
        for x in range(x1, x2 + 1):
            if yy > y + 1: b.fill(x, y + 1, zz, x, yy - 1, zz, full(style.base))
            if ramp and w >= 9 and style.base == MARBLE and abs(x - m) <= 1: b.stairs(x, yy, zz, MARBLE + "_stairs", "north") if (i % 4) else b.set(x, yy, zz, E + "carved_marble")
            else: b.stairs(x, yy, zz, style.base + "_stairs", "north")
        for x in (x1 - 1, x2 + 1):
            b.fill(x, y + 1, zz, x, yy, zz, full(style.base)); b.set(x, yy + 1, zz, E + "marble_balustrade" if style.base == MARBLE else rail(style))
            if i % 6 == 3: b.fill(x, yy + 1, zz, x, yy + 1, zz, E + "carved_flagstones"); b.lantern(x, yy + 2, zz, style.lamp, False)

def rail(style): return {MARBLE: E + "marble_balustrade", CITY: E + "city_brick_wall", "blackstone": "polished_blackstone_brick_wall", "polished_blackstone_brick": "polished_blackstone_brick_wall"}.get(style.base, E + "marble_balustrade")

def city_wall(b, x1, z1, x2, z2, y, style, high=9, thick=4, towers=True):
    """Walls with a walkway and battlements around a rectangle."""
    brick, crown = full(style.base) if style.base != MARBLE else E + "white_marble", rail(style)
    b.ring(x1, y - 3, z1, x2, z2, brick, 3)
    for k in range(thick): b.ring(x1 + k, y + 1, z1 + k, x2 - k, z2 - k, brick, high)
    b.ring(x1, y + high + 1, z1, x2, z2, brick)
    for t in range(x1, x2 + 1, 2): b.set(t, y + high + 2, z1, brick); b.set(t, y + high + 2, z2, brick)
    for t in range(z1, z2 + 1, 2): b.set(x1, y + high + 2, t, brick); b.set(x2, y + high + 2, t, brick)
    b.ring(x1 + thick - 1, y + high + 1, z1 + thick - 1, x2 - thick + 1, z2 - thick + 1, crown)
    for t in range(x1 + 12, x2 - 8, 14):
        for z, f in ((z1, "north"), (z2, "south")): b.fill(t, y + 1, z - (f == "north") + (f == "south"), t + 1, y + high - 2, z - (f == "north") + (f == "south"), brick)
    if towers:
        for x, z in ((x1 + 3, z1 + 3), (x2 - 3, z1 + 3), (x1 + 3, z2 - 3), (x2 - 3, z2 - 3)):
            b.fill(x - 5, y - 2, z - 5, x + 5, y + high + 2, z + 5, brick); b.ring(x - 5, y + high + 3, z - 5, x + 5, z + 5, crown); pagoda(b, x, y + high + 2, z, 3, 2, style, high=5)
            k = 1 if x == x1 + 3 else -1; b.fill(x + 6 * k, y + 1, z, x + 6 * k, y + high + 3, z, "ladder", facing="east" if k > 0 else "west", waterlogged="false")   # the guards' way up
            n = 1 if z == z1 + 3 else -1
            for i in range(3):                                      # steps from the platform down to both walkways
                for j in (1, 2):
                    for px, pz, f in ((x + (6 + i) * k, z - j * n, "west" if k > 0 else "east"), (x - j * k, z + (6 + i) * n, "north" if n > 0 else "south")):
                        b.fill(px, y + high + 1, pz, px, y + high + 3 - i, pz, brick); b.stairs(px, y + high + 3 - i, pz, style.base + "_stairs", f)

def gatehouse(b, cx, z, y, style, high=9, thick=4, opening=5):
    """The great gate in the southern wall. Turn it with paste for the other sides."""
    r = opening // 2; w = 9 + r
    brick = full(style.base)
    b.fill(cx - w, y - 2, z - thick - 1, cx + w, y + high + 2, z + 2, brick)
    for zz in range(z - thick - 1, z + 3):                          # a round passage
        for x in range(cx - r, cx + r + 1): b.fill(x, y + 1, zz, x, y + 5 + (abs(x - cx) < r) + (abs(x - cx) < r - 1), zz, "air"); b.set(x, y, zz, E + "flagstones")
    for x in (cx - r - 1, cx + r + 1): b.fill(x, y + 1, z + 3, x, y + 1, z + 3, E + "carved_flagstones"); b.set(x, y + 2, z + 3, E + "stone_lion", facing="south"); b.lantern(x, y + 5, z + 3, style.lamp) ; b.set(x, y + 6, z + 3, E + "bracket_set", facing="south")
    b.set(cx, y + 9, z + 3, E + "hall_plaque", facing="south")
    b.ring(cx - w, y + high + 3, z - thick - 1, cx + w, z + 2, rail(style))
    t = hall(2 * w - 7, thick + 1, style, 4, upper=(1, 3)); b.paste(t, cx - t.size[0] // 2, y + high + 1, z - thick // 2 - t.size[2] // 2)
    b.fill(cx - w + 1, y + 1, z - thick - 2, cx - w + 1, y + high + 2, z - thick - 2, "ladder", facing="north", waterlogged="false"); b.set(cx - w + 1, y + high + 3, z - thick - 1, "air")

def bridge(b, cx, z1, z2, y, half, style, arch=2):
    """A light arch over water between z1 and z2, half blocks wide to each side: half a block thick, on slim posts. Narrow ones are of red wood, wide ones of stone."""
    n = z2 - z1; wood = half <= 3; deck, edge, fence = ("dark_oak", E + "vermilion_wall", E + "vermilion_railing") if wood else (style.base, full(style.base), rail(style))
    arch = min(arch, (n + 6) * .15)                                 # never steeper than one can walk
    for z in range(z1 - 3, z2 + 4):
        t = (z - z1 + 3) / (n + 6); h = int(arch * math.sin(math.pi * t) * 2 + .5) / 2; land = z <= z1 or z >= z2
        for x in range(cx - half, cx + half + 1):
            if land: b.fill(x, y, z, x, y + int(h), z, full(style.base))
            if abs(x - cx) == half:                                 # the outer beam carries the railing
                top = y + int(h + .5); b.set(x, top, z, edge if h % 1 or land else deck + "_slab", **({} if h % 1 or land else {"type": "double", "waterlogged": "false"})); b.set(x, top + 1, z, fence)
                if z in (z1 - 2, z2 + 2): b.set(x, top + 2, z, style.lamp, hanging="false", waterlogged="false")
            elif h % 1: b.set(x, y + int(h) + 1, z, deck + "_slab", type="bottom", waterlogged="false")
            elif not land: b.set(x, y + int(h), z, deck + "_slab", type="top", waterlogged="false")
    for z in (z1 + 1, z2 - 1):                                      # boats pass between the posts
        t = (z - z1 + 3) / (n + 6); under = y + int(int(arch * math.sin(math.pi * t) * 2 + .5) / 2 + .5) - 1
        for x in {cx - half, cx + half} | (set() if half < 5 else {cx - half // 2, cx + half // 2}): b.fill(x, y - 4, z, x, under, z, E + "vermilion_pillar" if wood else style.base + "_wall" if style.base in ("mud_brick", "stone_brick", "polished_blackstone_brick") else rail(style), **({"axis": "y"} if wood else {}))

def boat(b, x, y, z, color="red", along="x"):
    """A real boat that can be taken for a ride; y is the height of the water."""
    along = 90.0 if along == "x" else 0.0; b.mob(x + 4, y + 1, z + 1, E + ("dragon_boat" if color == "dragon" else "sampan"), Rotation=[along if b.rng.random() < .5 else along - 180, 0.0])

# --- Plants ------------------------------------------------------------------------------------
def willow(b, x, y, z):
    h = 5 + b.rng.randrange(3); b.fill(x, y + 1, z, x, y + h, z, "oak_log", axis="y")
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            r = math.hypot(dx, dz)
            if r > 3.4: continue
            leaves(b, x + dx, y + h + (r < 2.3), z + dz, "azalea_leaves"); leaves(b, x + dx, y + h - (r > 1.5), z + dz, "azalea_leaves")
            if r > 2.2:
                for t in range(b.rng.randrange(1, h)): leaves(b, x + dx, y + h - 1 - t, z + dz, "azalea_leaves")
def pine(b, x, y, z, leaf="spruce_leaves", log="spruce_log"):
    """A crooked pine with flat plates of needles."""
    h = 5 + b.rng.randrange(4); lx, lz = b.rng.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
    for t in range(1, h + 1): k = (t > h // 2) + (t > h - 1); b.set(x + lx * k, y + t, z + lz * k, log, axis="y")
    for k, t, r in ((2, h, 2.9), (0, h - 2, 2.2), (-2, h // 2 + 1, 1.7)):
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if math.hypot(dx, dz) <= r + b.rng.random() * .4: leaves(b, x + lx * k + dx, y + t + 1 - (k == -2), z + lz * k + dz, leaf); (math.hypot(dx, dz) < r - 1.4) and leaves(b, x + lx * k + dx, y + t + 2 - (k == -2), z + lz * k + dz, leaf)
def blossom(b, x, y, z, leaf="cherry_leaves", log="cherry_log"):
    h = 4 + b.rng.randrange(3); b.fill(x, y + 1, z, x, y + h, z, log, axis="y")
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for dy in range(-1, 3):
                if (dx / 3.2) ** 2 + (dz / 3.2) ** 2 + (dy / 2.3) ** 2 <= 1 - b.rng.random() * .25: leaves(b, x + dx, y + h + dy, z + dz, leaf)
TREES = {"willow": willow, "pine": pine, "blossom": blossom, "maple": lambda b, x, y, z: blossom(b, x, y, z, "mangrove_leaves", "dark_oak_log"), "snowpine": lambda b, x, y, z: pine(b, x, y, z),
         "ghost": lambda b, x, y, z: blossom(b, x, y, z, "dark_oak_leaves", "stripped_dark_oak_log"), "blood": lambda b, x, y, z: blossom(b, x, y, z, "nether_wart_block", "crimson_stem")}

# --- Houses and shops --------------------------------------------------------------------------
SHOPS = ("smith", "herbs", "cloth", "wine", "books", "food")
def shop(w, d, style, kind, upper=False):
    b = hall(w, d, style, 4, upper=(2, 2) if upper and min(w, d) > 7 else None, furnish=goods(kind), open_front=True)
    out = Build(b.size[0], b.size[1], b.size[2] + 1, clear=False); out.paste(b, 0, 0, 0); c = CLOTH[SHOPS.index(kind)]
    out.set(2, 4, d + 2, c + "_wall_banner", facing="south"); out.set(w + 1, 4, d + 2, c + "_wall_banner", facing="south")
    out.sign = kind; return out
WARES = ("fruit", "herbs", "fish", "buns", "cloth", "pottery", "blades", "books")
def stall(b, x, y, z, color, seed=0, north=False, w=4):
    """A covered market stall, w wide and three deep. north: the counters look north instead of south."""
    if north: t = Build(w, 8, 3, clear=False); Build.made -= 1; stall(t, 0, 0, 0, color, seed, w=w); b.paste(t, x, y, z, 2); return
    for a, c in ((x, z), (x + w - 1, z), (x, z + 2), (x + w - 1, z + 2)): b.fill(a, y + 1, c, a, y + 2, c, E + "stall_post", facing="north"); b.set(a, y + 3, c, E + "stall_post_top", facing="north")
    first = seed % 8
    for i in range(1, w - 1): b.set(x + i, y + 1, z + 2, E + "counter_" + WARES[first ^ (i % 2)], facing="south")
    for i in range(w):
        b.set(x + i, y + 4, z, E + color + "_awning", facing="north"); b.set(x + i, y + 4, z + 1, E + color + "_awning_ridge", facing="north"); b.set(x + i, y + 4, z + 2, E + color + "_awning", facing="south")
    b.set(x + 1, y + 1, z, "barrel", facing="up", open="false"); b.set(x + 1, y + 2, z, E + "paper_lantern", hanging="false", waterlogged="false")
    if w > 4: b.set(x + 2, y + 1, z, E + ("wine_jars", "porcelain_vase")[seed % 2], facing="south")

def compound(w, d, style, lived=True):
    """A walled family home: gate, courtyard, main hall in the north, wings on both sides."""
    b = Build(w, 24, d, clear=False); b.fill(1, 0, 1, w - 2, 0, d - 2, style.pave)
    low_wall(b, 0, 0, w - 1, d - 1, 0, style)
    m = hall(w - 8, 7, style, 4, furnish=home); b.paste(m, 2, 0, 1)
    wing = d - 21
    if wing >= 5:
        s = hall(wing, 4, style, 3, lamps=False); b.paste(s, 1, 0, 12, 3); b.paste(s, w - 1 - s.size[2], 0, 12, 1)
    c = w // 2; b.fill(c - 1, 1, d - 1, c + 1, 5, d - 1, "air"); b.paste(gate(style, 7), c - 6, 0, d - 4) if False else door_roof(b, c, d - 1, style)
    b.set(c - 4, 0, d - 8, "grass_block", snowy="false"); blossom(b, c - 4, 0, d - 8); b.set(c + 4, 1, d - 7, "water_cauldron", level="3"); lamp_post(b, c + 3, d - 4)
    if lived: citizen(b, c, 1, d - 9)
    return b
def low_wall(b, x1, z1, x2, z2, y, style, high=3):
    """White garden walls with tiles on top."""
    b.ring(x1, y + 1, z1, x2, z2, full(style.base)); b.ring(x1, y + 2, z1, x2, z2, style.wall if style.wall != E + "timbered_plaster" else E + "white_plaster", high - 1)
    b.ring(x1, y + high + 1, z1, x2, z2, style.roof + "_slab", type="bottom", waterlogged="false")
def door_roof(b, c, z, style):
    for x in (c - 2, c + 2): b.fill(x, 1, z, x, 5, z, style.pillar, axis="y")
    b.fill(c - 1, 5, z, c + 1, 5, z, style.beam); b.roof(c - 4, 6, z - 2, c + 4, z + 2, style.roof, lamps=False); b.lantern(c, 4, z, style.lamp)

def auction_house(grade, style, small=False):
    """A great room below a high roof: a stage in the north, benches, and private boxes on both sides."""
    w, d = ((21, 19), (31, 27), (35, 27))[0 if small else grade]; high = 9 if not small and grade else 7
    def inside(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2; s = 5 if small else 5 + grade
        h.fill(m - s, y, z1, m + s, y, z1 + 4, "dark_oak_planks"); h.fill(m - s, y, z1 + 5, m + s, y, z1 + 5, "dark_oak_slab", type="bottom", waterlogged="false"); h.fill(m - s + 1, y + 1, z1, m + s - 1, y + 5, z1, "red_wool")
        for x in (m - s, m + s): h.fill(x, y + 1, z1, x, y + 5, z1, style.pillar, axis="y"); h.set(x, y + 1, z1 + 4, E + "incense_burner", facing="south")
        h.set(m, y + 1, z1 + 3, "lectern", facing="south", has_book="false", powered="false"); merchant(h, m, y + 1, z1 + 2, True, grade)
        for i, x in enumerate((m - 3, m + 3)): h.set(x, y + 1, z1 + 2, E + "carved_marble"); h.set(x, y + 2, z1 + 2, "decorated_pot", facing="south", cracked="false", waterlogged="false") if i else h.set(x, y + 2, z1 + 2, "amethyst_cluster", facing="up", waterlogged="false")
        interiors.rugs(h, m, y, z1 + 7, z2, "red"); interiors.hang(h, m, y + 5, z1 + 1, "treasure_emblem") if False else h.set(m, y + 4, z1 + 1, E + "treasure_emblem", facing="south", size="2")
        for z in range(z1 + 8, z2 - 2, 2):
            for x in range(x1 + 5, x2 - 4):
                if abs(x - m) <= 2: continue
                if h.rng.random() < .08: citizen(h, x, y, z, 0, grade * 2)
                elif z == z1 + 8: put(h, x, y, z, "official_chair", "north")
                elif (x - m) % 2: put(h, x, y, z, "long_bench", "north")
        for side, x0 in ((1, x1), (-1, x2)):                        # boxes for the rich
            for z in range(z1 + 6, z2 - 4, 5):
                for k in range(4): h.fill(x0 + side * k, y + 3, z, x0 + side * k, y + 3, z + 4, "dark_oak_planks")
                h.fill(x0 + side * 3, y + 4, z, x0 + side * 3, y + 4, z + 4, E + "vermilion_railing"); h.fill(x0 + side * 3, y, z, x0 + side * 3, y + 2, z, style.pillar, axis="y")
                h.fill(x0 + side, y + 4, z, x0 + side * 2, y + 5, z, style.accent); put(h, x0 + side, y + 4, z + 2, "tea_table"); put(h, x0, y + 4, z + 2, "official_chair", "east" if side > 0 else "west"); h.lantern(x0 + side * 2, y + 2, z + 2, style.lamp)
                put(h, x0, y + 4, z + 1, "vase_stand"); citizen(h, x0 + side, y + 4, z + 3, 0, 1 + grade * 2)
            for k in range(2):                                      # stairs up to them along the wall
                h.fill(x0 + side * k, y, z1 + 2, x0 + side * k, y + 5, z1 + 5, "air")
                for i in range(4): h.fill(x0 + side * k, y, z1 + 2 + i, x0 + side * k, y + i, z1 + 2 + i, "dark_oak_planks"); h.stairs(x0 + side * k, y + i, z1 + 2 + i, "dark_oak_stairs", "south")
            h.fill(x0 + side, y + 4, z1 + 6, x0 + side, y + 5, z1 + 6, "air")
        for x in (x1, x2): h.chest(x, y, z1, "auction")
        for x in (x1 + 1, x2 - 1): h.set(x, y, z1, E + "treasure_heap", facing="south")
        for x in range(m - 6, m + 7, 6):
            for z in range(z1 + 8, z2 - 2, 7): h.lantern(x, y + high - 1, z, style.lamp)
    b = hall(w, d, style, high, upper=(5, 4), furnish=inside, porch=2, plaque=True)
    out = Build(b.size[0], b.size[1], b.size[2] + 3, clear=False); out.paste(b, 0, 0, 0); c = b.size[0] // 2
    lions(out, c - 4, c + 4, 1, b.size[2] + 1); citizen(out, c - 3, 1, b.size[2] + 1, 1, 1 + grade * 2); citizen(out, c + 3, 1, b.size[2] + 1, 1, 1 + grade * 2)
    out.sign = "auction"; return out

def rooms(h, x1, y, z1, x2, z2):
    """The upper storey of an inn: beds along the wall with screens between them, a place to drink tea by the door."""
    m = (x1 + x2) // 2; r = h.rng
    for i, x in enumerate(range(x1, x2 - 1, 4)):
        interiors.bed(h, x, y, z1 + 1, CLOTH[r.randrange(7)]); put(h, x + 1, y, z1, "vase_stand"); put(h, x + 2, y, z1 + 1, "folding_screen", "east") if x + 3 < x2 else None; interiors.scroll(h, x + 1, y + 1, z1)
    for x in (x1 + 2, x2 - 2): tea(h, x, y, z2 - 1, r.choice(("red", "azure", "jade")), "wens", r.choice(("tea_table", "go_table")))
    put(h, m, y, z2 - 2, "red_rug"); put(h, x1, y, z2, "wine_jars", "east"); put(h, x2, y, z2, "blossom_vase", "west"); interiors.candle(h, x1, y, (z1 + z2) // 2)
    for x, q in ((x1, "east"), (x2, "west")): [interiors.scroll(h, x, y, z, q) for z in range(z1 + 3, z2, 3)]

def inn(w, d, floors, style):
    """Several storeys with balconies all around."""
    b = Build(w + 8, floors * 6 + 24, d + 9, clear=False); x1, z1, x2, z2 = 4, 4, w + 3, d + 3; y = 1
    b.fill(1, 1, 1, w + 6, 1, d + 6, full(style.base)); m = (x1 + x2) // 2
    for x in range(m - 1, m + 2): b.stairs(x, 1, d + 7, style.base + "_stairs", "north")
    for f in range(floors):
        b.fill(x1, y, z1, x2, y, z2, style.floor) if f == 0 else b.fill(x1 - 2, y, z1 - 2, x2 + 2, y, z2 + 2, "dark_oak_planks")
        if f: b.set(x2 - 1, y, z1 + 3, "ladder", facing="west", waterlogged="false")   # the way up from below
        b.fill(x1, y + 1, z1, x2, y + 4, z2, "air"); b.ring(x1, y + 1, z1, x2, z2, style.wall, 4); b.ring(x1, y + 5, z1, x2, z2, style.beam)
        for x in range(x1, x2 + 1):
            for z in (z1, z2):
                if (x - x1) % 4 == 0 or x == x2: b.fill(x, y + 1, z, x, y + 4, z, style.pillar, axis="y")
                else: b.fill(x, y + 2, z, x, y + 4, z, style.window)
        for z in range(z1, z2 + 1):
            for x in (x1, x2):
                if (z - z1) % 4 == 0 or z == z2: b.fill(x, y + 1, z, x, y + 4, z, style.pillar, axis="y")
                elif (z - z1) % 4 == 2: b.fill(x, y + 2, z, x, y + 4, z, style.window)
        b.fill(m - 1, y + 1, z2, m + 1, y + 3, z2, "air")
        for x in range(x1 + 4, x2 - 2, 5):
            for z in range(z1 + 3, z2 - 1, 5): b.lantern(x, y + 4, z, style.lamp); b.set(x, y + 5, z, style.beam)
        cols = [(x, z) for x in range(x1 - 2, x2 + 3, 4) for z in (z1 - 2, z2 + 2)] + [(x, z) for z in range(z1 - 2, z2 + 3, 4) for x in (x1 - 2, x2 + 2)] + [(x2 + 2, z1 - 2), (x2 + 2, z2 + 2)]
        for x, z in cols: b.fill(x, y + 1, z, x, y + 5, z, style.pillar, axis="y")
        if f: b.ring(x1 - 2, y + 1, z1 - 2, x2 + 2, z2 + 2, E + "vermilion_railing"); [b.fill(x, y + 1, z, x, y + 5, z, style.pillar, axis="y") for x, z in cols]
        b.ring(x1 - 2, y + 5, z1 - 2, x2 + 2, z2 + 2, style.beam)
        for x in range(x1 - 2, x2 + 3, 4): b.lantern(x + 2, y + 4, z2 + 2, style.lamp) if x + 2 < x2 + 2 and abs(x + 2 - m) > 0 else None
        b.keep = {(x2 - 1, z1 + 3), (x2 - 2, z1 + 3), (x2 - 2, z1 + 4), (x2 - 1, z1 + 4)}; (tavern if f == 0 else rooms)(b, x1 + 1, y + 1, z1 + 1, x2 - 1, z2 - 1); b.keep = ()
        if f < floors - 1:                                          # a small roof edge between the storeys, a ladder inside
            b.roof(x1 - 4, y + 6, z1 - 4, x2 + 4, z2 + 4, style.roof, layers=2, lamps=False); b.fill(x2 - 1, y + 1, z1 + 3, x2 - 1, y + 5, z1 + 3, "ladder", facing="west", waterlogged="false")
        y += 6
    b.fill(x1 - 2, y, z1 - 2, x2 + 2, y, z2 + 2, "dark_oak_planks"); b.roof(x1 - 4, y, z1 - 4, x2 + 4, z2 + 4, style.roof, lamps=style.lamp)
    b.set(m, 6, z2 + 3, E + "hall_plaque", facing="south")
    b.sign = "inn"; return b

def arena(b, cx, y, cz, r, style):
    b.fill(cx - r, y + 1, cz - r, cx + r, y + 1, cz + r, full(style.base)); b.fill(cx - r + 1, y + 2, cz - r + 1, cx + r - 1, y + 2, cz + r - 1, E + "flagstones"); b.ring(cx - r + 2, y + 2, cz - r + 2, cx + r - 2, cz + r - 2, E + "carved_flagstones")
    for x in range(cx - 2, cx + 3):
        for z, f in ((cz + r, "north"), (cz - r, "south")): b.stairs(x, y + 2, z, style.base + "_stairs", f)
        for z, f in ((cz + r + 1, "north"), (cz - r - 1, "south")): b.stairs(x, y + 1, z, style.base + "_stairs", f)
    for x in (cx - r, cx + r):
        for z in (cz - r, cz + r): b.fill(x, y + 2, z, x, y + 6, z, style.pillar, axis="y"); b.set(x, y + 7, z, style.lamp, hanging="false", waterlogged="false"); b.set(x, y + 5, z + (1 if z > cz else -1), style.banner + "_wall_banner", facing="south" if z > cz else "north")
