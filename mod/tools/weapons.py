"""Weapons, drawn large and smooth, then scaled down. Everything stands upright here: x -1..1 across, y 0..1 from pommel to tip. Run through crafts.py."""
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

N = 1024; L = int(N * 1.36)      # the picture and the length of its diagonal
STEEL, GOLD, JADE, WOOD = (206, 220, 232), (222, 180, 88), (108, 206, 168), (112, 68, 44)
RED, INK, SILK = (196, 38, 44), (34, 30, 42), (238, 230, 210)

def mul(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3])
def mix(a, b, t): return tuple(int(p + (q - p) * t) for p, q in zip(a, b))

class Art:
    """One unit across is a sixteenth of the length."""
    def __init__(self): self.img = Image.new("RGBA", (L, L)); self.d = ImageDraw.Draw(self.img)
    def p(self, x, y): return (L / 2 + x * L / 16, L - y * L)
    def poly(self, pts, c): self.d.polygon([self.p(*q) for q in pts], fill=(*c, 255))
    def line(self, pts, c, w=.05): self.d.line([self.p(*q) for q in pts], fill=(*c, 255), width=max(1, int(w * L / 16)), joint="curve")
    def oval(self, x, y, r, c, ry=None): (a, b), k = self.p(x, y), L / 16; ry = ry or r; self.d.ellipse((a - r * k, b - ry * k, a + r * k, b + ry * k), fill=(*c, 255))
    def ring(self, x, y, r, c, w=.12): (a, b), k = self.p(x, y), L / 16; self.d.ellipse((a - r * k, b - r * k, a + r * k, b + r * k), outline=(*c, 255), width=int(w * k))
    def shape(self, left, right, c, light=1.18, dark=.72, steps=60):
        """A blade between two outlines (functions of 0..1 giving x, y), light on one side and dark on the other."""
        ts = [i / steps for i in range(steps + 1)]; a = [left(t) for t in ts]; b = [right(t) for t in ts]; m = [((p[0] + q[0]) / 2, (p[1] + q[1]) / 2) for p, q in zip(a, b)]
        self.poly(a + m[::-1], mul(c, light)); self.poly(m + b[::-1], mul(c, dark)); return a, b, m
    def rod(self, x, y1, y2, w, c):
        for i in range(9): t = -1 + 2 * i / 8; self.d.rectangle([*self.p(x + t * w - w / 8, y2), *self.p(x + t * w + w / 8, y1)], fill=(*mul(c, 1.28 - .62 * abs(t + .35) ** 1.3), 255))
    def wrap(self, x, y1, y2, w, c, c2):
        self.rod(x, y1, y2, w, c); n = max(2, round((y2 - y1) * 26))
        for i in range(n): y = y1 + (y2 - y1) * i / n; h = (y2 - y1) / n; self.line([(x - w, y), (x + w, y + h)], c2, .07); self.line([(x + w, y), (x - w, y + h)], mul(c2, .8), .07)
    def tassel(self, x, y, c, bead=JADE, side=1, long=.13):
        self.line([(x, y), (x + side * .5, y - .015), (x + side * .75, y - .04)], mul(c, .8), .09); X = x + side * .75; Y = y - .045
        self.oval(X, Y, .22, bead); self.oval(X - .06, Y + .004, .07, (255, 255, 255))
        for i in range(9): u = -1 + i / 4; self.line([(X + u * .1, Y - .012), (X + u * .34, Y - long)], mul(c, 1.2 - .06 * i), .1)
    def done(self, size=64, turn=True):
        img = self.img.rotate(-45, Image.BICUBIC) if turn else self.img
        o = (L - N) // 2; img = img.crop((o, o, o + N, o + N)) if turn else img
        a = np.asarray(img.resize((size, size), Image.BOX), float); rgb, al = a[..., :3].copy(), a[..., 3]
        src = np.asarray(img, float); w = np.asarray(Image.fromarray((src[..., 3]).astype("uint8")).resize((size, size), Image.BOX), float)
        for i in range(3): rgb[..., i] = np.asarray(Image.fromarray((src[..., i] * src[..., 3] / 255).astype("uint8")).resize((size, size), Image.BOX), float) / np.maximum(w, 1) * 255
        solid = al > 105; pad = np.pad(solid, 1); near = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]
        out = np.zeros((size, size, 4), "uint8"); out[..., :3] = np.clip(rgb, 0, 255); out[..., 3] = np.where(solid, 255, 0)
        rim = near & ~solid; out[rim] = (30, 24, 36, 255)      # a thin dark outline
        return Image.fromarray(out, "RGBA")

def smooth(points):
    """A curve through (t, x, y)."""
    t = [p[0] for p in points]; return lambda u: (float(np.interp(u, t, [p[1] for p in points])), float(np.interp(u, t, [p[2] for p in points])))

# --- Blades ---

def jian(a, steel=STEEL, trim=GOLD, grip=(58, 40, 52), silk=RED, stone=JADE, rune=None, y0=.27, wide=.62, tassel=True, broken=0):
    left = lambda t: (-wide * (1 - .22 * t) if t < .9 else -wide * .8 * (1 - t) / .1, y0 + (.985 - y0) * t); right = lambda t: (-left(t)[0], left(t)[1])
    a.shape(left, right, steel); a.line([(0, y0), (0, .95)], mul(steel, 1.28), .1)
    for s in (-1, 1): a.line([(s * wide * .52, y0 + .02), (s * wide * .4, .88)], mul(steel, .6 if s > 0 else .92), .05)
    if rune:
        for i in range(6):
            y = y0 + .07 + i * .085; a.line([(-.2, y), (.2, y)], rune, .09); a.line([(0, y - .017), (0, y + .017)], rune, .09); a.line([(-.2, y + .022), (.2, y - .022 + .035)], rune, .07)
    a.poly([(-1.5, y0 + .018), (-1.15, y0 - .032), (0, y0 - .012), (1.15, y0 - .032), (1.5, y0 + .018), (.7, y0 + .022), (0, y0 + .038), (-.7, y0 + .022)], trim)
    a.poly([(0, y0 - .012), (1.15, y0 - .032), (1.5, y0 + .018), (.7, y0 + .022), (0, y0 + .038)], mul(trim, .78)); a.oval(0, y0 + .008, .3, mul(stone, .7)); a.oval(-.04, y0 + .011, .2, stone); a.oval(-.1, y0 + .016, .07, (255, 255, 255))
    a.wrap(0, .085, y0 - .02, .3, grip, trim); a.oval(0, .07, .46, mul(trim, .8), .4); a.oval(-.06, .074, .32, trim, .28); a.oval(0, .07, .14, silk)
    if tassel: a.tassel(0, .06, silk, stone)

def dao(a, steel=STEEL, trim=GOLD, grip=(70, 34, 34), silk=RED, edge=None, y0=.27, rings=0):
    bend = lambda t: .95 * t ** 2.2 - .12
    back = smooth([(t, -.55 + bend(t) * 1.15, y0 + .655 * t) for t in np.linspace(0, 1, 20)]); front = smooth([(t, .5 + .42 * math.sin(t * 2.6) + bend(t) * (1 if t < .82 else 1 - (t - .82) * .3), y0 + .655 * t * (1 if t < .8 else 1 - (t - .8) * .32)) for t in np.linspace(0, 1, 30)])
    a.poly([back(i / 40) for i in range(41)] + [front(i / 40) for i in range(40, -1, -1)], steel)
    mid = lambda t, k: (back(t)[0] * (1 - k) + front(t)[0] * k, back(t)[1] * (1 - k) + front(t)[1] * k)
    a.poly([mid(i / 40, .62) for i in range(41)] + [front(i / 40) for i in range(40, -1, -1)], edge or mul(steel, 1.2)); a.poly([back(i / 40) for i in range(41)] + [mid(i / 40, .2) for i in range(40, -1, -1)], mul(steel, .62))
    a.line([mid(i / 40, .4) for i in range(2, 34)], mul(steel, .74), .07); a.line([front(i / 40) for i in range(1, 40)], mix(edge or steel, (255, 255, 255), .6), .07)
    for i in range(rings): x, y = back(.35 + i * .13); a.ring(x - .15, y, .27, trim, .1)
    a.oval(0, y0 - .004, .95, mul(trim, .72), .34); a.oval(-.05, y0 + .004, .8, trim, .26); a.oval(0, y0 + .006, .3, mul(trim, .6), .12)
    a.wrap(0, .09, y0 - .025, .33, grip, mul(trim, .9)); a.ring(0, .058, .5, trim, .17); a.line([(-.3, .08), (.3, .08)], trim, .14); a.tassel(0, .04, silk, trim, 1, .12)

def shaft(a, y1, y2, wood=WOOD, trim=GOLD, w=.24):
    a.rod(0, y1, y2, w, wood); a.rod(0, y1, y1 + .03, w * 1.3, trim); a.rod(0, y2 - .035, y2, w * 1.35, trim)
    for y in np.arange(y1 + .1, y2 - .1, .16): a.rod(0, y, y + .008, w * 1.12, mul(trim, .85))

def spear(a, steel=STEEL, trim=GOLD, wood=(128, 44, 40), silk=RED):
    shaft(a, .01, .77, wood, trim)
    for i in range(17): u = -1 + i / 8; a.line([(u * .25, .775), (u * .95, .74 - .035 * (1 - u * u)), (u * .7, .665 - .045 * (1 - u * u))], mul(silk, 1.2 - .5 * abs(u - .1)), .13)
    leaf = [(0, .14, .77), (.12, .2, .79), (.38, .78, .845), (.6, .6, .9), (1, 0, .992)]; r = smooth(leaf); a.shape(lambda t: (-r(t)[0], r(t)[1]), r, steel, 1.2, .74); a.line([(0, .78), (0, .97)], mul(steel, 1.3), .09)
    a.oval(0, .775, .36, trim, .2)

def glaive(a, steel=STEEL, trim=GOLD, wood=(44, 62, 70), silk=JADE):
    shaft(a, .01, .62, wood, trim)
    back = smooth([(0, -.25, .62), (.25, -.5, .7), (.4, -1.05, .74), (.46, -.55, .77), (.75, -.1, .88), (1, .95, .99)]); front = smooth([(0, .3, .62), (.2, 1.05, .67), (.5, 1.62, .77), (.78, 1.55, .89), (1, .95, .99)]); pts = [i / 50 for i in range(51)]
    a.poly([back(t) for t in pts] + [front(t) for t in pts[::-1]], steel); mid = lambda t, k: (back(t)[0] * (1 - k) + front(t)[0] * k, back(t)[1] * (1 - k) + front(t)[1] * k)
    a.poly([mid(t, .66) for t in pts] + [front(t) for t in pts[::-1]], mul(steel, 1.22)); a.poly([back(t) for t in pts] + [mid(t, .2) for t in pts[::-1]], mul(steel, .64))
    a.line([mid(t, .42) for t in pts[4:44]], trim, .09); a.line([(mid(t, .42)[0] + .2 * math.sin(t * 34), mid(t, .42)[1]) for t in pts[8:38]], mul(trim, .85), .06)
    a.poly([(-.6, .6), (.6, .6), (.85, .645), (0, .665), (-.75, .645)], trim); a.oval(0, .632, .2, silk); a.tassel(0, .6, silk, trim, -1, .1)

def dagger(a, steel=(176, 180, 206), trim=(150, 156, 176), grip=(48, 38, 66), stone=(170, 110, 240)):
    r = smooth([(0, .36, .42), (.15, .62, .46), (.55, .44, .7), (1, 0, .93)]); a.shape(lambda t: (-r(t)[0], r(t)[1]), r, steel, 1.15, .66); a.line([(0, .43), (0, .88)], mix(steel, stone, .6), .13)
    a.poly([(-1.25, .47), (-1.0, .405), (0, .385), (1.0, .405), (1.25, .47), (.45, .425), (0, .44), (-.45, .425)], trim); a.oval(0, .412, .24, stone); a.oval(-.07, .418, .07, (255, 255, 255))
    a.wrap(0, .21, .39, .28, grip, trim); a.ring(0, .175, .5, trim, .17); a.ring(0, .175, .2, stone, .08)

def hammer(a, steel=(150, 156, 170), trim=(214, 160, 76), wood=(92, 58, 40), stone=(255, 150, 60)):
    shaft(a, .03, .74, wood, trim, .27); a.wrap(0, .07, .27, .32, (70, 40, 34), mul(trim, .8))
    for k, y1, y2, x in ((.62, .62, .85, 1.95), (1, .635, .835, 1.7)): a.poly([(-x, y1), (x, y1), (x, y2), (-x, y2)], mul(steel, k))
    a.poly([(-1.75, .805), (1.75, .805), (1.75, .835), (-1.75, .835)], mul(steel, 1.3)); a.poly([(-1.75, .635), (1.75, .635), (1.75, .66), (-1.75, .74)], mul(steel, .6))
    for s in (-1, 1): a.poly([(s * 1.45, .61), (s * 2.15, .61), (s * 2.15, .86), (s * 1.45, .86)], trim if s < 0 else mul(trim, .74)); a.line([(s * 1.8, .62), (s * 1.8, .85)], mul(trim, .55), .08)
    a.oval(0, .735, .62, mul(trim, .8)); a.oval(0, .735, .45, mul(stone, .75)); a.oval(-.08, .743, .28, stone); a.oval(-.14, .752, .1, (255, 246, 220)); a.oval(0, .875, .34, trim)
    for s in (-1, 1): a.line([(s * .75, .68), (s * 1.2, .735), (s * .75, .79)], mul(trim, .9), .08)

def staff(a, wood=(150, 96, 52), trim=GOLD, stone=(120, 214, 226)):
    a.rod(0, .02, .86, .28, wood)
    for y in np.arange(.08, .8, .115): a.oval(0, y, .33, mul(wood, .8), .1); a.oval(-.04, y + .004, .26, mul(wood, 1.16), .06)
    a.rod(0, .015, .06, .36, trim); a.rod(0, .79, .84, .36, trim); a.ring(0, .905, .92, trim, .2); a.ring(0, .905, .72, mul(trim, .7), .07); a.oval(0, .905, .34, mul(stone, .7)); a.oval(-.05, .911, .24, stone); a.oval(-.1, .918, .08, (255, 255, 255))
    for s in (-1, 1): a.ring(s * 1.02, .87, .3, mul(trim, 1.1), .09); a.ring(s * .85, .845, .24, mul(trim, .9), .08)
    a.oval(0, .978, .2, trim)

def flute(a, body=(126, 190, 146), trim=GOLD, silk=(230, 120, 150)):
    a.rod(0, .1, .93, .34, body)
    for y in (.1, .28, .74, .9): a.rod(0, y, y + .03, .42, trim)
    for i in range(6): a.oval(0, .36 + i * .055, .14, INK, .13); a.line([(-.13, .371 + i * .055), (.1, .373 + i * .055)], mul(body, 1.3), .03)
    a.oval(0, .81, .17, INK); a.tassel(0, .1, silk, trim, 1, .16)

def fan(a, silk=SILK, ink=(70, 130, 160), rib=(120, 82, 52), trim=GOLD, blossom=(226, 110, 140), feathers=False):
    c = (0, .22); R = 6.4; r0 = 2.0; at = lambda deg, r: (c[0] + math.sin(math.radians(deg)) * r, c[1] + math.cos(math.radians(deg)) * r / 16); n = 14
    for i in range(n):
        d1, d2 = -62 + 124 * i / n, -62 + 124 * (i + 1) / n; m = (d1 + d2) / 2; k = R * (1 + (.09 if feathers else 0) * (1 if i % 2 else -.3))
        a.poly([at(d1, r0), at(d1, k), at(m, k * (1.05 if feathers else 1.0)), at(m, r0)], mul(silk, 1.04)); a.poly([at(m, r0), at(m, k * (1.05 if feathers else 1.0)), at(d2, k), at(d2, r0)], mul(silk, .86))
    arc = lambda r, col, w: a.line([at(-62 + 124 * i / 60, r) for i in range(61)], col, w)
    arc(R * .97, trim, .3); arc(R * .9, mul(ink, .9), .09); arc(r0 + .3, trim, .16)
    for k, (deg, h) in enumerate(((-46, .5), (-30, .72), (-12, .58), (8, .8), (28, .55), (46, .68))):   # mountains in the mist
        a.poly([at(deg - 13, R * .38), at(deg - 3, R * h), at(deg + 2, R * (h - .06)), at(deg + 13, R * .38)], mix(ink, silk, .3 + .12 * (k % 3)))
    for deg, r in ((-38, .8), (-31, .84), (16, .84), (24, .8), (36, .82), (30, .76)):
        for q in range(5): x, y = at(deg, R * r); a.oval(x + .16 * math.cos(q * 1.257), y + .16 * math.sin(q * 1.257) / 16, .12, blossom)
    for i in range(0, n + 1, 2): a.line([at(-62 + 124 * i / n, .1), at(-62 + 124 * i / n, R * (.97 if i in (0, n) else .5))], rib if i not in (0, n) else mul(rib, .8), .16 if i not in (0, n) else .34)
    a.oval(*c, .5, trim); a.oval(*c, .22, mul(trim, .6)); a.tassel(c[0], c[1] - .02, blossom, JADE, 1, .13)

WEAPONS = {
    "spirit_sword": lambda a: jian(a, (190, 224, 238), rune=(84, 170, 204)), "spirit_spear": spear, "spirit_fan": fan,
    "spirit_saber": lambda a: dao(a, (196, 204, 214)), "spirit_glaive": glaive, "spirit_dagger": dagger, "spirit_hammer": hammer, "spirit_staff": staff, "spirit_flute": flute,
    # what the masters of the great sects carry
    "cloud_parting_sword": lambda a: jian(a, (176, 214, 250), (232, 238, 248), (50, 92, 160), (74, 140, 220), (150, 226, 255), (240, 252, 255), .27, .74),
    "thousand_night_fang": lambda a: dagger(a, (84, 70, 124), (186, 170, 216), (26, 20, 40), (214, 120, 255)),
    "moon_drinker": lambda a: dao(a, (74, 24, 34), (190, 60, 60), (24, 18, 24), (230, 40, 50), (236, 60, 66), .27, 3),
    "mountain_heart": lambda a: hammer(a, (92, 100, 116), (240, 186, 90), (62, 44, 40), (255, 112, 40)),
    "evergreen_fan": lambda a: fan(a, (178, 226, 160), (40, 110, 74), (84, 60, 40), (240, 214, 120), (250, 240, 250), True),
    "ninth_dawn": lambda a: jian(a, (255, 232, 160), (250, 246, 236), (170, 110, 40), (250, 250, 244), (255, 170, 70), (222, 120, 40), .27, .8),
    # plain iron for everyone else
    "iron_jian": lambda a: jian(a, (182, 186, 192), (134, 122, 106), (74, 56, 46), (134, 60, 56), (150, 150, 150), tassel=False),
    "iron_dao": lambda a: dao(a, (170, 174, 180), (124, 112, 98), (64, 50, 44), (126, 56, 52)),
    "iron_qiang": lambda a: spear(a, (176, 180, 186), (120, 108, 96), (112, 82, 56), (150, 60, 52)),
}

LONG = {"spirit_spear", "iron_qiang", "spirit_glaive", "spirit_staff"}

def run(item, write_json, A, D, M):
    """Pictures, models in the hand, recipes."""
    def turned(x, y, z, tx, ty, tz, s): return {"rotation": [x, y, z], "translation": [tx, ty, tz], "scale": [s, s, s]}
    for n in WEAPONS:
        item(n, draw(n)); f = 1.35 if n in LONG else .72 if "dagger" in n or "fang" in n or "flute" in n else 1.12 if "hammer" in n or "mountain" in n else .95 if "fan" in n else 1.12
        up = 4.0 + 3.2 * (f - .85) if n not in LONG else 3.2
        write_json(A + f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + n}, "display": {
            "thirdperson_righthand": turned(0, -90, 55, 0, up, .5, f), "thirdperson_lefthand": turned(0, 90, -55, 0, up, .5, f),
            "firstperson_righthand": turned(0, -90, 25, 1.13, 3.2, 1.13, .68 * (.6 + .4 * f)), "firstperson_lefthand": turned(0, 90, -25, 1.13, 3.2, 1.13, .68 * (.6 + .4 * f)), "fixed": turned(0, 180, 0, 0, 0, 0, 1)}})
    write_json(D.replace("endlessheavens", "minecraft") + "tags/item/swords.json", {"values": [M + n for n in WEAPONS]})
    for n, pattern in (("iron_jian", [" I ", " I ", "GS "]), ("iron_dao", [" I ", "II ", " S "]), ("iron_qiang", [" I ", " S ", " S "])):
        key = {"I": {"item": "minecraft:iron_ingot"}, "S": {"item": "minecraft:stick"}}
        if n == "iron_jian": key["G"] = {"item": "minecraft:gold_nugget"}
        write_json(D + f"recipe/{n}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern, "key": key, "result": {"id": M + n, "count": 1}})

def draw(name, size=64): a = Art(); WEAPONS[name](a); return a.done(size)
def upright(name, size=128): a = Art(); WEAPONS[name](a); return a.done(size, False)

if __name__ == "__main__":
    import sys; out = Image.new("RGBA", (6 * 200, 3 * 200), (92, 98, 112, 255))
    for i, n in enumerate(WEAPONS): out.alpha_composite(draw(n).resize((192, 192), Image.NEAREST), (i % 6 * 200 + 4, i // 6 * 200 + 4))
    out.save(sys.argv[1])
