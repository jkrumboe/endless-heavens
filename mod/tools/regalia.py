"""What people wear to show their rank: tokens on the belt, capes, pauldrons, crowns. Drawn on one sheet per sect for the model in RankLayer."""
import math, random
from PIL import Image, ImageDraw
from common import A
from weapons import mul, mix
import clans, emblems
K, W, H = 4, 128, 128       # pixels for one unit of the model, size of the sheet in units
# cloth, second cloth, metal, jewel
LOOKS = {"azure_cloud": ((44, 98, 172), (232, 240, 250), (222, 182, 90), (120, 214, 250)), "thousand_shadows": ((46, 34, 74), (112, 82, 170), (186, 178, 206), (196, 110, 255)),
         "crimson_moon": ((96, 14, 26), (28, 18, 24), (206, 60, 62), (255, 80, 70)), "iron_mountain": ((62, 68, 82), (152, 104, 56), (214, 158, 82), (255, 160, 60)),
         "hundred_herbs": ((66, 124, 72), (238, 240, 216), (212, 176, 92), (240, 130, 170)), "nine_heavens": ((248, 240, 220), (222, 176, 76), (240, 200, 92), (255, 232, 140)),
         "city": ((168, 34, 34), (238, 190, 78), (240, 196, 84), (110, 220, 170)), "own": ((88, 96, 120), (230, 230, 234), (214, 176, 90), (120, 220, 200))}

LOOKS.update(clans.LOOKS)

def sheet(sign):
    cloth, second, metal, jewel = LOOKS[sign]; img = Image.new("RGBA", (W * K, H * K)); px, r = img.load(), random.Random(3)
    def box(u, v, w, h, d, paint):
        for f, fx, fy, fw, fh in (("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d), ("right", u, v + d, d, h), ("front", u + d, v + d, w, h), ("left", u + d + w, v + d, d, h), ("back", u + 2 * d + w, v + d, w, h)):
            for x in range(fw * K):
                for y in range(fh * K):
                    c = paint(f, (x + .5) / K, (y + .5) / K, fw, fh)
                    if c: px[fx * K + x, fy * K + y] = tuple(max(0, min(255, int(q * r.uniform(.97, 1.03)))) for q in c) + (255,)
    def gold(f, x, y, w, h, k=1.0): e = min(x, w - x, y, h - y); return mul(metal, (1.2 if e < .3 else .82 if e < .6 else 1.0 + .12 * math.sin(x * 3) * math.cos(y * 3)) * k)
    def cape(f, x, y, w, h):
        """Heavy silk with a broad hem; the sign of the sect is put on afterwards."""
        fold = .9 + .14 * math.sin(x * 1.9 + math.sin(y * .22) * 1.2) * min(1, y / 6)
        if f in ("front", "back"):
            e = min(x, w - x, h - y)
            if e < .35 or 1.35 < e < 1.65: return metal
            if e < 1.35: return mul(second, .95 + .12 * (int((x + y) * 2) % 2))
            return mul(cloth, fold * (1.0 if f == "back" else .7))
        return metal
    def pauldron(f, x, y, w, h):
        if f in ("top", "bottom"): return gold(f, x, y, w, h) if min(x, w - x, y, h - y) < .7 else mul(cloth, .9 + .25 * (math.hypot(x - w / 2, y - h / 2) % 1.2 < .3))
        return metal if y < .5 or y > h - .6 else mul(cloth, 1.1) if int(x * 1.5) % 2 else mul(second, .9)
    def plain(f, x, y, w, h): return gold(f, x, y, w, h)
    def crown(f, x, y, w, h):
        if f in ("front", "back") and math.hypot(x - w / 2, y - h * .5) < .8: return mul(jewel, 1.15 if x + y < (w + h) / 2 else .85)
        return gold(f, x, y, w, h) if f in ("top", "bottom") or y < .8 or y > h - .8 or int(x * 2) % 3 == 0 else mul(cloth, 1.05)
    def board(f, x, y, w, h): return (gold(f, x, y, w, h) if min(x, w - x, y, h - y) < .8 else (34, 26, 32)) if f in ("top", "bottom") else metal
    def beads(f, x, y, w, h):
        if f not in ("front", "back"): return None
        cx = (x % 1.25) - .62; cy = (y % .9) - .45; return mix(jewel, (255, 255, 255), .4 if cx + cy < 0 else 0) if cx * cx + cy * cy < .15 else mul(metal, .8) if abs(cx) < .1 else None
    def stole(f, x, y, w, h): return metal if min(x, w - x, h - y) < .3 else mul(second, .92 + .12 * (int(y * 1.4) % 2))
    box(0, 0, 14, 23, 1, cape); box(32, 0, 10, 20, 1, cape)
    box(0, 30, 6, 3, 6, pauldron); box(26, 30, 7, 3, 8, pauldron); box(58, 30, 5, 2, 6, plain)
    box(0, 44, 4, 3, 4, crown); box(18, 44, 10, 1, 1, plain); box(0, 54, 6, 2, 6, plain); box(26, 54, 4, 6, 4, crown); box(44, 54, 2, 4, 1, plain); box(52, 54, 1, 3, 1, lambda *a: jewel)
    box(0, 68, 10, 1, 15, board); box(0, 88, 10, 5, 0, beads); box(24, 88, 6, 3, 6, crown); box(56, 44, 2, 15, 1, stole)
    for i, c in enumerate(((168, 104, 62), (206, 214, 226), (238, 192, 82), (110, 226, 180))):         # tokens for disciples: bronze, silver, gold, jade
        def token(f, x, y, w, h):
            e = min(x, w - x, y, h - y); q = abs(math.hypot(x - w / 2, y - h / 2) - .95) < .3
            return mul(c, 1.2 if e < .35 else .7 if q else 1) if f in ("front", "back") else mul(c, .8)
        box(56 + i * 10, 64, 3, 4, 1, token)
    box(100, 64, 1, 3, 1, lambda f, x, y, w, h: mul(second if int(y * 2) % 2 else metal, 1))
    if sign != "own":
        e = emblems.draw(sign, 128, frame=True)
        for u, v, w, h, size, top in ((0, 0, 14, 23, 10, 3.5), (32, 0, 10, 20, 6, 4)):                       # the back of a cape
            s = e.resize((int(size * K),) * 2, Image.LANCZOS); img.alpha_composite(s, (int((u + 2 + w + (w - size) / 2) * K), int((v + 1 + top) * K)))
        img.alpha_composite(e.resize((32, 32), Image.LANCZOS), (0, 100 * K))                                  # the badge on the back of a disciple
        e.save(A + f"textures/entity/regalia/halo_{sign}.png")
    img.save(A + f"textures/entity/regalia/{sign}.png")

def run():
    import os
    os.makedirs(A + "textures/entity/regalia", exist_ok=True)
    for s in LOOKS: sheet(s)
