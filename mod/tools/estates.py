"""Houses in a city that can be bought: walls, a yard, a gate, and a plaque that knows where everything is. Used by sites.py, read by city/HouseEntity.java."""
from murim import *
from interiors import home
from build import IntArray

SIZES = ((13, 17), (21, 27), (35, 28))
KINDS = ("GARDEN", "STRONGROOM", "WORKSHOP", "GATHERING", "KEEPER")

def estate(tier, style):
    w, d = SIZES[tier]; c = w // 2
    if tier: b = compound(w, d, style, False)
    else:
        b = Build(w, 24, d, clear=False); b.fill(1, 0, 1, w - 2, 0, d - 2, style.pave); low_wall(b, 0, 0, w - 1, d - 1, 0, style)
        b.paste(hall(7, 6, style, 3, furnish=home, lamps=False), 1, 0, 1); b.fill(c - 1, 1, d - 1, c + 1, 5, d - 1, "air"); door_roof(b, c, d - 1, style); lamp_post(b, c + 3, d - 4)
    e = Build(w, 24, d + 1, clear=False); e.paste(b, 0, 0, 0); name = lambda x, y, z: e.blocks.get((x, y, z), ("air",))[0]
    free = lambda x, y, z: name(x, y, z) == "air" and name(x, y + 1, z) == "air" and name(x, y - 1, z) not in ("air", "water") and not any(k in name(x, y - 1, z) for k in ("slab", "stairs", "leaves", "carpet", "rug"))
    yard = [(x, z) for x in range(1, w - 1) for z in range(11, d - 2) if free(x, 1, z) and not any(name(x, y, z) != "air" for y in range(2, 9)) and abs(x - c) > 1]
    left = 5 if tier else 4                                         # the great hall, without its porch
    inside = [(x, z) for x in range(left, w - left) for z in range(4, 8) if free(x, 2, z)]
    snug = [(x, z) for x, z in inside if name(x, 2, z - 1) != "air" and name(x, 3, z - 1) != "air" and name(x, 2, z + 1) == "air"]
    room = lambda q, r: sum((q[0] + i, q[1] + j) in yard for i in range(-r, r + 1) for j in range(-r, r + 1))
    taken = []
    def take(places, r, score):
        best = max((q for q in places if all(max(abs(q[0] - t[0]), abs(q[1] - t[1])) > r + s for t, s in taken)), key=lambda q: (score(q), -q[1], q[0])); taken.append((best, r)); return best
    slots = {"GARDEN": (take(yard, 1, lambda q: room(q, 1)), 1)}
    if inside: slots["STRONGROOM"] = (min(snug or inside, key=lambda q: (q[1], abs(q[0] - c))), 2)
    else: slots["STRONGROOM"] = (take(yard, 0, lambda q: -room(q, 1)), 1)
    slots["GATHERING"] = (take(yard, 1, lambda q: room(q, 1)), 1); slots["WORKSHOP"] = (take(yard, 0, lambda q: -room(q, 1)), 1); slots["KEEPER"] = (take(yard, 0, lambda q: -abs(abs(q[0] - c) - 2)), 1)
    px, py, pz = c + 3, 2, d; assert name(px, py, pz - 1) != "air"
    local = lambda x, y, z: IntArray([px - x, y - py, z - pz])      # clockwise from south is west
    e.set(px, py, pz, E + "house_plaque", {"id": E + "house_plaque", "Tier": tier, "Bounds": IntArray([px - (w - 1), px, -4, 20, -d, -1]), "Slots": {k: local(x, y, z) for k, ((x, z), y) in slots.items()}}, facing="south", sold="false")
    e.sign = "house"; return e

NATURAL = ("grass_block", "farmland", "clay", "sand", "podzol", "moss_block")
def to_road(s, x, z):
    """The side on which a road or a square lies open before x, z."""
    wild = {i for i, n in enumerate(s.palette) if n.split(":")[-1] in NATURAL}; y = int(s.h[z, x]); score = {}
    for f, (dx, dz) in (("south", (0, 1)), ("north", (0, -1)), ("west", (-1, 0)), ("east", (1, 0))):
        score[f] = 0
        for t in range(2, 13):
            a, b = x + dx * t, z + dz * t
            if not (0 <= a < s.size[0] and 0 <= b < s.size[2]) or s.blocks.get((a, y + 2, b), ("air",))[0] != "air": break
            score[f] += sum(int(s.m[b + i * abs(dx), a + i * abs(dz)]) not in wild for i in (-1, 0, 1) if 0 <= a + i * abs(dz) < s.size[0] and 0 <= b + i * abs(dx) < s.size[2]) * (1 + (t < 6))
    return max(score, key=score.get)

def board(s, x, z, facing="south", reach=9):
    """A notice board on the free spot next to x, z, with room in front of it."""
    W, D_ = s.size[0], s.size[2]; dx, dz = {"south": (0, 1), "north": (0, -1), "east": (1, 0), "west": (-1, 0)}[facing]
    for a, b in sorted(((a, b) for a in range(max(3, x - reach), min(W - 3, x + reach + 1)) for b in range(max(3, z - reach), min(D_ - 3, z + reach + 1))), key=lambda q: (q[0] - x) ** 2 + (q[1] - z) ** 2):
        y = int(s.h[b, a]); cells = [(a + i, b + j) for i in (-1, 0, 1) for j in (-1, 0, 1)] + [(a + dx * 2, b + dz * 2)]
        if all(int(s.h[q, p]) == y and not any((p, y + k, q) in s.blocks and s.blocks[p, y + k, q][0] != "air" for k in range(1, 5)) for p, q in cells):
            along = to_road(s, a, b) in ("south", "north")
            for i in (-1, 0, 1): s.set(a + (i if along else 0), y, b + (0 if along else i), E + "carved_flagstones")
            s.set(a, y + 1, b, E + "notice_board", facing=to_road(s, a, b)); s.used[b, a] = True; return
    raise ValueError(f"no room for a notice board near {x}, {z}")

# --- Seats of the great families ----------------------------------------------------------------
# Signs and banners are those of House Shen here. In the world the altar gives them the colours of whoever lives there (clan/ClanSeat.java).
def _banner(b, x, y, z, facing="south"):
    for k, top in ((0, "true"), (-1, "false")): b.set(x, y + k, z, E + "clan_banner", facing=facing, clan="0", top=top)

def _altar(e, x, y, z, size, places, second):
    """The tablets of the ancestors know the size of the manor and where everybody belongs. x, y, z: where they stand, facing south."""
    w, d = size; local = lambda a, b_, c: IntArray([x - a, b_ - y, c - z])
    e.set(x, y, z, E + "ancestor_tablets", {"id": E + "ancestor_tablets", "Second": Byte(1 if second else 0), "Bounds": IntArray([x - (w - 1), x, -y, 26 - y, -z, d - z]), "Places": {k: local(*v) for k, v in places.items()}}, facing="south")

def _front(b, w, d, style):
    """The gate with its banners and lions outside. The last row belongs to the street."""
    c = w // 2; b.fill(c - 1, 1, d - 1, c + 1, 5, d - 1, "air"); door_roof(b, c, d - 1, style)
    b.set(c, 5, d, E + "hall_plaque", facing="south")
    for k in (-4, 4): _banner(b, c + k, 3, d, "south")

def _seat(sign, high, shrine):
    """Where the head of the family receives. In a small manor the ancestors listen, in a great one they have a hall of their own."""
    def f(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2; w = x2 - x1 + 1; k = min(4, w // 2 - 2)
        h.fill(m - k, y, z1, m + k, y, z1 + 2, E + "carved_marble"); [h.stairs(x, y, z1 + 3, MARBLE + "_stairs", "north") for x in range(m - k, m + k + 1)]
        interiors.sign(h, m, y + (5 if high > 6 else 4), z1, sign, 2)
        if not shrine: h.set(m, y + 1, z1 + 1, E + "official_chair", facing="south")
        for s in (-1, 1):
            put_ = interiors.put; put_(h, m + s * 2, y + 1, z1 + (0 if shrine else 1), "candle_stand"); put_(h, m + s * 3, y + 1, z1, "vase_stand"); put_(h, m + s * k, y + 1, z1 + 1, "incense_burner")
            if m + s * (k + 1) in (x1, x2) or w > 11: _banner(h, m + s * (k + 1), y + 3, z1)
            q = "east" if s < 0 else "west"; x = x1 if s < 0 else x2
            put_(h, x, y, z1 + 2, "weapon_rack", q); put_(h, x, y, z1 + 3, "curio_shelf", q); put_(h, x, y + 1, z1 + 3, "curio_shelf", q); put_(h, x, y, z2, "bronze_brazier")
        interiors.reception(h, x1, y, z1 + 4, x2, z2, "jade", None)
    return f

def _yard(b, x1, z1, x2, z2, c, style, seed):
    """Where the young ones train: straw men, racks, a stone that is lifted every morning."""
    for i, x in enumerate((x1 + 1, x1 + 3, x2 - 3, x2 - 1)):
        z = z1 + 2; b.set(x, 1, z, "dark_oak_fence"); b.set(x, 2, z, "hay_block", axis="y"); b.set(x, 3, z, "carved_pumpkin", facing="south")
    for x, q in ((x1, "east"), (x2, "west")): b.set(x, 1, z1 + 5, E + "weapon_rack", facing=q); b.set(x, 1, z1 + 6, E + "war_drum" if q == "east" else E + "bronze_gong", facing=q)
    for x, z in ((c - 3, z2 - 1), (c + 3, z2 - 1)): lamp_post(b, x, z, style.lamp)

def manor(d, style, second=False):
    """23 wide. One hall for the living and the dead, a yard, a gate."""
    w, c = 23, 11; b = Build(w, 34, d + 1, clear=False); b.fill(1, 0, 1, w - 2, 0, d - 2, style.pave); low_wall(b, 0, 0, w - 1, d - 1, 0, style)
    deep = 7 if d < 26 else 9; h = hall(15, deep, style, 6, upper=(2, 2) if d > 26 else None, furnish=_seat("shen", 6, True), plaque=True, emblem="shen"); b.paste(h, 2, 0, 1); z0 = 1 + h.size[2]
    _front(b, w, d, style); _yard(b, 3, z0 - 1, w - 4, d - 3, c, style, d)
    if d > 26:
        for x in (4, w - 5): b.set(x, 0, d - 6, "grass_block", snowy="false"); blossom(b, x, 0, d - 6)
    b.set(c, 1, z0 + 3, E + "incense_burner", facing="south")
    # in the hall: x 5 to 17, the floor is at 1, the platform ends at z 7
    people = {"PATRIARCH": (c, 3, 6), "STEWARD": (c + 4, 2, 8), "HEIR": (c - 2, 1, z0 + 2), "DISCIPLE0": (c - 2, 1, d - 3), "DISCIPLE1": (c + 2, 1, d - 3), "DISCIPLE2": (4, 1, z0 + 3), **({"DISCIPLE3": (w - 5, 1, z0 + 3)} if d > 26 else {})}
    _altar(b, c, 3, 4, (w, d + 1), people, second)
    for x, y, z in people.values(): assert not any(b.blocks.get((x, y + k, z), ("air",))[0] != "air" for k in (0, 1)), (x, y, z, b.blocks.get((x, y, z)), d)
    b.sign = "family"; return b

def great_manor(style, second=False):
    """27 wide and 46 deep: a yard, the great hall, and behind it the hall of the ancestors."""
    w, d, c = 27, 46, 13; b = Build(w, 40, d + 1, clear=False); b.fill(1, 0, 1, w - 2, 0, d - 2, style.pave); low_wall(b, 0, 0, w - 1, d - 1, 0, style, 4)
    def shrine(h, x1, y, z1, x2, z2):
        m = (x1 + x2) // 2; h.fill(m - 3, y, z1, m + 3, y, z1 + 1, E + "carved_marble"); interiors.sign(h, m, y + 4, z1, "shen", 2)
        for s in (-1, 1): h.set(m + s, y + 1, z1, E + "candle_stand", facing="south"); h.set(m + s * 3, y + 1, z1, E + "vase_stand", facing="south"); _banner(h, m + s * 4, y + 3, z1); interiors.put(h, m + s * 2, y, z2 - 1, "jade_cushion"); interiors.put(h, m + s * 5, y, z2, "bronze_brazier")
        interiors.put(h, m, y, z2 - 1, "jade_cushion")
    b.paste(hall(13, 6, style, 6, furnish=shrine, plaque=True), 5, 0, 1)                      # z 1 to 11
    b.paste(hall(19, 11, style, 7, upper=(3, 3), furnish=_seat("shen", 7, False), plaque=True, back=False, emblem="shen"), 2, 0, 15)       # z 15 to 30
    _front(b, w, d, style); _yard(b, 3, 31, w - 4, d - 3, c, style, 2)
    for x in (3, w - 4):
        b.set(x, 0, 13, "grass_block", snowy="false"); blossom(b, x, 0, 13)
        b.set(x, 0, 40, "grass_block", snowy="false"); blossom(b, x, 0, 40)
    b.set(c, 1, 13, E + "incense_burner", facing="south"); b.set(c, 1, 35, E + "incense_burner", facing="south"); lions(b, c - 4, c + 4, 0, 32) if False else None
    people = {"PATRIARCH": (c, 3, 20), "STEWARD": (c + 5, 2, 24), "HEIR": (c - 3, 1, 37), "DISCIPLE0": (c - 2, 1, d - 3), "DISCIPLE1": (c + 2, 1, d - 3), "DISCIPLE2": (5, 1, 36), "DISCIPLE3": (w - 6, 1, 36), "DISCIPLE4": (w - 6, 1, 38), "DISCIPLE5": (c - 2, 1, 13)}
    _altar(b, c, 3, 5, (w, d + 1), people, second)
    for x, y, z in people.values(): assert not any(b.blocks.get((x, y + k, z), ("air",))[0] != "air" for k in (0, 1)), (x, y, z, b.blocks.get((x, y, z)))
    b.sign = "family"; return b
