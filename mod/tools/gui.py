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
    # Someone who stands at rest, in ink and light, 110 x 187 like the map of the meridians
    w, h, k = 118, 190, 8; m = Image.new("L", (w * k, h * k)); d = ImageDraw.Draw(m); at = lambda x, y: ((x * 1.1 + 4) * k, (y * 1.1 + 1) * k)
    def limb(pts):
        for (x1, y1, r1), (x2, y2, r2) in zip(pts, pts[1:]):
            for i in range(41): t = i / 40; x, y = at(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t); r = (r1 + (r2 - r1) * t) * 1.1 * k; d.ellipse((x - r, y - r, x + r, y + r), fill=255)
    limb([(50, 9, 6), (50, 15, 8.6), (50, 19, 7), (50, 23, 4)]); limb([(50, 1, 2.8), (50, 3, 3)]); limb([(50, 24, 4), (50, 34, 4.6)])                                 # head, topknot, neck
    limb([(50, 38, 8), (50, 50, 15), (50, 64, 13), (50, 80, 11.5), (50, 96, 14)]); [limb([(50, 38, 6), (50 + s * 17, 42, 6.4), (50 + s * 23, 56, 4.8), (50 + s * 28, 70, 4), (50 + s * 33, 84, 3.2), (50 + s * 35, 91, 3)]) for s in (-1, 1)]
    [limb([(50 + s * 7, 96, 9), (50 + s * 11, 116, 7.4), (50 + s * 13, 136, 5.6), (50 + s * 14, 160, 3.8), (50 + s * 17, 166, 3.6)]) for s in (-1, 1)]
    a = np.asarray(m, float) / 255; soft = np.asarray(m.filter(ImageFilter.GaussianBlur(26)), float) / 255; deep = np.asarray(m.filter(ImageFilter.GaussianBlur(50)), float) / 255
    edge = np.clip(a - soft, 0, 1); rgb = np.stack([28 + 46 * edge * 2 + 10 * deep, 34 + 120 * edge * 2 + 16 * deep, 52 + 130 * edge * 2 + 22 * deep], -1); out = np.clip(a * 1.0, 0, 1); glow = np.clip(soft * .5, 0, 1) * (1 - a)
    al = np.clip(out * 235 + glow * 200, 0, 255); col = rgb * a[..., None] + np.array([50, 150, 180]) * (1 - a[..., None]); Image.fromarray(np.dstack([np.clip(col, 0, 255), al]).astype("uint8"), "RGBA").resize((w * 4, h * 4), Image.LANCZOS).save(P + "body.png")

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
