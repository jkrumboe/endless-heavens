"""Pictures for masters, intents and exams: a jade slip, three badges and six signs."""
import math, os
from PIL import Image, ImageDraw, ImageFilter
from common import A, D, write_json

M = "endlessheavens:"
def big(): i = Image.new("RGBA", (256, 256)); return i, ImageDraw.Draw(i)
def small(img, n=32): return img.resize((n, n), Image.LANCZOS)

def slip():
    img, d = big()
    d.line((150, 200, 176, 236), fill=(150, 34, 44, 255), width=10); d.line((166, 206, 206, 226), fill=(190, 48, 54, 255), width=8)
    body = [(66, 34), (150, 22), (176, 196), (118, 216), (104, 186), (90, 214), (82, 150)]                       # broken off at the lower edge
    d.polygon(body, fill=(24, 74, 62, 255)); inner = [(76, 44), (142, 34), (164, 188), (122, 202), (106, 170), (94, 190), (90, 146)]
    d.polygon(inner, fill=(92, 186, 150, 255)); d.polygon([(76, 44), (108, 39), (120, 180), (106, 170), (94, 190), (90, 146)], fill=(134, 216, 180, 255))
    d.line((82, 50, 96, 138), fill=(222, 250, 234, 255), width=7)
    for y in (62, 92, 122, 152): d.line((112, y, 146, y - 6), fill=(30, 100, 82, 255), width=7); d.line((128, y - 12, 132, y + 9), fill=(30, 100, 82, 255), width=6)
    d.ellipse((146, 186, 172, 212), fill=(214, 170, 84, 255), outline=(110, 74, 30, 255), width=5)
    return small(img)

def badge(color, sign):
    img, d = big(); dark = tuple(c // 3 for c in color)
    d.polygon([(96, 14), (160, 14), (150, 66), (106, 66)], fill=(120, 28, 38, 255)); d.polygon([(118, 14), (138, 14), (134, 66), (122, 66)], fill=(190, 54, 58, 255))
    ring = [(128 + r * math.cos(i * math.pi / 8 + math.pi / 16), 146 + r * math.sin(i * math.pi / 8 + math.pi / 16)) for i in range(16) for r in ((98 if i % 2 else 88),)]
    d.polygon(ring, fill=(96, 62, 24, 255)); d.ellipse((42, 60, 214, 232), fill=(226, 180, 88, 255)); d.arc((48, 66, 208, 226), 180, 300, fill=(255, 236, 170, 255), width=9)
    d.ellipse((62, 80, 194, 212), fill=dark + (255,)); d.ellipse((70, 88, 186, 204), fill=tuple(int(c * .62) for c in color) + (255,)); sign(d)
    return small(img)
CREAM = (255, 246, 214, 255)
def cauldron(d): d.pieslice((92, 118, 164, 190), 0, 180, fill=CREAM); d.rectangle((86, 142, 170, 156), fill=CREAM); d.line((104, 180, 98, 196), fill=CREAM, width=9); d.line((152, 180, 158, 196), fill=CREAM, width=9); d.arc((112, 100, 132, 140), 90, 270, fill=CREAM, width=8); d.arc((124, 96, 144, 136), 270, 90, fill=CREAM, width=8)
def hammer(d): d.line((104, 188, 146, 128), fill=CREAM, width=15); d.polygon([(118, 104), (176, 142), (162, 164), (104, 126)], fill=CREAM)
def lines(d):
    p = [(128 + 46 * math.cos(-math.pi / 2 + i * 4 * math.pi / 5), 148 + 46 * math.sin(-math.pi / 2 + i * 4 * math.pi / 5)) for i in range(5)]
    d.line(p + p[:2], fill=CREAM, width=8, joint="curve"); d.ellipse((116, 136, 140, 160), fill=CREAM)

INK, SIZE = (18, 14, 28, 255), 256
def sign(color, draw):
    """A light sign on a dark round ground, for the technique page."""
    img, d = big(); d.ellipse((6, 6, 250, 250), fill=tuple(int(c * .8) for c in color) + (255,)); d.ellipse((18, 18, 238, 238), fill=INK)
    top, t = big(); draw(t, color + (255,), tuple(min(255, c + 50) for c in color) + (255,))
    glow = top.filter(ImageFilter.GaussianBlur(9)); img.alpha_composite(glow); img.alpha_composite(top)
    mask = Image.new("L", (256, 256)); ImageDraw.Draw(mask).ellipse((6, 6, 250, 250), fill=255); img.putalpha(Image.composite(img.getchannel("A"), Image.new("L", (256, 256)), mask))
    return img.resize((64, 64), Image.LANCZOS)
def mountain(d, c, l): d.polygon([(34, 186), (104, 66), (150, 146), (170, 116), (222, 186)], fill=c); d.polygon([(104, 66), (126, 104), (108, 116), (96, 102), (82, 104)], fill=l); d.line((44, 204, 212, 204), fill=c, width=9)
def river(d, c, l):
    for k, y in enumerate((88, 130, 172)): d.line([(32 + i * 6, y + 17 * math.sin(i * .42 + k)) for i in range(33)], fill=l if k == 1 else c, width=15, joint="curve")
def leaf(d, c, l): d.polygon([(66, 178), (74, 112), (120, 66), (196, 56), (186, 128), (140, 174)], fill=c); d.line((46, 208, 176, 78), fill=INK, width=8); d.line((40, 214, 72, 182), fill=l, width=10); [d.line((x, 256 - x - 4, x + 34, 256 - x + 2), fill=INK, width=5) for x in (100, 126)]
def edge(d, c, l): d.polygon([(186, 40), (208, 62), (106, 176), (84, 156)], fill=c); d.polygon([(186, 40), (197, 51), (95, 166), (84, 156)], fill=l); d.line((70, 142, 120, 192), fill=c, width=13); d.line((88, 174, 58, 206), fill=c, width=15)
def flame(d, c, l): d.polygon([(128, 34), (168, 96), (188, 144), (166, 196), (128, 212), (90, 196), (68, 146), (94, 112), (104, 134), (122, 92)], fill=c); d.ellipse((102, 146, 154, 204), fill=l)
def moon(d, c, l): d.ellipse((58, 40, 186, 168), fill=l); d.ellipse((92, 28, 206, 142), fill=INK); [d.line((x, y, 256 - x, y), fill=c, width=8) for x, y in ((62, 186), (86, 206))]
SIGNS = {"mountain": ((200, 168, 120), mountain), "river": ((111, 184, 232), river), "leaf": ((154, 203, 106), leaf), "edge": ((200, 208, 222), edge), "flame": ((255, 138, 61), flame), "moon": ((184, 196, 255), moon)}

def run(item):
    item("jade_slip", slip())
    for name, color, draw in (("alchemy", (111, 216, 180), cauldron), ("smithing", (255, 154, 74), hammer), ("arrays", (154, 140, 255), lines)): item(name + "_badge", badge(color, draw))
    os.makedirs(A + "textures/gui/intent", exist_ok=True)
    for name, (color, draw) in SIGNS.items(): sign(color, draw).save(A + f"textures/gui/intent/{name}.png")
    write_json(D + "recipe/jade_slip.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:emerald"}, {"item": "minecraft:string"}, {"item": M + "spirit_stone"}], "result": {"id": M + "jade_slip", "count": 1}})
