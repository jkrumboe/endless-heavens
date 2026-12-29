"""The four secret realms: islands behind the sky, their biomes and their treasure. Read by hidden/HiddenRealms.java and hidden/Builder.java.
People arrive 54 south of the middle, on level ground at height 0. In the plan a guard of realm 0 is weak and one of realm 1 strong."""
import math
import numpy as np
from sites import *
from sites import monument
from common import A

W, C = 141, 70
ARRIVAL, MIDDLE, WEST, EAST, NORTH = (C, 124, 13, 0), (C, 76, 25, 3), (24, 82, 17, 1), (116, 82, 17, 5), (C, 24, 20, 9)
STRAY = ((25, 34, 8, 13), (115, 32, 8, 15))
PALE = Style(E + "azure_tile", "quartz_pillar", E + "white_marble", "birch", base=MARBLE, floor="polished_diorite", lamp=E + "palace_lantern", banner="light_blue", pave=["snow_block", E + "white_marble", "polished_diorite"])
EMBER = Style(E + "crimson_tile", E + "lacquer_pillar", "polished_blackstone_bricks", "crimson", base="blackstone", floor="polished_blackstone", lamp=E + "palace_lantern", banner="orange", beam="stripped_crimson_stem")

def island(s, x, z, r, h, ground, seed):
    """A ragged round piece of land that bulges a little between the middle and the edge."""
    yy, xx = np.mgrid[0:W, 0:W]; a = np.arctan2(yy - z, xx - x); q = np.hypot(xx - x, yy - z)
    edge = r * (1 + .07 * np.sin(a * 3 + seed) + .05 * np.sin(a * 5 + seed * 2.3) + .03 * np.sin(a * 11 + seed * 5)); on = (q < edge) & (s.m < 0)
    bump = np.clip((q / edge - .62) * 6, 0, 1) * np.clip((1 - q / edge) * 9, 0, 1) * (s.noise(7, seed) * 4.2 if r > 10 else 0)
    ids = np.array([s.mat(n) for n in ground], np.int8); pick = (s.noise(5, seed + 3) * .7 + np.random.default_rng(seed).random((W, W)) * .3); pick = (np.clip((pick - .15) / .7, 0, .999) * len(ids)).astype(int)
    s.h[on] = (h + bump[on]).astype(np.int16); s.m[on] = ids[pick[on]]

def disc(s, x, z, r, h, mats, use=True):
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            q = math.hypot(a, b)
            if q < r + .4: s.land(x + a, z + b, x + a, z + b, mats if q < r - .7 else mats[-1:], h, use)

def way(s, a, b, wide, deck, stair, rail):
    """A path or bridge between two places on one line, that climbs one step at a time."""
    (x1, z1, h1), (x2, z2, h2) = a, b; n = max(abs(x2 - x1), abs(z2 - z1)); dx, dz = (x2 > x1) - (x2 < x1), (z2 > z1) - (z2 < z1); up = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(dx, dz) if h2 > h1 else (-dx, -dz)]
    level = [round(h1 + (h2 - h1) * i / n) for i in range(n + 1)]
    for i, y in enumerate(level):
        x, z = x1 + dx * i, z1 + dz * i; steps = i < n and level[i + 1] > y or i > 0 and level[i - 1] > y
        for t in range(-wide - 1, wide + 2):
            px, pz = x + dz * t, z + dx * t; land = s.m[pz, px] >= 0
            if abs(t) > wide:
                if land and s.h[pz, px] >= y: continue
                s.set(px, y, pz, deck); s.set(px, y + 1, pz, rail)
                if i % 5 == 2: s.set(px, y + 2, pz, "soul_lantern" if "black" in deck else E + "palace_lantern", hanging="false", waterlogged="false")
                continue
            if land: s.h[pz, px] = y; s.m[pz, px] = s.mat(deck)
            s.set(px, y, pz, deck); s.fill(px, y + 1, pz, px, y + 4, pz, "air"); s.used[pz, px] = True
            if steps: s.stairs(px, y + 1, pz, stair, up)

def stones(s, a, b, block):
    """Stepping stones for those who can leap."""
    (x1, z1, h1), (x2, z2, h2) = a, b; n = max(2, int(math.dist((x1, z1), (x2, z2)) / 4.2))
    for i in range(1, n):
        x, z, y = round(x1 + (x2 - x1) * i / n), round(z1 + (z2 - z1) * i / n), round(h1 + (h2 - h1) * i / n)
        for p in (0, 1):
            for q in (0, 1):
                if s.m[z + q, x + p] < 0: s.set(x + p, y, z + q, block); (p == q) and s.set(x + p, y - 1, z + q, block)

def free(s, x, z, r=1, slope=1):
    if not (3 + r <= x < W - 3 - r and 3 + r <= z < W - 3 - r): return False
    a = np.s_[z - r:z + r + 1, x - r:x + r + 1]; y = int(s.h[z, x])
    return bool((s.m[a] >= 0).all()) and not s.used[a].any() and int(np.ptp(s.h[a])) <= slope and not any((x + p, y + k, z + q) in s.blocks for p in range(-r, r + 1) for q in range(-r, r + 1) for k in (1, 2, 3))

def scatter(s, n, f, r=0, slope=1, tries=14):
    """Puts n things on free ground: f(x, height, z)."""
    for _ in range(n * tries):
        if n <= 0: return
        x, z = s.rng.randrange(4, W - 4), s.rng.randrange(4, W - 4)
        if free(s, x, z, r, slope): f(x, int(s.h[z, x]), z); r and s.used.__setitem__(np.s_[z - r:z + r + 1, x - r:x + r + 1], True); n -= 1

def fall(s, x, z, dx, dz, liquid="water"):
    """A spring that runs over the edge of an island."""
    while s.m[z + dz, x + dx] >= 0: x += dx; z += dz
    for t in (-1, 0, 1):
        px, pz = x + dz * t, z + dx * t
        while s.m[pz, px] < 0: px -= dx; pz -= dz
        while s.m[pz + dz, px + dx] >= 0: px += dx; pz += dz
        y = int(s.h[pz, px]); s.land(px, pz, px, pz, None, y - 1); s.set(px, y, pz, liquid, level="0"); s.fill(px, y + 1, pz, px, y + 3, pz, "air")
        for k in range(y, y - 18, -1): s.set(px + dx, k, pz + dz, liquid, level="8")
        s.used[pz, px] = True

def guard(s, x, z, kind, realm): s.mob(x, int(s.h[z, x]) + 1, z, E + kind, Realm=realm)
def loot(s, x, z, facing="south"): y = int(s.h[z, x]); s.fill(x, y + 1, z, x, y + 2, z, "air"); s.chest(x, y + 1, z, "secret_realm", facing, seal=1); s.used[z, x] = True

def plan(ground, deck, stair, rail, ring, seed):
    """What all realms have in common: seven islands, the ways between them, a ring for each trial."""
    s = Site(W, W, ground[0], seed); s.floating = True; s.m[:] = -1
    for i, (x, z, r, h) in enumerate((ARRIVAL, MIDDLE, WEST, EAST, NORTH, *STRAY)): island(s, x, z, r, h, ground, seed + i)
    s.land(C - 5, 118, C + 5, 131, None, 0)
    way(s, (C, 114, 0), (C, 90, 3), 2, deck, stair, rail); way(s, (C, 62, 3), (C, 36, 9), 2, deck, stair, rail)
    way(s, (56, 80, 3), (34, 80, 1), 1, deck, stair, rail); way(s, (84, 80, 3), (106, 80, 5), 1, deck, stair, rail)
    disc(s, C, 124, 7, 0, ring); disc(s, C, 76, 11, 3, ring); disc(s, 24, 82, 11, 1, ring); disc(s, 116, 82, 11, 5, ring); disc(s, C, 24, 12, 9, ring)
    for (x, z, _, h), n in ((WEST, "strength"), (EAST, "body"), (MIDDLE, "heart")): s.set(x, h + 1, z, E + "trial_stone_" + n, facing="south")
    for (x, z, _, h) in (WEST, EAST): [s.lamp(x + a, z + b, Style(E + "gray_tile", "", "", "", base=MARBLE, lamp=E + "palace_lantern")) for a in (-9, 9) for b in (-9, 9)]
    s.fill(C - 1, 10, 23, C + 1, 10, 25, E + "carved_marble"); s.set(C, 11, 24, E + "realm_heart", facing="south")
    for x in range(C - 1, C + 2): s.stairs(x, 10, 26, MARBLE + "_stairs", "north"); s.stairs(x, 10, 22, MARBLE + "_stairs", "south")
    stones(s, (54, 30, 9), (31, 34, 13), full(stair.replace("_stairs", ""))); stones(s, (86, 28, 9), (109, 32, 15), full(stair.replace("_stairs", "")))
    for x, z, _, h in STRAY: loot(s, x, z)
    loot(s, 58, 13); loot(s, 82, 13); loot(s, 11, 82, "east"); loot(s, 129, 82, "west")
    return s

def finish(s): s.h[s.m < 0] = -60; return s

def garden():
    """Nobody has weeded here for a thousand years."""
    s = plan(["grass_block", "grass_block", "moss_block", "grass_block"], E + "white_marble", MARBLE + "_stairs", E + "marble_balustrade", ["moss_block", E + "white_marble", E + "carved_marble"], 71)
    for x, z, r in ((88, 62, 6), (54, 92, 5), (30, 92, 0), (104, 74, 0)):                 # ponds
        for a in range(-r, r + 1):
            for b in range(-r, r + 1):
                if r and math.hypot(a, b) < r - .3 and s.m[z + b, x + a] >= 0 and not s.used[z + b, x + a]: s.land(x + a, z + b, x + a, z + b, "clay", 0, True); s.fill(x + a, 1, z + b, x + a, 3, z + b, "water", level="0"); s.rng.random() < .16 and s.set(x + a, 4, z + b, "lily_pad")
    herbs = ("spirit_grass", "moon_orchid", "jade_shoot", "cloud_ginseng", "fire_lily")
    pavilion(s, C, 10, 24, 5, JADE_RICH, 6); s.fill(C - 1, 11, 23, C + 1, 11, 25, E + "carved_marble"); s.set(C, 12, 24, E + "realm_heart", facing="south")
    for x in range(C - 1, C + 2): s.stairs(x, 11, 26, MARBLE + "_stairs", "north"); s.stairs(x, 11, 22, MARBLE + "_stairs", "south"); s.stairs(x, 10, 30, MARBLE + "_stairs", "north")
    for i, (x, z) in enumerate(((58, 28), (80, 28), (54, 70), (82, 90), (60, 60), (74, 96), (62, 118), (75, 118))):       # beds of one herb each
        y = int(s.h[z, x])
        for a in range(4):
            for b in range(4):
                if s.m[z + b, x + a] >= 0 and (x + a, y + 1, z + b) not in s.blocks and not (s.used[z + b, x + a] and s.h[z + b, x + a] != y): s.land(x + a, z + b, x + a, z + b, "moss_block", y, True); s.rng.random() < .8 and s.set(x + a, y + 1, z + b, E + herbs[i % 5])
    fall(s, 88, 60, 1, 0); fall(s, 116, 90, 0, 1); fall(s, 24, 92, 0, 1); fall(s, 56, 24, -1, 0)
    scatter(s, 15, lambda x, y, z: s.tree("willow", x, z), 2); scatter(s, 20, lambda x, y, z: s.tree("blossom", x, z), 2)
    scatter(s, 70, lambda x, y, z: s.set(x, y + 1, z, E + s.rng.choice(herbs)))
    scatter(s, 420, lambda x, y, z: s.set(x, y + 1, z, s.rng.choice(("short_grass", "short_grass", "fern", "azure_bluet", "allium", "oxeye_daisy", "pink_tulip", "lily_of_the_valley", "azalea"))))
    scatter(s, 9, lambda x, y, z: (s.set(x, y + 1, z, "mossy_cobblestone"), s.set(x, y + 2, z, "moss_carpet")))
    for x, z, k, q in ((62, 66, "spirit_fox", 0), (80, 84, "spirit_fox", 0), (76, 58, "mist_tiger", 0), (60, 34, "spirit_fox", 0), (78, 36, "mist_tiger", 1), (25, 38, "spirit_fox", 1), (115, 36, "mist_tiger", 0)): guard(s, x, z, k, q)
    return finish(s)

def swords():
    """An army lies here, and nobody has come to fetch the swords."""
    s = plan(["coarse_dirt", "brown_terracotta", "gravel", "coarse_dirt", "red_terracotta"], "polished_blackstone_bricks", "polished_blackstone_brick_stairs", "polished_blackstone_brick_wall", ["gravel", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "chiseled_polished_blackstone"], 82)
    great = ("great_iron_sword", "great_iron_sword", "great_iron_sword", "great_cloud_sword", "great_shadow_fang", "great_moon_saber", "great_dawn_sword")
    def sword(x, y, z, size=None): size = size or s.rng.choice((2, 2, 3, 3, 4)); monument(s, x, y + 1, z, s.rng.choice(great), size, {2: 3, 3: 7, 4: 11, 5: 16}[size], s.rng.choice(("south", "north", "east", "west")))
    for i in range(8):                                               # a ring of the largest around the heart
        a = math.radians(22.5 + i * 45); x, z = round(C + math.cos(a) * 10), round(24 + math.sin(a) * 10); y = int(s.h[z, x]); s.fill(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, "polished_blackstone_bricks"); monument(s, x, y + 2, z, great[i % 7], 5 if i in (5, 6) else 4, 11, "south" if abs(math.sin(a)) > .5 else "east"); s.used[z - 1:z + 2, x - 1:x + 2] = True
    def dead(x, y, z):
        t = s.rng.randrange(4, 8); s.fill(x, y + 1, z, x, y + t, z, "stripped_dark_oak_log", axis="y")
        for dx, dz in s.rng.sample(((1, 0), (-1, 0), (0, 1), (0, -1)), 3):
            k = s.rng.randrange(2, t); s.set(x + dx, y + k + 1, z + dz, "stripped_dark_oak_log", axis="x" if dx else "z"); s.set(x + 2 * dx, y + k + 2, z + 2 * dz, "dark_oak_fence")
    def torn(x, y, z): t = s.rng.randrange(4, 7); s.fill(x, y + 1, z, x, y + t, z, "dark_oak_fence"); [s.set(x + 1, y + t - k, z, s.rng.choice(("red_wool", "black_wool", "red_wool"))) for k in range(s.rng.randrange(2, 4))]; s.set(x + 2, y + t - 1, z, "red_wool")
    def pillar(x, y, z): t = s.rng.randrange(1, 5); s.fill(x, y + 1, z, x, y + t, z, "polished_blackstone_bricks"); s.set(x, y + t + 1, z, "polished_blackstone_brick_slab", type="bottom", waterlogged="false")
    scatter(s, 30, sword, 1); scatter(s, 9, dead, 2); scatter(s, 10, torn, 2); scatter(s, 10, pillar, 1)
    scatter(s, 26, lambda x, y, z: s.set(x, y + 1, z, E + s.rng.choice(("skeleton_remains", "bone_pile", "sitting_skeleton")), facing=s.rng.choice(("south", "north", "east", "west")))); scatter(s, 8, lambda x, y, z: s.set(x, y + 1, z, E + "weapon_rack", facing=s.rng.choice(("south", "east"))))
    scatter(s, 60, lambda x, y, z: s.set(x, y + 1, z, "dead_bush"), tries=30)
    for x, z in ((C - 4, 72), (C + 4, 72), (C - 4, 80), (C + 4, 80)): s.set(x, 4, z, E + "bronze_brazier", facing="south")
    for x, z, q in ((60, 62, 0), (82, 66, 0), (58, 88, 0), (62, 34, 0), (78, 34, 1), (C, 16, 1), (25, 38, 1), (115, 36, 1)): guard(s, x, z, "bone_cultivator", q)
    return finish(s)

def moon():
    """A palace in which somebody has been waiting for so long that the waiting has frozen."""
    s = plan(["snow_block", "snow_block", "packed_ice", "snow_block"], E + "white_marble", MARBLE + "_stairs", E + "marble_balustrade", ["packed_ice", E + "white_marble", E + "carved_marble"], 93)
    def inside(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2
        for k in (-1, 1): h.set(m + k * 3, y, z1, E + "candle_stand", facing="south"); h.set(m + k * 5, y, z1, E + "vase_stand", facing="south"); [h.set(m + k * 6, y, z, "blue_ice") or h.set(m + k * 6, y + 1, z, E + "bonsai", facing="south") for z in (z1 + 3, z1 + 8)]
        for z in range(z1 + 7, z2, 3): h.set(m, y, z, E + "azure_rug", facing="south")
        interiors.hang(h, m, y + 2, z1, "landscape_scroll")
    s.fill(C - 14, 10, 8, C + 14, 40, 36, "air"); s.land(C - 13, 10, C + 13, 33, [E + "white_marble", "packed_ice"], 9, True); b = hall(19, 13, PALE, 8, upper=(4, 4), furnish=inside, porch=2, plaque=True); s.paste(b, C - b.size[0] // 2, 9, 14); s.used[8:37, C - 14:C + 15] = True
    s.fill(C - 1, 11, 21, C + 1, 11, 23, E + "carved_marble"); s.set(C, 12, 22, E + "realm_heart", facing="south"); [s.stairs(x, 11, 24, MARBLE + "_stairs", "north") for x in range(C - 1, C + 2)]
    loot(s, 58, 11); loot(s, 82, 11)
    for x, z, r in ((54, 66, 6), (88, 90, 6)):                       # mirrors of ice
        for a in range(-r, r + 1):
            for b_ in range(-r, r + 1):
                if math.hypot(a, b_) < r - .3 and s.m[z + b_, x + a] >= 0 and not s.used[z + b_, x + a]: s.land(x + a, z + b_, x + a, z + b_, "blue_ice", 3, True); s.set(x + a, 3, z + b_, "ice" if math.hypot(a, b_) < r - 2 else "packed_ice"); s.fill(x + a, 4, z + b_, x + a, 7, z + b_, "air")
    def spike(x, y, z):
        t = s.rng.randrange(4, 10); s.fill(x, y + 1, z, x, y + t, z, "blue_ice"); s.fill(x, y + t - 1, z, x, y + t + 1, z, "packed_ice")
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)): s.fill(x + dx, y + 1, z + dz, x + dx, y + s.rng.randrange(1, t), z + dz, s.rng.choice(("packed_ice", "blue_ice")))
    def pine_(x, y, z):
        s.tree("pine", x, z)
        for (a, k, c), b in list(s.blocks.items()):
            if abs(a - x) < 6 and abs(c - z) < 6 and "leaves" in b[0] and (a, k + 1, c) not in s.blocks: s.set(a, k + 1, c, "snow", layers="1")
    scatter(s, 12, spike, 2); scatter(s, 16, pine_, 2)
    for x, z in ((C - 5, 34), (C + 5, 34), (C - 7, 118), (C + 7, 118), (C - 9, 76), (C + 9, 76)): s.lamp(x, z, PALE)
    scatter(s, 12, lambda x, y, z: (s.set(x, y + 1, z, E + "stone_lantern", facing="south")), 1); scatter(s, 260, lambda x, y, z: s.set(x, y + 1, z, "snow", layers=str(s.rng.randrange(1, 4))))
    n = s.noise(9, 12)
    for z in range(4, W - 4):                                        # clouds between the islands
        for x in range(4, W - 4):
            if s.m[z, x] < 0 and n[z, x] > .66: s.set(x, -6, z, E + "cloud"); n[z, x] > .74 and s.set(x, -5, z, E + "cloud")
    for x, z, q in ((60, 60, 0), (82, 64, 0), (62, 90, 0), (C - 4, 36, 0), (C + 4, 36, 1), (25, 38, 1), (115, 36, 1)): guard(s, x, z, "rogue_cultivator", q)
    return finish(s)

def star():
    """It fell, and somebody was waiting below with a hammer."""
    s = plan(["blackstone", "basalt", "blackstone", "magma_block", "blackstone"], "polished_blackstone_bricks", "polished_blackstone_brick_stairs", "polished_blackstone_brick_wall", ["blackstone", "polished_blackstone_bricks", "gilded_blackstone", "chiseled_polished_blackstone"], 104)
    s.swap = {}
    for a in range(-19, 20):                                         # the rim of the crater
        for b in range(-19, 20):
            q = math.hypot(a, b); x, z = C + a, 24 + b
            if 13 < q < 19 and s.m[z, x] >= 0 and not s.used[z, x] and not (b > 0 and abs(a) < 6): s.land(x, z, x, z, ["basalt", "blackstone", "blackstone", "magma_block"], 9 + int(5 * math.sin((q - 13) / 6 * math.pi) + s.rng.random()))
    for a in range(-5, 6):                                           # the star itself, held by four chains
        for b in range(-5, 6):
            for k in range(-5, 6):
                q = math.sqrt(a * a + b * b + k * k)
                if q < 4.7: s.set(C + a, 24 + k, 24 + b, "shroomlight" if q < 3.4 else s.rng.choice(("shroomlight", "glowstone", "magma_block", "glowstone", "crying_obsidian", "orange_stained_glass")))
    for x, z in ((C - 10, 14), (C + 10, 14), (C - 10, 34), (C + 10, 34)):
        y = 9; s.fill(x - 1, y + 1, z - 1, x + 1, y + 2, z + 1, "polished_blackstone_bricks"); s.fill(x, y + 3, z, x, y + 10, z, "polished_basalt", axis="y"); s.set(x, y + 11, z, "gilded_blackstone"); n = 7
        for i in range(1, n): s.set(round(x + (C - x) * .62 * i / n), y + 11 + round(4 * i / n), round(z + (24 - z) * .62 * i / n), "chain", axis="x"); s.used[z - 1:z + 2, x - 1:x + 2] = True
    for x, z in ((57, 13), (83, 13)): loot(s, x, z)
    for x, z in ((C - 6, 70), (C + 6, 70), (C - 6, 82), (C + 6, 82)): s.set(x, 4, z, E + "spirit_forge") if z == 70 else s.set(x, 4, z, "anvil", facing="north")
    for x, z in ((C - 8, 74), (C + 8, 74)): s.set(x, 4, z, E + "bronze_brazier", facing="south"); s.set(x, 4, z + 4, E + "weapon_rack", facing="south")
    for x, z, r in ((54, 64, 4), (86, 92, 4), (90, 66, 3), (54, 90, 3)):                                 # lakes of fire
        for a in range(-r, r + 1):
            for b in range(-r, r + 1):
                if math.hypot(a, b) < r - .3 and s.m[z + b, x + a] >= 0 and not s.used[z + b, x + a]: s.land(x + a, z + b, x + a, z + b, "blackstone", 1, True); s.fill(x + a, 2, z + b, x + a, 3, z + b, "lava", level="0"); s.fill(x + a, 4, z + b, x + a, 8, z + b, "air")
    fall(s, 90, 66, 1, 0, "lava"); fall(s, 24, 90, 0, 1, "lava"); fall(s, 54, 24, -1, 0, "lava"); fall(s, 118, 90, 0, 1, "lava")
    def column(x, y, z):
        for a in range(-1, 2):
            for b in range(-1, 2): (abs(a) + abs(b) < 2 or s.rng.random() < .5) and s.fill(x + a, y + 1, z + b, x + a, y + s.rng.randrange(2, 9 - 2 * (abs(a) + abs(b))), z + b, "basalt" if s.rng.random() < .6 else "polished_basalt", axis="y")
    def crystal(x, y, z): t = s.rng.randrange(2, 5); s.fill(x, y + 1, z, x, y + t, z, "crying_obsidian" if s.rng.random() < .4 else "orange_stained_glass"); s.set(x, y + t + 1, z, "amethyst_cluster", facing="up", waterlogged="false")
    scatter(s, 26, column, 2, 2); scatter(s, 14, crystal, 1); scatter(s, 30, lambda x, y, z: s.set(x, y + 1, z, "polished_blackstone_button", face="floor", facing="north", powered="false")); scatter(s, 14, lambda x, y, z: s.set(x, y + 1, z, "lantern", hanging="false", waterlogged="false"), 1)
    for x, z, k, q in ((62, 62, "rogue_cultivator", 0), (80, 64, "ironback_boar", 0), (62, 92, "ironback_boar", 0), (78, 90, "rogue_cultivator", 0), (C - 5, 33, "rogue_cultivator", 0), (C + 5, 33, "rogue_cultivator", 1), (25, 38, "ironback_boar", 1), (115, 36, "rogue_cultivator", 1)): guard(s, x, z, k, q)
    return finish(s)

PLANS = {"hidden_garden": garden, "hidden_swords": swords, "hidden_moon": moon, "hidden_star": star}

# --- The space around them ---------------------------------------------------------------------
KINDS = ("garden", "swords", "moon", "star")                          # in the order of hidden/HiddenKind.java
def data():
    from structures import entry, pool, scrolls, manuals
    write_json(D + "dimension_type/secret_realm.json", {"ultrawarm": False, "natural": False, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": False, "has_raids": False, "has_skylight": True, "has_ceiling": False, "coordinate_scale": 1.0, "ambient_light": .25, "fixed_time": 12400,
        "logical_height": 256, "min_y": 0, "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": M + "secret_realm", "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0})
    zero = ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "initial_density_without_jaggedness", "vein_toggle", "vein_ridged", "vein_gap")
    write_json(D + "worldgen/noise_settings/secret_realm.json", {"sea_level": 0, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": {"Name": "minecraft:air"}, "default_fluid": {"Name": "minecraft:air"},
        "noise": {"min_y": 0, "height": 256, "size_horizontal": 2, "size_vertical": 2}, "noise_router": {**{k: 0 for k in zero}, "final_density": -1}, "spawn_target": [], "surface_rule": {"type": "minecraft:sequence", "sequence": []}})
    # squares of 1024 blocks: HiddenRealms puts one realm into each
    write_json(D + "dimension/secret_realm.json", {"type": M + "secret_realm", "generator": {"type": "minecraft:noise", "settings": M + "secret_realm", "biome_source": {"type": "minecraft:checkerboard", "biomes": [M + "hidden_" + k for k in KINDS], "scale": 6}}})
    mote = lambda c, size: {"type": M + "mote", "color": c, "size": size}
    for k, sky, fog, water, grass, leaves, particle, chance, loop, music in (("garden", 0x8FD8C0, 0xDDEFCF, 0x3FC8B0, 0x5CC468, 0x6CD078, mote(0xC8FFB0, 1.0), .010, "minecraft:ambient.warped_forest.loop", "minecraft:music.overworld.lush_caves"),
            ("swords", 0x7A2C28, 0xA85838, 0x5C2C2C, 0x8C6A44, 0x8C5A3C, {"type": "minecraft:ash"}, .05, "minecraft:ambient.soul_sand_valley.loop", "minecraft:music.nether.soul_sand_valley"),
            ("moon", 0x18285C, 0x5878B8, 0x7CB4F0, 0x9CC4D8, 0x9CC8DC, {"type": "minecraft:snowflake"}, .012, "minecraft:ambient.warped_forest.loop", "minecraft:music.overworld.frozen_peaks"),
            ("star", 0x401420, 0x7A3018, 0x6C2A1C, 0x7C5A40, 0x9C5A38, mote(0xFFA040, 1.2), .02, "minecraft:ambient.basalt_deltas.loop", "minecraft:music.nether.basalt_deltas")):
        write_json(D + f"worldgen/biome/hidden_{k}.json", {"has_precipitation": False, "temperature": .5, "downfall": 0, "effects": {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water // 2 & 0x7F7F7F, "grass_color": grass, "foliage_color": leaves, "ambient_sound": loop,
            "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000}, "music": {"max_delay": 3000, "min_delay": 400, "replace_current_music": True, "sound": music}, "particle": {"options": particle, "probability": chance}}, "spawn_costs": {}, "carvers": {}, "features": [], "spawners": {}})
    pill = lambda n, w, lo=1, hi=1: entry(M + n + "_pill", w, lo, hi); arr = lambda n, w: entry(M + n + "_array", w)
    write_json(D + "loot_table/chests/secret_realm.json", {"type": "minecraft:chest", "pools": [
        pool(3, 5, entry(M + "middle_spirit_stone", 6, 2, 6), entry(M + "spirit_stone", 4, 8, 20), entry(M + "beast_core", 3, 2, 5), entry(M + "void_shard", 2, 1, 3), entry("diamond", 2, 1, 3), pill("qi_gathering", 2, 1, 3), pill("healing", 2, 1, 3), pill("clear_mind", 2, 1, 2), pill("body_tempering", 2, 1, 2), entry(M + "jade_shoot", 2, 2, 5), entry(M + "cloud_ginseng", 2, 1, 3)),
        pool(1, 1, pill("spirit_ascent", 4), pill("heaven_ward", 3), pill("marrow_cleansing", 2), pill("bone_forging", 2), *[arr(k, 1) for k in ("gathering", "warding", "healing", "teleport")], *[entry(M + "spirit_" + k, 1) for k in ("sword", "saber", "spear", "glaive")]),
        pool(1, 1, entry("golden_apple", 4), *scrolls(2, "sword_wave", "needle_rain", "petal_blades", "lions_roar"), *scrolls(1, "star_fall", "sword_rain", "phoenix_flight", "black_tortoise", "thunder_drum", "heaven_palm"), *manuals(1, "nine_heavens"))]})
