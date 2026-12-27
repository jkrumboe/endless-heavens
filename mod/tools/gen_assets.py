"""Writes language files, item models and textures. Run from the mod folder: python tools/gen_assets.py"""
import math, json, os, random, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import beasts, crafts, deco, gui, lang, own, particles, regalia, sites, skins, spirit, structures, worldgen
from common import A, D, MC, write_json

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
    def rain(d):
        for x, y in ((3, 1), (8, 3), (12, 0), (5, 8), (11, 8)): d.line((x, y, x, y + 5), fill=W); d.line((x - 1, y + 1, x + 1, y + 1), fill=Y); d.point((x, y + 6), fill=C)
    def shadow(d):
        d.ellipse((6, 2, 9, 5), fill=(190, 160, 240, 255)); d.polygon(((8, 5), (12, 13), (4, 13)), fill=(150, 116, 214, 255))
        for x, y in ((3, 4), (2, 8), (13, 5), (13, 10), (4, 11)): d.point((x, y), fill=(210, 190, 255, 255)); d.point((x + 1, y + 1), fill=(110, 84, 160, 255))
    def blood(d):
        d.rectangle((5, 7, 10, 12), fill=(230, 60, 60, 255))
        for i, h in enumerate((5, 3, 3, 4)): d.line((4 + i * 2 + (i > 0), h, 4 + i * 2 + (i > 0), 7), fill=(255, 150, 140, 255))
        d.line((11, 9, 13, 7), fill=(255, 150, 140, 255)); d.point((7, 14), fill=(230, 60, 60, 255)); d.point((9, 13), fill=(230, 60, 60, 255))
    def crush(d):
        d.rectangle((5, 2, 10, 7), fill=(176, 160, 140, 255)); d.line((5, 2, 10, 2), fill=W)
        for x1, y1, x2, y2 in ((7, 9, 2, 13), (8, 9, 13, 13), (7, 9, 7, 14), (4, 11, 1, 10), (11, 11, 14, 10)): d.line((x1, y1, x2, y2), fill=Y)
    def spring(d):
        for x, y in ((3, 2), (11, 1), (13, 7), (2, 9), (7, 4)): d.line((x, y, x, y + 2), fill=C)
        d.line((8, 14, 8, 8), fill=(110, 210, 110, 255)); d.ellipse((3, 7, 7, 10), fill=(130, 226, 120, 255)); d.ellipse((9, 6, 13, 9), fill=(130, 226, 120, 255))
    def array(d):
        for i in range(8):
            a = math.pi * i / 4; x, y = 7.5 + math.cos(a) * 3, 7.5 + math.sin(a) * 3; d.line((x, y, 7.5 + math.cos(a) * 7, 7.5 + math.sin(a) * 7), fill=W if i % 2 else Y)
        d.ellipse((6, 6, 9, 9), fill=C)
    def star(d):
        d.line((13, 0, 8, 7), fill=Y, width=2); d.line((15, 3, 9, 8), fill=(255, 150, 60, 255)); d.ellipse((3, 6, 9, 12), fill=Y); d.ellipse((4, 7, 8, 11), fill=W); d.line((1, 14, 14, 14), fill=(255, 150, 60, 255))
    def domain(d):
        d.arc((1, 3, 14, 17), 180, 360, fill=W); d.arc((3, 5, 12, 15), 180, 360, fill=C); d.line((0, 12, 15, 12), fill=Y); d.ellipse((6, 7, 9, 10), fill=Y)
    F, O, L = (255, 140, 50, 255), (255, 214, 92, 255), (120, 214, 110, 255)
    def wildfire(d):
        for x, h in ((3, 8), (7, 3), (11, 7)): d.polygon(((x - 2, 14), (x, h), (x + 2, 14)), fill=F); d.line((x, h + 4, x, 13), fill=O)
        d.line((1, 14, 14, 14), fill=L); d.point((5, 4), fill=O); d.point((12, 3), fill=O)
    def magma(d):
        d.polygon(((2, 14), (6, 8), (9, 8), (13, 14)), fill=(120, 84, 66, 255)); d.line((7, 8, 7, 2), fill=F, width=2); d.line((5, 9, 3, 4), fill=O); d.line((10, 9, 12, 4), fill=O); d.line((7, 9, 6, 14), fill=F)
    def bell(d):
        d.polygon(((5, 4), (10, 4), (12, 12), (3, 12)), fill=O); d.line((3, 12, 12, 12), fill=W); d.rectangle((7, 2, 8, 3), fill=O); d.line((6, 5, 5, 11), fill=W); d.rectangle((7, 13, 8, 14), fill=F)
    def mirror(d):
        for i, a in enumerate((-60, -30, 0, 30, 60)): t = math.radians(a - 90); d.line((8, 14, 8 + 12 * math.cos(t), 14 + 12 * math.sin(t)), fill=W if i % 2 else C, width=1)
        d.arc((2, 2, 14, 14), 200, 340, fill=C)
    def tide(d):
        d.arc((0, 6, 8, 14), 180, 340, fill=C, width=2); d.arc((7, 6, 15, 14), 180, 340, fill=C, width=2); d.line((8, 8, 8, 2), fill=L); d.ellipse((4, 2, 7, 4), fill=L); d.ellipse((9, 1, 12, 3), fill=L); d.line((1, 14, 14, 14), fill=L)
    for n, b, f in (("wildfire", (96, 38, 20), wildfire), ("magma_burst", (70, 34, 30), magma), ("golden_bell", (96, 74, 24), bell), ("mirror_blades", (32, 58, 88), mirror), ("verdant_tide", (24, 74, 66), tide)): icon(n, b, f)
    for n, b, f in (("star_fall", (70, 28, 40), star), ("domain", (54, 34, 96), domain), ("mountain_crush", (92, 70, 50), crush), ("spring_rain", (34, 84, 66), spring), ("sword_array", (92, 66, 24), array), ("sword_rain", (36, 60, 120), rain), ("shadow_step", (44, 34, 66), shadow), ("blood_palm", (76, 12, 22), blood), ("qi_palm", (28, 74, 104), palm), ("flash_step", (40, 60, 90), step), ("sword_wave", (50, 52, 96), wave), ("iron_body", (74, 70, 66), iron),
                    ("dragon_uppercut", (120, 40, 30), dragon), ("needle_rain", (36, 70, 60), needles), ("petal_blades", (104, 44, 78), petals), ("lions_roar", (116, 70, 24), roar)):
        icon(n, b, f)

def block_texture(name, img): save(img, f"textures/block/{name}.png")

def loot_self(name): write_json(D + f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "endlessheavens:" + name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

def herbs():
    """Every herb is drawn pixel by pixel: stem, leaves and a flower."""
    def grass(d):
        for x, top, lean in ((3, 7, -1), (5, 4, 0), (8, 2, 0), (10, 5, 1), (12, 8, 1)):
            d.line((x, 15, x + lean, top), fill=(56, 170, 140, 255)); d.point((x + lean, top), fill=(190, 255, 240, 255)); d.point((x + lean, top + 1), fill=(120, 236, 214, 255))
    def orchid(d):
        d.line((8, 15, 8, 6), fill=(74, 128, 92, 255)); d.line((8, 12, 4, 9), fill=(96, 158, 112, 255)); d.line((8, 13, 12, 10), fill=(96, 158, 112, 255))
        for x, y in ((8, 3), (5, 5), (11, 6)): d.ellipse((x - 2, y - 2, x + 1, y + 1), fill=(214, 214, 255, 255)); d.point((x - 1, y - 1), fill=(120, 110, 220, 255)); d.point((x, y - 1), fill=(255, 250, 200, 255))
    def shoot(d):
        for x, top in ((5, 7), (8, 2), (11, 6)):
            d.polygon(((x - 1, 15), (x + 1, 15), (x, top)), fill=(98, 200, 110, 255)); d.line((x, 15, x, top), fill=(190, 246, 170, 255)); d.point((x - 1, 12), fill=(50, 130, 80, 255)); d.point((x + 1, 10), fill=(50, 130, 80, 255))
    def ginseng(d):
        d.line((8, 15, 8, 5), fill=(120, 96, 60, 255))
        for x, y in ((4, 9), (12, 9), (5, 6), (11, 6)): d.line((8, y + 2, x, y), fill=(90, 160, 80, 255), width=2)
        for x, y in ((7, 2), (9, 2), (8, 3), (6, 4), (10, 4), (8, 1)): d.rectangle((x, y, x, y + 1), fill=(236, 80, 70, 255))
        d.line((6, 14, 10, 14), fill=(230, 208, 160, 255)); d.point((5, 15), fill=(230, 208, 160, 255)); d.point((11, 15), fill=(230, 208, 160, 255))
    def lotus(d):
        d.line((8, 15, 8, 9), fill=(96, 50, 44, 255)); d.line((3, 14, 13, 14), fill=(84, 96, 56, 255))
        for dx, top, c in ((-5, 7, (120, 14, 30)), (5, 7, (120, 14, 30)), (-3, 5, (176, 26, 44)), (3, 5, (176, 26, 44)), (0, 3, (226, 60, 74))): d.polygon(((8 + dx, top), (8 + dx // 2 - 1, 11), (8 + dx // 2 + 1, 11)), fill=c + (255,))
        d.point((8, 9), fill=(255, 214, 120, 255))
    def lily(d):
        d.line((8, 15, 8, 7), fill=(92, 80, 60, 255)); d.line((8, 13, 5, 11), fill=(120, 110, 70, 255)); d.line((8, 12, 11, 10), fill=(120, 110, 70, 255))
        d.polygon(((3, 3), (8, 9), (13, 3), (10, 5), (8, 1), (6, 5)), fill=(238, 106, 34, 255)); d.polygon(((6, 5), (8, 8), (10, 5), (8, 3)), fill=(255, 206, 80, 255))
    for name, draw in (("spirit_grass", grass), ("moon_orchid", orchid), ("jade_shoot", shoot), ("cloud_ginseng", ginseng), ("blood_lotus", lotus), ("fire_lily", lily)):
        img, d = canvas(); draw(d); block_texture(name, img)
        write_json(A + f"models/block/{name}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": "endlessheavens:block/" + name}})
        write_json(A + f"blockstates/{name}.json", {"variants": {"": {"model": "endlessheavens:block/" + name}}})
        write_json(A + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "endlessheavens:block/" + name}})
        loot_self(name)
    names = ["endlessheavens:" + n for n in worldgen.HERBS]
    write_json(D + "tags/item/herbs.json", {"values": names})

def ores():
    rng = random.Random(5)
    for name, base, dark in (("spirit_stone_ore", (126, 126, 126), (104, 104, 104)), ("deepslate_spirit_stone_ore", (80, 80, 86), (60, 60, 66))):
        img, d = canvas()
        for x in range(16):
            for y in range(16): d.point((x, y), fill=shade(base if rng.random() < .65 else dark, rng.uniform(.93, 1.07)))
        for x, y in ((3, 3), (10, 2), (6, 8), (12, 9), (3, 12), (9, 13)):
            d.polygon(((x, y - 2), (x + 2, y), (x, y + 2), (x - 2, y)), fill=(38, 150, 170, 255)); d.line((x, y - 1, x + 1, y), fill=(190, 255, 250, 255)); d.point((x - 1, y), fill=(98, 224, 230, 255)); d.point((x, y), fill=(98, 224, 230, 255))
        block_texture(name, img)
        write_json(A + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "endlessheavens:block/" + name}})
        write_json(A + f"blockstates/{name}.json", {"variants": {"": {"model": "endlessheavens:block/" + name}}})
        write_json(A + f"models/item/{name}.json", {"parent": "endlessheavens:block/" + name})
        silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
        write_json(D + f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": "endlessheavens:" + name, "conditions": [silk]},
            {"type": "minecraft:item", "name": "endlessheavens:spirit_stone", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}},
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}]}]}]})
    both = ["endlessheavens:spirit_stone_ore", "endlessheavens:deepslate_spirit_stone_ore"]
    write_json(MC + "tags/block/mineable/pickaxe.json", {"values": both + ["endlessheavens:" + n for n in ("alchemy_cauldron", "spirit_forge", "formation_core", "testing_stone")] + DECO})
    write_json(MC + "tags/block/needs_iron_tool.json", {"values": both})

def egg(name): write_json(A + f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})

def spirit_stone():
    img, d = canvas()
    d.polygon(((7, 1), (12, 5), (11, 12), (7, 15), (3, 11), (3, 5)), fill=(44, 160, 180, 255))
    d.polygon(((7, 1), (12, 5), (8, 7)), fill=(150, 244, 246, 255)); d.polygon(((7, 1), (3, 5), (8, 7)), fill=(210, 255, 252, 255)); d.polygon(((8, 7), (12, 5), (11, 12), (7, 15)), fill=(74, 204, 214, 255))
    d.line((8, 7, 7, 14), fill=(30, 120, 146, 255))
    return img

def beast_core():
    img, d = canvas()
    d.ellipse((2, 2, 13, 13), fill=(110, 24, 34, 255)); d.ellipse((3, 3, 12, 12), fill=(190, 52, 44, 255)); d.ellipse((4, 4, 9, 9), fill=(240, 128, 60, 255)); d.ellipse((5, 5, 7, 7), fill=(255, 232, 170, 255))
    d.arc((4, 5, 12, 13), 20, 160, fill=(94, 18, 40, 255))
    return img

def letter():
    img, d = canvas()
    d.rectangle((2, 4, 13, 12), fill=(238, 228, 200, 255)); d.line((2, 12, 13, 12), fill=(196, 180, 140, 255)); d.line((2, 4, 7, 8), fill=(206, 192, 156, 255)); d.line((13, 4, 8, 8), fill=(206, 192, 156, 255))
    d.ellipse((6, 6, 9, 9), fill=(178, 34, 40, 255)); d.point((7, 7), fill=(236, 110, 100, 255))
    return img

def items():
    item("sect_letter", letter())
    item("spirit_stone", spirit_stone())
    item("beast_core", beast_core())
    for n in ("rogue_cultivator", "spirit_fox", "mist_tiger", "ironback_boar", "qilin"): egg(n)
    item("technique_scroll", scroll((168, 40, 48, 255)))
    item("cultivation_manual", book((58, 84, 122, 255), (214, 178, 88, 255)))

def data():
    def meat(name, *entries):
        write_json(D + f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": i, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}] + ([{"function": "minecraft:furnace_smelt", "conditions": [{"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": True}}}]}] if "pork" in i else [])}]} for i, lo, hi in entries]})
    meat("ironback_boar", ("minecraft:porkchop", 2, 4), ("minecraft:iron_nugget", 2, 7)); meat("mist_tiger", ("minecraft:leather", 1, 3)); meat("spirit_fox", ("minecraft:string", 0, 2)); meat("qilin", ("minecraft:amethyst_shard", 1, 3))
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

def logo():
    """The picture in the mod list."""
    r = random.Random(3); img = Image.new("RGB", (400, 160)); d = ImageDraw.Draw(img)
    for y in range(160): d.line((0, y, 400, y), fill=tuple(int(a + (b - a) * y / 160) for a, b in zip((24, 26, 62), (232, 150, 120))))
    for _ in range(70): d.point((r.randrange(400), r.randrange(80)), fill=(240, 236, 220))
    d.ellipse((270, 14, 350, 94), fill=(250, 236, 200))
    for layer, (c, base, tall) in enumerate((((120, 96, 140), 130, 70), ((70, 62, 104), 145, 60), ((30, 30, 58), 162, 50))):
        for x0 in range(-20, 420, 38):
            w, t = r.randrange(16, 34), r.randrange(tall // 2, tall + 20); x = x0 + r.randrange(14)
            d.polygon(((x - w, 160), (x - w // 2, base - t), (x - w // 4, base - t - 9), (x + w // 4, base - t - 6), (x + w // 2, base - t + 6), (x + w, 160)), fill=c)
        d.rectangle((0, min(159, base + 8), 400, 160), fill=tuple(int(q * .9 + 20) for q in c))
    for x, y, s in ((96, 92, 1), (318, 100, .8)):               # pagodas
        for i in range(4):
            w = (20 - 4 * i) * s; yy = y - i * 13 * s
            d.rectangle((x - w * .6, yy - 7 * s, x + w * .6, yy), fill=(120, 34, 40)); d.polygon(((x - w - 4, yy - 5 * s), (x - w * .5, yy - 12 * s), (x + w * .5, yy - 12 * s), (x + w + 4, yy - 5 * s)), fill=(20, 22, 40))
    d.line((186, 70, 222, 58), fill=(240, 246, 255), width=3); d.rectangle((201, 44, 206, 60), fill=(20, 22, 40)); d.ellipse((200, 37, 207, 45), fill=(20, 22, 40)); d.polygon(((201, 48), (182, 58), (201, 58)), fill=(170, 40, 46))
    img.save("src/main/resources/endlessheavens_logo.png")

if __name__ == "__main__":
    logo()
    own.milestones(lang.add)
    DECO = deco.run(lang.add)
    texts = lang.finish()
    for i, code in enumerate(("en_us", "de_de")):
        write_json(A + f"lang/{code}.json", {k: v[i] for k, v in texts.items()})
    items()
    icons()
    herbs()
    ores()
    data()
    crafts.run(item, canvas, shade, save, loot_self)
    beasts.run(); particles.run(); gui.run(); regalia.run()
    skins.run()
    worldgen.run()
    structures.run()
    spirit.run()
    sites.run(); sites.data(structures.structure_set)
    write_json(D + "tags/worldgen/structure/places.json", {"values": ["endlessheavens:" + n for n in (*structures.STRUCTURES, *sites.PLACES, *sites.ABOVE)]})
    own.run(item, canvas, shade, save, book)
    print(len(texts), "texts")
