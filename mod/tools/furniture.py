"""Furniture, treasures and big signs: textures, models and names (block/FurnitureBlocks.java). Run through gen_assets.py, after deco."""
import math, random
import numpy as np
from PIL import Image, ImageDraw
from common import A, D, write_json
from deco import tex, mul, mix, el, box, model, states, item, named, turned, drops, B, M, AXE, PICK, GOLD, RED
import emblems, weapons

# seat, cloth, wood, metal: one set for each house. The colour of a throne says who sits on it.
WOODS = {"red": (124, 40, 32), "dark": (74, 46, 38), "pale": (176, 122, 76), "black": (44, 36, 42)}
CLOTH = {"red": (176, 34, 38), "azure": (56, 118, 188), "jade": (62, 142, 96), "violet": (112, 74, 164), "gold": (220, 168, 62), "black": (52, 42, 54)}
CLOTH_NAMES = {"red": ("Red", "Rotes"), "azure": ("Azure", "Azurblaues"), "jade": ("Jade", "Jadegrünes"), "violet": ("Violet", "Violettes"), "gold": ("Golden", "Goldenes"), "black": ("Black", "Schwarzes")}
THRONES = {"dragon": ("red", GOLD, (190, 40, 36), "city", "Dragon Throne", "Drachenthron"), "cloud": ("pale", (214, 226, 240), (56, 118, 188), "azure_cloud", "Cloud Throne", "Wolkenthron"), "shadow": ("black", (150, 128, 196), (74, 48, 124), "thousand_shadows", "Shadow Throne", "Schattenthron"),
           "moon": ("black", (190, 36, 44), (92, 14, 26), "crimson_moon", "Moon Throne", "Mondthron"), "mountain": ("dark", (206, 150, 74), (98, 104, 118), "iron_mountain", "Mountain Throne", "Bergthron"), "lotus": ("pale", (226, 190, 96), (76, 150, 90), "hundred_herbs", "Lotus Throne", "Lotosthron"),
           "sun": ("pale", (246, 204, 96), (246, 240, 224), "nine_heavens", "Sun Throne", "Sonnenthron")}
SIZE = 32

def big(name, f, noise=.035, size=SIZE): tex(name, f, noise, size)

def textures():
    for n, c in WOODS.items():
        big(f"wood_{n}", lambda x, y: mul(c, .88 + .1 * math.sin(y * .9 + 1.6 * math.sin(x * .22)) + (.1 if y % 16 == 0 else 0)))
        def carved(x, y):
            u, v = x % 16, y % 16
            if u in (0, 15) or v in (0, 15): return mul(c, 1.25)
            r, a = math.hypot(u - 7.5, v - 7.5), math.atan2(v - 7.5, u - 7.5); return mul(c, .62 if abs(r - (4 + 1.6 * math.cos(4 * a))) < .8 or r < 1.2 else 1.0)
        big(f"carved_{n}", carved)
    for n, c in CLOTH.items():
        def silk(x, y):
            u, v = x % 16 - 7.5, y % 16 - 7.5; r, a = math.hypot(u, v), math.atan2(v, u)
            return mix(c, GOLD if n != "gold" else (150, 60, 34), .75) if abs(r - (3.4 + 1.2 * math.cos(5 * a))) < .6 or r < 1 else mul(c, 1.06 if (x + y) % 4 < 2 else .95)
        big(f"silk_{n}", silk, .02)
        def rug(x, y):                         # 96 x 96, three blocks wide
            d = min(x, y, 95 - x, 95 - y); gold = GOLD if n != "gold" else (150, 50, 40); dark = mul(c, .6)
            if d < 2: return dark
            if d < 4: return gold
            if d < 12: t = (x + y) if min(x, 95 - x) != min(y, 95 - y) else 0; u, v = (x if min(y, 95 - y) < min(x, 95 - x) else y) % 12, d - 4; return gold if v in (1, 6) and 2 < u < 10 or u in (3, 9) and 1 <= v <= 6 or v == 3 and 5 <= u <= 7 else dark
            if d < 14: return gold
            p, q = x - 47.5, y - 47.5; r, a = math.hypot(p, q), math.atan2(q, p)
            if abs(r - 24) < 1.2 or abs(r - 21) < .6: return gold
            if r < 20: return gold if abs(r - (11 + 5 * math.cos(8 * a))) < 1 or r < 3 or abs(r - 7) < .7 else mul(c, 1.12)
            k = math.hypot(abs(p) - 27, abs(q) - 27); aa = math.atan2(abs(q) - 27, abs(p) - 27); return gold if abs(k - (4 + 1.6 * math.cos(4 * aa))) < .8 else c if (x // 3 + y // 3) % 2 else mul(c, .93)
        big(f"rug_{n}", rug, .02, 96)
    big("paper", lambda x, y: (238, 228, 202), .02); big("ink_wash", landscape(32, 32), .015); big("silver", lambda x, y: mul((206, 214, 228), 1.12 if (x + y) % 9 == 0 else .95)); big("jade", lambda x, y: mul((106, 190, 150), .92 + .12 * math.sin(x * .5 + 2 * math.sin(y * .3))))
    def porcelain(x, y):                       # white glaze with a fine blue flower and tendrils
        u, v = x - 31.5, y - 31.5; r, a = math.hypot(u, v), math.atan2(v, u); c = mul((240, 244, 250), 1.02 - .10 * abs(u) / 32); ink = 0
        for q, w in ((abs(r - (11 + 4.5 * math.cos(5 * a))), 1.3), (abs(r - (5 + 1.5 * math.cos(5 * a + math.pi))), 1), (r - 2, 1), (abs(v - 24 - 2.5 * math.sin(x * .39)), 1), (abs(v + 24 - 2.5 * math.sin(x * .39 + 2)), 1), (min(y, 63 - y) - 1.5, 1)): ink = max(ink, min(1, max(0, w - q + .5)))
        return mix(c, (48, 88, 172), ink * .85)
    big("porcelain", porcelain, .006, 64); big("iron_black", lambda x, y: mul((74, 76, 88), 1.2 if y % 8 == 0 else .95)); big("steel", lambda x, y: mul((196, 206, 220), .85 + .3 * ((x + y) % 11 == 0)))
    big("ember", lambda x, y: mix((220, 70, 20), (255, 220, 110), max(0, math.sin(x * .9) * math.cos(y * .7 + x * .2)))); big("flame", lambda x, y: mix((255, 246, 200), (255, 150, 50), y / 31), .01)
    big("leaf", lambda x, y: mul((66, 122, 64), .72 + .5 * max(0, math.sin(x * 1.1 + 2 * math.sin(y * .7)) * math.sin(y * 1.3 + 1.7 * math.sin(x * .6)))), .05); big("blossom", lambda x, y: mul((240, 170, 190), .9 + .15 * ((x * 3 + y * 5) % 5 < 2))); big("bark", lambda x, y: mul((92, 68, 54), .8 + .3 * ((x + y // 3) % 5 < 2))); big("stone_gray", lambda x, y: mul((140, 140, 140), .92 + .1 * ((x * 7 + y * 11) % 13 < 3)))
    big("spirit_crystal", lambda x, y: mix((70, 190, 200), (220, 255, 250), max(0, math.sin((x + y) * .4)) * .6), .02)
    rr = random.Random(3); covers = [(142, 44, 40), (44, 78, 120), (70, 110, 70), (180, 140, 70), (96, 66, 120), (60, 50, 50)]
    def shelf(draw, back=(46, 30, 28), frame="dark"):
        img = Image.new("RGB", (64, 64), back); d = ImageDraw.Draw(img); w = WOODS[frame]
        for y in (0, 20, 41): draw(d, y + 3, 17)
        for y in (0, 20, 41, 61): d.rectangle((0, y, 63, y + 2), fill=tuple(int(v * 1.1) for v in w)); d.line((0, y + 2, 63, y + 2), fill=tuple(int(v * .6) for v in w))
        d.rectangle((0, 0, 2, 63), fill=w); d.rectangle((61, 0, 63, 63), fill=w); return img
    def save(img, name): img.convert("RGBA").save(A + f"textures/block/{name}.png")
    def scrolls(d, y, h):
        x = 4
        while x < 58:
            c = rr.choice(covers); k = rr.random()
            if k < .55:                      # rolled scrolls, seen from the end
                for i, (px, py) in enumerate(((x, y + h - 7), (x + 7, y + h - 7), (x + 3, y + h - 13))): d.ellipse((px, py, px + 6, py + 6), fill=(226, 212, 178), outline=tuple(int(v * .6) for v in c)); d.point((px + 3, py + 3), fill=c); d.point((px + 3, py + 4), fill=c)
                x += 16
            else:                            # bound books
                for i in range(rr.randint(3, 5)): c = rr.choice(covers); t = y + rr.randint(1, 5); d.rectangle((x, t, x + 3, y + h - 1), fill=c); d.line((x, t + 3, x + 3, t + 3), fill=(230, 200, 120)); d.line((x + 3, t, x + 3, y + h - 1), fill=tuple(int(v * .6) for v in c)); x += 4
                x += 2
    save(shelf(scrolls), "scroll_shelf")
    def curios(d, y, h):
        for i in range(3):
            x = 6 + i * 19; k = rr.randint(0, 5); g = y + h - 1
            if k == 0: d.ellipse((x, g - 9, x + 10, g), fill=(236, 240, 246), outline=(44, 84, 168)); d.rectangle((x + 3, g - 13, x + 7, g - 8), fill=(236, 240, 246)); d.line((x + 1, g - 5, x + 9, g - 5), fill=(44, 84, 168))
            elif k == 1: d.ellipse((x, g - 11, x + 11, g), fill=(110, 200, 160), outline=(50, 120, 90)); d.ellipse((x + 4, g - 7, x + 7, g - 4), fill=(46, 30, 28))
            elif k == 2: d.polygon(((x, g), (x + 5, g - 13), (x + 10, g)), fill=(120, 220, 230)); d.polygon(((x + 5, g - 13), (x + 10, g), (x + 6, g)), fill=(60, 150, 180))
            elif k == 3: d.rectangle((x, g - 6, x + 11, g), fill=(222, 176, 80)); d.rectangle((x + 2, g - 10, x + 9, g - 6), fill=(240, 204, 110)); d.line((x, g - 3, x + 11, g - 3), fill=(150, 100, 40))
            elif k == 4: d.ellipse((x + 1, g - 10, x + 11, g), fill=(230, 60, 60)); d.ellipse((x + 3, g - 8, x + 6, g - 5), fill=(255, 190, 180)); d.rectangle((x, g - 1, x + 12, g), fill=(222, 176, 80))
            else: d.rectangle((x + 1, g - 12, x + 10, g), fill=(120, 44, 46), outline=(222, 176, 80)); d.rectangle((x + 4, g - 8, x + 7, g - 5), fill=(222, 176, 80))
    save(shelf(curios, (60, 40, 36), "red"), "curio_shelf")
    img = Image.new("RGB", (64, 64), WOODS["pale"]); d = ImageDraw.Draw(img)
    for x in range(4):
        for y in range(5): a, b = x * 16, 1 + y * 12.6; d.rectangle((a + 1, b, a + 14, b + 10), fill=tuple(int(v * .86) for v in WOODS["pale"]), outline=tuple(int(v * .55) for v in WOODS["pale"])); d.rectangle((a + 4, b + 1.5, a + 11, b + 4), fill=(240, 230, 204)); d.line((a + 5, b + 3, a + 9, b + 3), fill=(60, 50, 50)); d.ellipse((a + 6, b + 6, a + 9, b + 9), fill=(222, 176, 80))
    save(img, "herb_cabinet")
    img = Image.new("RGB", (64, 64), WOODS["dark"]); d = ImageDraw.Draw(img)        # go board, seen from above
    d.rectangle((4, 4, 59, 59), fill=(222, 178, 108))
    for i in range(10): d.line((8 + i * 5.3, 8, 8 + i * 5.3, 56), fill=(90, 60, 40)); d.line((8, 8 + i * 5.3, 56, 8 + i * 5.3), fill=(90, 60, 40))
    for i in range(26): x, y = 8 + rr.randint(0, 9) * 5.3, 8 + rr.randint(0, 9) * 5.3; c = (246, 246, 240) if i % 2 else (30, 28, 34); d.ellipse((x - 2.4, y - 2.4, x + 2.4, y + 2.4), fill=c, outline=(20, 20, 24) if not i % 2 else (170, 170, 160))
    save(img, "go_board")
    for i, (w, h) in enumerate(((32, 64), (32, 64), (32, 64))):       # hanging scrolls: a landscape, bamboo, one large character
        img = Image.new("RGBA", (w, h), (166, 54, 48, 255)); d = ImageDraw.Draw(img); f = landscape(26, 48)
        for x in range(26):
            for y in range(48): img.putpixel((x + 3, y + 8), tuple(int(v) for v in (f(x, y) if i == 0 else (240, 232, 208))) + (255,))
        if i == 1:
            for x, t in ((9, 0), (15, 3), (21, 1)):
                d.line((x, 12 + t, x + 1, 54), fill=(60, 96, 70), width=2); [d.line((x, y, x + 2, y), fill=(220, 226, 200)) for y in range(18 + t, 54, 8)]
                for y in (16, 25, 33): d.polygon(((x + 1, y + t), (x + 7, y + 4 + t), (x + 3, y + 1 + t)), fill=(50, 84, 60)); d.polygon(((x, y + 3 + t), (x - 5, y + 8 + t), (x - 1, y + 5 + t)), fill=(70, 110, 76))
        if i == 2:
            for a, b in (((9, 20), (23, 20)), ((16, 13), (16, 42)), ((9, 28), (23, 28)), ((16, 30), (8, 44)), ((16, 30), (24, 44)), ((11, 36), (21, 36))): d.line((*a, *b), fill=(26, 22, 28), width=3)
            d.rectangle((20, 47, 25, 52), fill=(196, 40, 36))
        d.rectangle((0, 0, 31, 2), fill=(60, 40, 34)); d.rectangle((0, 61, 31, 63), fill=(60, 40, 34)); [d.rectangle((x, y, x + 1, y + 3), fill=(222, 176, 80)) for x in (0, 30) for y in (0, 60)]
        img.save(A + f"textures/block/hanging_scroll_{i}.png")
    img = Image.new("RGBA", (96, 64)); f = landscape(90, 54); d = ImageDraw.Draw(img)                       # folding screen: three panels
    for x in range(96):
        for y in range(64): e = x % 32 in (0, 1, 30, 31) or y < 3 or y > 56; c = (92, 34, 30) if e else f(x * 90 // 96, y - 3); img.putpixel((x, y), tuple(int(v) for v in c) + ((0,) if y > 60 and 3 < x % 32 < 28 else (255,)))
    for p in range(3): d.rectangle((p * 32 + 2, 3, p * 32 + 29, 3), fill=(222, 176, 80)); d.rectangle((p * 32 + 2, 56, p * 32 + 29, 56), fill=(222, 176, 80)); d.rectangle((p * 32 + 2, 3, p * 32 + 2, 56), fill=(222, 176, 80)); d.rectangle((p * 32 + 29, 3, p * 32 + 29, 56), fill=(222, 176, 80))
    d.ellipse((62, 9, 74, 21), fill=(214, 60, 44)); img.save(A + "textures/block/folding_screen.png")

def landscape(w, h):
    """Mountains, mist and a small sun in ink."""
    paper, ink = (240, 232, 208), (60, 84, 96)
    def f(x, y):
        u, v = x / w, y / h; best = paper
        for k, (base, amp, shade, fr) in enumerate(((.46, .3, .3, 5), (.62, .22, .5, 8), (.8, .14, .75, 11))):
            top = base - amp * abs(math.sin(u * fr + k * 1.7)) ** 1.6 * (1 if k else 1.1)
            if v > top: best = mix(ink, paper, 1 - shade * max(.15, 1 - (v - top) * 3.2))
        return best
    return f

SEAT_NAMES, ORNAMENTS = [], []

def put(name, en, de, elements, t, tool=AXE, render=None, icon=True, **kw):
    """A block that looks north, with everything around it."""
    model(name, {"particle": next(iter(t.values())), **t}, elements, parent="minecraft:block/block", render=render, **kw)
    turned(name); named(name, en, de, tool)
    if icon: tall = max(max(e["to"][1] for e in elements), max(e["to"][0] for e in elements) - min(e["from"][0] for e in elements), 16); s = .625 * 16 / tall; low = min(e["from"][1] for e in elements); up = (16 - tall) / 2 * .625 * 16 / tall if low >= 0 else 0
    write_json(A + f"models/item/{name}.json", {"parent": B + name, "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, round((8 - (tall + min(0, low)) / 2) * s, 2), 0], "scale": [round(s, 3)] * 3}}} if icon else {"parent": B + name})

def seats():
    w = {"w": "wood_red", "c": "carved_red", "g": "gilding", "s": "silk_red"}
    for n, c in (("red", "red"), ("azure", "azure"), ("jade", "jade"), ("violet", "violet"), ("gold", "gold"), ("black", "black")):
        en, de = CLOTH_NAMES[n]
        put(n + "_cushion", f"{en} Meditation Cushion", f"{de} Sitzkissen", [box((2, 0, 2), (14, 3, 14), "#s"), box((1, .6, 3), (15, 2.6, 13), "#s"), box((3, .6, 1), (13, 2.6, 15), "#s"), box((7, 3, 7), (9, 3.4, 9), "#g")], {"s": "silk_" + n, "g": "gilding"})
        rug = [el((-16, 0, -16), (32, .6, 32), {"up": {"texture": "#r", "uv": [0, 0, 16, 16]}, "down": {"texture": "#r", "uv": [0, 0, 16, 16]}, **{f: {"texture": "#r", "uv": [0, 0, 16, .3]} for f in ("north", "south", "east", "west")}})]
        put(n + "_rug", f"Large {en} Rug", {"Rotes": "Großer roter Teppich", "Azurblaues": "Großer azurblauer Teppich", "Jadegrünes": "Großer jadegrüner Teppich", "Violettes": "Großer violetter Teppich", "Goldenes": "Großer goldener Teppich", "Schwarzes": "Großer schwarzer Teppich"}[de], rug, {"r": "rug_" + n}, ao=False)
    put("drum_stool", "Drum Stool", "Trommelhocker", [box((4, 0, 4), (12, 1.5, 12), "#w"), box((3, 1.5, 3), (13, 7.5, 13), "#c"), box((2.4, 3, 4.5), (13.6, 6, 11.5), "#c"), box((4.5, 3, 2.4), (11.5, 6, 13.6), "#c"), box((4, 7.5, 4), (12, 9, 12), "#w"), box((5, 9, 5), (11, 9.6, 11), "#s")], w)
    put("long_bench", "Long Bench", "Lange Bank", [box((-4, 7, 5), (20, 9, 11), "#w"), *[box((x, 0, z), (x + 1.6, 7, z + 1.6), "#w") for x in (-2, 16.4) for z in (5.2, 9.2)], *[box((x, 3, 6.8), (x + 1.6, 4.2, 9.2), "#w") for x in (-2, 16.4)]], {"w": "wood_dark"})
    legs = lambda a, b, t="#w": [box((x, 0, z), (x + 1.8, 7, z + 1.8), t) for x in (a, 14.2 if a == 0 else 16 - a - 1.8) for z in (b, 14.2 - (0 if b < 2 else b - 1.8))]
    for n, wood, cloth, en, de in (("scholar", "dark", "azure", "Scholar's Chair", "Gelehrtenstuhl"), ("official", "red", "red", "Official's Chair", "Amtsstuhl")):
        put(n + "_chair", en, de, legs(1.4, 1.8) + [box((1, 7, 1.4), (15, 8.6, 14.8), "#w"), box((2.4, 8.6, 2.4), (13.6, 9.6, 13), "#s"), box((1.4, 2, 2), (2.6, 3, 14), "#w"), box((13.4, 2, 2), (14.6, 3, 14), "#w"), box((1.6, 2, 2), (14.4, 3, 3), "#w"),
            box((1.6, 8.6, 13), (3.2, 24, 14.6), "#w"), box((12.8, 8.6, 13), (14.4, 24, 14.6), "#w"), box((5.4, 8.6, 13.4), (10.6, 23, 14.4), "#c"), box((-.6, 23, 12.9), (16.6, 25.2, 14.8), "#w"), box((-1, 23.4, 12.7), (.4, 25.6, 15), "#g"), box((15.6, 23.4, 12.7), (17, 25.6, 15), "#g"),
            box((1.2, 14, 3), (2.8, 15.4, 14), "#w"), box((13.2, 14, 3), (14.8, 15.4, 14), "#w"), box((1.4, 8.6, 3), (2.6, 14, 4.2), "#w"), box((13.4, 8.6, 3), (14.6, 14, 4.2), "#w")], {"w": "wood_" + wood, "c": "carved_" + wood, "s": "silk_" + cloth, "g": "gilding"})
    for n, (wood, metal, cloth, sign, en, de) in THRONES.items():
        big(f"throne_metal_{n}", lambda x, y: mul(metal, 1.14 if (x // 2 + y // 2) % 5 == 0 else .94)); k = f"throne_silk_{n}"
        big(k, lambda x, y: mix(cloth, metal, .7) if abs(math.hypot(x % 16 - 7.5, y % 16 - 7.5) - (3.6 + 1.3 * math.cos(6 * math.atan2(y % 16 - 7.5, x % 16 - 7.5)))) < .7 else mul(cloth, 1.05 if (x + y) % 4 < 2 else .95), .02)
        emblems.draw(sign, 64).save(A + f"textures/block/sign_{sign}.png")
        e = [box((-7, 0, -2), (23, 2.5, 16), "#c"), box((-6, 2.5, -1), (22, 4, 16), "#g"), box((-5, 4, 0), (21, 8, 16), "#c"), box((-4, 8, .5), (20, 10, 13), "#s"),                                    # base and cushion
             box((-6, 4, 0), (-3, 17, 15), "#c"), box((19, 4, 0), (22, 17, 15), "#c"), box((-6.6, 17, -2), (-2.4, 19.5, 15), "#g"), box((18.4, 17, -2), (22.6, 19.5, 15), "#g"), box((-7, 16, -4), (-2, 21, 0), "#g"), box((18, 16, -4), (23, 21, 0), "#g"), box((-6, 21, -3), (-3, 23, -1), "#g"), box((19, 21, -3), (22, 23, -1), "#g"),
             box((-5, 8, 13), (21, 29, 15.6), "#c"), box((-3, 10, 12.4), (19, 27, 13), "#s"), box((-7, 6, 12.6), (-4, 30, 16), "#g"), box((20, 6, 12.6), (23, 30, 16), "#g"), box((-6, 29, 12.8), (22, 31.6, 16), "#g"), box((-8, 28, 12.4), (-3, 32, 16), "#g"), box((19, 28, 12.4), (24, 32, 16), "#g"),
             el((1, 13, 12.1), (15, 27, 12.35), {"north": {"texture": "#e", "uv": [0, 0, 16, 16]}})]
        put(n + "_throne", en, de, e, {"c": "carved_" + wood, "g": f"throne_metal_{n}", "s": k, "e": "sign_" + sign}, render="cutout")

def tables():
    w = {"w": "wood_dark", "c": "carved_dark", "g": "gilding", "p": "paper", "b": "porcelain", "s": "silk_red", "j": "jade", "o": "go_board", "k": "iron_black"}; r = dict(w, w="wood_red", c="carved_red")
    low = [box((0, 6, 0), (16, 8, 16), "#w"), box((1, 4, 1), (15, 6, 15), "#c"), *[box((x, 0, z), (x + 2.4, 4, z + 2.4), "#w") for x in (.6, 13) for z in (.6, 13)]]
    cup = lambda x, y, z: [box((x, y, z), (x + 1.6, y + 1.3, z + 1.6), "#b")]
    put("low_table", "Low Table", "Niedriger Tisch", low, w)
    put("tea_table", "Tea Table", "Teetisch", low + [box((3, 8, 4), (13, 8.6, 12), "#c"), box((6, 8.6, 6), (10, 12, 10), "#b"), box((7, 12, 7), (9, 13, 9), "#b"), box((10, 9.6, 7.5), (12, 10.6, 8.5), "#b"), box((4.6, 9.4, 7.5), (6, 11.4, 8.5), "#b")] + cup(3.6, 8.6, 4.6) + cup(11, 8.6, 10) + cup(3.6, 8.6, 10), w)
    put("go_table", "Go Table", "Go-Tisch", low + [el((1.5, 8, 1.5), (14.5, 9, 14.5), {"up": {"texture": "#o", "uv": [0, 0, 16, 16]}, **{f: {"texture": "#w", "uv": [0, 0, 13, 1]} for f in ("north", "south", "east", "west")}})], w)
    tall = [box((0, 13.6, 0), (16, 16, 16), "#w"), box((1, 11, 1), (15, 13.6, 15), "#c"), *[box((x, 0, z), (x + 2, 11, z + 2), "#w") for x in (.8, 13.2) for z in (.8, 13.2)]]
    put("square_table", "Square Table", "Quadratischer Tisch", tall, r)
    dish = lambda x, z, c: [box((x, 16, z), (x + 4.4, 16.8, z + 4.4), "#b"), box((x + .7, 16.8, z + .7), (x + 3.7, 18, z + 3.7), c)]
    put("feast_table", "Laid Table", "Gedeckter Tisch", tall + dish(1, 1.4, "#l") + dish(10, 2, "#m") + dish(5.8, 9.6, "#n") + [box((1.4, 16, 9), (3.8, 20, 11.4), "#b"), box((2, 20, 9.6), (3.2, 21.4, 10.8), "#b")] + cup(6.4, 16, 2) + cup(12, 16, 10) + cup(7, 16, 6), dict(r, l="leaf", m="ember", n="blossom"))
    put("writing_desk", "Writing Desk", "Schreibtisch", [box((-4, 13.6, 0), (20, 16, 15), "#w"), box((-3, 8, 1), (3, 13.6, 14), "#c"), box((13, 8, 1), (19, 13.6, 14), "#c"), *[box((x, 0, z), (x + 1.8, 8, z + 1.8), "#w") for x in (-3, 1.2, 13, 17.2) for z in (1, 12.2)], box((3, 11.4, 2), (13, 13.6, 13), "#c"),
        box((3.4, 16, 3), (12, 16.3, 12), "#p"), box((2.4, 16, 2.8), (3.6, 17.2, 12.2), "#w"), box((12, 16, 2.8), (13.2, 17.2, 12.2), "#w"), box((14.4, 16, 3.6), (17.6, 17.2, 6.8), "#k"), box((-2.6, 16, 9), (.6, 20, 12.2), "#b"), box((-1.8, 20, 10), (-1.2, 25, 10.6), "#w"), box((-.6, 20, 10.8), (0, 24, 11.4), "#w"), box((-2.2, 20, 11), (-1.6, 23.6, 11.6), "#c"),
        box((-2.8, 16, 3), (1, 17.2, 6.4), "#s"), box((-2.6, 17.2, 3.2), (.8, 18.2, 6.2), "#p"), box((14.6, 16, 9.6), (17.4, 18.6, 12.4), "#j")], w)
    put("altar_table", "Altar Table", "Altartisch", [box((-6, 13.6, 2), (22, 16, 14), "#w"), box((-8, 15, 2), (-5, 18, 14), "#c"), box((21, 15, 2), (24, 18, 14), "#c"), box((-4, 10, 3), (20, 13.6, 13), "#c"), *[box((x, 0, z), (x + 2.4, 10, z + 2.4), "#w") for x in (-4, 17.6) for z in (3, 10.6)], box((2, 3, 1.8), (14, 16.2, 2), "#s"),
        box((5, 16, 5), (11, 20, 11), "#g"), box((4, 19, 4), (12, 20.4, 12), "#g"), *[box((7 + i, 20.4, 7.6), (7.3 + i, 24 + i, 7.9), "#s") for i in range(3)], *[box((x, 16, 6.6), (x + 2.4, 17, 9), "#g") for x in (-3, 16.6)], *[box((x, 17, 7.2), (x + 1.2, 22, 8.4), "#s") for x in (-2.4, 17.2)], *[box((x, 22, 7.5), (x + .6, 23.4, 8.1), "#f", shade=False) for x in (-2.1, 17.5)]], dict(r, f="flame"))
    put("shop_counter", "Shop Counter", "Ladentheke", [box((0, 14, 0), (16, 16, 16), "#w"), box((0, 0, 2), (16, 14, 15), "#c"), box((0, 11, 1.4), (16, 13, 2), "#g"), box((3, 16, 5), (11, 17, 10), "#w"), *[box((3.6 + i * 1.2, 17, 5.6 + (i % 3)), (4.4 + i * 1.2, 17.6, 6.4 + (i % 3)), "#s") for i in range(6)]], r)

def storage():
    def cabinet(name, en, de, front, side): model(name, {"front": front, "side": side, "top": side, "particle": side}, parent="minecraft:block/orientable"); turned(name); item(name); named(name, en, de, AXE)
    cabinet("scroll_shelf", "Scroll Shelf", "Schriftrollenregal", "scroll_shelf", "wood_dark"); cabinet("curio_shelf", "Curio Shelf", "Raritätenregal", "curio_shelf", "wood_red"); cabinet("herb_cabinet", "Herb Cabinet", "Kräuterschrank", "herb_cabinet", "wood_pale")
    w = {"w": "wood_dark", "c": "carved_dark", "g": "gilding", "k": "steel", "s": "silk_red", "b": "bark"}
    def sword(x, h): return [box((x, 6, 8), (x + 1.4, 6 + h, 8.8), "#k"), box((x - 1, 5, 7.6), (x + 2.4, 6, 9.2), "#g"), box((x + .1, 1.6, 7.9), (x + 1.3, 5, 8.9), "#s")]
    put("weapon_rack", "Weapon Rack", "Waffenständer", [box((-6, 0, 5), (-4, 22, 12), "#w", ("up",)), box((20, 0, 5), (22, 22, 12), "#w", ("up",)), box((-6, 0, 3), (22, 1.6, 14), "#w"), box((-4, 11, 10), (20, 13, 11.4), "#w"), box((-4, 19, 10), (20, 21, 11.4), "#w"), box((-7, 21, 5), (-3, 23, 12.4), "#g"), box((19, 21, 5), (23, 23, 12.4), "#g")]
        + sword(-1.6, 18) + sword(3, 15) + [box((8, 1.6, 8), (9, 27, 9), "#b"), box((7.4, 27, 8.1), (9.6, 31.6, 8.9), "#k"), box((7.5, 25, 7.5), (9.5, 27, 9.5), "#s")] + sword(12.6, 16) + [box((16.6, 1.6, 8), (17.6, 21, 9), "#b"), box((14.8, 21, 6.4), (19.4, 25.4, 10.6), "#k")], w)
    put("treasure_heap", "Heap of Gold", "Goldhaufen", [box((0, 0, 1), (16, 3, 15), "#g"), box((2, 3, 3), (14, 6, 14), "#g"), box((4, 6, 5), (11, 9, 12), "#g"), box((5.5, 9, 7), (9, 11, 10), "#g"), box((11, 5.6, 9), (14, 8.4, 12), "#j"), box((1, 2.8, 10), (3.4, 5.4, 12.4), "#s"), box((9.4, 5.8, 3), (12, 7.6, 5), "#c"), box((3, 5.8, 11.6), (5, 8.6, 13.6), "#c"), box((12, 2.6, 2), (14.6, 4.6, 4.4), "#s")], {"g": "gilding", "j": "jade", "s": "ember", "c": "spirit_crystal"}, PICK)
    put("spirit_stone_heap", "Heap of Spirit Stones", "Geiststeinhaufen", [box((1, 0, 2), (15, 3, 14), "#c"), *[box((x, 1, z), (x + s, h, z + s), "#c", rot={"origin": [x + s / 2, 4, z + s / 2], "axis": ax, "angle": an}, shade=False) for x, z, s, h, ax, an in ((2, 4, 3, 8, "z", 22.5), (6, 6, 4, 13, "y", 45), (10, 4, 3, 9, "z", -22.5), (9, 10, 3, 8, "x", 22.5), (4, 10, 3, 7, "x", 22.5))]], {"c": "spirit_crystal"}, PICK)

def decor():
    w = {"w": "wood_red", "c": "carved_red", "g": "gilding", "b": "porcelain", "k": "bark", "f": "blossom", "l": "leaf", "s": "stone_gray", "j": "jade", "e": "ember", "i": "iron_black", "x": "flame"}
    vase = lambda y: [box((5, y, 5), (11, y + 1.4, 11), "#b"), box((4, y + 1.4, 4), (12, y + 9, 12), "#b"), box((3.4, y + 3, 5), (12.6, y + 7.6, 11), "#b"), box((5, y + 3, 3.4), (11, y + 7.6, 12.6), "#b"), box((6, y + 9, 6), (10, y + 12, 10), "#b"), box((5.2, y + 12, 5.2), (10.8, y + 13, 10.8), "#b")]
    put("porcelain_vase", "Porcelain Vase", "Porzellanvase", vase(0), w, PICK)
    put("blossom_vase", "Vase with Blossoms", "Vase mit Blüten", vase(0) + [box((7.6, 12, 7.6), (8.4, 20, 8.4), "#k"), box((8, 19, 7.4), (12, 19.8, 8.2), "#k"), box((4.6, 22, 7.4), (8.2, 22.8, 8.2), "#k"), box((7.2, 19, 7), (8, 27, 7.8), "#k")] + [box((x, y, z), (x + 2.4, y + 2, z + 2.4), "#f") for x, y, z in ((11, 18.6, 6.4), (3.4, 21.6, 6.6), (6.4, 26, 6), (8, 23.6, 7.8), (9.4, 20.4, 7.8), (5.4, 18, 5.4), (12.4, 21, 8))], w, PICK)
    put("vase_stand", "Vase on a Stand", "Vase auf einem Ständer", [box((3, 12.6, 3), (13, 14, 13), "#w"), *[box((x, 0, z), (x + 1.4, 12.6, z + 1.4), "#w") for x in (3.6, 11) for z in (3.6, 11)], box((4, 4, 4), (12, 5, 12), "#c")] + vase(14), w)
    put("bonsai", "Potted Pine", "Kiefer im Topf", [box((1, 0, 3), (15, 4, 13), "#b"), box((2, 3.6, 4), (14, 4.4, 12), "#l"), box((6, 4, 7), (8.4, 9, 9.4), "#k"), box((7.6, 8, 7), (9.8, 13, 9.2), "#k"), box((4, 9, 7.4), (8, 10.4, 8.8), "#k"), box((1, 10, 4), (8, 12.6, 11.4), "#l"), box((7, 13, 4), (15, 16, 12), "#l"), box((8.6, 16, 5.6), (13.4, 18, 10.4), "#l"), box((11, 5.4, 8), (14, 6.6, 11), "#s")], w)
    put("candle_stand", "Candle Stand", "Kerzenständer", [box((4, 0, 4), (12, 1.4, 12), "#g"), box((7.2, 1.4, 7.2), (8.8, 20, 8.8), "#w"), box((6, 9, 6), (10, 10.4, 10), "#g"), box((1, 20, 7.2), (15, 21.4, 8.8), "#g"), box((7.2, 20, 1), (8.8, 21.4, 15), "#g")] + [box((x, 21.4, z), (x + 1.8, 25.4, z + 1.8), "#c2") for x, z in ((1, 7.1), (13.2, 7.1), (7.1, 1), (7.1, 13.2), (7.1, 7.1))] + [box((x + .6, 25.4, z + .6), (x + 1.2, 27.4, z + 1.2), "#x", shade=False) for x, z in ((1, 7.1), (13.2, 7.1), (7.1, 1), (7.1, 13.2), (7.1, 7.1))], dict(w, c2="silk_red"))
    put("bronze_brazier", "Bronze Brazier", "Bronzene Feuerschale", [*[box((x, 0, z), (x + 2, 7, z + 2), "#g") for x in (2, 12) for z in (2, 12)], box((1, 6, 1), (15, 8, 15), "#g"), box((0, 8, 0), (16, 12, 2), "#g"), box((0, 8, 14), (16, 12, 16), "#g"), box((0, 8, 2), (2, 12, 14), "#g"), box((14, 8, 2), (16, 12, 14), "#g"), box((2, 8, 2), (14, 10.8, 14), "#e", shade=False), box((5, 10.8, 5), (9, 13.4, 9), "#e", shade=False), box((9, 10.8, 8), (12, 12.6, 11), "#e", shade=False)], w, PICK)
    put("folding_screen", "Folding Screen", "Wandschirm", [el((-16 + i * 16, 0, 7), (i * 16, 32, 8), {"north": {"texture": "#p", "uv": [(2 - i) * 16 / 3, 0, (3 - i) * 16 / 3, 16]}, "south": {"texture": "#p", "uv": [i * 16 / 3, 0, (i + 1) * 16 / 3, 16]}, **{f: {"texture": "#w", "uv": [0, 0, 1, 16]} for f in ("east", "west", "up", "down")}}, {"origin": [-8 + i * 16, 8, 7.5], "axis": "y", "angle": 22.5 if i % 2 else -22.5}) for i in range(3)], dict(w, p="folding_screen"), render="cutout")
    for i, (n, en, de) in enumerate((("landscape_scroll", "Landscape Scroll", "Landschaftsrolle"), ("bamboo_scroll", "Bamboo Scroll", "Bambusrolle"), ("calligraphy_scroll", "Calligraphy Scroll", "Kalligrafierolle"))):
        put(n, en, de, [el((1, -12, 15.2), (15, 16, 15.6), {"north": {"texture": "#p", "uv": [0, 0, 16, 16]}, "south": {"texture": "#p", "uv": [0, 0, 16, 16]}}), box((0, 15, 14.4), (16, 16, 15.9), "#w"), box((0, -13, 14.4), (16, -12, 15.9), "#w")], {"w": "wood_dark", "p": f"hanging_scroll_{i}"}, render="cutout")
    for n, c in (("red", "red"), ("azure", "azure"), ("jade", "jade"), ("violet", "violet"), ("gold", "gold"), ("black", "black")):
        en, de = CLOTH_NAMES[n]; de = {"red": "Roter", "azure": "Azurblauer", "jade": "Jadegrüner", "violet": "Violetter", "gold": "Goldener", "black": "Schwarzer"}[n]
        folds = [box((i * 2.667, -16, 13.6 if i % 2 else 14.4), (i * 2.667 + 2.667, 15, 15.4), "#s") for i in range(6)]
        put(n + "_curtain", f"{en} Silk Curtain", f"{de} Seidenvorhang", folds + [box((0, 14, 13), (16, 16, 16), "#g"), box((0, -16.0, 13.2), (16, -14.6, 15.6), "#g")], {"s": "silk_" + c, "g": "gilding"})
    # Sits above two beds that stand side by side; the posts reach down to the floor. It is placed over the left headboard.
    put("bed_canopy", "Bed Canopy", "Betthimmel", [*[box((x, -16, z), (x + 2, 24, z + 2), "#w") for x in (-2, 30) for z in (14, -15)], box((-3, 24, -16), (32, 27, 17), "#c"), box((-2.4, 19, -15.6), (31.6, 24, -15), "#s"), box((-2.4, 17, 15.4), (31.6, 24, 16), "#s"), box((-2, -10, 15), (32, 2, 16.4), "#c"), *[box((x, -14, -14.4), (x + .8, 24, -8), "#s") for x in (-2, 30.6)], *[box((x, -14, 8), (x + .8, 24, 14), "#s") for x in (-2, 30.6)], box((13, 27, -1), (17, 30, 3), "#g")], dict(w, s="silk_red"))
    put("stone_lantern", "Stone Garden Lantern", "Steinlaterne", [box((3, 0, 3), (13, 2, 13), "#s"), box((6, 2, 6), (10, 9, 10), "#s"), box((4, 9, 4), (12, 11, 12), "#s"), box((5, 11, 5), (11, 16, 11), "#x", shade=False), *[box((x, 11, z), (x + 1.4, 16, z + 1.4), "#s") for x in (4.6, 10) for z in (4.6, 10)], box((1.6, 16, 1.6), (14.4, 18, 14.4), "#s"), box((4, 18, 4), (12, 20, 12), "#s"), box((6.8, 20, 6.8), (9.2, 22.6, 9.2), "#s")], w, PICK)
    put("war_drum", "War Drum", "Kriegstrommel", [box((-3, 0, 4), (0, 16, 12), "#c"), box((16, 0, 4), (19, 16, 12), "#c"), box((-3, 0, 2), (19, 2, 14), "#w"), box((-1, 7, 2), (17, 25, 14), "#w"), box((2, 4, 2), (14, 28, 14), "#w"), box((1, 6, 1), (15, 26, 2), "#q"), box((0, 8, .9), (16, 24, 2), "#q"), box((1, 6, 14), (15, 26, 15), "#q"), box((6, 14, .5), (10, 18, 1), "#g")], dict(w, q="paper"))
    put("bronze_bell", "Bronze Bell", "Bronzeglocke", [box((-8, 0, 5), (-5, 30, 11), "#w"), box((21, 0, 5), (24, 30, 11), "#w"), box((-10, 28, 5), (26, 31, 11), "#c"), box((-9, 0, 3), (-4, 2, 13), "#s"), box((20, 0, 3), (25, 2, 13), "#s"), box((1, 6, 1), (15, 9, 15), "#g"), box((2, 9, 2), (14, 22, 14), "#g"), box((3.4, 22, 3.4), (12.6, 25, 12.6), "#g"), box((7, 25, 7), (9, 28, 9), "#i"), box((1.6, 14, 1.6), (14.4, 15.4, 14.4), "#i")], w, PICK)
    # The pedestal carries a treasure; what floats above it is drawn by the game.
    put("treasure_pedestal", "Treasure Pedestal", "Schatzsockel", [box((1, 0, 1), (15, 2, 15), "#g"), box((2, 2, 2), (14, 4, 14), "#c"), box((3, 4, 3), (13, 11, 13), "#w"), box((2, 11, 2), (14, 13, 14), "#c"), box((1, 13, 1), (15, 14.4, 15), "#g"), box((3, 14.4, 3), (13, 15.4, 13), "#v")], dict(w, v="silk_violet"), PICK)

# --- Big signs and giant blades: the game draws the item itself, large -----------------------------
GREAT = {"great_cloud_sword": ("cloud_parting_sword", "Great Cloud Sword", "Großes Wolkenschwert"), "great_shadow_fang": ("thousand_night_fang", "Great Shadow Fang", "Großer Schattenzahn"), "great_moon_saber": ("moon_drinker", "Great Moon Saber", "Großer Mondsäbel"),
         "great_mountain_hammer": ("mountain_heart", "Great Mountain Hammer", "Großer Berghammer"), "great_dawn_sword": ("ninth_dawn", "Great Dawn Sword", "Großes Dämmerungsschwert"), "great_iron_sword": ("spirit_sword", "Great Sword Monument", "Schwertdenkmal")}
SIGN_NAMES = {"azure_cloud": ("Azure Cloud Emblem", "Emblem der Azurwolke"), "thousand_shadows": ("Thousand Shadows Emblem", "Emblem der Tausend Schatten"), "crimson_moon": ("Crimson Moon Emblem", "Emblem des Blutmonds"), "iron_mountain": ("Iron Mountain Emblem", "Emblem des Eisenbergs"),
              "hundred_herbs": ("Hundred Herbs Emblem", "Emblem der Hundert Kräuter"), "nine_heavens": ("Nine Heavens Emblem", "Emblem der Neun Himmel"), "city": ("City Emblem", "Stadtemblem"), "treasure": ("Treasure Emblem", "Schatzemblem")}

def monuments():
    def one(name, img, en, de, tool=PICK):
        img.save(A + f"textures/item/{name}.png"); write_json(A + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + name}})
        write_json(A + f"models/block/{name}.json", {"textures": {"particle": B + "gilding"}}); states(name, {"": {"model": B + name}}); named(name, en, de, tool)
    for n, (en, de) in SIGN_NAMES.items(): one(n + "_emblem", emblems.draw(n, 128), en, de)
    one("floating_crimson_moon", emblems.draw("crimson_moon", 128, False), "Floating Crimson Moon", "Schwebender Blutmond")
    for n, (w, en, de) in GREAT.items(): one(n, weapons.upright(w, 128), en, de)
    write_json(A + "models/block/monument_core.json", {"textures": {"particle": B + "stone_gray"}}); states("monument_core", {"": {"model": B + "monument_core"}})

def recipes():
    def r(result, pattern, count=1, **key): write_json(D + f"recipe/{result}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern, "key": {k: ({"tag": v[1:]} if v[0] == "#" else {"item": v if ":" in v else "minecraft:" + v}) for k, v in key.items()}, "result": {"id": M + result, "count": count}})
    P, S = "#minecraft:planks", "stick"; dye = {"red": "red", "azure": "light_blue", "jade": "green", "violet": "purple", "gold": "yellow", "black": "black"}
    for n, w in dye.items(): r(n + "_cushion", ["WW", "SS"], 2, W=w + "_wool", S="string"); r(n + "_rug", ["GWG", "WWW", "GWG"], W=w + "_wool", G="gold_nugget"); r(n + "_curtain", ["NN", "WW", "WW"], 4, W=w + "_wool", N="gold_nugget")
    r("drum_stool", ["PPP", " P ", "PPP"], 2, P=P); r("long_bench", ["PPP", "S S"], 2, P=P, S=S); r("scholar_chair", ["P ", "PP", "SS"], P=P, S=S); r("official_chair", ["P ", "WP", "SS"], P=P, S=S, W="red_wool")
    core = {"dragon": "gold_block", "cloud": "lapis_block", "shadow": "amethyst_block", "moon": "redstone_block", "mountain": "iron_block", "lotus": "emerald", "sun": "glowstone"}
    for n, c in core.items(): r(n + "_throne", ["G G", "GWG", "GCG"], G="gold_ingot", W="red_wool", C=c)
    r("low_table", ["PPP", "P P"], 2, P=P); r("tea_table", ["B", "T"], B="flower_pot", T=M + "low_table"); r("go_table", ["C", "T"], C="clock", T=M + "low_table"); r("square_table", ["PPP", "P P", "P P"], 2, P=P); r("feast_table", ["B", "T"], B="bread", T=M + "square_table"); r("writing_desk", ["IF ", "PPP", "P P"], I="ink_sac", F="feather", P=P)
    r("altar_table", ["CGC", "PPP", "P P"], C="candle", G="gold_ingot", P=P); r("shop_counter", ["PPP", "PNP", "PPP"], 2, N="gold_nugget", P=P); r("scroll_shelf", ["PPP", "AAA", "PPP"], 2, A="paper", P=P); r("curio_shelf", ["PPP", "FAF", "PPP"], 2, A="amethyst_shard", F="flower_pot", P=P); r("herb_cabinet", ["PPP", "HHH", "PPP"], 2, H="#" + M + "herbs", P=P)
    r("weapon_rack", ["S S", "PIP", "PPP"], S=S, I="iron_ingot", P=P); r("treasure_heap", ["GGG", "GDG"], G="gold_block", D="diamond"); r("spirit_stone_heap", ["SSS", "SSS"], S=M + "spirit_stone")
    r("porcelain_vase", ["B B", "BDB", "BBB"], B="brick", D="blue_dye"); r("blossom_vase", ["C", "V"], C="cherry_sapling", V=M + "porcelain_vase"); r("vase_stand", ["V", "P", "P"], V=M + "porcelain_vase", P=P); r("bonsai", ["L", "D", "B"], L="spruce_sapling", D="dirt", B="bowl"); r("candle_stand", ["CCC", " G ", " G "], C="candle", G="gold_ingot"); r("bronze_brazier", ["C C", "CFC"], C="copper_ingot", F="campfire")
    r("folding_screen", ["SAS", "SAS", "SAS"], S=S, A="paper"); r("landscape_scroll", ["S", "A", "B"], S=S, A="paper", B="blue_dye"); r("bamboo_scroll", ["S", "A", "B"], S=S, A="paper", B="green_dye"); r("calligraphy_scroll", ["S", "A", "B"], S=S, A="paper", B="black_dye"); r("bed_canopy", ["WWW", "S S", "S S"], W="red_wool", S=S)
    r("stone_lantern", [" S ", "STS", " S "], S="stone", T="torch"); r("war_drum", ["LLL", "PPP", "S S"], L="leather", P=P, S=S); r("bronze_bell", ["SPS", "SCS", "SCS"], S=S, P=P, C="copper_block"); r("treasure_pedestal", ["GAG", " P ", "GPG"], G="gold_ingot", A="amethyst_shard", P=P)
    sign = {"azure_cloud": "light_blue", "thousand_shadows": "purple", "crimson_moon": "red", "iron_mountain": "gray", "hundred_herbs": "green", "nine_heavens": "yellow", "city": "orange", "treasure": "brown"}
    for n, c in sign.items(): r(n + "_emblem", ["GCG", "CSC", "GCG"], G="gold_ingot", C=c + "_dye", S=M + "spirit_stone")
    r("floating_crimson_moon", ["RAR", "ASA", "RAR"], R="redstone", A="amethyst_shard", S=M + "crimson_moon_emblem")
    for n, c in (("great_cloud_sword", "lapis_block"), ("great_shadow_fang", "amethyst_block"), ("great_moon_saber", "redstone_block"), ("great_mountain_hammer", "copper_block"), ("great_dawn_sword", "gold_block"), ("great_iron_sword", "iron_ingot")): r(n, ["III", "ICI", "DID"], I="iron_block", C=c, D="polished_deepslate")

def run(): textures(); seats(); tables(); storage(); decor(); monuments(); recipes()
