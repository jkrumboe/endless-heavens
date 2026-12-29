"""Panels, buttons, tabs and pictures for the screens. Drawn four times as large as they are shown. Run through gen_assets.py."""
import math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, write_json

K, SS = 4, 4                                           # sharpness of the file, and how much finer it is drawn
GOLD, DIM, INK, LACQUER = (214, 172, 88), (118, 92, 46), (18, 15, 22), (40, 30, 38)
P = A + "textures/gui/"

def mul(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3])
def mix(a, b, t): return tuple(int(p + (q - p) * t) for p, q in zip(a, b))

class Pic:
    def __init__(self, w, h): self.w, self.h, self.k = w, h, K * SS; self.img = Image.new("RGBA", (w * self.k, h * self.k)); self.d = ImageDraw.Draw(self.img)
    def s(self, *v): return [x * self.k for x in v]
    def rect(self, x1, y1, x2, y2, r, fill=None, line=None, w=.5): self.d.rounded_rectangle(self.s(x1, y1, x2, y2), r * self.k, fill=fill and (*fill, 255)[:4] if fill and len(fill) == 3 else fill, outline=line and (*line, 255), width=int(w * self.k))
    def grad(self, x1, y1, x2, y2, r, a, b, alpha=255):
        m = Image.new("L", self.img.size); ImageDraw.Draw(m).rounded_rectangle(self.s(x1, y1, x2, y2), r * self.k, fill=alpha); t = np.clip((np.arange(self.img.height) / self.k - y1) / (y2 - y1), 0, 1)[:, None, None]
        c = (np.array(a) * (1 - t) + np.array(b) * t).repeat(self.img.width, 1); g = Image.fromarray(np.dstack([c, np.asarray(m)[..., None]]).astype("uint8"), "RGBA"); self.img.alpha_composite(g); self.d = ImageDraw.Draw(self.img)
    def line(self, pts, c, w=.5): self.d.line([v * self.k for q in pts for v in q], fill=(*c, 255), width=max(1, int(w * self.k)), joint="curve")
    def dot(self, x, y, r, c): self.d.ellipse(self.s(x - r, y - r, x + r, y + r), fill=(*c, 255))
    def ring(self, x, y, r, c, w=.5): self.d.ellipse(self.s(x - r, y - r, x + r, y + r), outline=(*c, 255), width=int(w * self.k))
    def poly(self, pts, c): self.d.polygon([v * self.k for q in pts for v in q], fill=(*c, 255))
    def out(self): return self.img.resize((self.w * K, self.h * K), Image.LANCZOS)
    def sprite(self, name, border):
        os.makedirs(P + "sprites", exist_ok=True); self.out().save(P + f"sprites/{name}.png")
        write_json(P + f"sprites/{name}.png.mcmeta", {"gui": {"scaling": {"type": "nine_slice", "width": self.w, "height": self.h, "border": border}}})

def curl(p, x, y, sx, sy, c, w=.55):
    """A cloud curl that fills a corner; sx and sy say which one."""
    p.line([(x + sx * 11.5, y + sy * 1.7), (x + sx * 4, y + sy * 1.7), (x + sx * 1.7, y + sy * 4), (x + sx * 1.7, y + sy * 11.5)], c, w)
    for cx, cy, r, a0, flip in ((6.2, 5.2, 2.1, 180, 1), (5.2, 6.2, 2.1, 270, -1)):
        p.line([(x + sx * (cx + math.cos(math.radians(a0 + flip * t * 16)) * r * (1 - t / 34)), y + sy * (cy + math.sin(math.radians(a0 + flip * t * 16)) * r * (1 - t / 34))) for t in range(28)], c, w)
    p.dot(x + sx * 3.2, y + sy * 3.2, .8, c)

def panels():
    p = Pic(64, 64); p.rect(0, 0, 63.9, 63.9, 3, (8, 6, 10, 255)); p.grad(.7, .7, 63.3, 63.3, 2.6, mul(GOLD, 1.1), mul(GOLD, .62)); p.grad(1.7, 1.7, 62.3, 62.3, 2, (50, 34, 40), (20, 16, 24)); p.rect(3.4, 3.4, 60.6, 60.6, 1.4, None, DIM, .4)
    for x, y, sx, sy in ((2.4, 2.4, 1, 1), (61.6, 2.4, -1, 1), (2.4, 61.6, 1, -1), (61.6, 61.6, -1, -1)): p.poly([(x, y), (x + sx * 12, y), (x, y + sy * 12)], (44, 30, 36) if sy > 0 else (24, 18, 26)); curl(p, x - sx * .6, y - sy * .6, sx, sy, GOLD)
    p.sprite("panel", 15)
    def plain(name, w, h, border, r, a, b, edge, inner=None, alpha=255):
        q = Pic(w, h); q.rect(0, 0, w - .05, h - .05, r, edge); q.grad(.7, .7, w - .7, h - .7, max(0, r - .5), a, b, alpha)
        if inner: q.rect(1.5, 1.5, w - 1.5, h - 1.5, max(0, r - 1), None, inner, .35)
        q.sprite(name, border)
    plain("inset", 24, 24, 5, 1.6, (14, 11, 17), (22, 18, 26), (70, 56, 50))
    plain("card", 24, 24, 5, 2, (46, 37, 46), (32, 26, 36), (80, 66, 58)); plain("card_lit", 24, 24, 5, 2, (74, 58, 50), (48, 38, 42), GOLD); plain("card_selected", 24, 24, 5, 2, (106, 76, 36), (62, 44, 34), (246, 210, 128), GOLD); plain("card_off", 24, 24, 5, 2, (28, 24, 30), (22, 19, 26), (48, 42, 46))
    for name, a, b, e, i in (("button", (78, 40, 42), (46, 24, 32), GOLD, None), ("button_lit", (150, 62, 48), (94, 34, 38), (255, 222, 140), GOLD), ("button_off", (36, 31, 38), (28, 24, 32), (66, 58, 60), None), ("button_main", (178, 128, 44), (118, 72, 26), (255, 226, 150), (238, 196, 104)), ("button_main_lit", (214, 160, 62), (150, 94, 34), (255, 244, 206), (255, 226, 150))):
        plain(name, 40, 16, 5, 2.4, a, b, e, i)
    for name, a, b, e in (("tab", (40, 31, 39), (28, 22, 31), DIM), ("tab_lit", (66, 48, 46), (40, 30, 37), GOLD), ("tab_selected", (112, 44, 42), (50, 34, 40), (246, 210, 128))):
        q = Pic(40, 18); q.rect(0, 0, 39.95, 22, 3, e); q.grad(.7, .7, 39.3, 22, 2.5, a, b)
        if name == "tab_selected": q.line([(6, 2.4), (34, 2.4)], (246, 210, 128), .7)
        q.sprite(name, {"left": 6, "right": 6, "top": 5, "bottom": 2})
    q = Pic(60, 18); q.poly([(0, 9), (5, 1.5), (55, 1.5), (60, 9), (55, 16.5), (5, 16.5)], mul(GOLD, 1.0)); q.poly([(1.2, 9), (5.6, 2.4), (54.4, 2.4), (58.8, 9), (54.4, 15.6), (5.6, 15.6)], (122, 34, 36)); q.line([(4.5, 9), (7.5, 4), (52.5, 4), (55.5, 9), (52.5, 14), (7.5, 14), (4.5, 9)], (190, 130, 66), .4); q.sprite("plate", {"left": 10, "right": 10, "top": 6, "bottom": 6})
    plain("purse", 30, 16, 7, 7.9, (26, 21, 30), (40, 32, 40), GOLD)
    plain("choice", 40, 16, 5, 2, (44, 35, 44), (32, 26, 36), (72, 60, 56)); plain("choice_lit", 40, 16, 5, 2, (96, 58, 44), (58, 38, 40), (246, 210, 128)); plain("choice_off", 40, 16, 5, 2, (28, 24, 31), (24, 20, 28), (46, 40, 44))
    plain("bar", 16, 8, 3, 2, (12, 10, 15), (24, 20, 28), (92, 74, 50)); plain("hud", 24, 24, 6, 3, (22, 17, 25), (14, 11, 18), (128, 100, 52), None, 190)

def pictures():
    def save(p, name): p.out().save(P + name + ".png")
    p = Pic(16, 16); p.rect(3.4, 3, 12.6, 14.6, 2, (40, 92, 74)); p.grad(4, 3.6, 12, 14, 1.6, (150, 226, 186), (74, 156, 122)); p.ring(8, 2.4, 1.6, GOLD, .9); p.line([(8, 6), (8, 12)], (40, 92, 74), .8); p.line([(6, 7.4), (10, 7.4)], (40, 92, 74), .8); p.line([(5.8, 10), (10.2, 10)], (40, 92, 74), .8); save(p, "contribution")
    def icon(name, f): q = Pic(12, 12); f(q); save(q, "icon_" + name)
    icon("qi", lambda q: ([q.line([(6 + math.cos(t * .3 + o) * (5 - t * .19), 6 + math.sin(t * .3 + o) * (5 - t * .19)) for t in range(24)], (110, 214, 240), 1.3) for o in (0, 2.1, 4.2)], q.dot(6, 6, 1.4, (232, 252, 255))))
    icon("progress", lambda q: (q.poly([(6, .8), (10.6, 6), (8, 6), (8, 11), (4, 11), (4, 6), (1.4, 6)], (240, 196, 96)), q.line([(6, 3), (6, 10)], (255, 236, 180), .7)))
    icon("body", lambda q: (q.poly([(2, 4.4), (4.4, 2.4), (6, 3.4), (7.6, 2.4), (10, 4.4), (9.6, 7.6), (6, 11), (2.4, 7.6)], (206, 92, 66)), q.poly([(3, 4.8), (4.6, 3.6), (6, 4.6), (6, 9.4), (3.4, 7.2)], (238, 142, 106))))
    icon("insight", lambda q: (q.poly([(.6, 6), (3.4, 3), (8.6, 3), (11.4, 6), (8.6, 9), (3.4, 9)], (226, 214, 246)), q.dot(6, 6, 2.5, (140, 92, 210)), q.dot(6, 6, 1.1, (40, 22, 66)), q.dot(5.2, 5.2, .6, (255, 255, 255))))
    icon("deviation", lambda q: (q.poly([(6, .6), (9.6, 5.4), (9.4, 9), (6, 11.4), (2.6, 9), (2.4, 5.4)], (200, 40, 40)), q.poly([(6, 4.6), (7.8, 7.4), (6, 10.4), (4.2, 7.4)], (255, 170, 70))))
    icon("density", lambda q: ([q.dot(x, y, r, (236, 244, 250)) for x, y, r in ((4, 6.6, 2.4), (7.4, 5.4, 2.9), (9.6, 7.4, 1.8), (2.6, 7.6, 1.5))], q.line([(1.4, 9.4), (10.6, 9.4)], (170, 214, 232), 1)))
    # Someone who stands at rest, built like a player: 16 x 32 cells of 5.5 pixels on the map of the meridians
    w, h, c = 118, 190, 22; ox, oy = 15 * 4, 26; cells = {}
    parts = {"head": (4, 0, 8, 8), "body": (4, 8, 8, 12), "arm_r": (0, 8, 4, 12), "arm_l": (12, 8, 4, 12), "leg_r": (4, 20, 4, 12), "leg_l": (8, 20, 4, 12)}
    rnd = random.Random(12)
    for n, (px, py, pw, ph) in parts.items():
        for x in range(pw):
            for y in range(ph):
                rim = x in (0, pw - 1) or y in (0, ph - 1); v = (.4 if rim else .2) + .1 * (1 - y / ph) + rnd.uniform(-.035, .035)
                if n == "head": v += .16 if y < 2 or (y < 4 and x in (0, 7)) else 0; v -= .3 if y == 5 and x in (1, 2, 5, 6) else 0            # hair, closed eyes
                if n == "body": v += .16 if (y < 6 and x == 2 + y // 2) or (y < 4 and x == 5 - y // 2) else 0; v += .24 if y == 8 else 0         # collar and belt of a robe
                if n[:3] == "arm": v += .16 if y == 8 else 0                                                                                 # cuffs
                if n[:3] == "leg": v += .18 if y == 9 else 0                                                                                 # boots
                cells[px + x, py + y] = max(0, min(1, v))
    m = Image.new("L", (w * 4, h * 4)); fig = Image.new("RGBA", m.size); d, f = ImageDraw.Draw(m), ImageDraw.Draw(fig)
    for (x, y), v in cells.items():
        q = (ox + x * c, oy + y * c, ox + x * c + c - 1, oy + y * c + c - 1); d.rectangle(q, fill=255); f.rectangle(q, fill=(*mix((20, 28, 46), (104, 204, 232), v), 238))
    for px, py, pw, ph in parts.values(): f.rectangle((ox + px * c, oy + py * c, ox + (px + pw) * c - 1, oy + (py + ph) * c - 1), outline=(98, 186, 212, 255), width=4)
    glow = np.asarray(m.filter(ImageFilter.GaussianBlur(16)), float) / 255; light = np.zeros((h * 4, w * 4, 4)); light[..., :3] = (50, 150, 180); light[..., 3] = glow * 130
    out = Image.fromarray(light.astype("uint8"), "RGBA"); out.alpha_composite(fig); out.save(P + "body.png")

def ceremony():
    """The five runes of the testing stone, one pixel here is one pixel of the screen's own grid: nothing is shrunk or turned, so nothing blurs."""
    from crafts import RUNES
    n, m = 36, 17.5; medal, ring, glow = (Image.new("RGBA", (n, n)) for _ in range(3))
    for x in range(n):
        for y in range(n):
            r = math.hypot(x - m, y - m)
            if r < 17.6: medal.putpixel((x, y), (*mix((34, 27, 40), (13, 10, 18), r / 17.6), 240))
            if 15.6 <= r < 16.7: ring.putpixel((x, y), (255, 255, 255, 255))
            elif 13.6 <= r < 14.4: ring.putpixel((x, y), (255, 255, 255, 80))
            glow.putpixel((x, y), (255, 255, 255, int(190 * max(0, 1 - r / 17.5) ** .8)))
    medal.save(P + "rune_medal.png"); ring.save(P + "rune_ring.png"); glow.save(P + "rune_glow.png")
    for i, rows in enumerate(RUNES):
        img = Image.new("RGBA", (n, n))
        for y, row in enumerate(rows):
            for x, q in enumerate(row):
                if q == "#": img.paste((255, 255, 255, 255), (9 + x * 3, 9 + y * 3, 12 + x * 3, 12 + y * 3))
        img.save(P + f"rune_{i}.png")

def run(): panels(); pictures(); ceremony()

if __name__ == "__main__":
    import sys; run(); out = Image.new("RGBA", (1100, 860), (92, 98, 112, 255)); x = y = 6; tall = 0
    for f in [P + "body.png"] + [P + n + ".png" for n in ("contribution", "icon_qi", "icon_progress", "icon_body", "icon_insight", "icon_deviation", "icon_density")] + [P + "sprites/" + f for f in sorted(os.listdir(P + "sprites")) if f.endswith(".png")]:
        i = Image.open(f).convert("RGBA")
        if x + i.width > 1090: x = 490; y += tall + 6; tall = 0
        out.alpha_composite(i, (x, y)); x += i.width + 8; tall = max(tall, i.height if i.height < 500 else 0)
    out.save(sys.argv[1])
