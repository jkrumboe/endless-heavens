"""Signs, worlds and paper for the map, and everything made of spatial stone. The map itself is MapScreen.java. Run through gen_assets.py."""
import math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, D, write_json
import keepsakes
from keepsakes import mul

M = "endlessheavens:"
OUT = A + "textures/gui/map/"
K = 8
GOLD, INK, CREAM, RED, JADE, BLUE, STONE, WOOD, NIGHT = (226, 180, 88), (46, 32, 36), (250, 240, 214), (186, 60, 50), (84, 168, 122), (84, 134, 196), (150, 148, 152), (142, 92, 58), (52, 44, 84)

class Sign:
    """A picture of 32 by 32, drawn eight times as large."""
    def __init__(self): self.img = Image.new("RGBA", (32 * K, 32 * K)); self.d = ImageDraw.Draw(self.img)
    def P(self, pts): return [(x * K, y * K) for x, y in pts]
    def poly(self, c, *pts): self.d.polygon(self.P(pts), fill=(*c, 255)); return self
    def line(self, c, w, *pts): self.d.line(self.P(pts), fill=(*c, 255), width=int(w * K), joint="curve"); return self
    def box(self, c, x1, y1, x2, y2, r=0): self.d.rounded_rectangle([v * K for v in (x1, y1, x2, y2)], r * K, fill=(*c, 255)); return self
    def dot(self, c, x, y, r): self.d.ellipse([v * K for v in (x - r, y - r, x + r, y + r)], fill=(*c, 255)); return self
    def ring(self, c, x, y, r, w): self.d.ellipse([v * K for v in (x - r, y - r, x + r, y + r)], outline=(*c, 255), width=int(w * K)); return self
    def roof(self, c, x, y, w, h=4):
        """A curved roof with its eaves at y, w wide on each side."""
        self.poly(mul(c, .7), (x - w, y), (x - w * .55, y - h * .55), (x - w * .3, y - h), (x + w * .3, y - h), (x + w * .55, y - h * .55), (x + w, y), (x + w - .8, y + .9), (x - w + .8, y + .9))
        return self.poly(c, (x - w + .6, y - .5), (x - w * .5, y - h * .6), (x - w * .28, y - h + .4), (x + w * .28, y - h + .4), (x + w * .5, y - h * .6), (x + w - .6, y - .5))
    def pic(self):
        """In its real size, with a dark rim so that it can be read on every ground."""
        a = self.img.getchannel("A").filter(ImageFilter.MaxFilter(11)); rim = Image.new("RGBA", self.img.size, (34, 22, 28, 255)); rim.putalpha(a); rim.alpha_composite(self.img); return rim.resize((64, 64), Image.LANCZOS)
    def save(self, name): os.makedirs(os.path.dirname(OUT + name), exist_ok=True); self.pic().save(OUT + name + ".png")

def badge(shape, c, edge=GOLD):
    """The plate below a sign. Every kind of place has a shape of its own."""
    s = Sign(); mid = 16
    pts = {"square": [(4, 4), (28, 4), (28, 28), (4, 28)], "diamond": [(16, 1.5), (30.5, 16), (16, 30.5), (1.5, 16)], "hex": [(16 + 15 * math.cos(math.radians(a)), 16 + 15 * math.sin(math.radians(a))) for a in range(30, 390, 60)],
        "oct": [(16 + 15 * math.cos(math.radians(a)), 16 + 15 * math.sin(math.radians(a))) for a in range(22, 382, 45)], "star": [(16 + (15.3 if i % 2 == 0 else 11.8) * math.sin(i * math.pi / 8), 16 - (15.3 if i % 2 == 0 else 11.8) * math.cos(i * math.pi / 8)) for i in range(16)]}.get(shape)
    if pts: s.poly(edge, *pts); s.poly(c, *[(mid + (x - mid) * .87, mid + (y - mid) * .87) for x, y in pts])
    else: s.dot(edge, 16, 16, 14); s.dot(c, 16, 16, 12.2)
    return s

def places():
    s = badge("round", (116, 140, 84)); s.box(CREAM, 9.5, 15, 22.5, 22.5); s.roof((150, 104, 62), 16, 15.5, 9.5, 6.5); s.box(INK, 14.2, 18, 17.8, 22.5); s.save("village")
    s = badge("square", (92, 116, 146)); s.box(STONE, 7, 15, 25, 24); [s.box(STONE, 7 + i * 4.2, 13, 9.2 + i * 4.2, 15.5) for i in range(5)]; s.box(mul(STONE, .6), 7, 23, 25, 24); s.box(INK, 13, 18, 19, 24, 2.5); s.roof(RED, 16, 11.8, 8, 4.6); s.box(CREAM, 11, 11.5, 21, 14); s.save("town")
    s = badge("oct", (150, 56, 50)); [(s.box(CREAM, 16 - w + 2, y, 16 + w - 2, y + 4), s.roof((70, 92, 128), 16, y + .3, w, 3.6)) for y, w in ((20, 11), (14.5, 8.6), (9.5, 6.4))]; s.box(INK, 14.4, 20.8, 17.6, 24.4); s.box(mul(CREAM, .7), 6, 24, 26, 25.4); s.line(GOLD, .9, (16, 3.6), (16, 6.4)); s.save("city")
    s = badge("star", (96, 44, 116)); s.box(CREAM, 7.5, 18.6, 24.5, 23.5); s.roof(GOLD, 16, 18.6, 11.6, 4.8); s.box(CREAM, 11, 11.8, 21, 15); s.roof(GOLD, 16, 12.2, 7.8, 5.2); [s.box(RED, x, 19.4, x + 1.5, 23.5) for x in (9, 13, 17.6, 21.5)]; s.box(mul(CREAM, .7), 6, 23.4, 26, 25); s.dot(RED, 16, 5.4, 1.6); s.save("capital")
    s = badge("diamond", (58, 110, 112)); s.poly((120, 140, 150), (6.5, 22), (13, 9), (17, 15), (20, 11), (25.5, 22)); s.poly((236, 242, 246), (13, 9), (10.6, 13.8), (13, 12.6), (14.8, 14.4), (15.6, 12.9)); s.roof(RED, 16, 18.4, 5.4, 3.2); s.box(CREAM, 12.6, 18.6, 19.4, 22.6); s.box(INK, 15, 19.8, 17, 22.6); s.save("sect")
    s = badge("round", (112, 104, 98), (168, 156, 140)); s.box(CREAM, 9, 12, 12, 22); s.box(CREAM, 15, 15.5, 18, 22); s.box(CREAM, 20.5, 9.5, 23.4, 22); s.box(mul(CREAM, .75), 7.5, 22, 24.5, 24); s.poly((112, 104, 98), (8.6, 11.6), (12.4, 11.6), (12.4, 14.4)); s.line(JADE, .9, (21, 12), (22.6, 15), (21.4, 18)); s.save("ruin")
    s = badge("round", (54, 42, 96), (176, 150, 240)); s.ring((200, 184, 255), 16, 16, 9, .9); [s.line((214, 204, 255), .9, *[(16 + 8.2 * math.cos(math.radians(a + r)), 16 + 8.2 * math.sin(math.radians(a + r))) for a in (0, 90, 180, 270, 360)]) for r in (0, 45)]; s.dot(CREAM, 16, 16, 2); s.save("array")
    s = Sign(); s.line(WOOD, 1.8, (9, 3), (9, 30)); s.poly(RED, (10, 4), (27, 4), (23, 10.5), (27, 17), (10, 17)); s.poly(mul(RED, 1.25), (10, 4), (27, 4), (26, 5.6), (10, 5.6)); s.dot(GOLD, 16.5, 10.5, 3.2); s.dot(GOLD, 9, 3, 1.6); s.save("own")
    s = Sign(); s.poly(GOLD, (16, 30.5), (6.4, 15), (25.6, 15)); s.dot(GOLD, 16, 12, 10.4); s.dot(RED, 16, 12, 8.2); s.line(CREAM, 1.6, (12.4, 12.4), (15.2, 15.2), (20.2, 8.6)); s.save("goal")
    s = badge("hex", (44, 70, 128)); s.poly(WOOD, (6, 18.5), (26, 18.5), (22.5, 24.5), (9.5, 24.5)); s.line(mul(WOOD, .7), 1.1, (16, 6), (16, 19)); s.poly(CREAM, (17, 6.5), (24, 11), (24.5, 17), (17, 17)); s.poly((236, 216, 170), (15, 8.5), (9, 13), (8.4, 17), (15, 17)); [s.line(mul(CREAM, .7), .4, (17, y), (24, y + 1)) for y in (10, 13.4)]; s.save("dock")
    s = Sign(); s.dot((46, 26, 34), 16, 16, 14.5); s.dot((214, 70, 56), 16, 16, 12); s.line(CREAM, 3, (17.6, 6), (13, 14), (19, 17.4), (14.4, 26)); s.save("broken")
    s = Sign(); s.poly((40, 62, 110), (16, 2), (28, 29), (16, 22.4), (4, 29)); s.poly((116, 196, 255), (16, 5), (16, 21), (6.6, 26.6)); s.poly((214, 242, 255), (16, 5), (25.4, 26.6), (16, 21)); s.save("you")
    n = 256; y, x = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1; q = np.hypot(x, y)
    def raw(name, c, a, size=64): Image.fromarray(np.dstack([np.full((n, n), v) for v in c] + [np.clip(a, 0, 1) * 255]).astype("uint8"), "RGBA").resize((size, size), Image.LANCZOS).save(OUT + name + ".png")
    raw("pulse", (255, 226, 140), np.exp(-((q - .82) / .06) ** 2)); raw("glow", (255, 218, 120), np.clip(1 - q, 0, 1) ** 1.6 * .95)
    # Seen from above: a star with its own light, and an island in the clouds. White, so that the game can dye them.
    r = np.random.default_rng(3); soft = lambda k, s: np.asarray(Image.fromarray((np.random.default_rng(s).random((k, k)) * 255).astype("uint8")).resize((n, n), Image.BICUBIC)) / 255.
    f = (soft(5, 1) + soft(11, 2) * .6 + soft(23, 3) * .3) / 1.9; e = q * 1.25 + (f - .5) * .22; body = np.clip((.98 - e) * 22, 0, 1); light = np.clip(.62 + .5 * (f - .5) * 2 - .3 * (x + y) - .35 * np.clip(e, 0, 1) ** 4, .2, 1.15)
    halo = np.clip(1.25 - q * 1.25, 0, 1) ** 2 * .55; a = np.maximum(body, halo * (q < 1)); v = np.clip(np.where(body > .5, light, 1) * 255, 0, 255); Image.fromarray(np.dstack([v, v, v, a * 255]).astype("uint8"), "RGBA").resize((128, 128), Image.LANCZOS).save(OUT + "disc_star.png")
    e = q * 1.25 + (f - .5) * .4; body = np.clip((.95 - e) * 26, 0, 1); rim = np.clip(1 - np.abs(e - .9) / .06, 0, 1); v = np.clip((.8 + .5 * (f - .5) * 2 - .2 * (x + y) - .45 * rim) * 255, 0, 255); Image.fromarray(np.dstack([v, v, v, body * 255]).astype("uint8"), "RGBA").resize((128, 128), Image.LANCZOS).save(OUT + "disc_land.png")

def marks():
    """What there is inside of a settlement. Smaller and round, so that nobody takes them for places."""
    def m(name, c, f): s = Sign(); s.dot(mul(c, .55), 16, 16, 15); s.dot(c, 16, 16, 13.4); f(s); s.save("mark/" + name)
    m("market", (196, 120, 60), lambda s: ([s.poly((RED, CREAM)[i % 2], (7 + i * 3, 9), (10 + i * 3, 9), (10.4 + i * 3.1 - .8, 15), (6.8 + i * 3.1 - .8, 15)) for i in range(6)], s.box(WOOD, 8, 15, 9.6, 24), s.box(WOOD, 22.4, 15, 24, 24), s.box(CREAM, 7, 18.5, 25, 21.5)))
    m("smith", (112, 74, 66), lambda s: (s.poly((206, 210, 220), (6, 11), (25, 11), (25, 14.5), (19, 17), (19, 20), (23, 24), (10, 24), (14, 20), (14, 16.6), (9, 15)), s.dot((255, 176, 80), 21, 7.6, 1.6)))
    m("herbs", (72, 128, 78), lambda s: (s.line((206, 240, 170), 1.4, (16, 25), (16, 11)), s.poly((190, 236, 140), (16, 18), (7.5, 15), (9, 9.5), (15, 12)), s.poly((160, 214, 116), (16, 15), (24.5, 12), (23, 6.6), (17, 9)), s.dot((255, 210, 120), 16, 7.6, 2.4)))
    m("cloth", (156, 92, 150), lambda s: (s.poly(CREAM, (11, 7), (21, 7), (27, 13), (23.4, 16.6), (21, 14.6), (21, 25), (11, 25), (11, 14.6), (8.6, 16.6), (5, 13)), s.line((186, 60, 90), 1.3, (13, 7), (17.4, 14), (17.4, 25)), s.box((186, 60, 90), 11, 16.4, 21, 18.2)))
    m("wine", (142, 60, 66), lambda s: (s.poly((214, 160, 96), (13, 8), (19, 8), (19, 11), (23.6, 16), (22, 24.6), (10, 24.6), (8.4, 16), (13, 11)), s.box(RED, 12, 6, 20, 9, 1), s.poly(CREAM, (16, 13.4), (20, 17.4), (16, 21.4), (12, 17.4))))
    m("books", (74, 92, 146), lambda s: (s.poly(CREAM, (6, 10), (15.6, 12), (15.6, 24), (6, 22)), s.poly((236, 222, 186), (26, 10), (16.4, 12), (16.4, 24), (26, 22)), [s.line(INK, .6, (8, y), (14, y + 1.2)) for y in (13, 16, 19)], [s.line(INK, .6, (24, y), (18, y + 1.2)) for y in (13, 16, 19)]))
    m("food", (196, 146, 72), lambda s: (s.poly(CREAM, (6, 15), (26, 15), (22, 24), (10, 24)), s.line(RED, 1, (7, 17.4), (25, 17.4)), [s.line((255, 255, 255), 1.1, (x, 13), (x + 1.4, 10.6), (x, 8.4), (x + 1.2, 6.4)) for x in (11, 15.6, 20)]))
    m("inn", (170, 70, 56), lambda s: (s.box((246, 184, 84), 9.6, 9.6, 22.4, 22.4, 6), s.line((206, 110, 50), .8, (13, 10), (12, 16), (13, 22)), s.line((206, 110, 50), .8, (19, 10), (20, 16), (19, 22)), s.box(INK, 12.4, 7.8, 19.6, 10), s.box(INK, 12.4, 22, 19.6, 24), s.line(RED, 1, (16, 24), (16, 27))))
    m("auction", (176, 132, 48), lambda s: (s.poly(WOOD, (9, 9.6), (14.6, 5.6), (20.4, 13.8), (14.8, 17.8)), s.line(mul(WOOD, 1.3), 2.6, (17, 14), (26, 21)), s.box(CREAM, 6, 21.6, 18, 25, 1), s.line(GOLD, 1, (8.4, 12), (16.8, 6.4))))
    m("treasury", (186, 146, 56), lambda s: (s.box(WOOD, 6.6, 13, 25.4, 24.4, 1), s.box(mul(WOOD, 1.25), 6.6, 8.6, 25.4, 14.6, 3), s.box(GOLD, 6.6, 13.6, 25.4, 15.2), s.box(GOLD, 14, 12.4, 18, 18, 1), s.dot(INK, 16, 15.8, .9)))
    m("library", (66, 104, 128), lambda s: ([s.box(c, 8 + i * 4.2, 9 + h, 11.6 + i * 4.2, 24) for i, (c, h) in enumerate(((RED, 0), (JADE, 2), (CREAM, .6), (GOLD, 2.6)))], s.box(WOOD, 6, 23.6, 26, 25.4)))
    m("palace", (150, 48, 48), lambda s: (s.box(CREAM, 9, 15.6, 23, 22), s.roof(GOLD, 16, 16, 10.6, 7), s.box(INK, 14.4, 17.6, 17.6, 22), s.box(mul(CREAM, .7), 7, 22, 25, 24)))
    m("temple", (104, 84, 130), lambda s: (s.box(GOLD, 9, 17, 23, 21.6, 2), s.box(GOLD, 7.6, 15.6, 24.4, 17.4, .8), s.box(GOLD, 10.4, 21, 12.4, 25), s.box(GOLD, 19.6, 21, 21.6, 25), [s.line((236, 226, 246), .9, (x, 15), (x + 1.6, 11.6), (x - .6, 9), (x + 1, 6)) for x in (12.6, 16, 19.4)]))
    m("garden", (92, 148, 104), lambda s: ([s.dot((246, 176, 196), 16 + 5 * math.cos(math.radians(a)), 14.6 + 5 * math.sin(math.radians(a)), 3.7) for a in range(-90, 270, 72)], s.dot((255, 226, 130), 16, 14.6, 2.6), s.line((60, 100, 60), 1.3, (16, 20), (16, 26))))
    m("arena", (152, 96, 72), lambda s: [(s.line((224, 230, 240), 1.8, (8 if e > 0 else 24, 7), (22 if e > 0 else 10, 21)), s.line(GOLD, 1.6, (18.6 if e > 0 else 13.4, 23.4), (24 if e > 0 else 8, 17.6)), s.line(WOOD, 2, (21.6 if e > 0 else 10.4, 21), (25 if e > 0 else 7, 24.6))) for e in (1, -1)])
    m("barracks", (92, 86, 98), lambda s: (s.poly((196, 70, 58), (16, 6), (24.6, 9), (23.6, 18), (16, 26), (8.4, 18), (7.4, 9)), s.poly((226, 110, 86), (16, 6), (16, 26), (8.4, 18), (7.4, 9)), s.dot(GOLD, 16, 14.6, 3)))
    m("court", (110, 122, 110), lambda s: (s.box(CREAM, 7, 9, 25, 23), s.box((110, 122, 110), 9, 11, 23, 21), [s.dot(CREAM, x, y, 1) for x in (12, 16, 20) for y in (13.6, 18.4)]))
    m("tower", (84, 96, 132), lambda s: [(s.box(CREAM, 16 - w + 1.6, y, 16 + w - 1.6, y + 3.6), s.roof(BLUE, 16, y + .2, w, 2.6)) for y, w in ((21, 8), (16, 6.6), (11, 5.2))])
    m("gate", (126, 112, 96), lambda s: (s.box(STONE, 7, 12, 25, 24), s.roof(RED, 16, 12, 10, 4.6), s.box(INK, 13, 16, 19, 24, 2.6)))
    m("harbour", (62, 112, 148), lambda s: (s.line(CREAM, 1.7, (16, 9), (16, 25)), s.ring(CREAM, 16, 8, 2.8, 1.3), s.line(CREAM, 1.5, (11.4, 13), (20.6, 13)), s.line(CREAM, 1.7, (7.4, 18), (9.6, 22.6), (16, 25), (22.4, 22.6), (24.6, 18))))
    m("parade", (120, 74, 66), lambda s: (s.line(WOOD, 1.4, (11, 6), (11, 26)), s.poly(RED, (11.6, 7), (24, 10.5), (11.6, 15))))
    m("house", (124, 142, 96), lambda s: (s.box(CREAM, 10, 15, 22, 23.6), s.roof((92, 116, 152), 16, 15.4, 9, 6), s.box(INK, 14.4, 18.4, 17.6, 23.6)))
    m("family", (140, 66, 92), lambda s: (s.box(CREAM, 9, 7, 23, 25, 1), s.box(RED, 10.6, 8.6, 21.4, 23.4), s.line(GOLD, 1.3, (12.6, 12.4), (19.4, 12.4)), s.line(GOLD, 1.3, (16, 10), (16, 22)), s.line(GOLD, 1.3, (12.6, 17), (19.4, 17))))
    m("testing", (74, 132, 156), lambda s: (s.poly((176, 232, 246), (16, 5), (21.6, 11), (20, 23), (12, 23), (10.4, 11)), s.poly((222, 250, 255), (16, 5), (16, 23), (12, 23), (10.4, 11)), s.box(STONE, 8.6, 23, 23.4, 25.4, .6)))
    m("board", (156, 118, 74), lambda s: (s.box(WOOD, 7, 8, 25, 21), [s.box(CREAM, *b) for b in ((8.6, 9.6, 14, 15), (15.4, 9.6, 23.4, 13), (15.4, 14.4, 20, 19.4), (9, 16.4, 13.6, 19.6))], s.box(mul(WOOD, .7), 9, 21, 11, 26), s.box(mul(WOOD, .7), 21, 21, 23, 26)))
    m("chronicle", (110, 108, 118), lambda s: (s.box(STONE, 10, 7, 22, 23, 2.6), [s.line(INK, .8, (12.4, y), (19.6, y)) for y in (11, 13.6, 16.2, 18.8)], s.box(mul(STONE, .7), 7.6, 22.6, 24.4, 25.6, .6)))
    m("statue", (138, 128, 104), lambda s: (s.dot(CREAM, 16, 8.4, 2.7), s.poly(CREAM, (12, 12), (20, 12), (21.6, 21), (10.4, 21)), s.box(STONE, 8.6, 21, 23.4, 25.4, .6)))
    m("array", (62, 48, 108), lambda s: (s.ring((206, 190, 255), 16, 16, 9, 1), [s.line((222, 212, 255), .9, *[(16 + 8 * math.cos(math.radians(a + r)), 16 + 8 * math.sin(math.radians(a + r))) for a in (0, 90, 180, 270, 360)]) for r in (0, 45)]))

def noise(n, seed, *octaves):
    """Soft noise that runs on at its edges."""
    r = np.random.default_rng(seed); out = np.zeros((n, n)); total = 0
    for k, w in octaves: a = np.pad((r.random((k, k)) * 255).astype("uint8"), 2, mode="wrap"); s = n // k; out += np.asarray(Image.fromarray(a).resize(((k + 4) * s, (k + 4) * s), Image.BICUBIC))[2 * s:2 * s + n, 2 * s:2 * s + n] / 255. * w; total += w
    return out / total

def grounds():
    os.makedirs(OUT, exist_ok=True); n = 256; f = noise(n, 5, (4, 1), (8, .7), (32, .4), (128, .35)); g = noise(n, 9, (4, 1), (8, .8), (16, .5)); r = random.Random(2)
    def save(c, name): Image.fromarray(np.clip(c, 0, 255).astype("uint8"), "RGB").save(OUT + name + ".png")
    save(np.array((226, 210, 174)) * (.86 + .24 * f)[..., None], "ground_0")
    cloud = np.clip((g - .42) * 3.4, 0, 1)[..., None]; save(np.array((158, 196, 208)) * (1 - cloud) * (.95 + .1 * f[..., None]) + np.array((236, 240, 236)) * cloud, "ground_1")
    neb = np.clip((g - .4) * 2.4, 0, 1)[..., None]; c = np.array((20, 18, 40)) * (1 - neb) + np.array((62, 42, 96)) * neb; img = Image.fromarray(np.clip(c, 0, 255).astype("uint8"), "RGB"); d = ImageDraw.Draw(img)
    for _ in range(150): x, y, b = r.randrange(n), r.randrange(n), r.choice((90, 130, 180, 240)); img.putpixel((x, y), (b, b, min(255, b + 20)))
    img.save(OUT + "ground_2.png")
    gold = np.clip((g - .38) * 3, 0, 1)[..., None]; save(np.array((214, 176, 122)) * (1 - gold) + np.array((250, 232, 194)) * gold, "ground_3")

def worlds():
    """The four worlds as balls, and the sky that they hang in."""
    n = 512; y, x = np.mgrid[0:n, 0:n] / (n - 1) * 2.3 - 1.15; q = np.hypot(x, y); z = np.sqrt(np.clip(1 - q * q, 0, 1)); f = noise(n, 21, (4, 1), (8, .7), (16, .45), (64, .2)); f = np.roll(f, 60, 0); g = noise(n, 33, (4, 1), (8, .6), (32, .4))
    lit = np.clip(.42 + .75 * (z * .75 - .45 * x - .5 * y), .16, 1.25)
    def ball(c, edge, name, extra=None):
        a = np.clip((1 - q) * n / 2.6, 0, 1); out = np.clip(c * lit[..., None], 0, 255); rim = np.clip((q - .8) / .2, 0, 1) ** 2 * (q < 1); out = out * (1 - rim[..., None] * .55) + np.array(edge) * rim[..., None] * .55
        halo = np.clip(1.14 - q, 0, .14) / .14 * (q >= .985); al = np.maximum(a, halo ** 1.6 * .75); out = np.where((q >= .985)[..., None], np.array(edge, float), out); img = Image.fromarray(np.dstack([out, al * 255]).astype("uint8"), "RGBA")
        if extra: extra(img)
        img.resize((192, 192), Image.LANCZOS).save(OUT + name + ".png")
    mix = lambda m, a, b: np.array(a) * (1 - m[..., None]) + np.array(b) * m[..., None]; step = lambda v, k, w: np.clip((v - k) * w, 0, 1)
    land = step(f, .5, 40); c = mix(land, (62, 112, 140), (124, 154, 84)); c = np.where((f > .58)[..., None], mix(step(f, .58, 12), (124, 154, 84), (150, 130, 100)), c); c = np.where((f > .68)[..., None], (232, 232, 226), c); c = c * (1 - step(g, .6, 5)[..., None] * .75) + np.array((246, 246, 240)) * step(g, .6, 5)[..., None] * .75; ball(c, (150, 206, 240), "world_0")
    f = np.roll(f, (150, 210), (0, 1)); c = mix(step(g, .36, 3), (112, 178, 196), (228, 240, 240)); isle = step(f, .56, 40)[..., None]; c = c * (1 - isle) + mix(step(f, .62, 12), (110, 176, 128), (232, 168, 176)) * isle; under = step(np.roll(f, 14, 0), .56, 40)[..., None] * (1 - isle); c = c * (1 - under * .55) + np.array((92, 76, 84)) * under * .55; ball(c, (170, 240, 230), "world_1")
    c = mix(step(g, .4, 2.4), (28, 24, 62), (96, 58, 140)); c = c * (1 - step(f, .62, 6)[..., None] * .6) + np.array((60, 120, 190)) * step(f, .62, 6)[..., None] * .6; r = random.Random(4)
    def stars(img):
        d = ImageDraw.Draw(img)
        for _ in range(120):
            a, rr = r.random() * math.tau, math.sqrt(r.random()) * .93; X, Y, s = (rr * math.cos(a) + 1.15) / 2.3 * n, (rr * math.sin(a) + 1.15) / 2.3 * n, r.choice((1.4, 1.8, 2.6, 5)); col = r.choice(((255, 255, 255), (255, 226, 170), (180, 214, 255))); d.ellipse([X - s, Y - s, X + s, Y + s], fill=(*col, 255))
            if s > 4: d.line([X - 13, Y, X + 13, Y], fill=(*col, 255), width=2); d.line([X, Y - 13, X, Y + 13], fill=(*col, 255), width=2)
    ball(c * 1.25, (160, 120, 250), "world_2", stars)
    f = np.roll(f.T, (90, 40), (0, 1)); g = np.roll(g, 200, 1); c = mix(step(g, .38, 2.6), (226, 166, 92), (255, 240, 206)); isle = step(f, .6, 40)[..., None]; c = c * (1 - isle) + mix(step(f, .66, 14), (190, 140, 74), (250, 226, 150)) * isle; ball(c, (255, 232, 150), "world_3")
    # From the green below to the gold above
    w, h = 960, 540; Y, X = np.mgrid[0:h, 0:w]; t = (X / w * .8 + (1 - Y / h) * .35).clip(0, 1); keys = [(0, (24, 40, 52)), (.35, (28, 46, 74)), (.65, (34, 24, 62)), (1, (92, 60, 44))]; c = np.dstack([np.interp(t, [k for k, _ in keys], [v[i] for _, v in keys]) for i in range(3)])
    f = np.asarray(Image.fromarray((noise(512, 40, (4, 1), (8, .8), (16, .5), (32, .3)) * 255).astype("uint8")).resize((w, h), Image.BICUBIC)) / 255.; c = c * (.72 + .7 * f[..., None]); img = Image.fromarray(np.clip(c, 0, 255).astype("uint8"), "RGB"); d = ImageDraw.Draw(img); r = random.Random(8)
    for _ in range(420): a, b, s = r.randrange(w), r.randrange(h), r.choice((90, 130, 190, 250)); d.point((a, b), (s, s, min(255, s + 14))); d.point((a + 1, b), (s // 2, s // 2, s // 2)) if s > 200 else None
    img.save(OUT + "heavens.png")

# --- Things ---

def stone():
    """A crystal that looks deeper than it is thick."""
    def f(img, d, P, k):
        hull = [(32, 5), (50, 17), (55, 38), (41, 58), (21, 57), (9, 37), (15, 16)]; d.polygon(P(*hull), fill=(92, 62, 176)); mid = (31, 32)
        for i, c in enumerate(((190, 164, 255), (128, 96, 220), (84, 56, 166), (62, 42, 132), (74, 50, 150), (118, 88, 210), (164, 136, 246))): d.polygon(P(hull[i], hull[(i + 1) % 7], mid), fill=c)
        for i in range(9): r = 17 - i * 1.7; d.ellipse([v * k for v in (31 - r, 32 - r * .82, 31 + r, 32 + r * .82)], outline=tuple(int(a + (b - a) * i / 8) for a, b in zip((206, 186, 255), (24, 12, 54))), width=int(1.1 * k), fill=(int(70 - i * 6), int(44 - i * 4), int(140 - i * 11)))
        for a, b, s in ((31, 32, 1.6), (25, 28, .8), (37, 35, .9), (33, 25, .7), (28, 38, .7)): d.ellipse([v * k for v in (a - s, b - s, a + s, b + s)], fill=(250, 244, 255))
        d.polygon(P((17, 17), (31, 7.4), (28, 13), (19, 20)), fill=(238, 230, 255))
    return keepsakes.paint(f)

def talisman():
    """A plate of jade with a map cut into it, on a cord."""
    def f(img, d, P, k):
        d.line(P((32, 13), (24, 4), (40, 4), (32, 13)), fill=(196, 60, 60), width=2 * k); d.polygon(P((32, 9), (47, 15), (50, 44), (32, 58), (14, 44), (17, 15)), fill=(60, 128, 112)); d.polygon(P((32, 11.4), (45, 16.6), (47.6, 43), (32, 55), (16.4, 43), (19, 16.6)), fill=(142, 212, 184)); d.polygon(P((32, 11.4), (19, 16.6), (16.4, 43), (22, 46), (24, 20)), fill=(190, 240, 214))
        d.ellipse([v * k for v in (20.5, 21, 43.5, 44)], fill=(38, 28, 74), outline=GOLD, width=int(1.4 * k)); L = lambda *p: d.line(P(*p), fill=(176, 150, 255), width=k); L((24, 38), (28, 30), (35, 33), (40, 26)); L((28, 30), (30, 24)); L((35, 33), (37, 40))
        for x, y, c in ((24, 38, (250, 214, 110)), (28, 30, (255, 255, 255)), (35, 33, (255, 255, 255)), (40, 26, (250, 130, 110)), (30, 24, (140, 230, 255)), (37, 40, (140, 230, 255))): d.ellipse([v * k for v in (x - 1.7, y - 1.7, x + 1.7, y + 1.7)], fill=c)
        d.line(P((32, 58), (32, 63)), fill=(196, 60, 60), width=2 * k)
    return keepsakes.paint(f)

RINGS = {"bronze": ((178, 112, 62), (92, 62, 176), 0), "silver": ((196, 206, 220), (84, 160, 226), 1), "jade": ((104, 190, 142), (240, 226, 150), 2), "star": ((62, 54, 104), (214, 186, 255), 3)}
def ring(kind):
    """Lies at a slant, with a stone on top. Better ones have a larger stone and more on the band."""
    c, gem, rank = RINGS[kind]
    def f(img, d, P, k):
        n = img.size[0]; Y, X = np.mgrid[0:n, 0:n] / k; cx, cy = 32, 40; e = np.hypot((X - cx) / 21, (Y - cy) / 17); band = (e < 1) & (np.hypot((X - cx) / 14.5, (Y - cy + 1.6) / 11) > 1); inner = band & (Y < cy) & (np.hypot((X - cx) / 18.4, (Y - cy + .6) / 14.4) < 1)
        light = np.clip(.75 - .5 * (X - cx) / 21 - .45 * (Y - cy) / 17 + .35 * np.sin(np.clip((e - .7) / .3, 0, 1) * math.pi), .35, 1.5); light = np.where(inner, light * .55, light); a = np.zeros((n, n, 4), "uint8"); a[..., :3] = np.clip(np.array(c) * light[..., None], 0, 255); a[..., 3] = band * 255; img.alpha_composite(Image.fromarray(a, "RGBA"))
        if rank > 0: [d.ellipse([v * k for v in (32 + 17.6 * math.cos(math.radians(t)) - 1.3, 40.4 + 13.8 * math.sin(math.radians(t)) - 1.3, 32 + 17.6 * math.cos(math.radians(t)) + 1.3, 40.4 + 13.8 * math.sin(math.radians(t)) + 1.3)], fill=(255, 232, 150) if rank > 1 else gem) for t in range(25, 160, 22 if rank < 3 else 13)]
        s = 8.4 + rank * 1.3; top = 19; d.ellipse([v * k for v in (32 - s - 2, top - s * .86 - 2, 32 + s + 2, top + s * .86 + 2)], fill=mul(c, .62)); d.ellipse([v * k for v in (32 - s - 1, top - s * .86 - 1.4, 32 + s + 1, top + s * .86 + 1)], fill=mul(c, 1.2))
        for i in range(6): r = s * (1 - i * .15); d.ellipse([v * k for v in (32 - r, top - r * .86, 32 + r, top + r * .86)], fill=tuple(int(a * (1 - i / 7) + b * i / 7) for a, b in zip(gem, (26, 16, 56))))
        d.ellipse([v * k for v in (32 - s * .6, top - s * .62, 32 - s * .1, top - s * .24)], fill=(255, 255, 255)); d.ellipse([v * k for v in (33.4, top + .6, 35.4, top + 2.6)], fill=(250, 244, 255))
        if rank == 3: [d.line(P((x - 3, y), (x + 3, y)), fill=(255, 250, 220), width=k) or d.line(P((x, y - 3), (x, y + 3)), fill=(255, 250, 220), width=k) for x, y in ((51, 13), (12, 26))]
    return keepsakes.paint(f)

def run():
    places(); marks(); grounds(); worlds()
    for name, img in {"spatial_stone": stone(), "spatial_talisman": talisman(), **{k + "_ring": ring(k) for k in RINGS}}.items():
        img.save(A + f"textures/item/{name}.png"); write_json(A + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + name}})
    item = lambda n: {"item": n if ":" in n else "minecraft:" + n}; R = lambda name, d: write_json(D + f"recipe/{name}.json", d)
    shaped = lambda name, rows, **key: R(name, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": rows, "key": {k: item(v) for k, v in key.items()}, "result": {"id": M + name, "count": 1}})
    shaped("spatial_stone", [" v ", "vmv", " v "], v=M + "void_shard", m=M + "middle_spirit_stone"); shaped("spatial_talisman", ["gsg", "jcj", "gjg"], s=M + "spatial_stone", g="gold_ingot", j="emerald", c="map"); shaped("bronze_ring", [" s ", "c c", " c "], s=M + "spatial_stone", c="copper_ingot")
    for a, b, metal in (("bronze", "silver", "iron_block"), ("silver", "jade", "emerald_block"), ("jade", "star", M + "star_iron")): R(b + "_ring", {"type": "minecraft:smithing_transform", "template": item(M + "spatial_stone"), "base": item(M + a + "_ring"), "addition": item(metal), "result": {"id": M + b + "_ring", "count": 1}})
