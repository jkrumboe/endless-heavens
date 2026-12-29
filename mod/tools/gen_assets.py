"""Writes language files, item models and textures. Run from the mod folder: python tools/gen_assets.py"""
import math, json, os, random, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import trinkets, mapart, travel_texts, arrays, arrays_texts, arts, clan_texts, clans, city, city_texts, artisan, beasts, crafts, deco, divine, finer, flora, games, gui, hidden, hidden_texts, jianghu, jianghu_texts, keepsakes, lang, more_texts, own, particles, pastimes, regalia, relics, rituals, robe_texts, saga, sigils, sites, skins, openheaven, openheaven_texts, spirit, starsea, starsea_texts, stories, structures, title_texts, wild, wild_texts, heart, heart_texts, worldgen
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

def block_texture(name, img): save(img, f"textures/block/{name}.png")

def loot_self(name): write_json(D + f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "endlessheavens:" + name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

def herbs():
    flora.run()
    for name in flora.HERBS: loot_self(name)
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

def items():
    keepsakes.run(item)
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

def fresh(prefix, table):
    for k in table: assert prefix + k not in lang.T, prefix + k + " is used twice"
    lang.add(prefix, table)

if __name__ == "__main__":
    quick = "texts" in sys.argv   # only names and texts, no pictures and no buildings
    own.milestones(lang.add); travel_texts.run(lang.add); title_texts.run(lang.add); robe_texts.run(lang.add); starsea_texts.run(lang.add); openheaven_texts.run(lang.add); stories.run(lang.add); saga.run(lang.add); artisan.run(lang.add); arrays_texts.run(lang.add); city_texts.run(lang.add); clan_texts.run(lang.add); hidden_texts.run(lang.add); jianghu_texts.run(lang.add); wild_texts.run(lang.add); heart_texts.run(fresh); more_texts.run(lang.add); pastimes.run(lang.add); rituals.run(lang.add); games.run(); egg("bone_cultivator")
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
    beasts.run(); particles.run(); sigils.run(); arts.run(); gui.run(); regalia.run()
    skins.run(); clans.skins(); clans.items(item)
    worldgen.run(); wild.run(item, canvas, loot_self); heart.run(item); divine.run(item)
    structures.run(); jianghu.run(loot_self)
    spirit.run(); starsea.run(item, loot_self); openheaven.run(item, loot_self); relics.run(); robe_texts.data()
    arrays.void(); hidden.data(); mapart.run(); trinkets.run()
    sites.run(); sites.data(structures.salt)
    write_json(D + "tags/worldgen/structure/places.json", {"values": ["endlessheavens:" + n for n in (*structures.STRUCTURES, *sites.ALL)]})
    own.run(item, canvas, shade, save); finer.people(A + "textures/entity/")
    print(len(texts), "texts")
