"""Writes language files, item models and textures. Run from the mod folder: python tools/gen_assets.py"""
import math, json, os, random, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import arrays, arrays_texts, clan_texts, clans, city, city_texts, artisan, beasts, crafts, deco, games, gui, hidden, hidden_texts, jianghu, jianghu_texts, lang, own, particles, pastimes, regalia, relics, rituals, robe_texts, saga, sigils, sites, skins, openheaven, openheaven_texts, spirit, starsea, starsea_texts, stories, structures, wild, wild_texts, heart, heart_texts, worldgen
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
    for name, draw in (("spirit_grass", grass), ("moon_orchid", orchid), ("jade_shoot", shoot), ("cloud_ginseng", ginseng), ("blood_lotus", lotus), ("fire_lily", lily), *wild.new_herbs().items()):
        img, d = canvas(); draw(d); block_texture(name, img)
        write_json(A + f"models/block/{name}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": "endlessheavens:block/" + name}})
        write_json(A + f"blockstates/{name}.json", {"variants": {"": {"model": "endlessheavens:block/" + name}}})
        write_json(A + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "endlessheavens:block/" + name}})
        loot_self(name)
    names = ["endlessheavens:" + n for n in worldgen.HERBS]
    write_json(D + "tags/item/herbs.json", {"values": names})

def ores():
    for name, common, rare in (("spirit_stone_ore", "spirit_stone", None), ("deepslate_spirit_stone_ore", "spirit_stone", None), ("radiant_spirit_stone_ore", "middle_spirit_stone", "high_spirit_stone")):   # the pictures come from wonders.py
        silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
        write_json(D + f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": "endlessheavens:" + name, "conditions": [silk]},
            {"type": "minecraft:item", "name": "endlessheavens:" + common, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}},
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}]}]}] + ([{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "endlessheavens:" + rare}], "conditions": [{"condition": "minecraft:random_chance", "chance": 0.16}, {"condition": "minecraft:inverted", "term": silk}]}] if rare else [])})
    both = ["endlessheavens:spirit_stone_ore", "endlessheavens:deepslate_spirit_stone_ore", "endlessheavens:radiant_spirit_stone_ore"]
    write_json(MC + "tags/block/mineable/pickaxe.json", {"values": both + ["endlessheavens:" + n for n in ("alchemy_cauldron", "spirit_forge", "formation_core", "testing_stone", "chronicle_stele", "array_table", "array", "star_iron_ore", "star_helm", "void_rock", "void_crystal")] + DECO})
    write_json(MC + "tags/block/needs_iron_tool.json", {"values": both + ["endlessheavens:star_iron_ore"]})

def egg(name): write_json(A + f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})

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
    item("beast_core", beast_core())
    for n in ("rogue_cultivator", "spirit_fox", "mist_tiger", "ironback_boar", "qilin"): egg(n)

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

def fresh(prefix, table):
    for k in table: assert prefix + k not in lang.T, prefix + k + " is used twice"
    lang.add(prefix, table)

if __name__ == "__main__":
    quick = "texts" in sys.argv   # only names and texts, no pictures and no buildings
    if not quick: logo()
    own.milestones(lang.add); robe_texts.run(lang.add); starsea_texts.run(lang.add); openheaven_texts.run(lang.add); stories.run(lang.add); saga.run(lang.add); artisan.run(lang.add); arrays_texts.run(lang.add); city_texts.run(lang.add); clan_texts.run(lang.add); hidden_texts.run(lang.add); jianghu_texts.run(lang.add); wild_texts.run(lang.add); heart_texts.run(fresh); pastimes.run(lang.add); rituals.run(lang.add); games.run(); egg("bone_cultivator")
    DECO = deco.run(lang.add)
    texts = lang.finish()
    for i, code in enumerate(("en_us", "de_de")):
        write_json(A + f"lang/{code}.json", {k: v[i] for k, v in texts.items()})
    if quick: sys.exit(print(len(texts), "texts"))
    items()
    herbs()
    ores()
    data()
    crafts.run(item, canvas, shade, save, loot_self); city.run(item, loot_self)
    beasts.run(); particles.run(); sigils.run(); gui.run(); regalia.run()
    skins.run(); clans.skins(); clans.items(item)
    worldgen.run(); wild.run(item, canvas, loot_self); heart.run(item)
    structures.run(); jianghu.run(loot_self)
    spirit.run(); starsea.run(item, loot_self); openheaven.run(item, loot_self); relics.run(); robe_texts.data()
    arrays.void(); hidden.data()
    sites.run(); sites.data(structures.salt)
    write_json(D + "tags/worldgen/structure/places.json", {"values": ["endlessheavens:" + n for n in (*structures.STRUCTURES, *sites.ALL)]})
    own.run(item, canvas, shade, save, book)
    print(len(texts), "texts")
