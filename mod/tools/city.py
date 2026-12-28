"""City life: pictures and models for the notice board, house plaques, parcels, mooncakes and sky lanterns. The houses themselves are in estates.py."""
import math, random
from PIL import Image, ImageDraw
from common import A, write_json
from workshop import box

M = "endlessheavens:"; B = M + "block/"; T = A + "textures/block/"; N = 8
VARIANTS = {"south": 180, "west": 270, "north": 0, "east": 90}

def small(img, n):
    from arrays import solid
    return solid(img, n)

def sheet(w, h, color=(0, 0, 0, 0)): img = Image.new("RGBA", (w * N, h * N), color); return img, ImageDraw.Draw(img)
def P(*q): return [(x * N, y * N) for x, y in q]

def writing(d, x1, y1, x2, y2, r, ink=(52, 40, 44), step=2.6):
    x = x2 - 1.2
    while x > x1 + .8:                                               # in columns, from the right
        y = y1 + 1
        while y < y2 - 1.4:
            if r.random() < .85: d.line(P((x - .5, y), (x + .5, y + r.uniform(-.3, .3))), fill=ink, width=3); r.random() < .5 and d.line(P((x, y - .4), (x + .1, y + .8)), fill=ink, width=3)
            y += 1.3
        x -= step

def items(item):
    img, d = sheet(32, 32)                                           # a parcel in brown paper with a red cord and a seal
    d.polygon(P((4, 11), (16, 5), (28, 11), (28, 23), (16, 29), (4, 23)), fill=(70, 46, 30, 255)); d.polygon(P((5, 11.4), (16, 6), (27, 11.4), (16, 16.8)), fill=(226, 190, 138, 255)); d.polygon(P((5, 12.6), (15.5, 17.8), (15.5, 27.8), (5, 22.6)), fill=(188, 146, 96, 255)); d.polygon(P((27, 12.6), (16.5, 17.8), (16.5, 27.8), (27, 22.6)), fill=(154, 114, 72, 255))
    for a, b in (((10.5, 8.7), (21.5, 14.1)), ((21.5, 8.7), (10.5, 14.1))): d.line(P(a, b), fill=(190, 34, 36, 255), width=11)
    d.line(P((10.5, 14.6), (10.5, 25)), fill=(166, 26, 32, 255), width=11); d.line(P((21.5, 14.6), (21.5, 25)), fill=(136, 18, 28, 255), width=11)
    for s in (-1, 1): d.ellipse(P((16 + s * 4 - 3, 6.6), (16 + s * 4 + 3, 11)), outline=(214, 48, 44, 255), width=9)
    d.ellipse(P((13.8, 9), (18.2, 13)), fill=(230, 62, 50, 255)); d.ellipse(P((14.8, 9.8), (16.6, 11.4)), fill=(255, 150, 120, 255)); item("parcel", small(img, 32))

    img, d = sheet(32, 32)                                           # a mooncake, golden and pressed into a flower
    for r, c, dy in ((12.6, (104, 54, 20), 2.4), (12.2, (176, 100, 38), 1.6), (11.8, (226, 156, 66), 0)):
        for i in range(12): a = i * math.pi / 6; x, y = 16 + math.cos(a) * r * .8, 15 + dy + math.sin(a) * r * .8; d.ellipse(P((x - 3.4, y - 3.4), (x + 3.4, y + 3.4)), fill=(*c, 255))
        d.ellipse(P((16 - r * .85, 15 + dy - r * .85), (16 + r * .85, 15 + dy + r * .85)), fill=(*c, 255))
    d.ellipse(P((7, 6), (25, 24)), outline=(168, 94, 34, 255), width=7); d.ellipse(P((8, 6.8), (24, 23)), outline=(248, 200, 112, 255), width=4)
    for i in range(6):
        a = i * math.pi / 3; x, y = 16 + math.cos(a) * 4.6, 15 + math.sin(a) * 4.6; d.ellipse(P((x - 2.2, y - 2.2), (x + 2.2, y + 2.2)), fill=(244, 188, 96, 255), outline=(158, 86, 30, 255), width=5)
    d.ellipse(P((14, 13), (18, 17)), fill=(158, 86, 30, 255)); d.arc(P((5, 4), (24, 22)), 200, 260, fill=(255, 226, 150, 255), width=7); item("mooncake", small(img, 32))

def lantern():
    """Rice paper over a bamboo ring, lit from below. The same model is a thing in the hand and a light in the sky."""
    img = Image.new("RGB", (16, 16)); r = random.Random(3)
    for y in range(16):
        for x in range(16): k = .62 + .38 * (y / 15) ** 1.2 - .1 * (x % 5 == 0) + r.uniform(-.03, .03); img.putpixel((x, y), (int(255 * min(1, k + .06)), int(196 * k), int(104 * k * k)))
    d = ImageDraw.Draw(img); [d.line(q, fill=(150, 40, 26)) for q in ((7, 4, 9, 4), (8, 3, 8, 10), (6, 7, 10, 7), (6, 10, 10, 10))]; img.save(T + "sky_lantern.png")
    Image.new("RGB", (16, 16), (255, 236, 150)).save(T + "sky_lantern_fire.png")
    L = lambda a, b, t="paper", **k: box(a, b, t, light=15, **k)
    write_json(A + "models/item/sky_lantern.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "gui_light": "front", "textures": {"paper": B + "sky_lantern", "wood": B + "wood_pale", "fire": B + "sky_lantern_fire", "particle": "#paper"},
        "elements": [L([3, 1.2, 3], [13, 3.4, 13], faces=("north", "south", "east", "west")), L([2.2, 3.4, 2.2], [13.8, 11.6, 13.8]), L([3, 11.6, 3], [13, 13.6, 13]), L([4.6, 13.6, 4.6], [11.4, 14.6, 11.4]),
            box([2.8, .8, 2.8], [13.2, 1.2, 3.4], "wood"), box([2.8, .8, 12.6], [13.2, 1.2, 13.2], "wood"), box([2.8, .8, 3.4], [3.4, 1.2, 12.6], "wood"), box([12.6, .8, 3.4], [13.2, 1.2, 12.6], "wood"), box([3.4, .8, 7.7], [12.6, 1.1, 8.3], "wood"), L([7, 1.1, 7], [9, 2.4, 9], "fire")],
        "display": {"gui": {"rotation": [18, 225, 0], "translation": [0, 0, 0], "scale": [.78, .78, .78]}, "ground": {"translation": [0, 3, 0], "scale": [.35, .35, .35]}, "fixed": {"scale": [.6, .6, .6]},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.42, .42, .42]}, "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 1, 0], "scale": [.28, .28, .28]}}})

def board(loot_self):
    r = random.Random(12); img = Image.new("RGB", (64, 64)); src = Image.open(T + "wood_pale.png").convert("RGB")
    for x in range(0, 64, src.width):
        for y in range(0, 64, src.height): img.paste(src, (x, y))
    d = ImageDraw.Draw(img)
    big = Image.new("RGBA", (64 * N, 64 * N)); g = ImageDraw.Draw(big)
    for x, y, w, h, c, t in ((3, 6, 15, 22, (240, 228, 196), -4), (21, 4, 19, 17, (232, 214, 172), 3), (43, 7, 17, 24, (246, 238, 214), -2), (5, 32, 21, 16, (228, 206, 160), 2), (29, 25, 13, 24, (244, 232, 204), -3), (45, 35, 14, 19, (236, 220, 180), 5), (10, 50, 26, 10, (242, 230, 200), 1)):
        note = Image.new("RGBA", (w * N, h * N), (*c, 255)); q = ImageDraw.Draw(note); q.rectangle((0, 0, w * N - 1, h * N - 1), outline=(150, 122, 84), width=4); writing(q, 0, 1, w, h, r)
        if r.random() < .6: q.rectangle(P((1.4, h - 5), (4.8, h - 1.6)), fill=(186, 36, 36, 255))
        note = note.rotate(t, expand=True, resample=Image.BICUBIC); big.paste((30, 18, 12, 90), (int(x * N) + 6, int(y * N) + 8), note.getchannel("A").point(lambda v: v // 3)); big.paste(note, (x * N, y * N), note); g.ellipse(P((x + w / 2 - 1, y + .3), (x + w / 2 + 1, y + 2.3)), fill=(190, 40, 36, 255))
    s = big.resize((64, 64), Image.LANCZOS); img.paste(s, (0, 0), s); img.save(T + "notice_board.png")
    face = {"from": [1.6, 6, 6.94], "to": [14.4, 19.6, 6.94], "faces": {"north": {"texture": "#notes", "uv": [0, 0, 16, 16]}}}; w = "wood"
    roof = [box([-1, 20.2 + i * 1.1, 2.6 + i * 1.8], [17, 21.5 + i * 1.1, 13.4 - i * 1.8], "tile") for i in range(3)] + [box([-1.4, 23.4, 7.4], [17.4, 24.4, 8.6], "ridge")]
    write_json(A + "models/block/notice_board.json", {"parent": "minecraft:block/block", "textures": {"notes": B + "notice_board", "wood": B + "wood_red", "plank": B + "wood_pale", "tile": B + "gray_tiles", "ridge": B + "wood_black", "stone": B + "chronicle_stone", "particle": "#wood"},
        "elements": [face, box([1.6, 6, 7], [14.4, 19.6, 9], "plank"), box([0, 0, 7], [1.8, 20.2, 9.2], w), box([14.2, 0, 7], [16, 20.2, 9.2], w), box([1.2, 5, 6.6], [14.8, 6, 9.4], w), box([1.2, 19.4, 6.4], [14.8, 20.4, 9.6], w), box([-.6, 0, 6.2], [2.4, 1.6, 10], "stone"), box([13.6, 0, 6.2], [16.6, 1.6, 10], "stone"), box([1.8, 2.6, 7.6], [14.2, 3.6, 8.6], w)] + roof,
        "display": {"gui": {"rotation": [20, 205, 0], "translation": [0, -2, 0], "scale": [.52, .52, .52]}}})
    write_json(A + "blockstates/notice_board.json", {"variants": {f"facing={f}": {"model": B + "notice_board", "y": (y + 0) % 360} for f, y in VARIANTS.items()}})
    write_json(A + "models/item/notice_board.json", {"parent": B + "notice_board"}); loot_self("notice_board")

def plaque():
    for sold in (False, True):
        img, d = sheet(20, 28, (58, 34, 24, 255)); r = random.Random(8 + sold); d.rectangle(P((1.4, 1.4), (18.6, 26.6)), fill=(238, 224, 188, 255) if not sold else (120, 26, 28, 255)); d.rectangle(P((2.2, 2.2), (17.8, 25.8)), outline=(196, 152, 70, 255), width=5)
        ink = (44, 30, 34) if not sold else (240, 206, 120)
        for cy in (7.4, 14, 20.4):                                   # three great characters, if one does not look too closely
            for _ in range(5): x, y = r.uniform(6, 14), cy + r.uniform(-2.2, 2.2); h = r.random() < .6; d.line(P((x - (2.8 if h else 0), y - (0 if h else 2)), (x + (2.8 if h else 0), y + (0 if h else 2))), fill=ink, width=8)
        d.rectangle(P((12.6, 21.4), (16.6, 25)), fill=(200, 40, 36, 255) if not sold else (240, 206, 120, 255)); n = "house_plaque" + ("_sold" if sold else ""); img.resize((48, 64), Image.LANCZOS).convert("RGB").save(T + n + ".png")
        write_json(A + f"models/block/{n}.json", {"parent": "minecraft:block/block", "textures": {"face": B + n, "wood": B + "wood_dark", "gold": B + "brass", "particle": "#wood"}, "elements": [box([3, 1, 14.6], [13, 15, 16], "wood"), {"from": [3.4, 1.4, 14.5], "to": [12.6, 14.6, 14.5], "faces": {"north": {"texture": "#face", "uv": [0, 0, 16, 16]}}}]
            + [box([x, y, 14.3], [x + 1.2, y + 1.2, 14.6], "gold") for x in (2.8, 12) for y in (.8, 14)], "display": {"gui": {"rotation": [10, 200, 0], "translation": [0, 0, 0], "scale": [.95, .95, .95]}, "firstperson_righthand": {"scale": [.4, .4, .4]}, "thirdperson_righthand": {"scale": [.4, .4, .4]}, "ground": {"scale": [.4, .4, .4]}}})
    write_json(A + "blockstates/house_plaque.json", {"variants": {f"facing={f},sold={s}": {"model": B + "house_plaque" + ("_sold" if s == "true" else ""), "y": y} for f, y in VARIANTS.items() for s in ("true", "false")}})
    write_json(A + "models/item/house_plaque.json", {"parent": B + "house_plaque"})

def run(item, loot_self): items(item); lantern(); board(loot_self); plaque()
