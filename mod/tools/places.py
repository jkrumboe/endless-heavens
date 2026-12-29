"""More ground plans, so that no two cities feel alike. Each has its own trade and lacks something else. The gates stand where Roads.java expects them. Used by sites.py."""
import sites as S
from sites import *
from murim import *
from interiors import tavern, home

def city_frame(look, seed, realm=0):
    W = 209; s = Site(W, W, seed=seed); c = W // 2; look_ = LOOKS[look]; s.swap = look_.trees; st, wall_ = look_.st, look_.wall
    city_wall(s, 2, 2, W - 3, W - 3, 0, wall_); s.used[:9] = s.used[-9:] = True; s.used[:, :9] = s.used[:, -9:] = True
    for a in (slice(0, 16), slice(-16, None)):
        for b in (slice(0, 16), slice(-16, None)): s.used[a, b] = True
    s.land(6, 6, W - 7, W - 7, st.pave + ["grass_block"] * 3); g = Build(29, 40, 11, clear=False); gatehouse(g, 14, 7, 0, wall_)
    for x, z, t in ((c - 14, W - 9, 0), (W - 10, 141 - 14, 3), (-1, 141 - 14, 1)): s.paste(g, x, 0, z, t)
    for x, z in ((c, W - 14), (14, 141), (W - 15, 141)): s.mark("gate", x, z)
    return s, look_, st, look_.mix, c, W
def near(s, b, x, z, turns=0, reach=16):
    """Puts a building on the free ground that is closest to x, z."""
    for dx, dz in sorted(((i, k) for i in range(-reach, reach + 1) for k in range(-reach, reach + 1)), key=lambda q: q[0] ** 2 + q[1] ** 2):
        if s.put(b, x + dx, z + dz, turns, apart=reach > 8): return
    raise ValueError(f"no room for a building of {b.size} near {x}, {z}")
def street(s, st, *rects):
    for r in rects: s.land(*r, st.pave, use=True)
def lamps(s, st, xs, zs):
    for x in xs:
        for z in zs:
            if (x, 1, z) not in s.blocks and int(s.h[z, x]) == 0: s.lamp(x, z, st)
def market(s, spots, seed, realm, w=4):
    for i, (x, z, north) in enumerate(spots):
        stall(s, x, 0, z, CLOTH[(i * 3 + seed) % 7], i + seed, north, w); s.used[z:z + 3, x:x + w] = True; (merchant if i % 4 == 0 else citizen)(s, x + 1, 1, z + 1, *(() if i % 4 == 0 else (0, realm)))
    s.mark("market", sum(p[0] for p in spots) // len(spots) + 2, sum(p[1] for p in spots) // len(spots) + 1)
def guards(s, spots, realm):
    for x, z in spots: citizen(s, x, int(s.h[z, x]) + 1, z, 1, realm)

def harbour_city():
    """Built around the water: a basin with quays, ships at the piers, and an island with the one who dug it. Here everything is sold that comes by boat."""
    s, look, st, mix, c, W = city_frame("azure", 91)
    x1, x2, z1, z2 = 36, 168, 84, 124; canal(s, x1, z1, x2, z2, st, 5); s.used[z1 - 2:z2 + 3, x1 - 2:x2 + 3] = True
    street(s, st, (10, 76, W - 11, 82), (10, 126, W - 11, 133), (22, 10, 28, W - 11), (172, 10, 177, W - 11), (0, 137, W - 1, 145), (c - 6, 126, c + 6, W - 1), (c - 40, 146, c + 40, 162))
    s.land(c - 9, 95, c + 9, 113, st.pave, 0, True); s.fill(c - 9, -5, 95, c + 9, -1, 113, full(st.base)); s.ring(c - 9, 1, 95, c + 9, 113, rail(st))
    for x in range(c - 9, c + 10):
        for z in range(95, 114): s.blocks.pop((x, 0, z), None)
    for a, b in ((84, 94), (114, 124)): s.fill(c - 5, 1, 95 if a == 84 else 113, c + 5, 2, 95 if a == 84 else 113, "air"); s.fill(c - 5, 1, a - 1 if a == 84 else b + 1, c + 5, 1, a - 1 if a == 84 else b + 1, "air"); bridge(s, c, a, b, 0, 4, st, 2)
    statue(s, c, 104, "azure", 3)
    for x in (50, 74, 130, 154):                                    # piers with ships
        s.fill(x - 1, 0, 106, x + 1, 0, 125, "dark_oak_planks"); s.fill(x - 1, 1, 125, x + 1, 1, 125, "air")
        for z in (106, 113, 120): s.fill(x - 2, -4, z, x - 2, 1, z, "stripped_dark_oak_log", axis="y"); s.set(x - 2, 2, z, E + "paper_lantern", hanging="false", waterlogged="false")
        boat(s, x + 3, -1, 110, ("dragon", "red", "light_blue", "orange")[(x // 8) % 4], "z"); citizen(s, x, 1, 112, 0, 0)
        for z in (108, 122): s.set(x + 1, 1, z, "barrel", facing="up", open="false")
    boat(s, 58, -1, 88, "yellow"); boat(s, 140, -1, 90, "white"); s.mark("harbour", c - 40, 108)
    S.palace(s, c, 11, 73, 42, look.palace); s.mark("palace", c, 40)
    near(s, auction_house(1, st, small=True), c + 43, 147); near(s, inn(21, 13, 4, st), 34, 146, 0)
    near(s, hall(17, 9, st, 6, furnish=treasury(1, None, st, "red"), porch=1, plaque=True, emblem="treasure"), 36, 174, 0); s.mark("treasury", 48, 186)
    market(s, [(x, z, north) for z, north in ((127, True), (147, False), (158, True)) for x in (c - 37, c - 30, c - 23, c - 16, c + 13, c + 20, c + 27, c + 34)], 3, 0)
    testing_stone(s, c, 0, 155); chronicle(s, c + 9, 166); board(s, c - 9, 150); portal(s, c - 34, 0, 153)
    near(s, estate(2, st), 33, 12, 1); near(s, estate(0, mix[-1]), 181, 98, 1); near(s, estate(1, st), 146, 12);
    row(s, c + 7, 164, W - 14, "west", mix, .8); row(s, c - 7, 164, W - 14, "east", mix, .8)
    for a, b_, p, q in ((10, 10, 21, 75), (29, 42, 61, 75), (147, 42, 171, 75), (178, 10, 198, 75), (10, 84, 21, 125), (178, 84, 198, 125), (10, 147, 33, 198), (30, 172, c - 22, 198), (c + 22, 176, 171, 198), (178, 147, 198, 198)): quarter(s, a, b_, p, q, mix, .3)
    lamps(s, st, range(34, 170, 14), (79, 132)); lamps(s, st, (c - 6, c + 6), range(166, W - 12, 9))
    crowd(s, c - 38, 127, c + 38, 133, 18); crowd(s, c - 38, 147, c + 38, 161, 26); crowd(s, 12, 77, W - 13, 81, 10); crowd(s, 12, 138, W - 13, 144, 14); crowd(s, c - 5, 164, c + 5, W - 12, 8)
    guards(s, ((c - 5, W - 14), (c + 5, W - 14), (14, 137), (14, 145), (W - 15, 137), (W - 15, 145), (c - 5, 80), (c + 5, 80)), 2); return s

def garrison_city():
    """A city of soldiers: the keep stands in the middle, everything else lies in rings around it. Steel is good here, books are not."""
    s, look, st, mix, c, W = city_frame("fort", 92); k = 74; r = 34                                       # the keep around c, k
    street(s, st, (c - r - 9, k - r - 9, c + r + 9, k + r + 9), (0, 137, W - 1, 145), (c - 6, k + r, c + 6, W - 1), (22, 10, 27, W - 11), (174, 10, 179, W - 11), (28, 30, 60, 35), (148, 30, 173, 35), (28, 98, 60, 103), (148, 98, 173, 103), (c - 34, 146, c + 34, 176))
    s.fill(c - r, 1, k - r, c + r, 4, k + r, full(FORT.base)); s.h[k - r:k + r + 1, c - r:c + r + 1] = 4; s.land(c - r + 1, k - r + 1, c + r - 1, k + r - 1, st.pave, 4, True)
    for x in range(c - r + 1, c + r):
        for z in range(k - r + 1, k + r):
            for y in range(1, 5): s.blocks.pop((x, y, z), None)
    low = Build(2 * r + 1, 60, 2 * r + 1, clear=False); city_wall(low, 0, 0, 2 * r, 2 * r, 3, look.wall, high=6, thick=3); low.fill(r - 3, 4, 2 * r - 3, r + 3, 9, 2 * r, "air"); low.fill(r - 4, 10, 2 * r - 3, r + 4, 10, 2 * r, full(FORT.base)); s.paste(low, c - r, 1, k - r)
    stairs_up(s, c - 6, c + 6, k + r + 1, 0, 4, FORT); pagoda(s, c, 4, k - 10, 8, 6, st, high=6); s.mark("palace", c, k - 10); lions(s, c - 6, c + 6, 5, k + 4)
    s.set(c, 5, k + 5, E + "incense_burner", facing="south"); [dummy(s, c + dx, 5, k + 14) for dx in (-16, -12, -8, 8, 12, 16)]
    for x, t in ((c - r + 6, 3), (c + r - 6 - 12, 1)):
        for z in (k - 22, k + 2): s.paste(hall(15, 8, st, 4, upper=(2, 2), furnish=dormitory("red"), plaque=True), x, 4, z, t)
    s.mark("barracks", c - r + 12, k - 14); s.mark("barracks", c + r - 12, k - 14)
    arena(s, 46, 0, 122, 9, st); s.used[110:135, 34:59] = True; s.land(35, 111, 57, 133, st.pave); s.mark("arena", 46, 122)
    for i, x in enumerate((c - 40, c - 23, c + 8, c + 25)): near(s, shop(11, 8, mix[i % 2], ("smith", "smith", "wine", "smith")[i], True), x, 118)
    s.land(c + 40, 108, 172, 134, st.pave, use=True); [dummy(s, x, 1, z) for x in range(c + 46, 170, 6) for z in (114, 122, 130)]; s.mark("parade", 160, 121)
    statue(s, c, 158, "fort", 3); near(s, inn(21, 13, 3, st), 34, 148, 0); near(s, inn(17, 11, 3, mix[1]), 146, 148, 0)
    market(s, [(x, z, z > 160) for z in (149, 170) for x in (c - 30, c - 23, c - 16, c + 13, c + 20, c + 27)], 1, 0)
    testing_stone(s, c + 14, 0, 160); chronicle(s, c + 9, 180); board(s, c - 9, 150); portal(s, c - 20, 0, 160)
    near(s, estate(2, st), 29, 40, 3); near(s, estate(1, st), 150, 40); near(s, estate(0, mix[-1]), 181, 98, 1);
    row(s, c + 7, 178, W - 14, "west", mix, .8); row(s, c - 7, 178, W - 14, "east", mix, .8)
    for a, b_, p, q in ((10, 10, 21, 135), (28, 10, c - 6, 29), (c + 7, 10, 173, 29), (28, 36, 58, 97), (150, 36, 173, 97), (180, 10, 198, 135), (28, 104, 34, 135), (10, 147, 21, 198), (28, 172, c - 36, 198), (c + 36, 172, 173, 198), (180, 147, 198, 198)): quarter(s, a, b_, p, q, mix, .3, trees=("pine",))
    lamps(s, st, (c - 6, c + 6), range(112, W - 12, 9)); lamps(s, st, (c - r - 5, c + r + 5), range(40, 112, 12))
    crowd(s, c - 32, 147, c + 32, 175, 26); crowd(s, 12, 138, W - 13, 144, 14); crowd(s, c - 5, 112, c + 5, 136, 8); crowd(s, c - r - 7, k - r - 7, c - r - 3, k + r + 7, 6); crowd(s, c + r + 3, k - r - 7, c + r + 7, k + r + 7, 6)
    guards(s, ((c - 5, W - 14), (c + 5, W - 14), (14, 137), (14, 145), (W - 15, 137), (W - 15, 145), (c - 8, k + r + 7), (c + 8, k + r + 7), (c - 5, k + r - 5), (c + 5, k + r - 5), (c - 14, k + 18), (c + 14, k + 18), (c + 44, 118), (c + 44, 126)), 3); return s

def garden_city():
    """A city of scholars and healers between two lakes. There is no auction and no treasure hall, but the largest library of the land."""
    s, look, st, mix, c, W = city_frame("jade", 93)
    street(s, st, (c - 6, 60, c + 6, W - 1), (0, 137, W - 1, 145), (10, 92, W - 11, 97), (20, 10, 25, W - 11), (175, 10, 180, W - 11), (c - 34, 52, c + 34, 59), (c - 24, 118, c + 24, 166))
    S.academy(s, c - 33, 12, st, "jade", 1); near(s, hall(19, 13, st, 6, upper=(4, 4), furnish=S.library("sect_library", "jade"), plaque=True, porch=2), c - 33 - 28, 14, 0); s.mark("library", c - 50, 24)
    S.pond(s, 30, 60, c - 12, 90, st); S.pond(s, c + 12, 60, 173, 90, st)
    pagoda(s, 156, 0, 30, 8, 7, st, high=6); s.used[14:47, 140:173] = True; s.land(141, 15, 171, 46, st.pave); s.mark("palace", 156, 30); s.set(156, 1, 42, E + "incense_burner", facing="south"); guards(s, ((151, 43), (161, 43)), 3)
    S.temple(s, 50, 168, 6, 7, st, 1); statue(s, c, 141, "jade", 3)
    near(s, shop(15, 10, st, "herbs", True), c + 27, 100); near(s, shop(13, 9, st, "books", True), c + 50, 101); near(s, shop(13, 9, mix[0], "herbs", True), 27, 101); near(s, inn(21, 13, 3, st), 56, 99, 0)
    near(s, inn(17, 11, 3, mix[1]), 146, 148, 0)
    for x, z in ((c - 18, 150), (c + 18, 150), (c - 18, 160), (c + 18, 160), (c - 14, 122), (c + 20, 122)): s.tree("blossom", x, z)
    pavilion(s, c + 18, 0, 130, 4, st);
    market(s, [(x, z, z > 141) for z in (147, 155) for x in (c - 14, c + 9)] + [(c - 22, 124, False), (c - 14, 128, False)], 0, 0)
    testing_stone(s, c, 0, 125); chronicle(s, c + 9, 134); board(s, c - 9, 148); portal(s, c - 18, 0, 141)
    near(s, estate(2, st), 143, 168); near(s, estate(1, st), 65, 170); near(s, estate(0, mix[-1]), 182, 104, 1);
    row(s, c + 7, 98, 117, "west", mix, .9); row(s, c - 7, 98, 117, "east", mix, .9); row(s, c + 7, 168, W - 14, "west", mix, .7); row(s, c - 7, 168, W - 14, "east", mix, .7)
    for a, b_, p, q in ((10, 10, 19, 91), (26, 44, 38, 58), (181, 10, 198, 91), (10, 98, 19, 136), (26, 116, c - 26, 136), (c + 26, 116, 174, 136), (181, 98, 198, 136), (10, 146, 19, 198), (66, 147, c - 26, 198), (c + 25, 147, 142, 198), (143, 162, 174, 198), (181, 146, 198, 198)): quarter(s, a, b_, p, q, mix, .25)
    lamps(s, st, (c - 6, c + 6), [*range(62, 118, 9), *range(168, W - 12, 9)]); lamps(s, st, range(30, 172, 12), (98,))
    crowd(s, c - 23, 119, c + 23, 165, 24, 0); crowd(s, 12, 138, W - 13, 144, 14); crowd(s, c - 32, 53, c + 32, 58, 10); crowd(s, 12, 93, W - 13, 96, 8); crowd(s, c - 5, 98, c + 5, W - 12, 10)
    guards(s, ((c - 5, W - 14), (c + 5, W - 14), (14, 137), (14, 145), (W - 15, 137), (W - 15, 145)), 2); return s

def town_frame(look, seed):
    W = 105; s = Site(W, W, seed=seed); c = W // 2; l = LOOKS[look]; st, s.swap = l.st, l.trees; low_wall(s, 1, 1, W - 2, W - 2, 0, st, 4)
    for x, z in ((c, W - 2), (c, 1)): s.fill(x - 4, 1, z, x + 4, 6, z, "air"); s.paste(gate(st, 9), x - 7, 0, z - 2)
    for x in (1, W - 2): s.fill(x, 1, 60, x, 6, 66, "air"); s.paste(gate(st, 9), x - 2, 0, 63 - 7, 1)
    return s, st, l.mix, c, W

def river_town():
    """The river runs through the middle from north to south, and half of the people live on the other side of it."""
    s, st, mix, c, W = town_frame("azure", 94); a, b = 62, 74                                              # the banks
    street(s, st, (c - 4, 0, c + 4, W - 1), (0, 60, W - 1, 66), (80, 4, 84, W - 5), (31, 48, c + 4, 80))
    canal(s, a, 4, b, W - 5, st); s.used[3:W - 3, a - 2:b + 3] = True
    for z, half, arch in ((63, 3, 2), (20, 2, 2), (88, 2, 2)): S.cross_bridge(s, a, b, z, half, st, arch); s.land(b + 2, z - half, 84, z + half, st.pave, use=True); s.land(c + 5, z - half, a - 2, z + half, st.pave, use=True)
    boat(s, a + 5, -1, 32, "red", "z"); boat(s, a + 7, -1, 74, "light_blue", "z"); s.mark("harbour", a + 6, 40)
    statue(s, 40, 63, "azure", 1); market(s, [(x, z, z > 63) for z in (50, 74) for x in (32, 37, 42)], 2, 0)
    testing_stone(s, 36, 0, 63); chronicle(s, 46, 76); board(s, c - 6, 58); portal(s, 40, 0, 56)
    near(s, manor(24, st), 22, 3, 0); near(s, inn(17, 13, 3, st), 4, 30, 0); near(s, shop(13, 9, st, "cloth", True), 6, 70, 2)
    near(s, estate(0, mix[1]), 6, 6);
    row(s, c - 5, 3, 46, "east", mix); row(s, c - 5, 82, W - 4, "east", mix); row(s, 85, 4, 58, "west", mix, .6); row(s, 85, 68, W - 5, "west", mix, .6)
    for q in ((3, 30, 30, 58), (3, 68, 27, W - 4), (28, 82, c - 14, W - 4)): quarter(s, *q, mix, .25, pitch=40)
    for z in range(8, W - 6, 11): s.free(77, z, 2, 2) and s.tree("willow", 78, z)
    lamps(s, st, (c - 4, c + 4), (10, 26, 42, 84, 98)); lamps(s, st, (80,), (12, 34, 52, 74, 96))
    crowd(s, 30, 49, c + 3, 79, 15); crowd(s, c - 3, 6, c + 3, W - 6, 9); crowd(s, 81, 6, 83, W - 6, 7); guards(s, ((c - 5, W - 5), (c + 5, W - 5), (4, 59), (W - 5, 67)), 1); return s

def temple_town():
    """A pilgrims' town: the road runs around a great pagoda, and everybody lives from those who come to pray."""
    s, st, mix, c, W = town_frame("jade", 95); r = 19; k = 63 - 11                                         # the holy ground around c, k
    street(s, st, (c - r - 6, k - r - 6, c + r + 6, k + r + 6), (c - 4, 0, c + 4, W - 1), (0, 60, W - 1, 66)); s.land(c - r, k - r, c + r, k + r, "grass_block")
    s.land(c - 4, k - r, c + 4, k + r, st.pave); low_wall(s, c - r, k - r, c + r, k + r, 0, st)
    for z in (k - r, k + r): s.fill(c - 3, 1, z, c + 3, 5, z, "air")
    pagoda(s, c, 0, k - 2, 7, 7, st, high=5); s.mark("temple", c, k - 2); s.set(c, 1, k + 11, E + "incense_burner", facing="south"); [citizen(s, c + d, 1, k + 12, 2, 1) for d in (-3, 3)]
    for x, z in ((-15, -15), (15, -15), (-15, 14), (15, 14), (-15, 0), (15, 0)): s.tree("blossom", c + x, k + z)
    for x, z in ((c - 12, k + 14), (c + 12, k + 14)): S.brazier(s, x, z, st)
    statue(s, c - 10, 84 - 2, "jade", 1); s.land(c - 16, 78, c + 16, 90, st.pave, use=True); market(s, [(x, 86, True) for x in (c - 16, c - 11, c + 7, c + 12)], 4, 0)
    testing_stone(s, c + 10, 0, 81); chronicle(s, c + 6, 92); board(s, c - 6, 92); portal(s, 14, 0, 70)
    s.land(9, 67, 19, 75, st.pave, use=True)
    near(s, inn(17, 13, 3, st), 77, 34, 1); near(s, shop(13, 9, st, "herbs", True), 78, 68, 2); near(s, shop(11, 8, mix[0], "herbs", True), 3, 40, 3); near(s, estate(0, mix[1]), 6, 6); near(s, estate(0, mix[1]), 84, 6)
    row(s, c + 5, 3, 25, "west", mix); row(s, c - 5, 3, 25, "east", mix); row(s, c + 5, 93, W - 4, "west", mix); row(s, c - 5, 93, W - 4, "east", mix)
    for q in ((22, 3, c - 14, 25), (c + 14, 3, 82, 25), (3, 26, 26, 58), (79, 26, W - 4, 58), (3, 77, 34, W - 4), (70, 68, W - 4, W - 4)): quarter(s, *q, mix, .3, pitch=36)
    lamps(s, st, (c - 4, c + 4), (8, 18, 96)); lamps(s, st, (c - r - 3, c + r + 3), (32, 44, 72))
    crowd(s, c - 24, 28, c - 21, 76, 6); crowd(s, c + 21, 28, c + 24, 76, 6); crowd(s, c - 15, 73, c + 15, 85, 10); crowd(s, 4, 60, W - 5, 66, 8); guards(s, ((c - 5, W - 5), (c + 5, W - 5), (4, 59), (W - 5, 67)), 1); return s

def fields(s, *spots):
    """Fields with a ditch, and a straw figure that keeps the birds away."""
    for x0, z0, w, d in spots:
        for x in range(x0, x0 + w):
            for z in range(z0, z0 + d):
                if x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1): s.set(x, 0, z, "coarse_dirt"); continue
                if (z - z0) % 5 == 2: s.set(x, 0, z, "water", level="0"); continue
                s.set(x, 0, z, "farmland", moisture="7"); crop = ("wheat", "carrots", "beetroots", "potatoes")[(x0 + (z - z0) // 5) % 4]; s.set(x, 1, z, crop, age="3" if crop == "beetroots" else "7")
        s.used[z0:z0 + d, x0:x0 + w] = True; dummy(s, x0 + w // 2, 1, z0 + d // 2 - 1)
PATH = ["dirt_path", "dirt_path", "coarse_dirt", "gravel"]
def lake_village():
    """Houses around a pond full of lotus. The fish are said to be older than the village."""
    s = Site(65, 65, seed=96); c = 32; s.swap = {}; s.land(c - 1, 44, c + 1, 64, PATH, use=True); s.land(0, 34, 12, 36, PATH, use=True); s.land(52, 34, 64, 36, PATH, use=True); s.land(c - 1, 0, c + 1, 12, PATH, use=True)
    for x in range(65):
        for z in range(65):
            q = math.hypot((x - c) / 14, (z - 28) / 11) + .07 * math.sin(x * .7) * math.cos(z * .6)
            if q < 1: s.land(x, z, x, z, "clay", -3, True); s.fill(x, -2, z, x, 0, z, "water", level="0"); (s.rng.random() < .1) and s.set(x, 1, z, "lily_pad")
            elif q < 1.42: s.land(x, z, x, z, PATH, use=True)
    s.paste(gate(HOUSE, 7), c - 6, 0, 60); s.land(c - 6, 60, c + 6, 64, use=True); s.fill(c - 3, -3, 25, c + 3, 0, 31, full(HOUSE.base)); pavilion(s, c, 1, 28, 3, HOUSE); s.fill(c - 1, 1, 31, c + 1, 1, 41, "dark_oak_planks"); s.mark("garden", c, 28)
    for x in (c - 2, c + 2): s.fill(x, 2, 33, x, 2, 40, E + "vermilion_railing")
    boat(s, c + 6, -1, 24, "orange", "x"); s.used[12:46, 16:50] = True
    for x, z, t in ((3, 18, 3), (3, 5, 3), (52, 18, 1), (52, 5, 1)): near(s, hall(9, 6, HOUSE, 3, furnish=home, lamps=False), x, z, t)
    near(s, shop(9, 7, HOUSE, "food"), 38, 47, 0); near(s, hall(9, 7, HOUSE, 3, furnish=home, lamps=False), 14, 47, 0); fields(s, (1, 39, 11, 22), (53, 39, 11, 22), (15, 0, 14, 7), (36, 0, 14, 7))
    statue(s, 25, 44, "azure", 0); chronicle(s, 38, 43); board(s, 28, 56)
    for x, z in ((28, 46), (13, 33), (51, 33), (35, 57)): s.lamp(x, z, HOUSE)
    for x, z in ((16, 12), (48, 12), (13, 40), (51, 40), (22, 9), (43, 9)): s.tree("willow", x, z)
    crowd(s, 15, 40, 49, 46, 8); citizen(s, c, 1, 57, 1, 0); [s.mob(x, 1, 45, k) for x, k in ((22, "chicken"), (45, "chicken"))]; return s
def hill_village():
    """One street with houses on both sides and an old tree at its end."""
    s = Site(65, 65, seed=97); c = 32; st = HOUSE; s.land(c - 2, 0, c + 2, 64, PATH, use=True); s.land(0, 34, 64, 36, PATH, use=True); s.paste(gate(st, 7), c - 6, 0, 60); s.land(c - 6, 60, c + 6, 64, use=True)
    for z in (4, 15, 40, 50): near(s, hall(8, 6, st, 3, furnish=home, lamps=False), c - 3 - 11, z, 3); near(s, shop(8, 6, st, "smith") if z == 40 else shop(8, 6, st, "food") if z == 15 else hall(8, 6, st, 3, furnish=home, lamps=False), c + 4, z, 1)
    s.land(6, 22, 16, 32, PATH, use=True); blossom(s, 11, 0, 27); s.ring(8, 1, 24, 14, 30, "mossy_stone_brick_slab", type="bottom", waterlogged="false")
    fields(s, (1, 1, 14, 18), (1, 39, 14, 22), (50, 1, 14, 30), (50, 39, 14, 22)); statue(s, 46, 32, "plain", 0, "south"); chronicle(s, 20, 31); board(s, 38, 38)
    for x, z in ((29, 30), (36, 38), (29, 13), (35, 49), (20, 33), (46, 38)): s.lamp(x, z, st)
    for x, z in ((46, 25), (44, 57), (20, 57)): s.tree("willow" if x % 2 else "blossom", x, z)
    crowd(s, 6, 33, 58, 37, 9); citizen(s, c, 1, 57, 1, 0); [s.mob(x, 1, 32, k) for x, k in ((24, "sheep"), (42, "chicken"), (26, "goat"))]; return s

PLANS = {f.__name__: f for f in (harbour_city, garrison_city, garden_city, river_town, temple_town, lake_village, hill_village)}
