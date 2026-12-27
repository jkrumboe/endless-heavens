"""Writes language files, item models and textures. Run from the mod folder: python tools/gen_assets.py"""
import json, os, random, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import lang

A = "src/main/resources/assets/endlessheavens/"
D = "src/main/resources/data/endlessheavens/"

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")

def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)

def save(img, path):
    os.makedirs(os.path.dirname(A + path), exist_ok=True)
    img.save(A + path)

def item(name, img, parent="minecraft:item/generated"):
    save(img, f"textures/item/{name}.png")
    write_json(A + f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"endlessheavens:item/{name}"}})

def canvas(size=16):
    img = Image.new("RGBA", (size, size))
    return img, ImageDraw.Draw(img)

def book(cover, trim):
    img, d = canvas()
    dark = shade(cover, .55)
    d.rectangle((3, 1, 12, 14), fill=dark)
    d.rectangle((4, 2, 12, 13), fill=cover)
    d.rectangle((12, 2, 13, 14), fill=(228, 218, 190, 255))
    d.line((13, 3, 13, 14), fill=(190, 178, 150, 255))
    d.line((3, 14, 13, 14), fill=dark)
    for y in (3, 6, 9, 12): d.point((4, y), fill=trim)       # bound with thread
    d.rectangle((7, 3, 10, 10), fill=(236, 226, 198, 255))    # title slip
    for x, y in ((8, 4), (9, 4), (8, 5), (9, 6), (8, 7), (9, 7), (8, 9), (9, 9)): d.point((x, y), fill=(40, 32, 40, 255))
    return img

def scroll(ribbon):
    img, d = canvas()
    paper, edge, wood = (236, 224, 190, 255), (196, 178, 136, 255), (94, 56, 34, 255)
    d.rectangle((3, 4, 12, 11), fill=paper)
    d.line((3, 11, 12, 11), fill=edge)
    for x in (2, 12): d.rectangle((x, 2, x + 1, 13), fill=wood); d.point((x, 1), fill=(200, 160, 80, 255)); d.point((x, 14), fill=(200, 160, 80, 255))
    d.rectangle((7, 4, 8, 11), fill=ribbon)
    for x, y in ((5, 6), (5, 8), (10, 6), (10, 8), (5, 9), (10, 5)): d.point((x, y), fill=(60, 48, 56, 255))
    return img

def icon(name, back, draw):
    """Technique icons: a coloured square with a bright symbol."""
    img, d = canvas()
    for y in range(16):
        d.line((0, y, 15, y), fill=shade(back, 1.15 - y * .045))
    draw(d)
    save(img, f"textures/gui/technique/{name}.png")

def icons():
    W, C, Y = (250, 250, 245, 255), (120, 232, 245, 255), (255, 214, 92, 255)
    def palm(d):
        d.rectangle((5, 7, 10, 12), fill=C)
        for i, h in enumerate((5, 3, 3, 4)): d.line((4 + i * 2 + (i > 0), h, 4 + i * 2 + (i > 0), 7), fill=W)
        d.line((11, 9, 13, 7), fill=W); d.point((7, 9), fill=W); d.point((8, 10), fill=W)
    def step(d):
        for i in range(3): d.line((2 + i * 4, 12 - i, 6 + i * 4, 4 - i + 1), fill=(C, C, W)[i], width=2)
    def wave(d):
        d.arc((1, 1, 14, 14), 200, 70, fill=W, width=2); d.arc((-2, 4, 10, 15), 220, 60, fill=C)
    def iron(d):
        d.polygon(((8, 2), (13, 4), (12, 10), (8, 14), (3, 10), (3, 4)), fill=(170, 176, 186, 255)); d.polygon(((8, 4), (11, 5), (10, 9), (8, 12)), fill=W)
    def dragon(d):
        d.line((4, 13, 6, 9, 10, 8, 10, 4), fill=Y, width=2); d.polygon(((7, 5), (10, 1), (13, 5)), fill=W); d.point((11, 6), fill=(180, 30, 30, 255))
    def needles(d):
        for x, y in ((2, 3), (6, 1), (10, 3), (4, 8), (8, 7), (12, 8)): d.line((x, y, x + 1, y + 5), fill=W); d.point((x + 1, y + 6), fill=C)
    def petals(d):
        for x, y in ((8, 3), (12, 7), (8, 11), (4, 7)): d.ellipse((x - 2, y - 2, x + 1, y + 1), fill=(255, 176, 206, 255)); d.point((x, y), fill=W)
        d.rectangle((7, 6, 8, 7), fill=Y)
    def roar(d):
        for r in (3, 6, 9): d.arc((-r + 4, 8 - r, r + 4, 8 + r), -55, 55, fill=(Y, W, Y)[r // 3 - 1])
        d.ellipse((1, 6, 5, 10), fill=W)
    for n, b, f in (("qi_palm", (28, 74, 104), palm), ("flash_step", (40, 60, 90), step), ("sword_wave", (50, 52, 96), wave), ("iron_body", (74, 70, 66), iron),
                    ("dragon_uppercut", (120, 40, 30), dragon), ("needle_rain", (36, 70, 60), needles), ("petal_blades", (104, 44, 78), petals), ("lions_roar", (116, 70, 24), roar)):
        icon(n, b, f)

def items():
    item("technique_scroll", scroll((168, 40, 48, 255)))
    item("cultivation_manual", book((58, 84, 122, 255), (214, 178, 88, 255)))

def data():
    write_json(D + "loot_table/entities/rogue_cultivator.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:emerald", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance", "chance": 0.15}],
         "entries": [{"type": "minecraft:item", "name": "endlessheavens:cultivation_manual", "weight": w, "functions": [
            {"function": "minecraft:set_components", "components": {"endlessheavens:manual": m}}]}
            for m, w in (("flowing_river", 6), ("blazing_sun", 6), ("crimson_battle", 6), ("stone_body", 6), ("heaven_swallowing", 1))]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance", "chance": 0.35}],
         "entries": [{"type": "minecraft:item", "name": "endlessheavens:technique_scroll", "weight": w, "functions": [
            {"function": "minecraft:set_components", "components": {"endlessheavens:technique": t}}]}
            for t, w in (("sword_wave", 5), ("iron_body", 5), ("dragon_uppercut", 3), ("needle_rain", 3), ("petal_blades", 2), ("lions_roar", 2))]}]})

if __name__ == "__main__":
    texts = lang.finish()
    for i, code in enumerate(("en_us", "de_de")):
        write_json(A + f"lang/{code}.json", {k: v[i] for k, v in texts.items()})
    items()
    icons()
    data()
    print(len(texts), "texts")
