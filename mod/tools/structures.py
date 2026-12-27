"""All buildings of the mod and where they appear. Run through gen_assets.py."""
from build import *
from common import D, write_json
M = "endlessheavens:"
STONES = ["stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "andesite"]

def bed(b, x, y, z, color="red"):
    b.set(x, y, z, color + "_bed", facing="north", part="foot", occupied="false"); b.set(x, y, z - 1, color + "_bed", facing="north", part="head", occupied="false")

def table(b, x, y, z):
    b.set(x, y, z, "dark_oak_fence"); b.set(x, y + 1, z, "dark_oak_pressure_plate")
    b.stairs(x - 1, y, z, "dark_oak_stairs", "west"); b.stairs(x + 1, y, z, "dark_oak_stairs", "east")

def shrine():
    b = Build(13, 14, 14)
    b.fill(0, 0, 0, 12, 0, 13, ["grass_block", "grass_block", "moss_block"])
    b.fill(5, 0, 9, 7, 0, 13, STONES)
    def inside(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2
        h.set(m, y, z1, "chiseled_stone_bricks"); h.set(m, y + 1, z1, "gold_block"); h.set(m, y + 2, z1, "player_head", rotation="8", powered="false") if False else None
        h.set(m - 1, y, z1, "red_candle", candles="3", lit="true", waterlogged="false"); h.set(m + 1, y, z1, "red_candle", candles="4", lit="true", waterlogged="false")
        h.chest(x1, y, z1 + 1, "shrine", "east")
        h.set(m, y, z1 + 1, "decorated_pot", facing="south", cracked="false", waterlogged="false")
    b.paste(hall(7, 6, TOWN, 3, furnish=inside), 1, 0, 1)
    for x in (3, 9): lamp_post(b, x, 12)
    cherry(b, 11, 11)
    return b

def tomb():
    b = Build(17, 12, 25, clear=False)
    # An overgrown mound with a passage, a trapped hall and a burial chamber.
    for x in range(17):
        for z in range(25):
            top = min(9, int(3 + 6.5 * math.sin(math.pi * (x + .5) / 17) * math.sin(math.pi * min(z + 6, 24.5) / 26) + .5))
            if z > 20: top = 0 if 6 <= x <= 10 else min(top, 25 - z)
            for y in range(0, top + 1): b.set(x, y, z, "grass_block" if y == top else "dirt", **({"snowy": "false"} if y == top else {}))
    b.fill(5, 0, 12, 11, 6, 21, STONES); b.fill(6, 1, 13, 10, 4, 24, "air"); b.fill(6, 0, 13, 10, 0, 24, STONES)
    b.fill(2, 0, 1, 14, 7, 12, "deepslate_tiles"); b.fill(3, 1, 2, 13, 5, 11, "air")
    b.fill(7, 1, 12, 9, 3, 12, "air")
    for x in (4, 12):
        for z in (3, 7, 10): b.fill(x, 1, z, x, 5, z, "polished_deepslate"); b.set(x, 3, z - 1 if z > 3 else z + 1, "soul_wall_torch", facing="north" if z > 3 else "south")
    b.fill(7, 1, 3, 9, 1, 5, "polished_blackstone"); b.fill(7, 2, 3, 9, 2, 5, "polished_blackstone_slab", type="bottom", waterlogged="false")
    b.chest(8, 1, 2, "tomb"); b.chest(6, 1, 2, "tomb"); b.chest(10, 1, 2, "tomb")
    for z in (15, 18): b.set(8, 1, z, "stone_pressure_plate", powered="false"); b.set(8, 0, z, "tnt", unstable="false") if z == 18 else b.set(5, 2, z, "dispenser", {"id": "minecraft:dispenser", "Items": [{"Slot": Byte(4), "id": "minecraft:arrow", "count": 24}]}, facing="east", triggered="false")
    b.set(6, 1, 15, "stone_pressure_plate", powered="false")
    b.mob(8, 1, 7, M + "rogue_cultivator", Realm=2)
    b.mob(6, 1, 9, "skeleton"); b.mob(10, 1, 9, "skeleton")
    for x in (6, 10): b.fill(x, 1, 22, x, 4, 22, "chiseled_stone_bricks"); b.lantern(x, 5, 22, "soul_lantern", False)
    b.fill(6, 5, 22, 10, 5, 22, "stone_brick_slab", type="bottom", waterlogged="false")
    return b

def bandit_fort():
    b = Build(27, 16, 27)
    b.fill(0, 0, 0, 26, 0, 26, ["coarse_dirt", "dirt_path", "grass_block", "coarse_dirt"])
    for i in range(27):
        for x, z in ((i, 0), (i, 26), (0, i), (26, i)):
            t = 4 + (i % 2)
            b.fill(x, 1, z, x, t, z, "spruce_log", axis="y"); b.set(x, t + 1, z, "pointed_dripstone", vertical_direction="up", thickness="tip", waterlogged="false")
    b.fill(11, 1, 26, 15, 6, 26, "air"); b.fill(10, 5, 26, 16, 5, 26, "spruce_log", axis="x")
    for x, z in ((3, 3), (23, 3), (3, 23), (23, 23)):                      # watchtowers
        for a, c in ((x - 1, z - 1), (x + 1, z - 1), (x - 1, z + 1), (x + 1, z + 1)): b.fill(a, 1, c, a, 8, c, "stripped_spruce_log", axis="y")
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
    b = Build(9, 30, 9, clear=False)
    b.fill(1, 0, 1, 7, 0, 7, ["tuff", "gravel", "coarse_dirt"])
    for y in range(0, 30):
        lean = y // 9
        if y < 20: b.fill(2 + lean, y, 4, 4 + lean, y, 4, ["iron_block", "iron_block", "polished_deepslate"] if y % 5 else "gold_block"); b.set(3 + lean, y, 3, "polished_andesite"); b.set(3 + lean, y, 5, "polished_andesite")
        elif y < 22: b.fill(0 + lean, y, 3, 6 + lean, y, 5, "gold_block" if y == 20 else "cut_copper")
        elif y < 28: b.fill(3 + lean, y, 4, 3 + lean, y, 4, "stripped_mangrove_log", axis="y")
        else: b.fill(2 + lean, y, 3, 4 + lean, y, 5, "gold_block")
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

def dormitory(color):
    def f(h, x1, y, z1, x2, z2):
        for x in range(x1, x2 + 1, 3): bed(h, x, y, z1 + 1, color)
        h.set(x1, y, z2, "barrel", {"id": "minecraft:barrel", "LootTable": M + "chests/town"}, facing="up", open="false"); h.set(x2, y, z2, "crafting_table")
    return f

def library(loot):
    def f(h, x1, y, z1, x2, z2):
        for x in range(x1, x2 + 1): h.fill(x, y, z1, x, y + 2, z1, "bookshelf")
        for z in range(z1 + 2, z2 - 1, 2):
            for x in (x1, x1 + 1, x2 - 1, x2): h.fill(x, y, z, x, y + 1, z, "bookshelf")
        m = (x1 + x2) // 2
        h.set(m, y, z1 + 3, "lectern", facing="south", has_book="false", powered="false"); h.chest(m - 1, y, z1 + 1, loot); h.set(m + 1, y, z1 + 1, "cartography_table")
    return f

def throne(sect, realm, lamp, carpet, seat, master=True):
    def f(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2
        h.fill(m - 3, y, z1, m + 3, y, z1 + 2, "polished_andesite" if sect != "crimson_moon" else "polished_blackstone")
        for x in range(m - 3, m + 4): h.stairs(x, y, z1 + 3, "polished_andesite_stairs" if sect != "crimson_moon" else "polished_blackstone_stairs", "north")
        h.stairs(m, y + 1, z1, seat + "_stairs", "north"); h.fill(m, y, z1 + 4, m, y, z2, carpet + "_carpet")
        for x in (x1, x2):
            for z in range(z1 + 1, z2, 4): h.set(x, y, z, "polished_andesite" if sect != "crimson_moon" else "blackstone"); h.lantern(x, y + 1, z, lamp, False)
        for x in (m - 5, m + 5): h.fill(x, y, z1 + 1, x, y + 2, z1 + 1, "stripped_dark_oak_log", axis="y"); h.set(x, y + 3, z1 + 1, carpet + "_banner", rotation="0")
        if master: person(h, m, y + 1, z1 + 1, sect, 2, realm)
    return f

def dummy(b, x, y, z):
    b.set(x, y, z, "dark_oak_fence"); b.set(x, y + 1, z, "hay_block", axis="y"); b.set(x, y + 2, z, "carved_pumpkin", facing="south")

def sealed_gate():
    """A ruined arena before a ring of black stone. Nobody remembers who closed it."""
    b = Build(55, 34, 55, clear=False)
    old = ["deepslate_tiles", "cracked_deepslate_tiles", "polished_deepslate", "deepslate_tiles", "cobbled_deepslate"]
    for x in range(55):
        for z in range(55):
            r = math.hypot(x - 27, z - 29)
            if r > 25.5: continue
            b.fill(x, 1, z, x, 24, z, "air"); b.set(x, 0, z, b.rng.choice(old) if r < 24 or b.rng.random() < .5 else "gravel")
            if any(abs(r - q) < .55 for q in (8, 16, 22)): b.set(x, 0, z, "gilded_blackstone" if b.rng.random() < .25 else "polished_blackstone")
            if r < 2.5: b.set(x, 0, z, "crying_obsidian")
    for a in range(20, 341, 20):                                 # broken pillars around the arena
        x, z = round(27 + 22 * math.sin(math.radians(a + 180))), round(29 + 22 * math.cos(math.radians(a + 180)))
        if z < 12: continue
        h = b.rng.randrange(3, 13); b.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, "polished_blackstone_bricks"); b.fill(x, 2, z, x, h, z, "polished_basalt", axis="y")
        if h > 9: b.fill(x - 1, h, z - 1, x + 1, h, z + 1, "polished_blackstone_brick_slab", type="top", waterlogged="false"); b.set(x, h + 1, z, "soul_soil"); b.set(x, h + 2, z, "soul_fire")
    b.fill(15, 1, 4, 39, 1, 10, "polished_blackstone_bricks"); b.fill(17, 2, 5, 37, 2, 9, "polished_blackstone_bricks")
    for x in range(17, 38): b.stairs(x, 2, 10, "polished_blackstone_brick_stairs", "north")
    for x in range(15, 40): b.stairs(x, 1, 11, "polished_blackstone_brick_stairs", "north")
    for x in range(55):                                          # the ring itself
        for y in range(34):
            r = math.hypot(x - 27, y - 15)
            for z in (6, 7, 8):
                if y < 3: continue
                if 10 <= r < 13: b.set(x, y, z, "gold_block" if z != 7 and abs(r - 11.4) < .5 and int(math.degrees(math.atan2(y - 15, x - 27)) + 360) % 30 < 9 else b.rng.choice(["obsidian", "polished_blackstone", "blackstone", "obsidian"]))
                elif r < 10 and z == 7: b.set(x, y, z, M + "gate_seal")
    for x in (13, 41): b.fill(x, 1, 7, x, 20, 7, "polished_basalt", axis="y"); b.fill(x - 1, 21, 6, x + 1, 21, 8, "polished_blackstone_bricks"); b.set(x, 22, 7, "soul_soil"); b.set(x, 23, 7, "soul_fire")
    return b

# name: (builder, spacing, separation, regions here, normal biomes, adaptation)
STRUCTURES = {
    "shrine": (shrine, 13, 5, ["plum_valley", "bamboo_sea", "jade_lakes", "cloud_pillars"], ["#minecraft:is_forest", "#minecraft:is_mountain"], "beard_thin"),
    "tomb": (tomb, 26, 10, ["ashen_wasteland", "blood_marsh", "bamboo_sea", "jade_lakes"], ["minecraft:plains", "minecraft:meadow", "minecraft:savanna", "minecraft:swamp"], "beard_thin"),
    "bandit_fort": (bandit_fort, 24, 9, ["bamboo_sea", "ashen_wasteland", "blood_marsh", "plum_valley"], ["#minecraft:is_taiga", "minecraft:plains", "#minecraft:is_savanna"], "beard_thin"),
    "sealed_gate": (sealed_gate, 38, 16, ["ashen_wasteland", "blood_marsh"], ["minecraft:desert", "minecraft:badlands", "minecraft:plains"], "beard_thin"),
    "giant_sword": (giant_sword, 9, 4, ["ashen_wasteland"], ["#minecraft:is_badlands"], "none"),
}

# Towns and sects share one grid, so they never overlap. The weight decides where several fit.
GREAT = {"sealed_gate": 3}   # the others are in sites.py

def salt(name): return sum(ord(c) * 7919 ** (i % 3) for i, c in enumerate(name)) % 2000000000
def structure_set(name, spacing, separation, structures, near=None):
    write_json(D + f"worldgen/structure_set/{name}.json", {"placement": {"type": "minecraft:random_spread", "salt": salt(name), "spacing": spacing, "separation": separation,
        **({"exclusion_zone": {"other_set": M + near, "chunk_count": 11}} if near else {})}, "structures": [{"structure": M + n, "weight": w} for n, w in structures]})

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
    structure_set(name, spacing, separation, [(name, 1)], "great_places")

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
    "shrine": [pool(2, 4, STONE(4, 1, 4), HERB("spirit_grass", 4, 1, 4), entry("bread", 3, 1, 4), entry("red_candle", 2, 1, 3), entry("golden_apple", 1), entry(M + "healing_pill", 1, 1, 2)), pool(1, 1, entry("paper", 6, 1, 3), *scrolls(1, "sword_wave", "iron_body"), *manuals(1, "flowing_river"))],
    "town": [pool(2, 4, entry("bread", 4, 1, 5), entry("cooked_porkchop", 3, 1, 3), entry("emerald", 2, 1, 4), entry("rice" if False else "wheat", 3, 2, 8), STONE(1, 1, 2), entry("paper", 2, 1, 4)), pool(1, 1, entry("paper", 4), entry(M + "sect_letter", 1))],
    "smith": [pool(3, 5, entry("iron_ingot", 5, 1, 5), entry("iron_sword", 2), entry("iron_chestplate", 1), entry("coal", 4, 2, 8), entry("gold_ingot", 2, 1, 3), entry("diamond", 1))],
    "herbalist": [pool(3, 5, HERB("spirit_grass", 5, 2, 6), HERB("moon_orchid", 3, 1, 3), HERB("cloud_ginseng", 2, 1, 2), HERB("jade_shoot", 2, 1, 2), entry("glass_bottle", 3, 1, 4), entry(M + "healing_pill", 2, 1, 2), entry(M + "qi_gathering_pill", 2, 1, 2))],
    "auction": [pool(1, 3, STONE(4, 4, 12), entry("emerald", 3, 3, 9), entry("diamond", 1, 1, 2)), pool(1, 1, entry("paper", 5), *scrolls(1, "needle_rain", "dragon_uppercut", "petal_blades"), *manuals(1, "blazing_sun", "stone_body"))],
    "sect_library": [pool(2, 4, STONE(4, 1, 4), entry("book", 4, 1, 3), entry("paper", 3, 2, 6), HERB("spirit_grass", 3, 1, 3), entry("experience_bottle", 1, 1, 3), entry(M + "clear_mind_pill", 2, 1, 2), entry(M + "shield_talisman", 2, 1, 2))],
    "bandit": [pool(3, 5, entry("iron_ingot", 3, 2, 6), entry("emerald", 3, 1, 6), STONE(3, 2, 6), entry("cooked_beef", 3, 2, 5), entry("arrow", 2, 4, 16), entry(M + "fire_talisman", 2, 1, 3), entry(M + "raging_blood_pill", 1)), pool(1, 1, entry("iron_axe", 2), *scrolls(1, "sword_wave", "dragon_uppercut", "needle_rain"), *manuals(1, "crimson_battle", "blazing_sun"))],
    "tomb": [pool(2, 4, STONE(5, 3, 9), entry("bone", 3, 2, 6), entry("gold_ingot", 3, 2, 6), entry("diamond", 1, 1, 3), entry(M + "beast_core", 2, 1, 2), entry(M + "spirit_ascent_pill", 1), entry(M + "thunder_talisman", 2, 1, 2)), pool(1, 1, *scrolls(2, "petal_blades", "lions_roar", "dragon_uppercut"), *manuals(2, "stone_body", "flowing_river", "crimson_battle"), *manuals(1, "heaven_swallowing"), entry("paper", 4)), {**pool(1, 1, entry(M + "soul_lotus")), "conditions": [{"condition": "minecraft:random_chance", "chance": .05}]}],
    "battlefield": [pool(2, 4, entry("iron_nugget", 4, 4, 12), entry("iron_sword", 2), STONE(3, 2, 5), HERB("fire_lily", 2, 1, 2), entry("netherite_scrap", 1))],
}

def run():
    for name, spec in STRUCTURES.items(): add_structure(name, *spec)
    for name, pools in LOOT.items(): write_json(D + f"loot_table/chests/{name}.json", {"type": "minecraft:chest", "pools": pools})
    write_json(D + "tags/worldgen/structure/places.json", {"values": [M + n for n in STRUCTURES]})
