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
    return e

def board(s, x, z, facing="south", reach=9):
    """A notice board on the free spot next to x, z, with room in front of it."""
    W, D_ = s.size[0], s.size[2]; dx, dz = {"south": (0, 1), "north": (0, -1), "east": (1, 0), "west": (-1, 0)}[facing]
    for a, b in sorted(((a, b) for a in range(max(3, x - reach), min(W - 3, x + reach + 1)) for b in range(max(3, z - reach), min(D_ - 3, z + reach + 1))), key=lambda q: (q[0] - x) ** 2 + (q[1] - z) ** 2):
        y = int(s.h[b, a]); cells = [(a + i, b + j) for i in (-1, 0, 1) for j in (-1, 0, 1)] + [(a + dx * 2, b + dz * 2)]
        if all(int(s.h[q, p]) == y and not any((p, y + k, q) in s.blocks and s.blocks[p, y + k, q][0] != "air" for k in range(1, 5)) for p, q in cells):
            for i in (-1, 0, 1): s.set(a + (i if dx == 0 else 0), y, b + (i if dz == 0 else 0), E + "carved_flagstones")
            s.set(a, y + 1, b, E + "notice_board", facing=facing); s.used[b, a] = True; return
    raise ValueError(f"no room for a notice board near {x}, {z}")
