"""Open Heaven and the small worlds: four lands that each obey one law, a city between them, and the worlds that people make for themselves. Where the lands lie is decided in open/HeavenMap.java. Run through gen_assets.py."""
import math
from common import A, D, write_json
from beasts import Beast, eyes, mix
from mesh import Mesh

M = "endlessheavens:"; B = M + "block/"
KINDS = ["city", "life", "calm", "force", "end"]                          # the order of HeavenMap.Kind
GROUNDS = ["meadow", "lakes", "peaks", "embers"]                          # the order of WorldPart.GROUND

ZERO = ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "initial_density_without_jaggedness", "vein_toggle", "vein_ridged", "vein_gap")
def sky(ambient, effects): return {"ultrawarm": False, "natural": True, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": True, "has_raids": False, "has_skylight": True, "has_ceiling": False, "coordinate_scale": 1.0, "ambient_light": ambient,
    "logical_height": 256, "min_y": 0, "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": M + effects, "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7}, "monster_spawn_block_light_limit": 0}

# --- Land --------------------------------------------------------------------------------------
def terrain():
    write_json(D + "worldgen/noise/heaven.json", {"firstOctave": -7, "amplitudes": [1.0, 0.7, 0.4, 0.2]})
    f = lambda kind: {"type": M + "heaven", "noise": M + "heaven", "kind": kind}
    router = {**{k: 0.0 for k in ZERO}, "temperature": f(True), "final_density": {"type": "minecraft:interpolated", "argument": f(False)}}
    def block(name, **p): return {"type": "minecraft:block", "result_state": {"Name": name if ":" in name else "minecraft:" + name, **({"Properties": p} if p else {})}}
    def when(cond, then): return {"type": "minecraft:condition", "if_true": cond, "then_run": then}
    def seq(*rules): return {"type": "minecraft:sequence", "sequence": list(rules)}
    def biome(*n): return {"type": "minecraft:biome", "biome_is": [M + "heaven_" + k for k in n]}
    def above(y): return {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": 0, "add_stone_depth": False}
    floor = {"type": "minecraft:stone_depth", "add_surface_depth": False, "offset": 0, "secondary_depth_range": 0, "surface_type": "floor"}; under = dict(floor, add_surface_depth=True)
    def patch(lo, hi=9.0, noise="minecraft:surface"): return {"type": "minecraft:noise_threshold", "noise": noise, "min_threshold": lo, "max_threshold": hi}
    dry = above(62); grass = block("grass_block", snowy="false")
    bed = seq(when(floor, seq(when(patch(0.55), block("sea_lantern")), when(patch(-0.1, 0.12), block("sand")), block("calcite"))), when(under, block("calcite")))
    surface = seq(
        when({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, block("bedrock")),
        when(biome("city"), seq(when(dry, seq(when(floor, grass), when(under, block("dirt")))), bed)),
        when(biome("life"), seq(when(dry, seq(when(floor, seq(when(patch(0.3), block("moss_block")), grass)), when(under, block("dirt")))), bed)),
        when(biome("calm"), seq(when(floor, seq(when(patch(0.35), block("quartz_block")), when(patch(-0.5, -0.25), block("sand")), when(dry, seq(when(patch(-0.12, 0.12), grass), block("calcite"))), block("calcite"))), when(under, block("calcite")))),
        when(biome("force"), seq(when(dry, seq(when(floor, seq(when(patch(0.4), block("waxed_exposed_copper")), when(patch(-0.15, 0.1), grass), block("tuff"))), when(under, block("tuff")), when(patch(0.2, 0.3), block("polished_tuff")), block("deepslate", axis="y"))), bed)),
        when(biome("end"), seq(when(dry, seq(when(floor, seq(when(patch(0.35), block("light_gray_concrete_powder")), when(patch(-0.08, 0.1), block("soul_soil")), block("gravel"))), when(under, block("tuff")), block("smooth_basalt"))), bed)),
        bed)
    write_json(D + "worldgen/noise_settings/open_heaven.json", {"aquifers_enabled": False, "ore_veins_enabled": False, "disable_mob_generation": False, "legacy_random_source": False, "sea_level": 63,
        "default_block": {"Name": "minecraft:stone"}, "default_fluid": {"Name": "minecraft:water", "Properties": {"level": "0"}}, "noise": {"min_y": 0, "height": 256, "size_horizontal": 1, "size_vertical": 1}, "noise_router": router, "spawn_target": [], "surface_rule": surface})
    write_json(D + "dimension_type/open_heaven.json", sky(.12, "open_heaven"))
    wide = [-2, 2]; point = lambda t: {"temperature": round(t, 3), "humidity": wide, "continentalness": wide, "erosion": wide, "weirdness": wide, "depth": 0.0, "offset": 0.0}
    write_json(D + "dimension/open_heaven.json", {"type": M + "open_heaven", "generator": {"type": "minecraft:noise", "settings": M + "open_heaven", "biome_source": {"type": "minecraft:multi_noise", "biomes": [
        {"biome": M + "heaven_sea", "parameters": point(-1)}, *({"biome": M + "heaven_" + n, "parameters": point(-.6 + .3 * i)} for i, n in enumerate(KINDS))]}}})
    # The small worlds lie in a void, squares of 2048 blocks: InnerWorld puts one into the square whose biome fits its ground
    write_json(D + "dimension_type/inner_world.json", sky(.18, "inner_world"))
    write_json(D + "worldgen/noise_settings/inner_world.json", {"sea_level": 0, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": {"Name": "minecraft:air"}, "default_fluid": {"Name": "minecraft:air"},
        "noise": {"min_y": 0, "height": 256, "size_horizontal": 2, "size_vertical": 2}, "noise_router": {**{k: 0 for k in ZERO}, "final_density": -1}, "spawn_target": [], "surface_rule": {"type": "minecraft:sequence", "sequence": []}})
    write_json(D + "dimension/inner_world.json", {"type": M + "inner_world", "generator": {"type": "minecraft:noise", "settings": M + "inner_world", "biome_source": {"type": "minecraft:checkerboard", "biomes": [M + "inner_" + k for k in GROUNDS], "scale": 7}}})

def regions():
    write_json(D + "worldgen/configured_feature/heaven_things.json", {"type": M + "heaven_things", "config": {}}); write_json(D + "worldgen/placed_feature/heaven_things.json", {"feature": M + "heaven_things", "placement": []})
    spawners = {"ambient": [], "axolotls": [], "misc": [], "water_ambient": [], "underground_water_creature": [], "water_creature": [], "creature": []}
    def biome(name, air, fog, water, deep, grass, leaves, music, particle=None, features=(), monsters=(), fish=()):
        effects = {"sky_color": air, "fog_color": fog, "water_color": water, "water_fog_color": deep, "grass_color": grass, "foliage_color": leaves, "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000},
                   "music": {"max_delay": 14000, "min_delay": 6000, "replace_current_music": False, "sound": "minecraft:music." + music}}
        if particle: effects["particle"] = {"options": particle[0], "probability": particle[1]}
        write_json(D + f"worldgen/biome/{name}.json", {"has_precipitation": False, "temperature": .7, "downfall": .5, "effects": effects, "spawn_costs": {}, "carvers": {}, "features": list(features), "spawners": {**spawners, "water_ambient": list(fish), "monster": list(monsters)}})
    mote = lambda c, s: {"type": M + "mote", "color": c, "size": s}
    foe = [{"type": M + "rogue_cultivator", "weight": 60, "minCount": 1, "maxCount": 2}]; fish = [{"type": "minecraft:tropical_fish", "weight": 20, "minCount": 4, "maxCount": 8}]
    herbs = [M + h for h in ("spirit_grass", "moon_orchid", "jade_shoot", "cloud_ginseng", "blood_lotus", "snow_lotus", "purple_lingzhi", "dragonbeard_fern")]
    def heaven(name, *look, plants=(), ores=(), monsters=foe, fish=()):
        biome("heaven_" + name, *look, features=[[], [], [], [], [], [], [M + "spirit_stone_rich", M + "radiant_ore", *(M + o for o in ores)], [], [], list(plants), [M + "heaven_things"]], monsters=monsters, fish=fish)
    heaven("sea", 0xF0C880, 0xFFE8C0, 0x58C8D8, 0x2A8CA8, 0x9CC870, 0x8CC070, "overworld.cherry_grove", (mote(0xFFE8B0, .8), .0012), monsters=(), fish=fish)
    heaven("city", 0xF0C880, 0xFFE8C0, 0x58C8D8, 0x2A8CA8, 0xA8CC68, 0xB8C858, "overworld.cherry_grove", plants=[M + "heaven_tree", "minecraft:flower_meadow", "minecraft:patch_grass_plain"], monsters=())
    heaven("life", 0xA8E0A0, 0xE8F8C8, 0x40D8B0, 0x208868, 0x58D068, 0x48C860, "overworld.lush_caves", (mote(0xC8FFB0, 1.0), .004), plants=[M + "heaven_tree", "minecraft:flower_cherry", "minecraft:flower_meadow", "minecraft:patch_tall_grass_2", "minecraft:patch_grass_plain", "minecraft:patch_large_fern", *herbs])
    heaven("calm", 0xB8E0F0, 0xF0F8FF, 0x98DCE8, 0x68B0C8, 0x98C8A8, 0x98C8B0, "overworld.frozen_peaks", (mote(0xFFFFFF, .8), .002), plants=[M + "snow_lotus"], fish=fish)
    heaven("force", 0x6858A8, 0xB8A0D8, 0x6070D0, 0x303878, 0x88A078, 0x88A078, "overworld.stony_peaks", ({"type": "minecraft:electric_spark"}, .0015), plants=[M + "fire_lily"], ores=["star_iron", "star_iron_rich"])
    heaven("end", 0x88807C, 0xB8B0A8, 0x687078, 0x384048, 0x8C8878, 0x8C8878, "nether.soul_sand_valley", ({"type": "minecraft:white_ash"}, .02), ores=["star_iron"])
    for g, water, deep, grass, leaves in (("meadow", 0x48B8E0, 0x286890, 0x78D068, 0x68C860), ("lakes", 0x40D8D0, 0x208890, 0x60C890, 0x58C8A0), ("peaks", 0x5898E0, 0x285088, 0x80B878, 0x68A878), ("embers", 0xC05838, 0x602818, 0xA88050, 0xB86838)):
        biome("inner_" + g, 0xF0C880, 0xFFE8C0, water, deep, grass, leaves, "overworld.cherry_grove" if g != "embers" else "nether.basalt_deltas")

# --- Stones ------------------------------------------------------------------------------------
def ring(m, r, y, thick, tilt=0, way=0, t="g", n=28, x=8, z=8):
    a = Mesh(); p = [(r * math.cos(2 * math.pi * i / n), 0, r * math.sin(2 * math.pi * i / n)) for i in range(n)]
    for i in range(n): a.tube(t, p[i], p[(i + 1) % n], thick, n=5)
    m.add(a.turn("z", tilt).turn("y", way).move(x, y, z))

def stones(loot_self):
    m = Mesh().lathe("s", [(7, 0), (7, 1.6), (5.6, 2.6), (5, 4)], 8, x=8, z=8, cap_top="s"); ring(m, 6.2, 2.4, .35)       # a needle of white stone, wrapped in one long sentence
    def edge(h): return 4 * (1 - .42 * h) * (1 if h < .86 else (1 - h) / .14 * .9 + .1)
    m.loft("s", [[(8 + edge(h) * math.cos(math.radians(a + 40 * h)) * (1.12 if a % 90 else .92), 4 + 42 * h, 8 - edge(h) * math.sin(math.radians(a + 40 * h)) * (1.12 if a % 90 else .92)) for a in range(0, 360, 45)] for h in (i / 14 for i in range(15))], u=(0, 1), v=(0, 1), smooth=False)
    for i in range(46):                                                       # the sentence winds upwards
        h = .05 + .8 * i / 46; a = math.radians(i * 33); r = edge(h) * 1.14 + .25; q = (8 + r * math.cos(a), 4 + 42 * h, 8 - r * math.sin(a)); b = math.radians(i * 33 + 20); m.tube("l", q, (8 + r * math.cos(b), 4 + 42 * h + (.9 if i % 3 else -.5), 8 - r * math.sin(b)), .34, .2, n=4)
    ring(m, 7.2, 30, .3, 14, 20); ring(m, 6.4, 38, .3, -18, 80); m.ball("l", 8, 47, 8, 1.1, n=10, rows=6)
    for i in range(4): a = math.radians(i * 90 + 45); m.crystal("c", 8 + 6 * math.cos(a), 1, 8 + 6 * math.sin(a), 1.1, 6, lean=14, way=-i * 90 - 45)
    m.write("law_stone", {"s": "white_marble", "g": "ingot_gold", "l": "flame", "c": "crystal_2"})
    m = Mesh().lathe("s", [(7, 0), (7, 1.4), (5, 2.6), (3, 4), (2.6, 6), (4.6, 8), (7.2, 10.4), (7.8, 12), (7, 12), (5.4, 10), (2, 8.8), (.01, 8.6)], 20, x=8, z=8); ring(m, 7.5, 12, .5); ring(m, 5.2, 2.6, .3)        # a bowl, and in it something that wants to be a world
    m.ball("w", 8, 18, 8, 4.2, n=18, rows=12); m.ball("e", 8, 18, 8, 4.0, n=8, rows=5)
    for i in range(7): a = math.radians(i * 51); h = (i * 37 % 60 - 28) / 10; q = math.sqrt(4.2 ** 2 - h * h); m.ball("e", 8 + q * math.cos(a), 18 + h, 8 + q * math.sin(a), 1.5, .7, 1.4, n=7, rows=4)
    ring(m, 6.4, 18, .3, 24, 30); ring(m, 7.2, 18, .25, -32, 110)
    for i in range(3): a = math.radians(i * 120 + 10); m.ball("l", 8 + 6.8 * math.cos(a), 18 + 3 * math.cos(2 * a), 8 + 6.8 * math.sin(a), .55, n=7, rows=4)
    for i in range(4): a = math.radians(i * 90); m.tube("l", (8 + 2 * math.cos(a), 9.2, 8 + 2 * math.sin(a)), (8 + .6 * math.cos(a), 13.4, 8 + .6 * math.sin(a)), .35, .1, n=5)
    m.write("world_cradle", {"s": "white_marble", "g": "ingot_gold", "l": "flame", "w": "crystal_0", "e": "minecraft:block/moss_block"})
    for n in ("law_stone", "world_cradle"): write_json(A + f"blockstates/{n}.json", {"variants": {"": {"model": B + n}}})

# --- The Kun -----------------------------------------------------------------------------------
def kun():
    """A whale that has forgotten the sea. Moss grows on its back, and it hums."""
    T, S, W, G, R = (62, 104, 150), (92, 146, 188), (232, 240, 246), (112, 176, 110), (150, 206, 236)
    def paint(k, f, x, y, w, h, r):
        if k == "moss": return mix(G, (180, 220, 130), r.random() * .6) if (x * 7 + y * 3) % 13 else (250, 214, 230)
        if k == "eye": return (18, 22, 34) if 0 < x < w - 1 or w < 3 else W
        if k == "belly": return mix(W, S, .3 if (x if f in ("top", "bottom", "front", "back") else y) % 3 == 0 else .05)
        if k == "fin": return mix(T, R, .75 if (y if f in ("top", "bottom") else x) % 6 == 0 else .15 + .2 * r.random())
        if f == "bottom": return W
        deep = y / max(1, h - 1) if f not in ("top", "bottom") else 0
        if (x * 11 + y * 17) % 41 == 0: return R                               # small lights, like plankton
        return mix(mix(T, S, r.random() * .35), W, max(0, deep - .62) * 1.6)
    b = Beast("cloud_kun", [256, 256], paint)
    b.part("body", [0, 12, 0], (-10, -9, -18, 20, 16, 32, "body"), (-8, 6, -20, 16, 3, 30, "belly"), (-7, -10.5, -12, 14, 2, 20, "moss"), (-7, -8, 14, 14, 12, 10, "body"))
    b.part("head", [0, 12, -18], (-9, -8, -12, 18, 13, 12, "body"), (-7.5, 4, -13, 15, 4, 13, "belly"), (-7, -6.5, -15, 14, 9, 3, "body"), (-9.4, -1, -8, 1, 2, 3, "eye"), (8.4, -1, -8, 1, 2, 3, "eye"))
    b.part("wing_left", [9, 15, -8], (0, -1, -5, 12, 2, 12, "fin"), (12, -.75, -2, 9, 1, 9, "fin"), (21, -.5, 2, 6, 1, 5, "fin"))
    b.part("wing_right", [-9, 15, -8], (-12, -1, -5, 12, 2, 12, "fin"), (-21, -.75, -2, 9, 1, 9, "fin"), (-27, -.5, 2, 6, 1, 5, "fin"))
    b.part("tail0", [0, 9, 23], (-4, -3.5, 0, 8, 7, 12, "body"), (-2.5, -2, 12, 5, 4, 7, "body"), (-15, -.5, 15, 13, 1, 10, "fin"), (2, -.5, 15, 13, 1, 10, "fin"), rot=(6, 0, 0))
    return b

BEASTS = {"cloud_kun": ("Cloud Kun", "Wolkenkun")}

def run(item, loot_self):
    terrain(); regions(); stones(loot_self); k = kun(); k.save(); write_json(A + "models/item/cloud_kun_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    write_json(D + "loot_table/entities/cloud_kun.json", {"type": "minecraft:entity", "pools": []})
