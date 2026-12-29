"""What stands inside of the buildings. Seats follow a rule: people kneel on cushions at low tables and in quiet rooms, share benches in inns,
sit on scholar's chairs at a desk and on official's chairs in a reception hall. A throne belongs to a master or the lord of a city.

Every function gets (h, x1, y, z1, x2, z2): the room from wall to wall, y is the row above the floor, the door is in the middle of z2.
Rooms are of many sizes, so everything only goes where nothing stands yet, and the way from the door stays free."""
from build import M, Byte
WAY = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
COLOR = {"light_blue": "azure", "purple": "violet", "red": "red", "black": "red", "gray": "black", "green": "jade", "yellow": "gold", "white": "azure", "orange": "gold", "lime": "jade"}
THRONE = {"azure_cloud": "cloud", "thousand_shadows": "shadow", "crimson_moon": "moon", "iron_mountain": "mountain", "hundred_herbs": "lotus", "nine_heavens": "sun"}
SECT_COLOR = {"azure_cloud": "azure", "thousand_shadows": "violet", "crimson_moon": "red", "iron_mountain": "black", "hundred_herbs": "jade", "nine_heavens": "gold"}
BLADE = {"azure_cloud": "great_cloud_sword", "thousand_shadows": "great_shadow_fang", "crimson_moon": "great_moon_saber", "iron_mountain": "great_mountain_hammer", "nine_heavens": "great_dawn_sword"}

def name(h, x, y, z): return h.blocks.get((x, y, z), ("air", ()))[0]
def empty(h, x, y, z): return name(h, x, y, z) == "air" and (x, z) not in getattr(h, "keep", ())
def put(h, x, y, z, what, facing="south", **props):
    """Sets something if the place is free."""
    if not empty(h, x, y, z): return False
    if what.endswith("_rug") and any(name(h, x + dx, y, z + dz).endswith("_rug") for dx in range(-2, 3) for dz in range(-2, 3)): return False   # they are three wide
    h.set(x, y, z, what if ":" in what or props.pop("plain", False) else M + what, facing=facing, **props); return True
def solid(n): return n != "air" and not any(k in n for k in ("window", "lattice", "lantern", "bracket", "ladder"))
def hang(h, x, y, z, what, facing="south"):
    """A scroll, curtain or sign: needs a real wall behind it, not a window."""
    dx, dz = WAY[facing]; return solid(name(h, x - dx, y, z - dz)) and solid(name(h, x - dx, y - 1, z - dz)) and put(h, x, y, z, what, facing)
def sign(h, x, y, z, what, size, wall=None):
    """A great sign on the northern wall. Windows behind it are closed with panels."""
    k = {1: 1, 2: 2, 3: 3}[size]
    for dx in range(-k, k + 1):
        for dy in range(-k, k + 1):
            if any(q in name(h, x + dx, y + dy, z - 1) for q in ("window", "lattice")) or name(h, x + dx, y + dy, z - 1) == "air": h.set(x + dx, y + dy, z - 1, wall or M + "vermilion_wall")
    h.set(x, y, z, M + what + "_emblem", facing="south", size=str(size))
def height(h, x, y, z):
    n = 0
    while n < 20 and name(h, x, y + n, z) == "air": n += 1
    return n
def drape(h, x, y, z, color, facing="south"):
    """A curtain from the ceiling to the floor. One piece covers two blocks."""
    for yy in range(y + height(h, x, y, z) - 1, y, -2): put(h, x, yy, z, color + "_curtain", facing)
def candle(h, x, y, z): put(h, x, y, z, "candle_stand")
def small(h, x, y, z, facing="south"): put(h, x, y, z, h.rng.choice(("porcelain_vase", "blossom_vase", "vase_stand", "bonsai", "vase_stand")), facing)
def scroll(h, x, y, z, facing="south"): return hang(h, x, y + 1, z, h.rng.choice(("landscape_scroll", "bamboo_scroll", "calligraphy_scroll")), facing)
def person(h, x, y, z, kind, **nbt): h.mob(x, y, z, M + kind, **nbt)
def goods(loot): return {"id": "minecraft:barrel", "LootTable": M + "chests/" + loot}
def barrel(h, x, y, z, loot="town"): empty(h, x, y, z) and h.set(x, y, z, "barrel", goods(loot) if loot else None, facing="up", open="false")

def bed(h, x, y, z, color="red", head="north"):
    """x, z: where the feet are."""
    dx, dz = WAY[head]; color = {"jade": "green", "gold": "yellow", "crimson": "red", "azure": "light_blue"}.get(color, color)
    if empty(h, x, y, z) and empty(h, x + dx, y, z + dz):
        for part, px, pz in (("foot", x, z), ("head", x + dx, z + dz)): h.set(px, y, pz, color + "_bed", facing=head, part=part, occupied="false")
        return True
def great_bed(h, x, y, z, color="red"):
    """Two beds below a carved canopy. x is the eastern one, z the headboard at the northern wall."""
    if bed(h, x, y, z + 1, color) and bed(h, x - 1, y, z + 1, color): h.set(x, y + 1, z, M + "bed_canopy", facing="south")
def tea(h, x, y, z, color="red", sides="we", what="tea_table"):
    """A low table with cushions around it."""
    if what == "go_table" and h.rng.random() < .5: what = "chess_table"
    if not put(h, x, y, z, what, "east" if "w" in sides or "e" in sides else "south"): return   # whoever plays sits at the ends of the board
    for s, dx, dz, f in (("w", -1, 0, "east"), ("e", 1, 0, "west"), ("n", 0, -1, "south"), ("s", 0, 1, "north")):
        if s in sides: put(h, x + dx, y, z + dz, color + "_cushion", f)
def dine(h, x, y, z, n=1, laid=True):
    """n tables in a row with a bench on both sides."""
    for i in range(n):
        if put(h, x + i, y, z, "feast_table" if laid and h.rng.random() < .75 else "square_table"):
            if n == 1 or i % 2 == 0 or i == n - 1: put(h, x + i, y, z - 1, "long_bench", "south"); put(h, x + i, y, z + 1, "long_bench", "north")
def desk(h, x, y, z, facing="south"):
    """A desk with a chair behind it. Needs one free block on the left and on the right."""
    dx, dz = WAY[facing]; put(h, x, y, z, "writing_desk", facing); put(h, x - dx, y, z - dz, "scholar_chair", facing)
def rugs(h, x, y, za, zb, color):
    """A long carpet out of large rugs."""
    for z in range(za, zb + 1, 3): put(h, x, y, z, color + "_rug")

SIGN = sign

# --- Ordinary people ---------------------------------------------------------------------------
def home(h, x1, y, z1, x2, z2):
    r, w, d, m = h.rng, x2 - x1 + 1, z2 - z1 + 1, (x1 + x2) // 2; cloth = r.choice(("red", "blue", "green", "white", "orange", "light_blue")); c = r.choice(("red", "azure", "jade", "violet"))
    flip = r.random() < .5; X = lambda i: x1 + i if not flip else x2 - i; E_, W_ = ("east", "west") if not flip else ("west", "east")
    bed(h, X(0), y, z1 + 1, cloth); put(h, X(1), y, z1, r.choice(("scroll_shelf", "vase_stand", "curio_shelf")))
    if w >= 7: bed(h, X(2), y, z1 + 1, cloth); d >= 6 and put(h, X(1), y, z1 + 3, "folding_screen")
    if w >= 9:                                                      # the family altar in the middle, a desk in the other corner
        put(h, m, y, z1, "altar_table"); hang(h, m, y + 2, z1, "landscape_scroll")
        put(h, X(w - 2), y, z1 + 1, "writing_desk"); put(h, X(w - 2), y, z1, "scholar_chair"); put(h, X(w - 1), y, z1 + 2, "bonsai", W_)
        tea(h, X(w - 2), y, z2 - 1, c, "wens" if d >= 6 else "we"); put(h, m, y, z1 + 2, c + "_rug")
    else:
        t = X(w - 2); scroll(h, t, y, z1); tea(h, t, y, z1 + 1, c, "we" if d < 5 else "wens", r.choice(("tea_table", "tea_table", "go_table"))); put(h, X(w - 1), y, z1, "scroll_shelf" if r.random() < .5 else "bonsai")
    # the kitchen corner next to the door
    h.set(X(0), y, z2, "smoker" if r.random() < .5 else "furnace", facing="north", lit="false") if empty(h, X(0), y, z2) else None
    r.random() < .4 and barrel(h, X(0), y, z2 - 1); put(h, X(0), y, z2 - 1, "wine_jars", E_); w >= 7 and put(h, X(1), y, z2, "shop_counter", "north")
    small(h, X(w - 1), y, z2, W_)
    for x in (x1, x2): scroll(h, x, y, z1 + d // 2, "east" if x == x1 else "west")

def tavern(h, x1, y, z1, x2, z2):
    m, w, d = (x1 + x2) // 2, x2 - x1 + 1, z2 - z1 + 1; n = min(5, w // 2 + 1)
    for i in range(n): put(h, x1 + i, y, z1 + 2, "shop_counter")
    h.set(x1, y, z1, "smoker", facing="south", lit="true"); barrel(h, x1 + 1, y, z1); [put(h, x1 + i, y, z1, "wine_jars") for i in range(2, n)]; h.set(x1, y + 1, z1 + 2, "cake", bites="0"); h.set(x1 + 2, y + 1, z1 + 2, M + "wine_jars", facing="south")
    person(h, x1 + 2, y, z1 + 1, "merchant", Auctioneer=Byte(0), Grade=0)
    for i in range(1, n, 2): scroll(h, x1 + i, y + 1, z1)
    put(h, x2, y, z1, "curio_shelf"); small(h, x2, y, z2, "west"); small(h, x1, y, z2, "east")
    for z in range(z2 - 1, z1 + 3 - 1, -4 if d > 9 else -3):        # tables on both sides of the way in
        for x in range(x1 + 1, x2, 3):
            if abs(x - m) < 2 or z - 1 <= z1 + 2 and x < x1 + n + 1: continue
            dine(h, x, y, z)
    if w > n + 3: tea(h, x2 - 2, y, z1 + 1, "red", "we", "go_table")
    if d > 9: put(h, m, y, z2 - 3, "red_rug"); [candle(h, x, y, z1 + d // 2) for x in (x1, x2)]

def goods_shop(kind):
    def f(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2; r = h.rng; row = list(range(x1, x2 + 1))
        for x in row:
            if x != m: put(h, x, y, z2 - 1, "shop_counter")
        def on(x, what, **p): p = p or {"facing": "south"}; x != m and h.set(x, y + 1, z2 - 1, what, **p)
        def shelf(what, high=2, skip=()): [put(h, x, y + k, z1, what if isinstance(what, str) else what[(x + k) % len(what)]) for x in row for k in range(high) if x not in skip]
        if kind == "smith": h.set(x1, y, z1, "blast_furnace", facing="south", lit="true"); h.set(x1 + 1, y, z1, M + "spirit_forge"); h.set(x2, y, z1, "smithing_table"); on(x1, "anvil", facing="north"); h.chest(x2 - 1, y, z1, "smith"); put(h, m, y, z1, "weapon_rack"); on(x2, "minecraft:lantern", hanging="false", waterlogged="false")
        elif kind == "herbs": h.set(x1, y, z1, M + "alchemy_cauldron"); h.chest(m, y, z1, "herbalist"); shelf("herb_cabinet", skip=(x1, m)); on(x1, "potted_azalea_bush", x=0) if False else h.set(x1, y + 1, z2 - 1, "potted_azalea_bush"); on(x2, M + "bonsai")
        elif kind == "cloth": [h.fill(x, y, z1, x, y + 1, z1, c + "_wool") for x, c in zip(row, ("red", "orange", "yellow", "light_blue", "lime", "white", "purple") * 3) if x != m]; h.set(x1, y + 1, z2 - 1, "red_carpet"); h.set(x2, y + 1, z2 - 1, "light_blue_carpet"); h.set(m, y, z1, "loom", facing="south"); [hang(h, x, y + 1, z1 + 1, c + "_curtain", f) for x, c, f in ((x1, "violet", "east"), (x2, "jade", "west"))]
        elif kind == "wine": shelf("wine_jars", 1); on(x1, M + "wine_jars"); on(x2, M + "porcelain_vase"); [scroll(h, x, y + 1, z1) for x in row[1::3]]
        elif kind == "books": shelf("scroll_shelf", 2, (x1, x2)); h.set(x1, y, z1, M + "array_table"); h.chest(x2, y, z1, "town"); on(x1, M + "bonsai"); on(x2, "lectern", facing="south", has_book="false", powered="false") if False else on(x2, M + "porcelain_vase")
        else: [barrel(h, x, y, z1) if i % 4 == 0 else h.set(x, y, z1, ("hay_block", "melon", "pumpkin")[i % 3]) for i, x in enumerate(row)]; h.set(x1, y + 1, z2 - 1, "cake", bites="0"); on(x2, M + "wine_jars")
        for x, f in ((x1, "east"), (x2, "west")): scroll(h, x, y, z1 + 1, f)
        person(h, m, y, z1 + 1, "merchant", Auctioneer=Byte(0), Grade=0)
    return f

# --- Sects -------------------------------------------------------------------------------------
def dormitory(color, loot="town"):
    c = COLOR.get(color, "red")
    def f(h, x1, y, z1, x2, z2):
        w, d, m = x2 - x1 + 1, z2 - z1 + 1, (x1 + x2) // 2
        for i, x in enumerate(range(x1, x2 + 1, 2)):
            bed(h, x, y, z1 + 1, color)
            if x < x2: put(h, x + 1, y, z1, ("scroll_shelf", "vase_stand", "curio_shelf")[i % 3]); scroll(h, x + 1, y + 1, z1) if i % 2 else None
        put(h, x1, y, z2 - 1, "weapon_rack", "east"); barrel(h, x2, y, z2, loot); put(h, x2, y, z2 - 1, "bonsai", "west")
        if d >= 5: put(h, m, y, z2 - 1, c + "_rug") if d < 7 else None
        for x in {x1 + 2, x2 - 2}:
            if abs(x - m) > 1: tea(h, x, y, z2 - 1, c, "ew" if d < 6 else "ewns")
        if d >= 7:                                                  # a circle for the evening meditation
            z = z2 - 3; put(h, m, y, z, c + "_rug"); [put(h, m + a, y, z + b, c + "_cushion", q) for a, b, q in ((-2, 0, "east"), (2, 0, "west"), (0, -2, "south"), (-2, -2, "south"), (2, -2, "south"))]; [candle(h, x, y, z) for x in (x1, x2)]
    return f

def library(loot, color="azure"):
    color = COLOR.get(color, color)
    def f(h, x1, y, z1, x2, z2):
        w, d, m = x2 - x1 + 1, z2 - z1 + 1, (x1 + x2) // 2; top = min(3, height(h, m, y, z1))
        for x in range(x1, x2 + 1):
            for k in range(top): put(h, x, y + k, z1, "scroll_shelf" if (x + k) % 3 else "curio_shelf") if abs(x - m) > 1 or k == 0 else None
        hang(h, m, y + 2, z1, "calligraphy_scroll"); h.set(m, y, z1, "lectern", facing="south", has_book="false", powered="false"); h.chest(m - 1, y, z1, loot) if loot else put(h, m - 1, y, z1, "scroll_shelf")
        h.set(m + 1, y, z1, M + "array_table") if w >= 7 else None
        k = max(2, (w - 5) // 2 - 1)                                # stacks on both sides, the reading room in the middle
        for z in range(z1 + 2, z2 - 1, 2):
            for i in range(k): [h.fill(x, y, z, x, y + 1, z, "bookshelf") for x in (x1 + i, x2 - i) if empty(h, x, y, z)]
        if d >= 5: desk(h, m, y, z1 + 3); put(h, m, y, z1 + 5, color + "_rug") if d >= 7 else None
        if d >= 8: [tea(h, x, y, z2 - 2, color, "ns", "go_table" if x < m else "tea_table") for x in (m - 2, m + 2)]
        for x in (m - 2, m + 2): candle(h, x, y, z1 + 1)
        for x, q in ((x1, "east"), (x2, "west")): small(h, x, y, z2, q)
    return f

def reception(h, x1, y, z1, x2, z2, color, pillar=None):
    """Chairs for guests on both sides of a long carpet, treasures and scrolls along the walls behind them."""
    m, w = (x1 + x2) // 2, x2 - x1 + 1; side = min(7, w // 2 - 2)
    if pillar and w > 20:
        for z in range(z1, z2 + 1, 4):
            for x in (m - side - 1, m + side + 1):
                n = height(h, x, y, z)
                if n > 3: h.fill(x, y, z, x, y + n - 1, z, pillar, axis="y"); h.set(x, y, z, M + "carved_marble")
    for x in ((m - 3, m, m + 3) if side >= 6 else (m,)): rugs(h, x, y, z1 + 1, z2 - 1, color)
    for i, z in enumerate(range(z1 + 1, z2)):
        for s, q in ((-1, "east"), (1, "west")): put(h, m + s * (side - 2), y, z, "official_chair" if i % 3 != 2 else "vase_stand", q)
    if w > 20:
        for x, s, q in ((x1, 1, "east"), (x2, -1, "west")):
            for i, z in enumerate(range(z1 + 1, z2 - 1, 3)):
                (put(h, x, y, z, "weapon_rack", q) if i % 3 == 0 else put(h, x, y, z, "curio_shelf", q) and put(h, x, y + 1, z, "curio_shelf", q) if i % 3 == 1 else put(h, x, y, z, "altar_table", q) and hang(h, x, y + 2, z, "landscape_scroll", q))
                scroll(h, x, y + 1, z + 1, q); i % 2 or small(h, x, y, z + 1, q)
            for z in range(z1 + 2, z2 - 1, 4): tea(h, x + 3 * s, y, z, color, "ns")
    for x in (m - 3, m + 3): put(h, x, y, z2, "bronze_brazier")

def throne(kind, realm, style, seat, color, sign, master=True):
    """The great hall: three steps up to the seat of whoever rules here, below their sign."""
    def f(h, x1, y, z1, x2, z2):
        m, w = (x1 + x2) // 2, x2 - x1 + 1; dark = kind in ("crimson_moon", "thousand_shadows", "iron_mountain"); high = height(h, m, y, z1)
        block, step = ("polished_blackstone_bricks", "polished_blackstone_brick") if dark else (M + "white_marble", M + "white_marble"); a, b = min(9, w // 2 - 2), min(6, w // 2 - 4)
        h.fill(m - a, y, z1, m + a, y, z1 + 4, block); h.fill(m - b, y + 1, z1, m + b, y + 1, z1 + 2, M + "gilded_pillar" if False else M + "carved_marble" if not dark else "chiseled_polished_blackstone")
        for x in range(m - a, m + a + 1): h.stairs(x, y, z1 + 5, step + "_stairs", "north")
        for x in range(m - b, m + b + 1): h.stairs(x, y + 1, z1 + 3, step + "_stairs", "north")
        t = y + 2; h.set(m, t, z1 + 1, M + seat + "_throne", facing="south"); SIGN(h, m, y + (5 if high >= 8 else 4), z1, sign, 3 if high >= 8 else 2)
        for s in (-1, 1):
            put(h, m + s * 3, t, z1 + 1, "candle_stand"); put(h, m + s * 4, t, z1, "treasure_heap" if s > 0 else "spirit_stone_heap"); put(h, m + s * b, t, z1 + 1, "vase_stand"); put(h, m + s * (b + 1), y + 1, z1 + 1, "bronze_brazier")
            for x in (m + s * 5, m + s * 6, m + s * (a + 1), m + s * (a + 2)): x1 <= x <= x2 and drape(h, x, y + (2 if abs(x - m) <= b else 1 if abs(x - m) <= a else 0), z1, color)
            put(h, m + s * (a - 1), y + 1, z1 + 3, "incense_burner"); put(h, m + s * a, y + 1, z1 + 1, "war_drum" if s < 0 else "bronze_bell")
        reception(h, x1, y, z1 + 6, x2, z2, color, style.pillar)
        for x in (x1, x2): put(h, x, y, z1 + 1, "folding_screen", "east" if x == x1 else "west"); put(h, x, y, z1 + 3, "bonsai")
        for x in (m - w // 4, m + w // 4):
            n = height(h, x, y, (z1 + z2) // 2); n > 4 and empty(h, x, y, (z1 + z2) // 2) and h.lantern(x, y + n - 1, (z1 + z2) // 2, style.lamp)
        if master: person(h, m, t, z1 + 2, "sect_member", Sect=kind, Role=2, Realm=realm)
        elif realm is not None: person(h, m, t, z1 + 2, "citizen", Kind=4, Realm=realm)
    return f

def treasury(tier, sect, style, color, sign="treasure", keeper=None):
    """Treasures on pedestals. tier: how good they are. In a sect they cost contribution, elsewhere spirit stones."""
    def pedestal(h, x, y, z, up=0):
        if empty(h, x, y, z): h.set(x, y, z, M + "treasure_pedestal", {"id": M + "pedestal", "tier": max(0, min(2, tier + up)), **({"sect": sect} if sect else {})}, facing="south")
    def f(h, x1, y, z1, x2, z2):
        m, w, d = (x1 + x2) // 2, x2 - x1 + 1, z2 - z1 + 1; high = height(h, m, y, z1); block = M + "carved_marble"
        k = min(4, w // 2 - 1); h.fill(m - k, y, z1, m + k, y, z1 + 1, block); SIGN(h, m, y + 3, z1, sign, 2 if high >= 5 else 1)
        pedestal(h, m, y + 1, z1 + 1, 1)
        for s in (-1, 1):
            put(h, m + s, y + 1, z1, "candle_stand"); put(h, m + s * 2, y + 1, z1, "treasure_heap" if s > 0 else "spirit_stone_heap"); put(h, m + s * k, y + 1, z1, "vase_stand"); w >= 9 and drape(h, m + s * (k + 1), y, z1, color)
            put(h, m + s * (w // 2), y, z1 + 1, "curio_shelf", "east" if s < 0 else "west"); put(h, m + s * (w // 2), y + 1, z1 + 1, "curio_shelf", "east" if s < 0 else "west")
        for z in range(z1 + 4, z2, 3):                              # two rows, and two more in a wide hall
            for x in [m - 3, m + 3] + ([m - 7, m + 7] if w >= 17 else []):
                if x1 < x < x2: pedestal(h, x, y, z)
        rugs(h, m, y, z1 + 4, z2, color)
        for x, q in ((x1, "east"), (x2, "west")):
            for i, z in enumerate(range(z1 + 3, z2, 2)): (put(h, x, y, z, "weapon_rack", q) if i % 3 == 0 else put(h, x, y, z, "curio_shelf", q) if i % 3 == 1 else put(h, x, y, z, "vase_stand", q)); scroll(h, x, y + 1, z + 1, q)
            put(h, x, y, z2, "bronze_brazier")
        x = m + 2 if w > 7 else m + 1; z = min(z1 + 3, z2)
        if keeper is not None: person(h, x - 4 if w > 7 else m - 1, y, z, "sect_member", Sect=sect, Role=1, Realm=keeper)
        elif not sect: person(h, x, y, z, "merchant", Auctioneer=Byte(0), Grade=max(0, tier - 1)); person(h, x - 4 if w > 7 else m - 1, y, z2, "citizen", Kind=1, Realm=1 + tier)
    return f

def residence(color, sign, cloth="red", person_=None):
    """Where a master or a lord lives: a great bed behind a screen, a study, and what they have won in their life."""
    def f(h, x1, y, z1, x2, z2):
        m, w, d = (x1 + x2) // 2, x2 - x1 + 1, z2 - z1 + 1
        great_bed(h, x1 + 2, y, z1, cloth); put(h, x1, y, z1, "vase_stand"); put(h, x1 + 3, y, z1, "candle_stand"); d >= 5 and put(h, x1 + 2, y, z1 + 3, "folding_screen"); drape(h, x1 + 4, y, z1, color) if w >= 11 else None
        put(h, m, y, z1, "altar_table"); SIGN(h, m, y + 3, z1, sign, 1); put(h, m, y, z1 + 2, color + "_rug")
        if w >= 11: drape(h, x2 - 4, y, z1, color)
        desk(h, x2 - 2, y, z1 + 1); [put(h, x, y + k, z1, "scroll_shelf" if k else "curio_shelf") for x in (x2, x2 - 3) for k in (0, 1)]; hang(h, x2 - 2, y + 2, z1, "calligraphy_scroll")
        put(h, x1, y, z2 - 1, "weapon_rack", "east"); put(h, x1, y, z2, "treasure_heap"); put(h, x1 + 1, y, z2, "spirit_stone_heap"); put(h, x2, y, z2, "bronze_brazier"); put(h, x2, y, z1 + 2, "bonsai", "west")
        tea(h, x2 - 2, y, z2 - 1 if d >= 5 else z2, color, "ewns"); d >= 7 and tea(h, x1 + 3, y, z2 - 1, color, "ewns", "go_table"); put(h, m, y, z2 - 1, color + "_rug")
        for x, q in ((x1, "east"), (x2, "west")): [scroll(h, x, y, z, q) for z in range(z1 + 1, z2)]
        if person_: person(h, m, y, z1 + 3, *person_[:1], **person_[1])
    return f

# --- Towers ------------------------------------------------------------------------------------
def tower(color="red", sign=None, master=False, loot="town"):
    """The storeys of a pagoda from the bottom to the top: f counts them, n is how many there are."""
    def f(h, floor, n, x1, y, z1, x2, z2):
        m, c, w = (x1 + x2) // 2, (z1 + z2) // 2, x2 - x1 + 1; q = ((x1, "east"), (x2, "west"))
        if w < 3: return
        if floor == n - 1 or w < 5: barrel(h, x1, y, z2, loot); put(h, x2, y, z2, "incense_burner", "north"); put(h, m, y, c, color + "_cushion", "south"); return
        if floor == 0:                                              # doors in the north and in the south, so the middle stays free
            put(h, m, y, c, color + "_rug")
            for x, f_ in q:
                put(h, x, y, c, "altar_table" if not master else "official_chair", f_); hang(h, x, y + 2, c, (sign + "_emblem") if sign and w >= 7 else "calligraphy_scroll", f_) if sign else scroll(h, x, y, c, f_)
                put(h, x, y, z2, "vase_stand"); put(h, x, y, z1, "vase_stand"); s = 1 if f_ == "east" else -1
                for z in (c - 2, c + 2): put(h, x + s * (2 if w > 7 else 1), y, z, color + "_cushion", f_ if f_ == "west" else "west") if False else put(h, x, y, z, "candle_stand") if w >= 7 else None
                if w >= 9: [put(h, x + 2 * s, y, z, color + "_cushion", "west" if s > 0 else "east") for z in (c - 1, c + 1)]
            return
        if w >= 13:                                                 # as large as a hall, so it is furnished like one
            n_ = height(h, m, y, c); k = w // 4
            for x in (m - k, m + k):
                for z in (c - k, c + k): n_ > 3 and empty(h, x, y + n_ - 1, z) and h.lantern(x, y + n_ - 1, z, M + "paper_lantern")
            look = (floor - 1) % 3
            if look == 0: library(loot if master else None, color)(h, x1, y, z1, x2, z2)
            elif look == 1:
                if master: canopy(h, x1, y, z1, x2, z2, color); residence(color, sign or "city")(h, x1, y, z1, x2, z2)
                else: put(h, m, y, z1, "altar_table"); [candle(h, m + s * 2, y, z1) for s in (-1, 1)]; hang(h, m, y + 2, z1, "calligraphy_scroll")
                reception(h, x1, y, z1 + 3, x2, z2 - 3, color)
            else:
                for x in range(x1 + 3, x2 - 1, 5):
                    for z in range(z1 + 4, z2 - 1, 5): tea(h, x, y, z, color, "wens", "tea_table" if (x + z) % 2 else "go_table")
                for x, f_ in q: [(put(h, x, y, z, ("curio_shelf", "vase_stand", "weapon_rack", "bonsai")[(z - z1) // 2 % 4], f_), scroll(h, x, y, z + 1, f_)) for z in range(z1 + 3, z2 - 1, 2)]
                [put(h, m + s * 3, y, z2, "folding_screen", "north") for s in (-1, 1)]; put(h, m, y, z2, "treasure_heap" if master else "blossom_vase", "north"); [candle(h, m + s, y, z2) for s in (-1, 1)]
            return
        kind = (("study", "bed", "treasure", "quiet") if master else ("books", "tea", "quiet", "curio"))[(floor - 1) % 4]
        if kind == "bed" and w >= 5: great_bed(h, x1 + 1 if (x1 + 1, z1) not in h.keep else x2, y, z2 - 1, "red") if False else canopy(h, x1, y, z1, x2, z2, color)
        elif kind == "study":
            desk(h, m, y, c); [put(h, x, y + k, z, "scroll_shelf", f_) for x, f_ in q for z in range(z1, z2 + 1) if z != c for k in (0, 1)]; put(h, m, y, z2, "bonsai"); candle(h, m - 2, y, c); candle(h, m + 2, y, c)
        elif kind == "treasure": [put(h, x, y, z, "curio_shelf", f_) for x, f_ in q for z in (c - 1, c, c + 1)]; put(h, m, y, c, "treasure_heap"); put(h, m, y, z2, "spirit_stone_heap"); put(h, m - 1, y, z2, "weapon_rack", "north") if w >= 7 else None; put(h, x1, y, z2, "vase_stand")
        elif kind == "books": [put(h, x, y + k, z, "scroll_shelf", f_) for x, f_ in q for z in (c - 1, c, c + 1) for k in (0, 1)]; tea(h, m, y, c, color, "ns"); put(h, x1, y, z2, "vase_stand"); candle(h, x2, y, z2)
        elif kind == "tea": tea(h, m, y, c, color, "wens", "go_table"); put(h, x1, y, z2, "bonsai"); put(h, x2, y, z2, "blossom_vase"); [scroll(h, x, y, c, f_) for x, f_ in q]
        elif kind == "quiet": put(h, m, y, c, color + "_rug"); put(h, m, y, z2, "altar_table", "north"); [put(h, m + a, y, c, color + "_cushion", "south") for a in (-1, 1)]; candle(h, x1, y, z2); candle(h, x2, y, z2)
        else: [put(h, x, y, z, "curio_shelf", f_) for x, f_ in q for z in (c, c + 1)]; put(h, m, y, c, "vase_stand"); barrel(h, x1, y, z2, loot); put(h, x2, y, z2, "bronze_gong") if w >= 7 else None
    return f

def canopy(h, x1, y, z1, x2, z2, color):
    """A bedroom in a tower: the bed in the middle of the southern wall."""
    m, c = (x1 + x2) // 2, (z1 + z2) // 2
    if all(empty(h, x, y, z) for x in (m, m + 1) for z in (z2, z2 - 1)):
        bed(h, m, y, z2 - 1, "red", "south"); bed(h, m + 1, y, z2 - 1, "red", "south"); h.set(m, y + 1, z2, M + "bed_canopy", facing="north")
    put(h, m - 1, y, z2, "candle_stand"); put(h, x1, y, z2, "vase_stand"); put(h, x2, y, z2, "vase_stand"); put(h, m, y, c - 1 if x2 - x1 > 5 else z1, color + "_rug")
    for x, q in ((x1, "east"), (x2, "west")): put(h, x, y, c, "curio_shelf", q); scroll(h, x, y, c + 1, q)
