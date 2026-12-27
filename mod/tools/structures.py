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
        h.set(x1, y, z1, "blast_furnace", facing="south", lit="false"); h.set(x1 + 1, y, z1, "endlessheavens:spirit_forge"); h.set(x2, y, z1, "smithing_table"); h.set(x2 - 1, y, z1, "grindstone", face="floor", facing="south")
        h.set(x1, y, z2, "lava_cauldron"); h.chest(x2, y, z2 - 1, "smith", "west"); h.mob(x1 + 2, y, z1 + 1, "villager")
    def herbs(h, x1, y, z1, x2, z2):
        h.set(x1, y, z1, "endlessheavens:alchemy_cauldron"); h.set(x2, y, z1, "composter", level="3"); h.set(x1 + 1, y, z1, "bookshelf"); h.set(x2 - 1, y, z1, "lectern", facing="south", has_book="false", powered="false")
        h.chest(x1, y, z2 - 1, "herbalist", "east"); h.mob(x1 + 2, y, z1 + 1, "villager")
    def auction(h, x1, y, z1, x2, z2):
        h.fill(x1 + 2, y, z1 + 1, x2 - 2, y, z1 + 2, "dark_oak_slab", type="top", waterlogged="false"); h.set((x1 + x2) // 2, y + 1, z1 + 2, "lectern", facing="south", has_book="false", powered="false")
        for z in range(z1 + 5, z2 - 1, 2):
            for x in range(x1 + 1, x2, 2):
                if x != (x1 + x2) // 2: h.stairs(x, y, z, "dark_oak_stairs", "south")
        h.fill((x1 + x2) // 2, y, z1 + 3, (x1 + x2) // 2, y, z2, "red_carpet"); h.chest(x1, y, z1, "auction"); h.chest(x2, y, z1, "auction"); h.mob((x1 + x2) // 2, y, z1, M + "merchant", Auctioneer=1)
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
    b.mob(23, 1, 30, "iron_golem"); b.mob(20, 1, 31, "villager"); b.mob(18, 1, 19, M + "merchant"); b.mob(28, 1, 27, M + "merchant")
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

def throne(sect, realm, lamp, carpet, seat):
    def f(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2
        h.fill(m - 3, y, z1, m + 3, y, z1 + 2, "polished_andesite" if sect != "crimson_moon" else "polished_blackstone")
        for x in range(m - 3, m + 4): h.stairs(x, y, z1 + 3, "polished_andesite_stairs" if sect != "crimson_moon" else "polished_blackstone_stairs", "north")
        h.stairs(m, y + 1, z1, seat + "_stairs", "north"); h.fill(m, y, z1 + 4, m, y, z2, carpet + "_carpet")
        for x in (x1, x2):
            for z in range(z1 + 1, z2, 4): h.set(x, y, z, "polished_andesite" if sect != "crimson_moon" else "blackstone"); h.lantern(x, y + 1, z, lamp, False)
        for x in (m - 5, m + 5): h.fill(x, y, z1 + 1, x, y + 2, z1 + 1, "stripped_dark_oak_log", axis="y"); h.set(x, y + 3, z1 + 1, carpet + "_banner", rotation="0")
        person(h, m, y + 1, z1 + 1, sect, 2, realm)
    return f

def dummy(b, x, y, z):
    b.set(x, y, z, "dark_oak_fence"); b.set(x, y + 1, z, "hay_block", axis="y"); b.set(x, y + 2, z, "carved_pumpkin", facing="south")

def azure_cloud():
    F = 26                                                    # height of the cliff the sect stands on
    b = Build(63, F + 32, 63 + F, clear=False)
    rock = ["stone", "stone", "stone", "andesite", "cobblestone", "tuff"]
    rough = [[b.rng.random() for _ in range(130)] for _ in range(4)]
    for x in range(63):
        for z in range(63):
            edge = min(x, z, 62 - x, 62 - z)
            for y in range(0, F + 1):
                if edge < 2 and y < F - 1 and math.sin((x + z) * .6 + y * .3) + rough[(x + z) % 4][y + z] > 1.1: continue   # weathered cliff
                b.set(x, y, z, "grass_block" if y == F else "dirt" if y == F - 1 else b.rng.choice(rock), **({"snowy": "false"} if y == F else {}))
    b.fill(0, F + 1, 0, 62, F + 24, 62, "air")
    for i in range(F):                                         # the long stairway
        z, y = 63 + i, F - i
        if y < 6: break                                        # below the ground from here on
        b.fill(24, max(0, y - 6), z, 38, y - 1, z, rock); b.fill(25, y + 1, z, 37, y + 7, z, "air")
        for x in range(27, 36): b.stairs(x, y, z, "stone_brick_stairs", "north")
        for x in (24, 25, 26, 36, 37, 38): b.set(x, y, z, "stone_bricks")
        for x in (26, 36): b.set(x, y + 1, z, "stone_brick_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false")
        if i % 5 == 2:
            for x in (26, 36): b.lantern(x, y + 2, z, hanging=False)
    S = AZURE
    wall(b, 2, F + 1, 2, 60, 60, S, 4)
    b.fill(27, F + 1, 58, 35, F + 8, 62, "air"); b.paste(gate(S, 9), 31 - 7, F, 58)
    paving = ["polished_andesite", "stone_bricks", "polished_andesite", "polished_diorite"]
    b.fill(28, F, 20, 34, F, 62, paving); b.fill(18, F, 32, 44, F, 50, paving); b.fill(10, F, 38, 52, F, 41, paving)
    b.paste(hall(23, 14, S, 6, upper=(4, 4), furnish=throne("azure_cloud", 2, "lantern", "light_blue", "quartz")), 18, F, 4)
    b.paste(hall(13, 9, S, 4, furnish=library("sect_library")), 3, F, 18, 3); b.paste(hall(13, 9, S, 4, furnish=dormitory("light_blue")), 46, F, 18, 1)
    b.paste(hall(9, 7, S, 3, furnish=dormitory("white")), 5, F, 45, 3); b.paste(hall(9, 7, S, 3, furnish=lambda h, x1, y, z1, x2, z2: (table(h, x1 + 2, y, z1 + 2), table(h, x2 - 2, y, z1 + 2), h.set(x1, y, z1, "smoker", facing="south", lit="false"), h.set(x2, y, z1, "barrel", {"id": "minecraft:barrel", "LootTable": M + "chests/town"}, facing="up", open="false"))), 45, F, 45, 1)
    for y in range(12): b.fill(31, F + 1 + y, 26, 31, F + 1 + y, 26, "iron_block" if y < 8 else "gold_block" if y == 8 else "stripped_warped_stem", **({"axis": "y"} if y > 8 else {}))   # the founder's sword
    b.fill(29, F + 9, 26, 33, F + 9, 26, "gold_block"); b.ring(30, F + 1, 25, 32, 27, "polished_andesite_slab", type="bottom", waterlogged="false")
    for x in (20, 23, 39, 42): dummy(b, x, F + 1, 34)
    for x, z in ((8, 56), (54, 56), (16, 54), (46, 54), (15, 34), (47, 34)): 
        t = Build(5, 8, 5, clear=False); cherry(t, 2, 2); b.paste(t, x - 2, F, z - 2)
    for x, z in ((26, 52), (36, 52), (26, 44), (36, 44), (26, 30), (36, 30), (17, 32), (45, 32), (17, 50), (45, 50)):
        b.set(x, F + 1, z, "polished_andesite"); b.fill(x, F + 2, z, x, F + 3, z, "dark_oak_fence"); b.lantern(x, F + 4, z, hanging=False)
    person(b, 31, F + 1, 47, "azure_cloud", 1, 2)
    for x, z, r in ((21, 37, 0), (24, 38, 1), (40, 37, 0), (42, 42, 1), (22, 46, 0), (29, 56, 1), (33, 56, 1)): person(b, x, F + 1, z, "azure_cloud", 0, r)
    return b

SHADOW = Style("dark_oak", "stripped_dark_oak_log", "bamboo_mosaic", "dark_oak", base="mossy_stone_brick", floor="dark_oak_planks", lamp="soul_lantern", banner="purple")

def thousand_shadows():
    b = Build(57, 26, 57)
    b.fill(0, 0, 0, 56, 0, 56, ["grass_block", "grass_block", "moss_block", "podzol"])
    path = ["mossy_cobblestone", "gravel", "coarse_dirt"]
    for x in range(57):                                         # a pond with an island in the middle
        for z in range(57):
            r = math.hypot((x - 28) / 1.15, z - 30)
            if 7 < r < 15: b.set(x, 0, z, "water", level="0"); (r < 14 and b.rng.random() < .07) and b.set(x, 1, z, "lily_pad")
            if x in (0, 1, 55, 56) or z in (0, 1, 55, 56):
                if abs(x - 28) > 3 or z < 10: b.fill(x, 1, z, x, 4 + b.rng.randrange(4), z, "bamboo_block", axis="y")
    b.fill(27, 0, 45, 29, 0, 56, path); b.fill(27, 0, 4, 29, 0, 22, path)
    for z0, z1 in ((37, 45), (15, 23)):                          # arched bridges
        for z in range(z0, z1 + 1):
            y = 1 + (z0 + 2 <= z <= z1 - 2)
            b.fill(27, y, z, 29, y, z, "dark_oak_planks" if y == 2 else "dark_oak_slab", **({} if y == 2 else {"type": "top", "waterlogged": "false"}))
            for x in (26, 30): b.set(x, y + (y == 2), z, "dark_oak_fence")
        for z in (z0, z1): b.fill(27, 1, z, 29, 1, z, "dark_oak_slab", type="bottom", waterlogged="false")
    b.paste(hall(9, 9, SHADOW, 4, upper=(2, 3)), 22, 0, 24)
    b.paste(hall(17, 10, SHADOW, 5, upper=(3, 3), furnish=throne("thousand_shadows", 2, "soul_lantern", "purple", "dark_oak")), 18, 0, 1)
    b.paste(hall(11, 8, SHADOW, 4, furnish=library("sect_library")), 2, 0, 22, 3); b.paste(hall(11, 8, SHADOW, 4, furnish=dormitory("purple")), 43, 0, 22, 1)
    b.paste(hall(7, 7, SHADOW, 3, furnish=dormitory("black")), 5, 0, 43, 2); b.paste(hall(7, 7, SHADOW, 3, furnish=dormitory("gray")), 41, 0, 43, 2)
    b.paste(gate(SHADOW, 7), 28 - 6, 0, 51)
    for x, z in ((24, 47), (32, 47), (24, 14), (32, 14), (13, 40), (43, 40), (18, 50), (38, 50)): lamp_post(b, x, z, "soul_lantern")
    for x in (20, 17, 36, 39): dummy(b, x, 1, 47)
    b.set(28, 2, 28, "enchanting_table"); b.set(26, 2, 27, "amethyst_cluster", facing="up", waterlogged="false"); b.set(30, 2, 27, "amethyst_cluster", facing="up", waterlogged="false")
    person(b, 28, 2, 30, "thousand_shadows", 1, 2)
    for x, z, r in ((19, 49, 0), (37, 49, 1), (26, 49, 1), (31, 49, 0), (14, 18, 1), (42, 18, 0)): person(b, x, 1, z, "thousand_shadows", 0, r)
    return b

def crimson_moon():
    b = Build(61, 34, 61)
    b.fill(0, 0, 0, 60, 0, 60, ["blackstone", "blackstone", "tuff", "polished_blackstone", "basalt"])
    S = CRIMSON
    wall(b, 2, 1, 2, 58, 58, S, 6)
    for x, z in ((2, 2), (58, 2), (2, 58), (58, 58)):              # corner towers with spikes
        x, z = max(3, min(57, x)), max(3, min(57, z))
        b.fill(x - 3, 1, z - 3, x + 3, 12, z + 3, "polished_blackstone_bricks"); b.ring(x - 3, 13, z - 3, x + 3, z + 3, "nether_brick_fence")
        for i in range(4): b.fill(x - 2 + (i > 1), 13 + i, z - 2 + (i > 1), x + 2 - (i > 1), 13 + i, z + 2 - (i > 1), "nether_wart_block" if i % 2 else "red_nether_bricks")
        b.fill(x, 17, z, x, 19, z, "red_nether_brick_wall"); b.lantern(x, 20, z, "soul_lantern", False)
    b.fill(26, 1, 56, 34, 8, 60, "air"); b.paste(gate(S, 9), 30 - 7, 0, 56)
    pave = ["polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "polished_blackstone", "polished_blackstone_bricks"]
    b.fill(27, 0, 22, 33, 0, 60, pave)
    for x in range(61):                                          # the blood pool under a crescent moon
        for z in range(61):
            r = math.hypot(x - 30, z - 38)
            if r < 11.5: b.set(x, 0, z, b.rng.choice(pave))
            if r < 6.5: b.set(x, 0, z, "red_stained_glass"); 
            if 6.5 <= r < 7.6: b.set(x, 1, z, "polished_blackstone_brick_slab", type="bottom", waterlogged="false")
    for a in range(-140, 141, 4):
        for t in (0, .8, 1.6):
            w = 5.5 - t * (1.1 if abs(a) < 80 else .4)
            b.set(int(round(30 + math.sin(math.radians(a)) * w)), int(round(9 - math.cos(math.radians(a)) * w)), 38, "crying_obsidian" if t else "redstone_block")
    b.fill(29, 1, 38, 31, 2, 38, "obsidian")
    b.paste(hall(23, 14, S, 6, upper=(4, 5), furnish=throne("crimson_moon", 2, "soul_lantern", "red", "red_nether_brick")), 17, 0, 4)
    b.paste(hall(13, 9, S, 4, furnish=library("sect_library")), 4, 0, 20, 3); b.paste(hall(13, 9, S, 4, furnish=dormitory("red")), 43, 0, 20, 1)
    b.paste(hall(9, 7, S, 3, furnish=dormitory("black")), 5, 0, 42, 3)
    for x in range(46, 56):                                      # cages for the training beasts
        for z in range(43, 53):
            if x in (46, 50, 55) or z in (43, 52): b.fill(x, 1, z, x, 4, z, "iron_bars")
    b.fill(46, 5, 43, 55, 5, 52, "blackstone_slab", type="bottom", waterlogged="false")
    for x, z in ((24, 52), (36, 52), (18, 38), (42, 38), (24, 26), (36, 26)):
        b.fill(x, 1, z, x, 4, z, "polished_basalt", axis="y"); b.set(x, 5, z, "soul_soil"); b.set(x, 6, z, "soul_fire")
    person(b, 30, 1, 49, "crimson_moon", 1, 2)
    for x, z, r in ((28, 55, 1), (32, 55, 1), (20, 44, 0), (40, 44, 1), (22, 32, 0), (38, 32, 0)): person(b, x, 1, z, "crimson_moon", 0, r)
    return b

def iron_mountain():
    """A fortress of smiths and fist fighters: heavy walls, a drill ground and a great forge."""
    b = Build(59, 32, 59)
    b.fill(0, 0, 0, 58, 0, 58, ["stone", "andesite", "cobblestone", "gravel", "stone"])
    S = IRON
    wall(b, 2, 1, 2, 56, 56, S, 7)
    for x, z in ((4, 4), (54, 4), (4, 54), (54, 54)):              # squat towers
        b.fill(x - 3, 1, z - 3, x + 3, 10, z + 3, ["stone_bricks", "stone_bricks", "cracked_stone_bricks", "andesite"]); b.fill(x - 2, 10, z - 2, x + 2, 10, z + 2, "dark_oak_planks")
        b.ring(x - 3, 11, z - 3, x + 3, z + 3, "stone_brick_wall", waterlogged="false", up="true", north="none", south="none", east="none", west="none")
        for a, c in ((x - 3, z - 3), (x + 3, z - 3), (x - 3, z + 3), (x + 3, z + 3)): b.fill(a, 11, c, a, 13, c, S.pillar, axis="y")
        b.roof(x - 4, 14, z - 4, x + 4, z + 4, S.roof, lamps=False)
    b.fill(25, 1, 54, 33, 9, 58, "air"); b.paste(gate(S, 9), 29 - 7, 0, 54)
    pave = ["polished_andesite", "stone_bricks", "polished_andesite", "smooth_stone"]
    b.fill(26, 0, 20, 32, 0, 58, pave); b.fill(14, 0, 28, 44, 0, 46, pave)
    b.ring(17, 0, 30, 41, 44, "chiseled_stone_bricks")
    b.paste(hall(23, 14, S, 6, upper=(4, 4), furnish=throne("iron_mountain", 2, "lantern", "gray", "stone_brick")), 16, 0, 4)
    b.paste(hall(13, 9, S, 4, furnish=library("sect_library")), 4, 0, 20, 3); b.paste(hall(13, 9, S, 4, furnish=dormitory("gray")), 43, 0, 20, 1)
    # the great forge: an open roof over fire
    for x, z in ((44, 44), (52, 44), (44, 52), (52, 52)): b.fill(x, 1, z, x, 5, z, S.pillar, axis="y")
    b.fill(44, 0, 44, 52, 0, 52, "polished_blackstone_bricks"); b.roof(42, 6, 42, 54, 54, S.roof, lamps=False)
    b.set(48, 1, 48, M + "spirit_forge"); b.set(46, 1, 46, "anvil", facing="north"); b.set(50, 1, 46, "smithing_table"); b.set(50, 1, 50, "blast_furnace", facing="west", lit="true"); b.set(46, 1, 50, "water_cauldron", level="3")
    for x in (45, 51): b.set(x, 1, 48, "lava_cauldron")
    b.fill(5, 0, 44, 14, 0, 52, "gravel")                          # training stones
    for i, x in enumerate((6, 9, 12)): b.fill(x, 1, 46, x + 1, 1 + i, 47, "smooth_stone"); b.fill(x, 1, 50, x, 2 + i, 50, "iron_block")
    for x in (19, 22, 36, 39): dummy(b, x, 1, 32)
    for x, z in ((24, 48), (34, 48), (24, 26), (34, 26), (15, 37), (43, 37)): b.fill(x, 1, z, x, 2, z, "stone_bricks"); b.set(x, 3, z, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
    person(b, 29, 1, 48, "iron_mountain", 1, 2)
    for x, z, r in ((20, 34, 0), (23, 34, 1), (37, 34, 0), (40, 35, 1), (27, 53, 1), (31, 53, 1), (47, 47, 0)): person(b, x, 1, z, "iron_mountain", 0, r)
    return b

def hundred_herbs():
    """A gentle valley of gardens, ponds and pavilions."""
    b = Build(57, 28, 57)
    b.fill(0, 0, 0, 56, 0, 56, ["grass_block", "grass_block", "grass_block", "moss_block"])
    S, path = HERBS, ["dirt_path", "mossy_cobblestone", "gravel", "dirt_path"]
    b.fill(27, 0, 18, 29, 0, 56, path); b.fill(8, 0, 34, 48, 0, 36, path); b.ring(24, 0, 31, 32, 39, path); b.ring(23, 0, 30, 33, 40, path)
    beds = [("spirit_grass", 6, 40), ("moon_orchid", 16, 40), ("jade_shoot", 35, 40), ("cloud_ginseng", 45, 40), ("fire_lily", 6, 48), ("spirit_grass", 16, 48), ("moon_orchid", 35, 48), ("jade_shoot", 45, 48)]
    for herb, x, z in beds:
        b.ring(x, 1, z, x + 6, z + 5, "mossy_cobblestone_slab", type="bottom", waterlogged="false"); b.fill(x + 1, 0, z + 1, x + 5, 0, z + 4, "grass_block", snowy="false")
        b.fill(x + 3, 0, z + 2, x + 3, 0, z + 3, "water", level="0")
        for dx in (1, 2, 4, 5):
            for dz in range(1, 5):
                if (dx + dz) % 2 or b.rng.random() < .4: b.set(x + dx, 1, z + dz, M + herb)
    b.paste(hall(19, 12, S, 5, upper=(3, 3), furnish=throne("hundred_herbs", 2, "lantern", "lime", "cherry")), 17, 0, 1)
    def infirmary(h, x1, y, z1, x2, z2):
        for x in range(x1, x2 + 1, 2): bed(h, x, y, z1 + 1, "white")
        h.set(x1, y, z2, "brewing_stand", has_bottle_0="true", has_bottle_1="false", has_bottle_2="true"); h.set(x2, y, z2, "composter", level="4")
    b.paste(hall(11, 8, S, 4, furnish=library("sect_library")), 3, 0, 18, 3); b.paste(hall(11, 8, S, 4, furnish=infirmary), 43, 0, 18, 1)
    for x, z in ((25, 32), (31, 32), (25, 38), (31, 38)): b.fill(x, 1, z, x, 4, z, S.pillar, axis="y")   # open pavilion with the great cauldron
    b.fill(24, 0, 31, 32, 0, 39, "cherry_planks"); b.roof(23, 5, 30, 33, 40, S.roof)
    b.set(28, 1, 35, M + "alchemy_cauldron"); b.set(26, 1, 33, "barrel", facing="up", open="false"); b.set(30, 1, 33, "flowering_azalea")
    for x, z in ((5, 32), (51, 32), (15, 28), (41, 28), (3, 54), (53, 54), (12, 14), (44, 14)): cherry(b, x, z)
    b.paste(gate(S, 7), 28 - 6, 0, 52)
    for x, z in ((25, 46), (31, 46), (25, 26), (31, 26), (14, 37), (42, 37)): lamp_post(b, x, z)
    person(b, 28, 1, 43, "hundred_herbs", 1, 2)
    for x, z, r in ((14, 34, 0), (42, 34, 1), (26, 50, 1), (30, 50, 0), (22, 45, 0), (34, 45, 1)): person(b, x, 1, z, "hundred_herbs", 0, r)
    return b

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
    "town": (town, 28, 11, ["plum_valley", "jade_lakes", "bamboo_sea"], ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:cherry_grove"], "beard_thin"),
    "azure_cloud": (azure_cloud, 38, 16, ["cloud_pillars"], ["minecraft:windswept_hills", "minecraft:meadow", "minecraft:stony_peaks", "minecraft:windswept_forest"], "beard_thin", -7),
    "thousand_shadows": (thousand_shadows, 38, 16, ["bamboo_sea"], ["minecraft:bamboo_jungle", "minecraft:jungle", "minecraft:dark_forest"], "beard_thin"),
    "crimson_moon": (crimson_moon, 38, 16, ["blood_marsh"], ["minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:badlands"], "beard_thin"),
    "iron_mountain": (iron_mountain, 38, 16, ["ashen_wasteland", "cloud_pillars"], ["#minecraft:is_savanna", "minecraft:desert", "minecraft:windswept_gravelly_hills"], "beard_thin"),
    "hundred_herbs": (hundred_herbs, 38, 16, ["jade_lakes", "plum_valley"], ["minecraft:flower_forest", "minecraft:meadow", "minecraft:birch_forest"], "beard_thin"),
    "sealed_gate": (sealed_gate, 38, 16, ["ashen_wasteland", "blood_marsh"], ["minecraft:desert", "minecraft:badlands", "minecraft:plains"], "beard_thin"),
    "giant_sword": (giant_sword, 9, 4, ["ashen_wasteland"], ["#minecraft:is_badlands"], "none"),
}

# Towns and sects share one grid, so they never overlap. The weight decides where several fit.
GREAT = {"town": 1, "azure_cloud": 1, "thousand_shadows": 1, "crimson_moon": 1, "iron_mountain": 1, "hundred_herbs": 1, "sealed_gate": 1}

def salt(name): return sum(ord(c) * 7919 ** (i % 3) for i, c in enumerate(name)) % 2000000000
def structure_set(name, spacing, separation, structures, near=None):
    write_json(D + f"worldgen/structure_set/{name}.json", {"placement": {"type": "minecraft:random_spread", "salt": salt(name), "spacing": spacing, "separation": separation,
        **({"exclusion_zone": {"other_set": M + near, "chunk_count": 7}} if near else {})}, "structures": [{"structure": M + n, "weight": w} for n, w in structures]})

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
    "tomb": [pool(2, 4, STONE(5, 3, 9), entry("bone", 3, 2, 6), entry("gold_ingot", 3, 2, 6), entry("diamond", 1, 1, 3), entry(M + "beast_core", 2, 1, 2), entry(M + "spirit_ascent_pill", 1), entry(M + "thunder_talisman", 2, 1, 2)), pool(1, 1, *scrolls(2, "petal_blades", "lions_roar", "dragon_uppercut"), *manuals(2, "stone_body", "flowing_river", "crimson_battle"), *manuals(1, "heaven_swallowing"), entry("paper", 4))],
    "battlefield": [pool(2, 4, entry("iron_nugget", 4, 4, 12), entry("iron_sword", 2), STONE(3, 2, 5), HERB("fire_lily", 2, 1, 2), entry("netherite_scrap", 1))],
}

def run():
    structure_set("great_places", 30, 12, list(GREAT.items()))
    for name, spec in STRUCTURES.items(): add_structure(name, *spec)
    for name, pools in LOOT.items(): write_json(D + f"loot_table/chests/{name}.json", {"type": "minecraft:chest", "pools": pools})
    write_json(D + "tags/worldgen/structure/places.json", {"values": [M + n for n in STRUCTURES]})
