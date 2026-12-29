"""All buildings of the mod and where they appear. Run through gen_assets.py."""
from build import *
from common import D, write_json
from interiors import bed, dormitory, library
M = "endlessheavens:"
STONES = ["stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "andesite"]

def table(b, x, y, z): b.set(x, y, z, M + "square_table", facing="south"); b.set(x - 1, y, z, M + "drum_stool", facing="east"); b.set(x + 1, y, z, M + "drum_stool", facing="west")

def shrine():
    b = Build(13, 14, 14)
    b.fill(0, 0, 0, 12, 0, 13, ["grass_block", "grass_block", "moss_block"])
    b.fill(5, 0, 9, 7, 0, 13, STONES)
    def inside(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2
        h.set(m, y, z1, "chiseled_stone_bricks"); h.set(m, y + 1, z1, "gold_block"); h.set(m, y + 3, z1, M + "landscape_scroll", facing="south") if False else None
        h.set(m - 1, y, z1, "red_candle", candles="3", lit="true", waterlogged="false"); h.set(m + 1, y, z1, "red_candle", candles="4", lit="true", waterlogged="false")
        h.chest(x1, y, z1 + 1, "shrine", "east")
        h.set(m, y, z1 + 1, "decorated_pot", facing="south", cracked="false", waterlogged="false")
    b.paste(hall(7, 6, TOWN, 3, furnish=inside), 1, 0, 1)
    for x in (3, 9): lamp_post(b, x, 12)
    cherry(b, 11, 11)
    return b

DEEP = 13   # the ground is this high above the bottom of the tomb
def tomb():
    """A mound with a gate, and below it: stairs, a trapped corridor, a hall of the guards and the chamber with the coffin. Every trap can be walked around."""
    b = Build(25, DEEP + 12, 45, clear=False); G, F, m, r = DEEP, DEEP - 8, 12, b.rng
    brick = ["deepslate_bricks", "deepslate_bricks", "deepslate_tiles", "cracked_deepslate_bricks", "polished_deepslate"]; floor = lambda x1, z1, x2, z2: b.fill(x1, F, z1, x2, F, z2, M + "tomb_floor")
    trap = lambda x, z, kind: b.set(x, F, z, M + kind + "_trap", sprung="false")
    for x in range(25):
        for z in range(40):
            t = 7.5 * math.sin(math.pi * (x + .5) / 25) ** .8 * math.sin(math.pi * min(z + 5, 44) / 46) ** .8; top = G + max(0, min(8, int(t + .5) - (1 if z > 36 else 0)))
            for y in range(G - 3, top + 1): b.set(x, y, z, "grass_block" if y == top else "dirt", **({"snowy": "false"} if y == top else {}))
    def room(x1, z1, x2, z2, high): b.fill(x1 - 1, F - 1, z1 - 1, x2 + 1, F + high + 1, z2 + 1, brick); b.fill(x1, F + 1, z1, x2, F + high, z2, "air"); floor(x1, z1, x2, z2)
    room(2, 2, 22, 11, 6); room(3, 14, 21, 21, 5); room(10, 23, 14, 30, 4)
    for z1, z2 in ((12, 13), (22, 22)): b.fill(m - 1, F + 1, z1, m + 1, F + 3, z2, "air"); floor(m - 1, z1, m + 1, z2)
    # The gate and the stairs
    for i in range(8):
        z = 31 + i; b.fill(9, F + i, z, 15, F + i + 6, z, brick); b.fill(10, F + i + 1, z, 14, F + i + 5, z, "air")
        for x in range(10, 15): b.stairs(x, F + 1 + i, z, "deepslate_brick_stairs", "south")
    b.fill(9, G - 1, 39, 15, G, 44, STONES); b.fill(8, G + 1, 39, 16, G + 5, 39, brick); b.fill(10, G + 1, 38, 14, G + 4, 44, "air"); b.fill(10, G, 39, 14, G, 44, STONES)
    for x in (8, 16): b.fill(x, G + 1, 40, x, G + 4, 40, M + "gilded_pillar" if False else "polished_deepslate"); b.set(x, G + 1, 42, M + "stone_lantern" if False else "chiseled_deepslate"); b.lantern(x, G + 2, 42, "soul_lantern", False)
    b.fill(7, G + 5, 40, 17, G + 5, 40, "deepslate_tile_slab", type="bottom", waterlogged="false")
    for x in (10, 14): b.set(x, F + 3, 30, "soul_wall_torch", facing="east" if x == 10 else "west"); b.set(x, F + 3, 24, "soul_wall_torch", facing="east" if x == 10 else "west")
    # The corridor: arrows, then a floor that gives way over old stakes, with a ledge along one wall
    trap(11, 29, "arrows"); trap(13, 28, "arrows"); b.fill(11, F - 4, 25, 13, F - 1, 26, "air"); b.fill(10, F - 5, 24, 14, F - 5, 27, brick)
    for x, z in [(10, 25), (10, 26), (14, 25), (14, 26)] + [(x, z) for x in range(10, 15) for z in (24, 27)]: b.fill(x, F - 5, z, x, F - 1, z, brick)
    for x in range(11, 14):
        for z in (25, 26): trap(x, z, "pit"); (x + z) % 2 and b.set(x, F - 4, z, "pointed_dripstone", vertical_direction="up", thickness="tip", waterlogged="false")
    b.set(11, F - 4, 26, M + "bone_pile", facing="east"); b.fill(13, F - 4, 25, 13, F - 1, 25, "ladder", facing="west", waterlogged="false"); b.set(13, F - 4, 25, "ladder", facing="west", waterlogged="false")
    # The hall of the guards
    for x in (7, 17):
        for z in (16, 19): b.fill(x, F + 1, z, x, F + 5, z, "polished_deepslate"); b.set(x + (1 if x < m else -1), F + 3, z, "soul_wall_torch", facing="east" if x < m else "west")
    for x, z, f in ((3, 15, "east"), (3, 18, "east"), (21, 17, "west"), (21, 20, "west")): b.set(x, F + 1, z, M + "sitting_skeleton", facing=f)
    for x, z in ((5, 21), (19, 14), (9, 14)): b.set(x, F + 1, z, M + "bone_pile", facing=r.choice(("north", "east")))
    b.set(16, F + 1, 21, M + "war_drum", facing="north"); b.set(8, F + 1, 21, M + "bronze_gong", facing="north"); b.chest(21, F + 1, 14, "tomb", "west")
    for x, z in ((m, 20), (m - 1, 17), (m + 1, 17), (m, 14), (5, 17), (19, 18)): trap(x, z, "spikes")
    trap(20, 15, "gas"); b.mob(6, F + 1, 18, M + "bone_cultivator", Realm=0); b.mob(18, F + 1, 17, M + "bone_cultivator", Realm=0)
    # The burial chamber
    b.fill(8, F + 1, 3, 16, F + 1, 7, "polished_deepslate"); [b.stairs(x, F + 1, 8, "polished_deepslate_stairs", "north") for x in range(8, 17)]
    b.set(m, F + 2, 4, M + "stone_coffin", facing="north"); b.set(m, F + 2, 5, "barrier") if False else None
    for x in (10, 14): b.set(x, F + 2, 6, M + "bronze_brazier", facing="south")
    for x in (5, 19):
        for z in (4, 9): b.fill(x, F + 1, z, x, F + 6, z, M + "lacquer_pillar", axis="y")
    b.set(m, F + 5, 2, M + "landscape_scroll", facing="south") if False else None
    for x, w in ((2, "treasure_heap"), (3, "spirit_stone_heap"), (22, "treasure_heap"), (21, "vase_stand")): b.set(x, F + 1, 2, M + w, facing="south")
    b.chest(9, F + 2, 3, "tomb", seal=1); b.chest(15, F + 2, 3, "tomb", seal=2); b.chest(22, F + 1, 6, "tomb", "west"); b.set(2, F + 1, 6, M + "weapon_rack", facing="east")
    b.set(7, F + 1, 10, M + "skeleton_remains", facing="north"); b.set(18, F + 1, 11, M + "bone_pile", facing="west"); b.set(3, F + 1, 11, M + "sitting_skeleton", facing="north")
    trap(m, 10, "bones"); trap(m - 2, 9, "spikes"); trap(m + 2, 9, "spikes"); trap(21, 6, "gas"); trap(4, 3, "arrows"); trap(20, 3, "spikes")
    for x in (7, 17): b.lantern(x, F + 6, 6, "soul_lantern")
    b.mob(m, F + 2, 7, M + "bone_cultivator", Realm=2); return b

def bandit_fort():
    b = Build(27, 16, 27)
    b.fill(0, 0, 0, 26, 0, 26, ["coarse_dirt", "dirt_path", "grass_block", "coarse_dirt"])
    for i in range(27):
        for x, z in ((i, 0), (i, 26), (0, i), (26, i)):
            t = 4 + (i % 2)
            b.fill(x, 1, z, x, t, z, "spruce_log", axis="y"); b.set(x, t + 1, z, "pointed_dripstone", vertical_direction="up", thickness="tip", waterlogged="false")
    b.fill(11, 1, 26, 15, 6, 26, "air"); b.fill(10, 5, 26, 16, 5, 26, "spruce_log", axis="x")
    for x, z in ((3, 3), (23, 3), (3, 23), (23, 23)):                      # watchtowers
        for a, c in ((x - 1, z - 1), (x + 1, z - 1), (x - 1, z + 1), (x + 1, z + 1)): b.fill(a, 1, c, a, 6, c, "stripped_spruce_log", axis="y")
        b.fill(x - 2, 7, z - 2, x + 2, 7, z + 2, "spruce_planks"); b.ring(x - 2, 8, z - 2, x + 2, z + 2, "spruce_fence")
        b.roof(x - 3, 10, z - 3, x + 3, z + 3, "spruce", lamps=False)
        for a, c in ((x - 2, z - 2), (x + 2, z - 2), (x - 2, z + 2), (x + 2, z + 2)): b.fill(a, 8, c, a, 9, c, "spruce_fence")
        b.fill(x, 1, z - 1, x, 7, z - 1, "spruce_planks"); b.fill(x, 1, z, x, 7, z, "ladder", facing="south", waterlogged="false")
    def inside(h, x1, y, z1, x2, z2):
        h.chest(x1, y, z1, "bandit"); h.chest(x2, y, z1, "bandit"); h.set(x1 + 2, y, z1, "barrel", facing="up", open="false"); table(h, (x1 + x2) // 2, y, z1 + 3)
    b.paste(hall(11, 8, Style("spruce", "stripped_spruce_log", "spruce_planks", "spruce", base="cobblestone", floor="spruce_planks"), 4, furnish=inside, lamps=False), 6, 0, 3)
    b.set(13, 1, 19, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
    for x, z in ((8, 20), (18, 18), (20, 14)): b.fill(x, 1, z, x, 1 + x % 2, z, "hay_block", axis="y")
    for x, z, r in ((13, 8, 1), (9, 18, 0), (17, 18, 0), (13, 22, 0), (6, 14, 0)): b.mob(x, 2 if z == 8 else 1, z, M + "rogue_cultivator", Realm=r)
    return b

def giant_sword():
    """One of the blades that were left behind on an old battlefield."""
    b = Build(9, 24, 9, clear=False)
    for x in range(9):
        for z in range(9):
            r = math.hypot(x - 4, z - 4)
            if r < 4.4: b.set(x, 0, z, b.rng.choice(["tuff", "gravel", "coarse_dirt"]))
            if r < 2.4 and b.rng.random() < .8: b.set(x, 1, z, b.rng.choice(["cobbled_deepslate", "tuff", "gravel"]))
    b.set(4, 1, 4, "chiseled_deepslate"); b.set(4, 2, 4, M + "great_iron_sword", facing="south", size="4"); b.fill(4, 3, 4, 4, 15, 4, M + "monument_core")
    b.chest(6, 1, 6, "battlefield")
    return b

# --- Sects -------------------------------------------------------------------------------------
def person(b, x, y, z, sect, role=0, realm=1): b.mob(x, y, z, M + "sect_member", Sect=sect, Role=role, Realm=realm)

def wall(b, x1, y, z1, x2, z2, style, height=5):
    """A wall with a small roof on top."""
    b.ring(x1, y, z1, x2, z2, full(style.base)); b.ring(x1, y + 1, z1, x2, z2, style.wall, height - 1)
    for x in range(x1, x2 + 1):
        for z in (z1, z2):
            if x % 6 == x1 % 6: b.fill(x, y + 1, z, x, y + height - 1, z, style.pillar, axis="y")
            b.set(x, y + height, z, full(style.roof)); b.stairs(x, y + height, z - 1, style.roof + "_stairs", "south"); b.stairs(x, y + height, z + 1, style.roof + "_stairs", "north"); b.set(x, y + height + 1, z, style.roof + "_slab", type="bottom", waterlogged="false")
    for z in range(z1, z2 + 1):
        for x in (x1, x2):
            if z % 6 == z1 % 6: b.fill(x, y + 1, z, x, y + height - 1, z, style.pillar, axis="y")
            b.set(x, y + height, z, full(style.roof)); b.stairs(x - 1, y + height, z, style.roof + "_stairs", "east"); b.stairs(x + 1, y + height, z, style.roof + "_stairs", "west"); b.set(x, y + height + 1, z, style.roof + "_slab", type="bottom", waterlogged="false")

def dummy(b, x, y, z):
    b.set(x, y, z, "dark_oak_fence"); b.set(x, y + 1, z, "hay_block", axis="y"); b.set(x, y + 2, z, "carved_pumpkin", facing="south")

GATE_ANCHORS = ((13, 21), (41, 21), (16, 41), (38, 41))   # the same places are in world/Gate.java

def sealed_gate():
    """An arena before a ring of dark stone. Four chains hold the seal, nobody remembers who closed it."""
    b = Build(55, 34, 55, clear=False)
    hx, hy, hz = 27, 15, 7
    channel = set()                                              # from every stele to the foot of the gate, and around the middle
    for ax, az in GATE_ANCHORS:
        for i in range(101): channel.add((round(ax + (27 - ax) * i / 100), round(az + (29 - az) * i / 100)))
    for z in range(12, 30): channel.add((27, z))
    for x in range(55):
        for z in range(55):
            r = math.hypot(x - 27, z - 29)
            if r > 25.5: continue
            b.fill(x, 1, z, x, 24, z, "air")
            name = "sealstone_tiles" if (x // 2 + z // 2) % 2 else "sealstone_bricks"
            if any(abs(r - q) < .55 for q in (8, 16, 22)): name = "carved_sealstone" if (x + z) % 3 == 0 else "gate_ring"
            if (x, z) in channel or r < 2.5: name = "sealstone_channel"
            if r >= 24 and b.rng.random() < .4: b.set(x, 0, z, "gravel"); continue
            b.set(x, 0, z, M + name)
    for a in range(20, 341, 20):                                 # broken pillars around the arena
        x, z = round(27 + 22 * math.sin(math.radians(a + 180))), round(29 + 22 * math.cos(math.radians(a + 180)))
        if z < 12: continue
        h = b.rng.randrange(3, 13); b.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, M + "sealstone_bricks"); b.fill(x, 2, z, x, h, z, M + "sealstone_pillar", axis="y")
        if h > 9: b.fill(x - 1, h, z - 1, x + 1, h, z + 1, M + "sealstone_slab", type="top", waterlogged="false"); b.set(x, h, z, M + "carved_sealstone"); b.set(x, h + 1, z, M + "bronze_brazier", facing="south")
    b.fill(15, 1, 4, 39, 1, 10, M + "sealstone_bricks"); b.fill(17, 2, 5, 37, 2, 9, M + "sealstone_tiles")
    for x in range(17, 38): b.stairs(x, 2, 10, M + "sealstone_stairs", "north")
    for x in range(15, 40): b.stairs(x, 1, 11, M + "sealstone_stairs", "north")
    ring(b, hx, hy, hz, 10, "gate_ring", False)
    for x in (13, 41): b.fill(x - 1, 1, 6, x + 1, 1, 8, M + "sealstone_bricks"); b.fill(x, 2, 7, x, 20, 7, M + "sealstone_pillar", axis="y"); b.fill(x - 1, 21, 6, x + 1, 21, 8, M + "carved_sealstone"); b.set(x, 22, 7, M + "bronze_brazier", facing="south")
    for x, z in GATE_ANCHORS: b.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, M + "carved_sealstone"); b.set(x, 1, z, M + "seal_anchor", broken="false")
    return b

def ring(b, cx, cy, cz, r, frame, open_):
    """A standing ring with a raised rim and glowing runes, filled with the veil. Its heart draws the seal."""
    for x in range(cx - r - 3, cx + r + 4):
        for y in range(3 if r > 8 else 1, cy + r + 4):
            q = math.hypot(x - cx, y - cy); turn = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 30
            for z in (cz - 1, cz, cz + 1):
                if z == cz and q < r + .5: b.set(x, y, z, M + "seal_veil")
                elif r <= q < r + 3 and (z == cz or q >= r + .4): b.set(x, y, z, M + (frame + "_rune" if z != cz and abs(q - r - 1.4) < .55 and turn < 14 else frame))
    b.set(cx, cy, cz, M + "gate_heart", {"id": M + "gate_heart", "Radius": r}, facing="south", open=str(open_).lower())

# name: (builder, spacing, separation, regions here, normal biomes, adaptation, how far above the ground it starts)
STRUCTURES = {
    "shrine": (shrine, 13, 5, ["plum_valley", "bamboo_sea", "jade_lakes", "cloud_pillars"], ["#minecraft:is_forest", "#minecraft:is_mountain"], "beard_thin"),
    "tomb": (tomb, 26, 10, ["ashen_wasteland", "blood_marsh", "bamboo_sea", "jade_lakes"], ["minecraft:plains", "minecraft:meadow", "minecraft:savanna", "minecraft:swamp"], "none", -DEEP),
    "bandit_fort": (bandit_fort, 24, 9, ["bamboo_sea", "ashen_wasteland", "blood_marsh", "plum_valley"], ["#minecraft:is_taiga", "minecraft:plains", "#minecraft:is_savanna"], "beard_thin"),
    "sealed_gate": (sealed_gate, 38, 16, ["ashen_wasteland", "blood_marsh"], ["minecraft:desert", "minecraft:badlands", "minecraft:plains"], "beard_thin"),
    "giant_sword": (giant_sword, 9, 4, ["ashen_wasteland"], ["#minecraft:is_badlands"], "none"),
}

# Towns and sects share one grid, so they never overlap. The weight decides where several fit.
GREAT = {"sealed_gate": 3}   # the others are in sites.py

def salt(name): return sum(ord(c) * 7919 ** (i % 3) for i, c in enumerate(name)) % 2000000000
def structure_set(name, spacing, separation, structures):
    """Small places. They keep away from everything large."""
    write_json(D + f"worldgen/structure_set/{name}.json", {"placement": {"type": M + "spread", "salt": salt(name), "spacing": spacing, "separation": separation,
        "avoid": [{"other_set": M + "great_places", "chunk_count": 11}, {"other_set": M + "imperial_capital", "chunk_count": 14}]}, "structures": [{"structure": M + n, "weight": w} for n, w in structures]})

def add_structure(name, build, spacing, separation, ours, normal, adaptation, start=0):
    build().save(D + f"structure/{name}.nbt")
    write_json(D + f"tags/worldgen/biome/has_structure/{name}.json", {"values": [M + b for b in ours] + normal})
    common = {"biomes": f"#{M}has_structure/{name}", "step": "surface_structures", "terrain_adaptation": adaptation}
    if name in GREAT:   # own structure type: turns the gate to open ground; no monsters appear here
        write_json(D + f"worldgen/structure/{name}.json", {"type": M + "place", **common, "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}, "template": M + name, "height": start})
        return
    write_json(D + f"worldgen/template_pool/{name}.json", {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:single_pool_element", "location": M + name, "processors": "minecraft:empty", "projection": "rigid"}}]})
    write_json(D + f"worldgen/structure/{name}.json", {"type": "minecraft:jigsaw", **common, "spawn_overrides": {}, "max_distance_from_center": 80, "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1, "start_height": {"absolute": start}, "start_pool": M + name, "use_expansion_hack": False})
    structure_set(name, spacing, separation, [(name, 1)])

# --- Loot --------------------------------------------------------------------------------------
def entry(item, weight=1, lo=1, hi=1, component=None):
    f = []
    if hi > 1: f.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if component: f.append({"function": "minecraft:set_components", "components": component})
    e = {"type": "minecraft:item", "name": item if ":" in item else "minecraft:" + item, "weight": weight}
    if f: e["functions"] = f
    return e
def scrolls(weight, *names): return [entry(M + "technique_scroll", weight, component={M + "technique": n}) for n in names]
def manuals(weight, *names): return [entry(M + "cultivation_manual", weight, component={M + "manual": n}) for n in names]
def pool(lo, hi, *entries): return {"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi} if lo != hi else lo, "entries": list(entries)}
STONE = lambda w, a, b: entry(M + "spirit_stone", w, a, b)
HERB = lambda n, w, a, b: entry(M + n, w, a, b)
LOOT = {
    "shrine": [pool(2, 4, STONE(4, 1, 4), HERB("spirit_grass", 4, 1, 4), entry("bread", 3, 1, 4), entry("red_candle", 2, 1, 3), entry("golden_apple", 1), entry(M + "healing_pill", 1, 1, 2)), pool(1, 1, entry("paper", 6, 1, 3), *scrolls(1, "sword_wave", "iron_body", "gale_kick", "stone_spikes", "finger_ray", "turtle_breath"), *manuals(1, "flowing_river"))],
    "town": [pool(2, 4, entry("bread", 4, 1, 5), entry("cooked_porkchop", 3, 1, 3), entry("emerald", 2, 1, 4), entry("rice" if False else "wheat", 3, 2, 8), STONE(1, 1, 2), entry("paper", 2, 1, 4)), pool(1, 1, entry("paper", 4), entry(M + "sect_letter", 1))],
    "smith": [pool(3, 5, entry("iron_ingot", 5, 1, 5), entry("iron_sword", 2), entry("iron_chestplate", 1), entry("coal", 4, 2, 8), entry("gold_ingot", 2, 1, 3), entry("diamond", 1))],
    "herbalist": [pool(3, 5, HERB("spirit_grass", 5, 2, 6), HERB("moon_orchid", 3, 1, 3), HERB("cloud_ginseng", 2, 1, 2), HERB("jade_shoot", 2, 1, 2), entry("glass_bottle", 3, 1, 4), entry(M + "healing_pill", 2, 1, 2), entry(M + "qi_gathering_pill", 2, 1, 2))],
    "auction": [pool(1, 3, STONE(4, 4, 12), entry("emerald", 3, 3, 9), entry("diamond", 1, 1, 2)), pool(1, 1, entry("paper", 8), *scrolls(1, "needle_rain", "dragon_uppercut", "petal_blades", "tiger_claws", "soul_chime", "cloud_hands"), *manuals(1, "blazing_sun", "stone_body"))],
    "sect_library": [pool(2, 4, STONE(4, 1, 4), entry("book", 4, 1, 3), entry("paper", 3, 2, 6), HERB("spirit_grass", 3, 1, 3), entry("experience_bottle", 1, 1, 3), entry(M + "clear_mind_pill", 2, 1, 2), entry(M + "shield_talisman", 2, 1, 2))],
    "bandit": [pool(3, 5, entry("iron_ingot", 3, 2, 6), entry("emerald", 3, 1, 6), STONE(3, 2, 6), entry("cooked_beef", 3, 2, 5), entry("arrow", 2, 4, 16), entry(M + "fire_talisman", 2, 1, 3), entry(M + "raging_blood_pill", 1)), pool(1, 1, entry("iron_axe", 2), *scrolls(1, "sword_wave", "dragon_uppercut", "needle_rain", "gale_kick", "thousand_fists", "tiger_claws"), *manuals(1, "crimson_battle", "blazing_sun"))],
    "tomb": [pool(2, 4, STONE(5, 3, 9), entry("bone", 3, 2, 6), entry("gold_ingot", 3, 2, 6), entry("diamond", 1, 1, 3), entry(M + "beast_core", 2, 1, 2), entry(M + "spirit_ascent_pill", 1), entry(M + "thunder_talisman", 2, 1, 2)), pool(1, 1, *scrolls(1, "petal_blades", "lions_roar", "dragon_uppercut", "soul_chime", "spirit_chains", "frozen_moon", "crane_dive"), *manuals(2, "stone_body", "flowing_river", "crimson_battle"), *manuals(1, "heaven_swallowing"), entry("paper", 4)), {**pool(1, 1, entry(M + "soul_lotus")), "conditions": [{"condition": "minecraft:random_chance", "chance": .05}]}],
    "battlefield": [pool(2, 4, entry("iron_nugget", 4, 4, 12), entry("iron_sword", 2), STONE(3, 2, 5), HERB("fire_lily", 2, 1, 2), entry("netherite_scrap", 1))],
}

def run():
    for name, spec in STRUCTURES.items(): add_structure(name, *spec)
    for name, pools in LOOT.items(): write_json(D + f"loot_table/chests/{name}.json", {"type": "minecraft:chest", "pools": pools})
    write_json(D + "tags/worldgen/structure/places.json", {"values": [M + n for n in STRUCTURES]})
