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

def items():
    item("cultivation_manual", book((58, 84, 122, 255), (214, 178, 88, 255)))

def data():
    write_json(D + "loot_table/entities/rogue_cultivator.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:emerald", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance", "chance": 0.15}],
         "entries": [{"type": "minecraft:item", "name": "endlessheavens:cultivation_manual", "weight": w, "functions": [
            {"function": "minecraft:set_components", "components": {"endlessheavens:manual": m}}]}
            for m, w in (("flowing_river", 6), ("blazing_sun", 6), ("crimson_battle", 6), ("stone_body", 6), ("heaven_swallowing", 1))]}]})

if __name__ == "__main__":
    texts = lang.finish()
    for i, code in enumerate(("en_us", "de_de")):
        write_json(A + f"lang/{code}.json", {k: v[i] for k, v in texts.items()})
    items()
    data()
    print(len(texts), "texts")
