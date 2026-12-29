"""Market stalls and statues: sloped awnings, counters full of goods, and founders in stone. Run through gen_assets.py."""
import math, random
from PIL import Image
from common import A, D, write_json
from deco import AXE, PICK, B, M, box, el, item, model, named, tex, turned
from mesh import Mesh

CLOTHS = {"red": ((186, 44, 38), "Red", "Rote"), "orange": ((222, 122, 40), "Orange", "Orange"), "yellow": ((232, 184, 62), "Yellow", "Gelbe"), "light_blue": ((78, 158, 208), "Sky Blue", "Himmelblaue"),
          "lime": ((104, 164, 72), "Green", "Grüne"), "white": ((214, 204, 186), "White", "Weiße"), "purple": ((126, 70, 158), "Purple", "Violette")}
GOODS = {"fruit": ("Fruit Counter", "Obsttheke"), "herbs": ("Herb Counter", "Kräutertheke"), "fish": ("Fish Counter", "Fischtheke"), "buns": ("Bun Counter", "Dampfbrötchentheke"), "cloth": ("Cloth Counter", "Stofftheke"),
         "pottery": ("Pottery Counter", "Töpfertheke"), "blades": ("Blade Counter", "Klingentheke"), "books": ("Book Counter", "Büchertheke")}
STATUES = {"statue_sword": ("Statue of a Swordmaster", "Statue mit Schwert"), "statue_sage": ("Statue of a Sage", "Statue mit Stab"), "statue_general": ("Statue of a General", "Statue mit Glefe"),
           "statue_lotus": ("Statue of an Immortal", "Statue mit Lotus"), "statue_dragon": ("Dragon Statue", "Drachenstatue")}

# One small colour field each, four pixels wide, light at the top
PAINT = {"red": (196, 46, 40), "orange": (232, 138, 44), "green": (92, 146, 60), "cream": (240, 226, 196), "blue": (62, 104, 168), "brown": (128, 84, 48), "silver": (188, 200, 210), "gold": (226, 178, 72),
         "dark": (58, 44, 40), "pink": (226, 134, 150), "teal": (70, 150, 146), "straw": (206, 172, 104), "violet": (132, 82, 164), "clay": (176, 98, 66), "leaf": (54, 104, 52), "white": (244, 242, 236)}
CELL = {n: (i % 4 * 4, i // 4 * 4) for i, n in enumerate(PAINT)}

def textures():
    r = random.Random(5); img = Image.new("RGBA", (32, 32))
    for n, c in PAINT.items():
        u, v = CELL[n]
        for x in range(8):
            for y in range(8): k = r.uniform(.95, 1.05) * (1.1 - .035 * y); img.putpixel((u * 2 + x, v * 2 + y), (*(max(0, min(255, int(q * k))) for q in c), 255))
    img.save(A + "textures/block/goods.png")
    for n, (c, _, _) in CLOTHS.items():
        pale = (176, 52, 44) if n == "white" else (240, 232, 214)
        def cloth(x, y, c=c, pale=pale):
            q = c if x // 8 % 2 == 0 else pale; edge = .86 if x % 8 in (0, 7) else 1; return tuple(v * edge * (.97 + .05 * ((x + y) % 2)) for v in q)
        def hem(x, y, c=c, pale=pale):      # little waves along the edge
            if y > 7 + 5 * math.sin((x % 8 + .5) / 8 * math.pi): return None
            q = c if x // 8 % 2 == 0 else pale; return tuple(v * (.72 if y < 2 else .95) for v in q)
        tex(f"{n}_awning", cloth, .03, 32); tex(f"{n}_awning_hem", hem, .03, 32)

def dab(a, b, paint):
    """A cuboid in one of the small colours."""
    u, v = CELL[paint]; w = [u + .3, v + .3, u + 3.7, v + 3.7]
    return el(a, b, {f: {"texture": "#g", "uv": w} for f in ("north", "south", "east", "west", "up")})

def goods(kind):
    r = random.Random(kind); out = []; T = 13          # the height of the board
    def crate(x, z, w, d, h=2.2): out.extend([dab((x, T, z), (x + w, T + h, z + d), "brown"), dab((x + .5, T + h - .1, z + .5), (x + w - .5, T + h + .1, z + d - .5), "dark")])
    if kind == "fruit":
        for x, p in ((.6, "red"), (5.8, "orange"), (11, "green")):
            crate(x, 3, 4.6, 9.6)
            for i in range(3):
                for k in range(5): out.append(dab((x + .6 + i * 1.2, T + 1.8, 3.8 + k * 1.7), (x + 1.7 + i * 1.2, T + 3 + r.random() * .7, 5.1 + k * 1.7), p))
    elif kind == "fish":
        crate(.6, 3, 14.8, 9.6, 1.6); out.append(dab((1.1, T + 1.6, 3.5), (14.9, T + 1.9, 12.1), "white"))
        for i in range(4):
            x = 1.8 + i * 3.4; p = ("silver", "blue", "silver", "pink")[i]; out.extend([dab((x, T + 1.9, 4.6), (x + 1.8, T + 3, 10), p), dab((x + .4, T + 1.9, 10), (x + 1.4, T + 2.8, 11.6), p), dab((x + .3, T + 2.9, 5), (x + 1.5, T + 3.15, 9), "teal")])
    elif kind == "cloth":
        for i, p in enumerate(("red", "blue", "gold", "teal", "violet", "cream")):
            y = T + (i // 3) * 2.6; x = 1 + i % 3 * 4.8 + i // 3 * .8; out.extend([dab((x, y, 3.4), (x + 4, y + 2.6, 12.4), p), dab((x + 1.5, y + .8, 3), (x + 2.5, y + 1.8, 12.8), "straw")])
    elif kind == "pottery":
        for x, z, w, h, p in ((1.2, 4, 3.6, 6, "clay"), (6, 7, 4.4, 7.4, "teal"), (11.4, 4, 3.4, 5, "white"), (6.6, 3, 2.6, 2.6, "blue"), (1.6, 9, 2.8, 3.2, "gold"), (11.6, 9, 3, 6.4, "clay")):
            out.extend([dab((x + .5, T, z + .5), (x + w - .5, T + .8, z + w - .5), p), dab((x, T + .8, z), (x + w, T + h * .7, z + w), p), dab((x + w * .25, T + h * .7, z + w * .25), (x + w * .75, T + h, z + w * .75), p), dab((x + w * .15, T + h, z + w * .15), (x + w * .85, T + h + .5, z + w * .85), "dark")])
    elif kind == "herbs":
        for i in range(3):
            for k in range(2):
                x, z = .8 + i * 5, 3 + k * 5; crate(x, z, 4.4, 4.4, 1.8)
                for q in range(5): a, b, h = r.uniform(.5, 3), r.uniform(.5, 3), r.uniform(.8, 2.6); out.append(dab((x + a, T + 1.6, z + b), (x + a + .9, T + 1.8 + h, z + b + .9), ("leaf", "green", "straw", "violet", "pink", "red")[(i * 2 + k + (q > 3)) % 6]))
    elif kind == "buns":
        for x, n in ((1, 3), (8.8, 2)):
            for i in range(n): out.extend([dab((x, T + i * 2.3, 4), (x + 6.2, T + 2 + i * 2.3, 11), "straw"), dab((x + .2, T + 2 + i * 2.3, 4.2), (x + 6, T + 2.3 + i * 2.3, 10.8), "brown")])
            for i in range(2):
                for k in range(2): y = T + n * 2.3; out.extend([dab((x + .7 + i * 2.6, y, 4.8 + k * 2.9), (x + 2.8 + i * 2.6, y + 1.3, 7 + k * 2.9), "white"), dab((x + 1.4 + i * 2.6, y + 1.3, 5.5 + k * 2.9), (x + 2.1 + i * 2.6, y + 1.7, 6.2 + k * 2.9), "cream")])
    elif kind == "blades":
        out.append(dab((1, T, 3), (15, T + .3, 13), "red"))
        for i in range(4): x = 2 + i * 3.4; out.extend([dab((x, T + .3, 3.6), (x + 1.1, T + .7, 9.4), "silver"), dab((x - .6, T + .3, 9.4), (x + 1.7, T + 1, 10), "gold"), dab((x + .2, T + .3, 10), (x + .9, T + .9, 12.4), "dark")])
    else:
        for i, p in enumerate(("blue", "clay", "teal", "violet", "dark", "blue", "red")):
            x = 1 + i % 2 * 7.4; y = T + i // 2 * 1.5; z = 3.6 + (i * 7 % 5) * .3; out.extend([dab((x, y, z), (x + 6.4, y + 1.4, z + 8.4), p), dab((x + .3, y + .25, z - .1), (x + 6.5, y + 1.15, z + 8.5), "cream")])
    return out

def stalls():
    for n, (_, en, de) in CLOTHS.items():
        t = {"particle": f"{n}_awning", "c": f"{n}_awning", "h": f"{n}_awning_hem", "w": "vermilion_wood"}
        def cover(mid): return [el((0, mid - .5, 0), (16, mid, 16), {"up": {"texture": "#c", "uv": [0, 0, 16, 16]}, "down": {"texture": "#c", "uv": [0, 16, 16, 0]}, "east": {"texture": "#w", "uv": [0, 0, 16, 1]}, "west": {"texture": "#w", "uv": [0, 0, 16, 1]}}, {"origin": [8, mid, 8], "axis": "x", "angle": -22.5, "rescale": True})]
        hem = el((0, -2.6, .1), (16, 1.6, .5), {f: {"texture": "#h", "uv": [0, 0, 16, 7]} for f in ("north", "south")})
        model(f"{n}_awning", t, cover(4.7) + [hem, box((0, .6, .5), (16, 1.6, 1.4), "#w")], parent="minecraft:block/block", render="cutout", ao=False)
        def half(z1, z2, angle, u1, u2): return el((0, 9.1, z1), (16, 9.6, z2), {"up": {"texture": "#c", "uv": [0, u1, 16, u2]}, "down": {"texture": "#c", "uv": [0, u2, 16, u1]}, "east": {"texture": "#w", "uv": [0, 0, 8, 1]}, "west": {"texture": "#w", "uv": [0, 0, 8, 1]}}, {"origin": [8, 9.6, 4 if z1 == 0 else 12], "axis": "x", "angle": angle, "rescale": True})
        model(f"{n}_awning_ridge", t, [half(0, 8, -22.5, 0, 8), half(8, 16, 22.5, 8, 16), box((0, 9.4, 7.2), (16, 11.6, 8.8), "#w")], parent="minecraft:block/block", render="cutout", ao=False)
        for q, e, d in (("", "Awning", "Markise"), ("_ridge", "Awning Ridge", "Markisenfirst")): turned(f"{n}_awning{q}"); item(f"{n}_awning{q}"); named(f"{n}_awning{q}", f"{en} {e}", f"{de} {d}", None)
    p = {"particle": "vermilion_wood", "w": "vermilion_wood", "g": "gilding"}
    model("stall_post", p, [box((6.4, 0, 6.4), (9.6, 16, 9.6), "#w")], parent="minecraft:block/block"); model("stall_post_top", p, [box((6.4, 0, 6.4), (9.6, 16, 9.6), "#w"), box((6.4, 16, 6.4), (9.6, 20.2, 9.6), "#w"), box((6, 12, 6), (10, 13.4, 10), "#g")], parent="minecraft:block/block")
    for n, en, de in (("stall_post", "Stall Post", "Standpfosten"), ("stall_post_top", "Stall Post, Upper Part", "Standpfosten, oberer Teil")): turned(n); item(n); named(n, en, de, AXE)
    t = {"particle": "window_frame", "w": "window_frame", "r": "vermilion_wood", "g": "goods", "c": "red_awning"}
    base = [box((0, 11.6, 1), (16, 13, 15), "#w"), box((.6, 0, 3), (15.4, 11.6, 13.6), "#w"), box((0, 0, 2.4), (1.4, 11.6, 3.8), "#r"), box((14.6, 0, 2.4), (16, 11.6, 3.8), "#r"), el((0, 6.2, .8), (16, 13.05, 1), {"north": {"texture": "#c", "uv": [0, 0, 16, 7]}, "south": {"texture": "#c", "uv": [0, 0, 16, 7]}})]
    for k, (en, de) in GOODS.items(): model("counter_" + k, t, base + goods(k), parent="minecraft:block/block"); turned("counter_" + k); item("counter_" + k); named("counter_" + k, en, de, AXE)

# --- Statues: 16 high, on a small plinth, looking north ------------------------------------------
PX = .4          # a statue is built like a player, 32 pixels high, and stands on three steps

class Stone(Mesh):
    """Only cuboids, as everything that lives in this world. s: rough stone, c: smooth stone, d: stone in the shadow, for eyes and gaps. North is in front."""
    def b(self, t, x, y, z, w, h, d, dark=1.0):
        """x, y, z: the corner; w, h, d: the size."""
        return self.add(Mesh().box("s" if t == "d" else t, (x, y, z), (x + w, y + h, z + d)).tint(.42 if t == "d" else dark))
    def limb(self, at, turns, *boxes):
        """Boxes that turn around a joint, like the arm of a player around the shoulder."""
        m = Stone(); [m.b(*q) for q in boxes]
        for axis, deg in turns: m = m.turn(axis, deg)
        return self.add(m.move(*at))
    def plinth(self, r=8): return self.b("c", -r, 0, -r, 2 * r, 2, 2 * r).b("s", -r + 1, 2, -r + 1, 2 * r - 2, 1, 2 * r - 2)

def person(beard=False, armor=False, crown="knot"):
    m = Stone().plinth(); y = 3
    # The robe falls in steps down to the ground, with a gap where the legs are
    m.b("s", -5, y, -4, 10, 3, 8); m.b("s", -4.5, y + 3, -3.5, 9, 4, 7); m.b("s", -4, y + 7, -2.5, 8, 5, 5); m.b("d", -.5, y, -4.1, 1, 7, .4); m.b("c", -5.2, y, -4.2, 10.4, 1, 8.4)
    for x in (-3.5, 1.5): m.b("c", x, y - .01, -5, 2, 1.2, 1.5)
    m.b("s", -4, y + 12, -2, 8, 12, 4); m.b("c", -4.3, y + 12, -2.4, 8.6, 2, 4.8); m.b("c", -1, y + 5, -4.3, 2, 8, 1)                                       # body, belt and sash
    for k in range(4): m.b("c", -2.6 + k * .9, y + 22.5 - k * 2, -2.4, 1.6, 2, .6); m.b("c", 1.0 - k * .9, y + 22.5 - k * 2, -2.3, 1.6, 2, .5)               # collars that cross
    m.b("s", -4, y + 24, -4, 8, 8, 8)
    for x in (-3, 1): m.b("d", x, y + 27, -4.1, 2, 1, .4); m.b("c", x - .2, y + 28, -4.3, 2.4, .8, .6)                                                      # eyes and brows
    m.b("c", -.5, y + 26, -4.6, 1, 2, .8); m.b("d", -1, y + 25, -4.1, 2, .6, .3)
    if crown != "helm":                                                                                                                                      # hair like the outer layer of a skin
        m.b("c", -4.5, y + 30, -4.5, 9, 2.5, 9, .92); m.b("c", -4.5, y + 25, -2, 9, 5, 6.5, .92); m.b("c", -3.5, y + 16, 3, 7, 9, 1.6, .92); m.b("c", -2.5, y + 13, 3, 5, 3, 1.4, .86)
    if crown == "knot": m.b("c", -1.5, y + 32.5, -1.5, 3, 3, 3); m.b("s", -3.5, y + 33.5, -.5, 7, 1, 1)
    elif crown == "helm":
        m.b("c", -4.6, y + 29, -4.6, 9.2, 3.4, 9.2); m.b("c", -4.6, y + 23.5, -1.5, 9.2, 5.5, 6.1); m.b("c", -3, y + 32.4, -3, 6, 1.4, 6); m.b("c", -1, y + 33.8, -1, 2, 2.5, 2); m.b("s", -5, y + 28.6, -5, 10, 1, 10); m.b("s", -.8, y + 29.5, -5.2, 1.6, 2.5, .8)
    else:
        m.b("s", -3, y + 32.5, -3, 6, 1, 6)
        for x, z, h in ((-3, -3, 2), (-.75, -3, 4), (1.5, -3, 2), (-3, 1.5, 2), (1.5, 1.5, 2)): m.b("s", x, y + 33.5, z, 1.5, h, 1.5)
    if beard: m.b("c", -2, y + 22, -4.6, 4, 3, 1.4, .95); m.b("c", -1, y + 18.5, -4.2, 2, 3.5, 1.2, .95)
    if armor:
        m.b("c", -4.4, y + 15, -2.5, 8.8, 7, 5); [m.b("d", -4.45, y + 15 + i * 2.3, -2.55, 8.9, .35, 5.1) for i in range(1, 3)]
        for x in (-4.6, .6): m.b("c", x, y + 6, -3.9, 4, 6, 7.8); m.b("d", x + .2, y + 8.8, -3.95, 3.6, .35, 7.9)
    return m

def arms(m, right, left, armor=False):
    """right, left: how far the arm is lifted, how far it turns inwards, and what it holds as boxes below the hand."""
    for side, (lift, inward, *holds) in ((1, right), (-1, left)):
        boxes = [("s", -2, -10, -2, 4, 12, 4), ("c", -2.5, -8, -2.5, 5, 3, 5), ("s", -2.4, -5, -2.4, 4.8, 3, 4.8)]
        if armor: boxes += [("c", -2.8, 0, -3, 5.6, 3, 6), ("s", -2.6, -2, -2.7, 5.2, 2, 5.4)]
        m.limb((side * 6, 25, 0), (("x", lift), ("y", side * inward)), *boxes, *holds)
    return m

def statues():
    """In front of each one: what it is known for."""
    # Both hands on the hilt of a sword that stands before the feet
    m = arms(person(), (48, 38), (48, 38)); [m.b("c", -1, 3 + i, -10, 2, 1, 1, 1.0 if i % 4 else .86) for i in range(13)]; m.b("s", -.4, 3, -10.2, .8, 12, 1.4); m.b("c", -3, 16, -10.5, 6, 1.2, 2); m.b("s", -.7, 17.2, -10.2, 1.4, 5, 1.4); m.b("c", -1.2, 22.2, -10.7, 2.4, 2, 2.4); m_sword = m
    m = arms(person(beard=True), (52, 0), (62, 30)); m.b("s", 5.3, 3, -9.4, 1.4, 32, 1.4); m.b("c", 4.5, 33, -10.2, 3, 1, 3); m.b("c", 4, 34, -10.7, 4, 4, 4); m.b("s", 5, 38, -9.7, 2, 1, 2); m.b("c", -4.5, 21, -11.5, 5.5, 1.4, 4); m.b("s", -4.2, 22.4, -11.2, 2.3, .5, 3.4); m.b("s", -1.6, 22.4, -11.2, 2.3, .5, 3.4); m_sage = m
    m = arms(person(beard=True, armor=True, crown="helm"), (56, 0), (0, 0), True); m.b("s", 5.3, 3, -10, 1.4, 27, 1.4); m.b("c", 4.6, 29, -10.6, 2.8, 1.4, 2.6)
    for i, (z, d) in enumerate(((-11, 3.4), (-12.4, 5), (-13.2, 5.6), (-13.6, 5.4), (-13.6, 4.4), (-13, 2.8), (-12, 1.4))): m.b("c", 5.5, 30.4 + i * 1.4, z, 1, 1.4, d)
    m.limb((-6, 14, -2), (("x", 28),), ("c", -1, -9, -.5, 1.6, 9, 1), ("s", -1.6, 0, -1.4, 2.8, 1, 2.8), ("s", -.8, 1, -.6, 1.4, 3, 1.4)); m_general = m
    m = arms(person(crown="crown"), (66, 34), (62, 40)); y = 23
    m.b("c", -1.2, y - .5, -11.2, 4.4, 1, 4.4); [m.b("c", 1 + dx * 2.4 - 1, y + .4, -9 + dz * 2.4 - 1, 2, 1.8 + .6 * (abs(dx) + abs(dz) > 1), 2) for dx in (-1, 0, 1) for dz in (-1, 0, 1) if dx or dz]; m.b("s", .2, y + .5, -9.8, 1.6, 2.6, 1.6)
    for x in (-1, 1): [m.b("s", x * (7.6 + (.7 if i % 2 else 0)) - .7, 4 + i * 3, 2.4 + (.6 if i % 2 else 0), 1.4, 3.2, 2) for i in range(7)]         # ribbons
    m_lotus = m
    # A dragon of cubes that winds around a square pillar
    m = Stone().plinth(); m.b("c", -4, 3, -4, 8, 2, 8); m.b("s", -3, 5, -3, 6, 23, 6); m.b("c", -4, 28, -4, 8, 1.5, 8); m.b("c", -4.8, 29.5, -4.8, 9.6, 1.5, 9.6); R = 5; path = []
    corners = ((R, -R), (R, R), (-R, R), (-R, -R)); n = 44
    for i in range(n + 1):
        t = i / n; q = t * 9 + 2.5; k = int(q); f = q - k; a, b = corners[k % 4], corners[(k + 1) % 4]; path.append((a[0] + (b[0] - a[0]) * f, 4 + round((22.5 * t) * 2) / 2, a[1] + (b[1] - a[1]) * f, 1.4 + 3.2 * min(1, t * 2.2)))
    for i, (x, y, z, w) in enumerate(path):
        m.b("s", x - w / 2, y, z - w / 2, w, w, w, 1 if i % 2 else .9)
        if i % 2 == 0 and i > 3: out = max(abs(x), abs(z)); ox, oz = x / out * w * .5, z / out * w * .5; m.b("c", x + ox - .5, y + w * .55, z + oz - .5, 1, 1.4, 1)
        if i in (18, 33): sx, sz = (1 if x > 0 else -1), (1 if z > 0 else -1); alongx = abs(z) > abs(x); dx, dz = (0, sz) if alongx else (sx, 0); m.b("s", x + dx * 2 - .8, y - 2.4, z + dz * 2 - .8, 1.6, 3.4, 1.6); [m.b("c", x + dx * 3.2 - .4 + (e if alongx else 0), y - 2.6, z + dz * 3.2 - .4 + (0 if alongx else e), .8, 1, .8) for e in (-1.2, 0, 1.2)]
    x, y, z, w = path[-1]; [m.b("s", x + (0 - x) * f - 1.9, y + (30 - y) * f, z + (-5 - z) * f - 1.9, 3.8, 3.8, 3.8, .95 if i % 2 else 1) for i, f in enumerate((.25, .5, .75, 1))]
    h = 31; m.b("s", -3.5, h, -8, 7, 6, 7); m.b("s", -2.5, h + 1.4, -13, 5, 2.8, 5); m.limb((0, h + 1.4, -8), (("x", 14),), ("s", -2.2, -1.4, -4.6, 4.4, 1.2, 4.8)); m.b("c", -2.7, h + 3.4, -13.3, 1.6, 1.4, 1.6); m.b("c", 1.1, h + 3.4, -13.3, 1.6, 1.4, 1.6)
    for x in (-1, 1):
        m.b("d", x * 2.2 - .8, h + 3.6, -8.2, 1.6, 1.2, .5); m.b("c", x * 2.2 - 1.2, h + 4.8, -8.6, 2.4, 1, 1); m.limb((x * 2, h + 6, -3), (("x", 40), ("z", -x * 14)), ("c", -.6, -.5, -.6, 1.2, 5, 1.2), ("c", -.5 + x * .8, 2.2, -.5, 1, 2.4, 1)); m.b("c", x * 4.2 - .7, h + .5, -4.5, 1.4, 4, 3)
        m.b("c", x * 2.8 - .3, h + .2, -15.5, .6, .6, 4); [m.b("c", x * k - .3, h + .6, -13.1, .6, .9, .6) for k in (.7, 1.9)]
    m.b("c", -1.5, h - 3.6, -12.5, 3, 3, 3); m_dragon = m
    for n, m in zip(STATUES, (m_sword, m_sage, m_general, m_lotus, m_dragon)):
        m.scale(PX).move(8, 0, 8).write(n, {"s": "statue", "c": "carved_marble" if n == "statue_lotus" else "statue"}, folder="item", item=False)
        write_json(A + f"models/block/{n}.json", {"textures": {"particle": B + "statue"}}); from deco import states
        states(n, {"": {"model": B + n}}); named(n, *STATUES[n])

def run():
    textures(); stalls(); statues()
    def shaped(out, n, rows, **key): write_json(D + f"recipe/{out}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": rows, "key": {k: ({"tag": v[1:]} if v[0] == "#" else {"item": v if ":" in v else "minecraft:" + v}) for k, v in key.items()}, "result": {"id": M + out, "count": n}})
    def cut(src, out): write_json(D + f"recipe/{out}_from_cutting.json", {"type": "minecraft:stonecutting", "ingredient": {"item": M + src}, "result": {"id": M + out, "count": 1}})
    for n in CLOTHS: shaped(f"{n}_awning", 4, ["ww", "ss"], w=f"{n}_wool", s="stick"); shaped(f"{n}_awning_ridge", 2, ["aa"], a=M + f"{n}_awning")
    shaped("stall_post", 4, ["p", "p"], p=M + "vermilion_pillar"); shaped("stall_post_top", 1, ["a"], a=M + "stall_post")
    for k, g in zip(GOODS, ("apple", "fern", "cod", "bread", "string", "flower_pot", "iron_nugget", "book")): shaped("counter_" + k, 1, ["g", "b"], g=g, b="barrel")
    shaped("statue_sword", 1, [" s ", "sis", "sss"], s="stone", i="iron_sword")
    for n in list(STATUES)[1:]: cut("statue_sword", n)
    cut("statue_dragon", "statue_sword")
