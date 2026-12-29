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
def oval(y, rx, rz, x=0, z=0, folds=0, n=20):
    return [(x + (rx + folds * math.cos(9 * a)) * math.cos(a), y, z - (rz + folds * math.cos(9 * a)) * math.sin(a)) for a in (2 * math.pi * j / n for j in range(n))]
def arm(m, *joints, r=.62):
    """From the shoulder over the elbow to the hand, with a wide sleeve."""
    for (a, b), (r1, r2) in zip(zip(joints, joints[1:]), ((r, r * .92), (r * .95, r * 1.35))): m.tube("s", a, b, r1, r2, 8); m.ball("s", *b, r2 * .98, n=8, rows=5)
    m.ball("s", *joints[0], r * 1.12, n=8, rows=5); m.ball("s", *joints[-1], .4, n=7, rows=5)
def figure(beard=False, armor=False, crown="knot"):
    m = Mesh(); m.box("c", (-3.2, 0, -3.2), (3.2, .7, 3.2)); m.box("c", (-2.7, .7, -2.7), (2.7, 1.2, 2.7))
    m.loft("s", [oval(1.2, 2.3, 2, folds=.16), oval(3, 1.95, 1.65, folds=.13), oval(5, 1.55, 1.25, folds=.08), oval(6.6, 1.28, .98), oval(7.1, 1.3, 1), oval(8.6, 1.5, 1.05), oval(9.9, 1.75, 1.02), oval(10.6, 1.4, .85), oval(10.95, .55, .5)], cap_top="s")
    m.loft("c", [oval(6.55, 1.36, 1.06), oval(7.15, 1.36, 1.06)]); m.box("c", (-.35, 3.2, -1.62), (.35, 6.7, -1.16))      # the sash
    m.lathe("s", [(.42, 10.8), (.4, 11.5)], 8); m.ball("s", 0, 12.35, -.05, .86, 1.08, .9, n=12, rows=8)
    m.box("s", (-.12, 12.1, -1.12), (.12, 12.45, -.88)); m.ball("s", 0, 12.75, .1, .93, .86, .95, n=12, rows=6)
    for x in (-1, 1): m.box("s", (x * .5 - .2, 12.42, -.95), (x * .5 + .2, 12.52, -.82))
    if crown == "knot": m.ball("s", 0, 13.85, .1, .42, n=8, rows=5); m.tube("c", (-.8, 13.8, .1), (.8, 13.8, .1), .07, n=5)
    elif crown == "helm": m.lathe("c", [(1.02, 12.55), (1, 13), (.7, 13.6), (.2, 13.95), (.12, 14.8)], 10); m.box("c", (-.95, 11.4, -.1), (.95, 12.6, .95))
    else:
        m.lathe("c", [(.62, 13.35), (.72, 14.1)], 8)
        for i in range(5): a = math.radians(-90 + (i - 2) * 32); m.tube("c", (.6 * math.cos(a), 13.6, .1 + .6 * math.sin(a)), (.85 * math.cos(a), 14.9 - abs(i - 2) * .28, .1 + .85 * math.sin(a)), .1, .04, 5)
    m.loft("s", [oval(8.6, .5, .28, z=.95), oval(10.8, .72, .3, z=.78), oval(12.8, .8, .32, z=.62)])                      # long hair
    if beard: m.loft("s", [oval(9.4, .1, .08, z=-1.12, n=10), oval(10.6, .32, .2, z=-1.02, n=10), oval(11.7, .5, .28, z=-.72, n=10)])
    if armor:
        for x in (-1, 1): m.ball("c", x * 1.75, 10, 0, .95, .7, .95, n=10, rows=5); m.box("c", (x * 1.1 - .7, 4.2, -1.6), (x * 1.1 + .7, 6.6, -1.25))
        m.loft("c", [oval(7.3, 1.45, 1.13), oval(9.6, 1.78, 1.13)])
    return m
def blade(m, x, z, y1, y2, w=.42): m.loft("c", [[(x + a * k, y, z + b * k) for a, b in ((w, 0), (0, .12), (-w, 0), (0, -.12))][::-1] for y, k in ((y1, .1), (y1 + .8, 1), (y2, 1))])

def statues():
    """c: the smooth parts, s: the rough ones."""
    m = figure(); arm(m, (1.55, 10, 0), (2, 8.2, -.9), (.25, 7.9, -1.75)); arm(m, (-1.55, 10, 0), (-2, 8.2, -.9), (-.25, 8, -1.75))
    blade(m, 0, -1.95, 1.2, 7.2); m.box("c", (-.95, 7.2, -2.15), (.95, 7.5, -1.75)); m.tube("c", (0, 7.5, -1.95), (0, 9.3, -1.95), .16, n=6); m.ball("c", 0, 9.4, -1.95, .28, n=7, rows=5); m_sword = m
    m = figure(beard=True); arm(m, (1.55, 10, 0), (2.3, 8.4, -.6), (2.5, 8.9, -1.9)); arm(m, (-1.55, 10, 0), (-1.9, 8, -.2), (-.9, 8, -1.5)); m.tube("c", (2.5, 1.2, -1.9), (2.5, 13.6, -1.9), .16, n=6); m.ball("c", 2.5, 14, -1.9, .5, n=8, rows=6); m.lathe("c", [(.7, 13.2), (.75, 13.4)], 8, 2.5, 1.9)
    m.box("c", (-1.7, 7.7, -1.9), (-.1, 8.2, -1.4)); m_sage = m
    m = figure(beard=True, armor=True, crown="helm"); arm(m, (1.75, 9.9, 0), (2.6, 8.6, -.4), (2.75, 9.4, -1.7), r=.7); arm(m, (-1.75, 9.9, 0), (-2.7, 8.3, .2), (-1.5, 7.2, -.9), r=.7); m.tube("c", (2.75, 1.2, -1.7), (2.75, 12, -1.7), .17, n=6)
    m.loft("c", [[(2.75 + a, y, -1.7 + b) for a, b in ((p, 0), (0, .12), (-q, 0), (0, -.12))][::-1] for y, p, q in ((11.8, .25, .25), (12.4, .8, .35), (14, 1.05, .25), (15.9, .1, .05))]); m_general = m
    m = figure(crown="crown"); arm(m, (1.5, 10, 0), (2.1, 8.6, -.7), (.8, 8.6, -1.9)); arm(m, (-1.5, 10, 0), (-2.2, 8.9, -.5), (-1.7, 10.9, -1.3))
    for i in range(8): a = math.pi * i / 4; m.ball("c", .55 + math.cos(a) * .5, 9.2, -2 + math.sin(a) * .5, .3, .46, .3, n=6, rows=4)
    m.ball("c", .55, 9.35, -2, .34, n=7, rows=5)
    for x in (-1, 1): m.loft("s", [[(x * (2.6 + .5 * math.sin(t * .8)), 1.6 + t * 1.25, .5 + .5 * math.cos(t * .9)), (x * (2.95 + .5 * math.sin(t * .8)), 1.6 + t * 1.25, .75 + .5 * math.cos(t * .9)), (x * (2.75 + .5 * math.sin(t * .8)), 1.6 + t * 1.25, .95 + .5 * math.cos(t * .9))][::x] for t in range(8)])      # ribbons
    m_lotus = m
    m = Mesh(); m.box("c", (-3.2, 0, -3.2), (3.2, .7, 3.2)); m.lathe("c", [(1.3, .7), (1.1, 1.4), (.95, 11), (1.25, 11.6), (1.35, 12.2)], 14); path = []
    for i in range(61): t = i / 60; a = t * 5.2 * math.pi + math.pi * .3; r = 1.75 - .25 * t; path.append((r * math.cos(a), 1.3 + 10.2 * t, r * math.sin(a), .3 + .42 * math.sin(math.pi * min(1, t * 1.25 + .06))))
    for i, (p, q) in enumerate(zip(path, path[1:])):
        m.tube("s", p[:3], q[:3], p[3], q[3], 8)
        if i % 3 == 0: k = 1 + .5 / 1.7; m.tube("c", (p[0] * (1 + p[3] * .5), p[1] + p[3] * .6, p[2] * (1 + p[3] * .5)), (p[0] * k * 1.12, p[1] + p[3] + .5, p[2] * k * 1.12), .14, .02, 4)
    e = path[-1]; m.tube("s", e[:3], (0, 12.9, -1.2), .62, .6, 8); m.ball("s", 0, 13.4, -1.5, .85, .72, 1, n=10, rows=6); m.box("s", (-.5, 12.9, -3.1), (.5, 13.45, -1.9)); m.box("s", (-.42, 12.45, -2.8), (.42, 12.75, -1.9)); m.ball("c", 0, 12.2, -3.1, .42, n=9, rows=6)
    for x in (-1, 1):
        m.tube("c", (x * .4, 13.9, -1.3), (x * 1, 15.5, -.2), .16, .05, 5); m.tube("c", (x * .75, 14.8, -.75), (x * 1.35, 15.2, -.9), .09, .03, 4); m.tube("c", (x * .45, 13.3, -3), (x * 1.5, 12.4, -3.6), .08, .03, 4); m.ball("c", x * .5, 13.8, -2, .17, n=6, rows=4)
        m.tube("s", (x * 1.4, 7 + x, -.9), (x * 1.9, 6.6 + x, -2.2), .3, .22, 6); [m.tube("c", (x * 1.9, 6.6 + x, -2.2), (x * 1.9 + d, 6.3 + x, -2.9), .1, .03, 4) for d in (-.35, 0, .35)]
    m_dragon = m
    for n, m in zip(STATUES, (m_sword, m_sage, m_general, m_lotus, m_dragon)):
        m.move(8, 0, 8).write(n, {"s": "statue", "c": "carved_marble" if n == "statue_lotus" else "statue"}, folder="item", item=False)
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
