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

def house(w, d, furnish, **kw): return hall(w, d, TOWN, 3, furnish=furnish, **kw)

def town():
    b = Build(47, 24, 47)
    b.fill(0, 0, 0, 46, 0, 46, "grass_block", snowy="false")
    road = ["stone_bricks", "andesite", "polished_andesite", "gravel", "andesite"]
    b.fill(21, 0, 0, 25, 0, 46, road); b.fill(0, 0, 21, 46, 0, 25, road); b.fill(17, 0, 17, 29, 0, 29, road)
    def home(h, x1, y, z1, x2, z2):
        bed(h, x1, y, z1 + 1); bed(h, x2, y, z1 + 1, "blue"); h.set(x1, y, z2, "barrel", {"id": "minecraft:barrel", "LootTable": M + "chests/town"}, facing="up", open="false")
        table(h, (x1 + x2) // 2, y, z1 + 1); h.mob((x1 + x2) // 2, y, z2, "villager")
    def inn(h, x1, y, z1, x2, z2):
        h.fill(x1, y, z1 + 2, x1 + 5, y, z1 + 2, "dark_oak_planks"); h.set(x1, y, z1, "smoker", facing="south", lit="false"); h.set(x1 + 1, y, z1, "barrel", {"id": "minecraft:barrel", "LootTable": M + "chests/town"}, facing="up", open="false")
        for x, z in ((x1 + 2, z2 - 1), (x2 - 2, z2 - 1), (x2 - 2, z1 + 2)): table(h, x, y, z)
        h.mob(x1 + 2, y, z1, "villager"); h.mob(x2 - 4, y, z1 + 3, "villager")
    def smith(h, x1, y, z1, x2, z2):
        h.set(x1, y, z1, "blast_furnace", facing="south", lit="false"); h.set(x1 + 1, y, z1, "anvil", facing="north"); h.set(x2, y, z1, "smithing_table"); h.set(x2 - 1, y, z1, "grindstone", face="floor", facing="south")
        h.set(x1, y, z2, "lava_cauldron"); h.chest(x2, y, z2 - 1, "smith", "west"); h.mob(x1 + 2, y, z1 + 1, "villager")
    def herbs(h, x1, y, z1, x2, z2):
        h.set(x1, y, z1, "brewing_stand", has_bottle_0="false", has_bottle_1="false", has_bottle_2="false"); h.set(x2, y, z1, "composter", level="3"); h.set(x1 + 1, y, z1, "bookshelf"); h.set(x2 - 1, y, z1, "lectern", facing="south", has_book="false", powered="false")
        h.chest(x1, y, z2 - 1, "herbalist", "east"); h.mob(x1 + 2, y, z1 + 1, "villager")
    def auction(h, x1, y, z1, x2, z2):
        h.fill(x1 + 2, y, z1 + 1, x2 - 2, y, z1 + 2, "dark_oak_slab", type="top", waterlogged="false"); h.set((x1 + x2) // 2, y + 1, z1 + 2, "lectern", facing="south", has_book="false", powered="false")
        for z in range(z1 + 5, z2 - 1, 2):
            for x in range(x1 + 1, x2, 2):
                if x != (x1 + x2) // 2: h.stairs(x, y, z, "dark_oak_stairs", "south")
        h.fill((x1 + x2) // 2, y, z1 + 3, (x1 + x2) // 2, y, z2, "red_carpet"); h.chest(x1, y, z1, "auction"); h.chest(x2, y, z1, "auction")
    b.paste(hall(13, 12, TOWN, 5, upper=(3, 3), furnish=auction), 1, 0, 1)            # north west: auction house
    b.paste(hall(13, 10, TOWN, 4, upper=(3, 3), furnish=inn), 28, 0, 3)               # north east: inn
    b.paste(house(7, 7, smith), 1, 0, 26, 2); b.paste(house(7, 6, home), 1, 0, 36); b.paste(house(7, 6, herbs), 12 - 2, 0, 28)
    b.paste(house(7, 6, home), 28, 0, 28); b.paste(house(6, 6, home), 28, 0, 36, 1); b.paste(house(7, 6, home), 36, 0, 32)
    # The square: a pavilion around the well
    b.fill(21, 1, 21, 25, 1, 25, "stone_brick_slab", type="bottom", waterlogged="false"); b.ring(22, 1, 22, 24, 24, "stone_bricks"); b.set(23, 1, 23, "water", level="0"); b.set(23, 0, 23, "water", level="0")
    for x, z in ((21, 21), (25, 21), (21, 25), (25, 25)): b.fill(x, 1, z, x, 4, z, "stripped_mangrove_log", axis="y")
    b.roof(19, 5, 19, 27, 27, "deepslate_tile")
    for x, z, c in ((17, 17, "red"), (28, 17, "yellow"), (17, 28, "blue"), (28, 28, "green")):      # market stalls
        for a, e in ((x, z), (x + 1, z)): b.fill(a, 1, e, a, 1, e, "barrel", facing="up", open="false")
        b.fill(x - 0, 2, z - 0, x, 3, z, "dark_oak_fence"); b.fill(x + 1, 2, z, x + 1, 3, z, "dark_oak_fence"); b.fill(x - 1, 4, z - 1, x + 2, 4, z + 1, c + "_wool")
    for x, z in ((20, 5), (26, 5), (20, 13), (26, 13), (20, 33), (26, 33), (20, 41), (26, 41), (5, 20), (13, 20), (33, 20), (41, 20), (5, 26), (41, 26), (13, 26), (33, 26)): lamp_post(b, x, z)
    for x, z in ((17, 40), (17, 36), (42, 28), (43, 43), (42, 15), (19, 9)): cherry(b, x, z)
    b.paste(gate(TOWN, 9), 23 - 7, 0, 42); b.paste(gate(TOWN, 9), 23 - 7, 0, 0)
    b.mob(23, 1, 30, "iron_golem"); b.mob(20, 1, 31, "villager")
    return b

# name: (builder, spacing, separation, regions here, normal biomes, adaptation)
STRUCTURES = {
    "shrine": (shrine, 13, 5, ["plum_valley", "bamboo_sea", "jade_lakes", "cloud_pillars"], ["#minecraft:is_forest", "#minecraft:is_mountain"], "beard_thin"),
    "tomb": (tomb, 26, 10, ["ashen_wasteland", "blood_marsh", "bamboo_sea", "jade_lakes"], ["minecraft:plains", "minecraft:meadow", "minecraft:savanna", "minecraft:swamp"], "beard_thin"),
    "bandit_fort": (bandit_fort, 24, 9, ["bamboo_sea", "ashen_wasteland", "blood_marsh", "plum_valley"], ["#minecraft:is_taiga", "minecraft:plains", "#minecraft:is_savanna"], "beard_thin"),
    "town": (town, 28, 11, ["plum_valley", "jade_lakes", "bamboo_sea"], ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:cherry_grove"], "beard_thin"),
    "giant_sword": (giant_sword, 9, 4, ["ashen_wasteland"], ["#minecraft:is_badlands"], "none"),
}

def add_structure(name, build, spacing, separation, ours, normal, adaptation, start=0):
    build().save(D + f"structure/{name}.nbt")
    write_json(D + f"worldgen/template_pool/{name}.json", {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:single_pool_element", "location": M + name, "processors": "minecraft:empty", "projection": "rigid"}}]})
    write_json(D + f"tags/worldgen/biome/has_structure/{name}.json", {"values": [M + b for b in ours] + normal})
    write_json(D + f"worldgen/structure/{name}.json", {"type": "minecraft:jigsaw", "biomes": f"#{M}has_structure/{name}", "max_distance_from_center": 80, "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1, "spawn_overrides": {}, "start_height": {"absolute": start}, "start_pool": M + name, "step": "surface_structures", "terrain_adaptation": adaptation, "use_expansion_hack": False})
    if spacing: write_json(D + f"worldgen/structure_set/{name}.json", {"placement": {"type": "minecraft:random_spread", "salt": sum(ord(c) * 7919 ** (i % 3) for i, c in enumerate(name)) % 2000000000, "spacing": spacing, "separation": separation,
        **({} if name == "town" else {"exclusion_zone": {"other_set": M + "town", "chunk_count": 6}})},
        "structures": [{"structure": M + name, "weight": 1}]})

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
    "shrine": [pool(2, 4, STONE(4, 1, 4), HERB("spirit_grass", 4, 1, 4), entry("bread", 3, 1, 4), entry("red_candle", 2, 1, 3), entry("golden_apple", 1)), pool(1, 1, entry("paper", 6, 1, 3), *scrolls(1, "sword_wave", "iron_body"), *manuals(1, "flowing_river"))],
    "town": [pool(2, 4, entry("bread", 4, 1, 5), entry("cooked_porkchop", 3, 1, 3), entry("emerald", 2, 1, 4), entry("rice" if False else "wheat", 3, 2, 8), STONE(1, 1, 2), entry("paper", 2, 1, 4))],
    "smith": [pool(3, 5, entry("iron_ingot", 5, 1, 5), entry("iron_sword", 2), entry("iron_chestplate", 1), entry("coal", 4, 2, 8), entry("gold_ingot", 2, 1, 3), entry("diamond", 1))],
    "herbalist": [pool(3, 5, HERB("spirit_grass", 5, 2, 6), HERB("moon_orchid", 3, 1, 3), HERB("cloud_ginseng", 2, 1, 2), HERB("jade_shoot", 2, 1, 2), entry("glass_bottle", 3, 1, 4))],
    "auction": [pool(1, 3, STONE(4, 4, 12), entry("emerald", 3, 3, 9), entry("diamond", 1, 1, 2)), pool(1, 1, entry("paper", 5), *scrolls(1, "needle_rain", "dragon_uppercut", "petal_blades"), *manuals(1, "blazing_sun", "stone_body"))],
    "bandit": [pool(3, 5, entry("iron_ingot", 3, 2, 6), entry("emerald", 3, 1, 6), STONE(3, 2, 6), entry("cooked_beef", 3, 2, 5), entry("arrow", 2, 4, 16)), pool(1, 1, entry("iron_axe", 2), *scrolls(1, "sword_wave", "dragon_uppercut", "needle_rain"), *manuals(1, "crimson_battle", "blazing_sun"))],
    "tomb": [pool(2, 4, STONE(5, 3, 9), entry("bone", 3, 2, 6), entry("gold_ingot", 3, 2, 6), entry("diamond", 1, 1, 3), entry(M + "beast_core", 2, 1, 2)), pool(1, 1, *scrolls(2, "petal_blades", "lions_roar", "dragon_uppercut"), *manuals(2, "stone_body", "flowing_river", "crimson_battle"), *manuals(1, "heaven_swallowing"), entry("paper", 4))],
    "battlefield": [pool(2, 4, entry("iron_nugget", 4, 4, 12), entry("iron_sword", 2), STONE(3, 2, 5), HERB("fire_lily", 2, 1, 2), entry("netherite_scrap", 1))],
}

def run():
    for name, spec in STRUCTURES.items(): add_structure(name, *spec)
    for name, pools in LOOT.items(): write_json(D + f"loot_table/chests/{name}.json", {"type": "minecraft:chest", "pools": pools})
    write_json(D + "tags/worldgen/structure/places.json", {"values": [M + n for n in STRUCTURES]})
