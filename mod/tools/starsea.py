"""The Star Sea: stars like islands in the dark, docks, the star ship, star iron and two beasts. Where the stars lie is decided in star/StarMap.java. Run through gen_assets.py."""
import math, random
from PIL import Image, ImageDraw
from common import A, D, MC, write_json
from build import Build, Style, MARBLE, gate
from beasts import Beast, eyes, mix
from structures import entry, pool, scrolls, manuals, STONE, HERB
import wonders as V
from mesh import Mesh

M = "endlessheavens:"; B = M + "block/"
KINDS = ["harbour", "verdant", "ember", "frost", "iron", "broken"]        # the order of StarMap.Kind
STAR = Style(M + "azure_tile", M + "gilded_pillar", M + "white_plaster", "dark_oak", base=MARBLE, floor="polished_andesite", lamp=M + "palace_lantern", banner="blue", beam="stripped_warped_hyphae", pave=[M + "white_marble", M + "white_marble", "polished_deepslate", "polished_diorite"])

# --- Land --------------------------------------------------------------------------------------
def terrain():
    write_json(D + "worldgen/noise/stars.json", {"firstOctave": -6, "amplitudes": [1.0, 0.6, 0.3]})
    f = lambda kind: {"type": M + "stars", "noise": M + "stars", "kind": kind}
    router = {k: 0.0 for k in ("barrier", "continents", "erosion", "depth", "ridges", "fluid_level_floodedness", "fluid_level_spread", "lava", "vein_gap", "vein_ridged", "vein_toggle", "initial_density_without_jaggedness", "vegetation")}
    router |= {"temperature": f(True), "final_density": {"type": "minecraft:interpolated", "argument": f(False)}}
    def block(name, **p): return {"type": "minecraft:block", "result_state": {"Name": name if ":" in name else "minecraft:" + name, **({"Properties": p} if p else {})}}
    def when(cond, then): return {"type": "minecraft:condition", "if_true": cond, "then_run": then}
    def seq(*rules): return {"type": "minecraft:sequence", "sequence": list(rules)}
    def biome(n): return {"type": "minecraft:biome", "biome_is": [M + "star_" + n]}
    floor = {"type": "minecraft:stone_depth", "add_surface_depth": False, "offset": 0, "secondary_depth_range": 0, "surface_type": "floor"}
    under = dict(floor, add_surface_depth=True); roof = dict(floor, surface_type="ceiling", add_surface_depth=True)
    def patch(lo, hi=9.0, noise="minecraft:surface"): return {"type": "minecraft:noise_threshold", "noise": noise, "min_threshold": lo, "max_threshold": hi}
    grass = block("grass_block", snowy="false")
    surface = seq(
        when(biome("harbour"), seq(when(floor, grass), when(under, block("dirt")), when(roof, block("calcite")))),
        when(biome("verdant"), seq(when(floor, seq(when(patch(0.35), block("moss_block")), grass)), when(under, block("dirt")), when(roof, block("moss_block")))),
        when(biome("ember"), seq(when(floor, seq(when(patch(0.4), block("magma_block")), when(patch(-0.1, 0.4), block("blackstone")), block("basalt", axis="y"))), when(under, block("blackstone")), when(patch(-0.3, 0.3), block("smooth_basalt")), block("blackstone"))),
        when(biome("frost"), seq(when(floor, seq(when(patch(0.35), block("powder_snow")), when(patch(-0.45, -0.1), block("packed_ice")), block("snow_block"))), when(under, block("snow_block")), when(patch(0.0), block("packed_ice")), block("calcite"))),
        when(biome("iron"), seq(when(floor, seq(when(patch(0.3), block("raw_iron_block")), when(patch(-0.2, 0.05), block("tuff")), block("deepslate", axis="y"))), block("deepslate", axis="y"))),
        when(biome("broken"), seq(when(floor, seq(when(patch(0.3), block("purpur_block")), block("end_stone"))), when(patch(-0.12, 0.12), block("obsidian")), block("end_stone"))))
    write_json(D + "worldgen/noise_settings/star_sea.json", {"aquifers_enabled": False, "ore_veins_enabled": False, "disable_mob_generation": False, "legacy_random_source": False, "sea_level": 0,
        "default_block": {"Name": "minecraft:stone"}, "default_fluid": {"Name": "minecraft:air"}, "noise": {"min_y": 0, "height": 256, "size_horizontal": 1, "size_vertical": 1},
        "noise_router": router, "spawn_target": [], "surface_rule": surface})
    write_json(D + "dimension_type/star_sea.json", {"ultrawarm": False, "natural": True, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": True, "has_raids": False, "has_skylight": True, "has_ceiling": False,
        "coordinate_scale": 1.0, "ambient_light": 0.22, "logical_height": 256, "min_y": 0, "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": M + "star_sea",
        "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7}, "monster_spawn_block_light_limit": 0})
    wide = [-2, 2]
    point = lambda t: {"temperature": round(t, 3), "humidity": wide, "continentalness": wide, "erosion": wide, "weirdness": wide, "depth": 0.0, "offset": 0.0}
    write_json(D + "dimension/star_sea.json", {"type": M + "star_sea", "generator": {"type": "minecraft:noise", "settings": M + "star_sea", "biome_source": {"type": "minecraft:multi_noise", "biomes": [
        {"biome": M + "star_void", "parameters": point(-1)}, *({"biome": M + "star_" + n, "parameters": point(-.6 + .3 * i)} for i, n in enumerate(KINDS))]}}})

def regions():
    cf, pf = D + "worldgen/configured_feature/", D + "worldgen/placed_feature/"
    write_json(cf + "star_things.json", {"type": M + "star_things", "config": {}}); write_json(pf + "star_things.json", {"feature": M + "star_things", "placement": []})
    square, here = {"type": "minecraft:in_square"}, {"type": "minecraft:biome"}
    targets = [{"target": {"predicate_type": "minecraft:tag_match", "tag": M + "star_rock"}, "state": {"Name": M + "star_iron_ore"}}]
    write_json(D + "tags/block/star_rock.json", {"values": ["#minecraft:base_stone_overworld", "minecraft:blackstone", "minecraft:smooth_basalt", "minecraft:basalt", "minecraft:calcite", "minecraft:packed_ice", "minecraft:end_stone", "minecraft:obsidian"]})
    write_json(cf + "star_iron.json", {"type": "minecraft:ore", "config": {"size": 6, "discard_chance_on_air_exposure": 0.0, "targets": targets}})
    height = {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 24}, "max_inclusive": {"absolute": 176}}}
    for n, c in (("star_iron", 5), ("star_iron_rich", 26)): write_json(pf + n + ".json", {"feature": M + "star_iron", "placement": [{"type": "minecraft:count", "count": c}, square, height, here]})
    def region(name, temp, sky, fog, water, grass, leaves, plants=(), ores=("star_iron",), particle=None, lakes=False, snow=False, hunters=60):
        effects = {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water, "grass_color": grass, "foliage_color": leaves, "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000},
                   "music": {"max_delay": 14000, "min_delay": 6000, "replace_current_music": False, "sound": "minecraft:music.end" if name in ("void", "broken") else "minecraft:music.overworld.cherry_grove"}}
        if particle: effects["particle"] = {"options": {"type": "minecraft:" + particle[0]}, "probability": particle[1]}
        monsters = [{"type": M + "rogue_cultivator", "weight": hunters, "minCount": 1, "maxCount": 2}] if hunters else []
        write_json(D + f"worldgen/biome/star_{name}.json", {"has_precipitation": snow, "temperature": temp, "downfall": .5, "effects": effects, "spawn_costs": {}, "carvers": {},
            "features": [[], [M + "spirit_lake"] if lakes else [], [], [], [], [], [M + "spirit_stone_rich", M + "radiant_ore", *(M + o for o in ores)] if name != "void" else [], [], [], list(plants), [M + "star_things"]],
            "spawners": {"ambient": [], "axolotls": [], "misc": [], "water_ambient": [], "underground_water_creature": [], "water_creature": [], "creature": [], "monster": monsters}})
    region("void", .5, 0x0A1030, 0x0C1236, 0x3A6AE0, 0x5AA8A0, 0x5AA8A0, hunters=0)
    region("harbour", .7, 0x2A4A9A, 0x5A78C0, 0x4FA8E0, 0x6FC8B8, 0x7FD0D8, [M + "heaven_tree", "minecraft:flower_meadow", "minecraft:patch_grass_plain"], hunters=0)
    region("verdant", .8, 0x2E8A7A, 0x8AD8B8, 0x3FD0C0, 0x58D890, 0x48E0A0, [M + "star_tree", M + "heaven_tree", "minecraft:flower_cherry", "minecraft:flower_meadow", "minecraft:patch_tall_grass_2", "minecraft:patch_grass_plain", "minecraft:patch_large_fern"]
           + [M + h for h in ("spirit_grass", "moon_orchid", "jade_shoot", "cloud_ginseng", "blood_lotus", "snow_lotus", "purple_lingzhi", "dragonbeard_fern")], particle=("cherry_leaves", .0008), lakes=True)
    region("ember", 2.0, 0x5A1C10, 0x9A4420, 0x7A3020, 0x8A6040, 0xA05030, [M + "fire_lily"], particle=("ash", .02))
    region("frost", -.5, 0x4A78B0, 0xB8D8F0, 0x5AA0E0, 0x90B8B8, 0x90C0C0, [M + "snow_lotus"], particle=("snowflake", .004), snow=True)
    region("iron", .4, 0x3A3450, 0x6A6480, 0x5A5A80, 0x707880, 0x707880, [], ores=("star_iron", "star_iron_rich"), particle=("white_ash", .004))
    region("broken", .5, 0x3A1C5A, 0x7A50A0, 0x8060C0, 0x9080A0, 0x9080A0, [], particle=("reverse_portal", .001))

# --- Docks -------------------------------------------------------------------------------------
def dock(isle=False):
    """Land lies in the north, ships in the east. The middle of the deck is where people arrive."""
    W, L = 25 if isle else 17, 37 if isle else 31; low = 14 if isle else 8        # how far the deck lies above the lowest block
    b = Build(W, low + 18, L, clear=False); c, m, deck = W // 2, L // 2, low - 1; r = b.rng
    for x in range(W):
        for y in range(low, low + 17):
            for z in range(L):
                if abs(x - c) < 9: b.set(x, y, z, "air")
    if isle:                                                                     # its own rock to stand on
        for x in range(W):
            for z in range(L):
                d = math.hypot((x - c) / (W / 2), (z - m) / (L / 2)) + r.uniform(-.05, .05)
                if d >= 1: continue
                for y in range(deck - max(1, int((1 - d * d) * 12)), deck + 1): b.set(x, y, z, "grass_block" if y == deck else r.choice(["stone", "stone", "calcite", "andesite"]), **({"snowy": "false"} if y == deck else {}))
    x1, x2, z1, z2 = c - 5, c + 5, m - 13, m + 13
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            rim = x in (x1, x2) or z == z2; lane = abs(x - c) <= 1
            b.set(x, deck, z, "polished_deepslate" if rim else r.choice(STAR.pave) if lane else r.choice(["warped_planks", "warped_planks", "stripped_warped_hyphae"]), **({"axis": "z"} if False else {}))
            if (x - c) % 4 == 0 and (z - m) % 6 == 0 and not isle:
                for y in range(max(0, deck - 6 + abs(x - c) // 2), deck): b.set(x, y, z, "stripped_warped_stem", axis="y")
    for z in range(z1, z2 + 1, 2 if isle else 1):
        if not isle and (z - m) % 6: b.set(x1, deck - 1, z, "dark_prismarine"); b.set(x2, deck - 1, z, "dark_prismarine")
    for z in range(z1 + 3, z2 + 1):                                              # railings, open where the ship lies
        for x in (x1, x2):
            if x == x2 and m - 1 <= z <= m + 9: continue
            if (z - m) % 6 == 1: b.fill(x, low, z, x, low + 1, z, "polished_deepslate_wall"); b.set(x, low + 2, z, M + "palace_lantern")
            else: b.set(x, low, z, "polished_deepslate_slab", type="bottom", waterlogged="false")
    for x in range(x1, x2 + 1):
        if x not in (x1, x2): b.set(x, low, z2, "polished_deepslate_slab", type="bottom", waterlogged="false")
    g = gate(STAR, 9); ox, oz = c - g.size[0] // 2, z1
    for (x, y, z), v in g.blocks.items():
        if y > 0 and v[0] != "air": b.blocks[x + ox, y + deck, z + oz] = v
    b.set(c, low, m + 9, M + "star_helm")
    for x, z in ((c - 3, m + 9), (c + 3, m + 11), (c - 3, m + 3)): b.set(x, low, z, "barrel", facing="up", open="false")
    b.set(c - 4, low, m + 4, "barrel", facing="north", open="false"); b.set(c - 3, low + 1, m + 9, M + "paper_lantern") if False else None
    return b

# --- Pictures ----------------------------------------------------------------------------------
def textures(item):
    V.ore("star_iron_ore", (74, 72, 92), ((40, 60, 120), (110, 150, 230), (200, 224, 255), (255, 255, 255)), 12)
    write_json(A + "blockstates/star_iron_ore.json", {"variants": {"": {"model": B + "star_iron_ore"}}}); write_json(A + "models/block/star_iron_ore.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + "star_iron_ore"}}); write_json(A + "models/item/star_iron_ore.json", {"parent": B + "star_iron_ore"})
    def iron(d, k):                                                              # a folded bar with a star in it
        P = lambda *p: [(x * k, y * k) for x, y in p]
        d.polygon(P((3, 19), (19, 7), (29, 13), (13, 26)), fill=(34, 42, 76, 255)); d.polygon(P((4, 18.5), (19, 8), (27.6, 13), (13, 23)), fill=(104, 126, 196, 255)); d.polygon(P((4, 18.5), (13, 23), (13, 26), (4, 21)), fill=(58, 70, 122, 255)); d.polygon(P((13, 23), (27.6, 13), (28, 15.5), (13, 26)), fill=(44, 54, 100, 255))
        for i in range(4): d.line(P((7 + i * 3.6, 18.6 - i * 2.4 + .6), (15.4 + i * 3.2, 21.4 - i * 2.2)), fill=(150, 176, 236, 255), width=k // 2)
        d.line(P((4.6, 18.4), (19, 8.4)), fill=(206, 222, 255, 255), width=k // 2)
        x, y = 16.5, 15; d.polygon(P((x, y - 6), (x + 1.3, y - 1.3), (x + 6, y), (x + 1.3, y + 1.3), (x, y + 6), (x - 1.3, y + 1.3), (x - 6, y), (x - 1.3, y - 1.3)), fill=(240, 248, 255, 255)); d.ellipse((x * k - k, y * k - k, x * k + k, y * k + k), fill=(255, 255, 255, 255))
    def pearl(d, k):
        for i in range(24): t = i / 24; q = 12 * (1 - t); d.ellipse(((16 - q - t * 3) * k, (16 - q - t * 3.4) * k, (16 + q - t * 3) * k, (16 + q - t * 3.4) * k), fill=(int(14 + 70 * t), int(12 + 60 * t), int(40 + 150 * t), 255))
        d.arc((6 * k, 6 * k, 26 * k, 26 * k), 20, 150, fill=(150, 120, 255, 255), width=k); d.arc((9 * k, 10 * k, 24 * k, 24 * k), 200, 330, fill=(90, 200, 230, 255), width=k // 2 + 1)
        r = random.Random(4)
        for _ in range(16): a, q = r.uniform(0, 6.28), r.uniform(1, 10); x, y = 16 + math.cos(a) * q, 16 + math.sin(a) * q; s = r.uniform(.25, .6); d.ellipse(((x - s) * k, (y - s) * k, (x + s) * k, (y + s) * k), fill=(230, 240, 255, 255))
        d.ellipse((10 * k, 8 * k, 13.6 * k, 11 * k), fill=(236, 240, 255, 255))
    for n, f in (("star_iron", iron), ("void_pearl", pearl)): V.save(V.paint(32, f, 8), n, V.I); write_json(A + f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + n}})

def ship_textures():
    img = V.ground(64, (22, 30, 62), (54, 74, 128), 91, 9).resize((256, 256)); d = ImageDraw.Draw(img)      # dark blue planks with golden nails
    for y in range(0, 256, 43): d.rectangle((0, y, 255, y + 4), fill=(12, 16, 36, 255)); [d.ellipse((x - 4, y + 9, x + 4, y + 17), fill=(222, 184, 96, 255)) for x in range(18, 256, 54)]
    V.save(img.resize((64, 64), Image.LANCZOS), "star_planks")
    img = Image.new("RGBA", (256, 256), (24, 34, 92, 255)); d = ImageDraw.Draw(img); r = random.Random(8)     # silk like the night
    for y in range(256): c = y / 255; d.line((0, y, 255, y), fill=(int(20 + 60 * c), int(30 + 40 * c), int(90 + 80 * c), 255))
    for _ in range(90): x, y, s = r.randrange(256), r.randrange(256), r.uniform(1, 3.2); d.ellipse((x - s, y - s, x + s, y + s), fill=(255, 246, 214, 255))
    pts = [(52, 60), (96, 40), (130, 84), (180, 70), (206, 122), (160, 150), (150, 204)]; d.line(pts, fill=(240, 208, 128, 255), width=4)
    for x, y in pts: d.ellipse((x - 9, y - 9, x + 9, y + 9), fill=(255, 226, 150, 255)); d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(255, 255, 240, 255))
    for y in range(0, 256, 51): d.rectangle((0, y, 255, y + 6), fill=(196, 150, 70, 255))
    d.rectangle((0, 0, 255, 255), outline=(222, 180, 90, 255), width=8); V.save(img.resize((128, 128), Image.LANCZOS), "star_sail")

def ship():
    """Nine blocks long, with the sails of a junk and fins like a fish."""
    m = V.hull(Mesh(), 150, 46, 17, 17, "h", "p", n=17, thick=1.6)
    def sheet(t, rows):                                                          # a cloth that can be seen from both sides. rows: lines of points
        n, k = len(rows), len(rows[0])
        for i in range(n - 1):
            for j in range(k - 1):
                q = [rows[i][j], rows[i][j + 1], rows[i + 1][j + 1], rows[i + 1][j]]; uv = [(j / (k - 1), i / (n - 1)), ((j + 1) / (k - 1), i / (n - 1)), ((j + 1) / (k - 1), (i + 1) / (n - 1)), (j / (k - 1), (i + 1) / (n - 1))]
                m.face(t, q, uv); m.face(t, [tuple(v + .06 for v in p) for p in q[::-1]], uv[::-1])
    for z, tall, wide in ((-26, 104, 30), (22, 86, 24)):                          # masts and battened sails, bellied by a wind nobody feels
        m.tube("w", (0, 7, z), (0, tall, z), 1.5, .8, n=8); m.ball("k", 0, tall + 1.4, z, 1.7, n=8, rows=5)
        rows = []
        for i in range(7):
            y = tall - 5 - i * (tall - 47) / 6; w = wide * (.55 + .45 * math.sin(math.pi * (.25 + .12 * i))); rows.append([(-w + 2 * w * j / 8, y, z - 2 - 7 * math.sin(math.pi * j / 8) * (.6 + .4 * i / 6)) for j in range(9)])
        sheet("a", rows)
        for row in rows: [m.tube("g", row[j], row[j + 1], .45) for j in range(8)]
    for s in (-1, 1):                                                            # fins
        for z0, l in ((-18, 34), (20, 24)):
            sheet("a", [[(s * (20 + l * t), 9 + 8 * t + 3 * math.sin(3 * t), z0 + (k - .5) * 26 * (1 - .75 * t) + 16 * t) for t in (0, .25, .5, .75, 1)] for k in (0, .33, .66, 1)])
            for k in (0, .33, .66, 1): m.tube("g", (s * 20, 9, z0 + (k - .5) * 26), (s * (20 + l), 17.4, z0 + (k - .5) * 26 * .25 + 16), .6, .3)
    m.box("h", (-13, 7, 44), (13, 22, 62)); m.box("w", (-14.5, 22, 42), (14.5, 23.6, 64)); m.box("l", (-13.1, 11, 48), (13.1, 18, 51)); m.box("l", (-13.1, 11, 55), (13.1, 18, 58))      # the cabin
    for i in range(5): y = 23.6 + i * 1.7; q = 15.5 - i * 3.1; m.box("r", (-q, y, 41 + i * .6), (q, y + 1.8, 65 - i * .6))
    for z in (-12, 0, 12): m.box("w", (-15, 7, z), (15, 9.6, z + 4))
    m.tube("w", (0, 24, -73), (0, 33, -92), 1.6, .7, n=8); m.ball("l", 0, 27, -84, 3.4, n=10, rows=6); m.tube("k", (0, 30, -86), (0, 32, -88), .4)     # the light at the bow
    for s in (-1, 1): m.ball("l", s * 12, 27, 66, 2.4, n=8, rows=5); m.tube("k", (s * 12, 22, 64), (s * 12, 25, 66), .4)
    m.write("star_ship", {"h": "star_planks", "g": "ingot_gold", "p": "boat_deck", "w": "wood_red", "k": "brass", "l": "flame", "a": "star_sail", "r": "star_planks"}, folder="entity", item=False)
    write_json(A + "models/item/star_ship.json", {"parent": M + "entity/star_ship", "display": {"gui": {"rotation": [18, 132, 0], "translation": [1.5, -3.4, 0], "scale": [.1] * 3}, "ground": {"translation": [0, 3, 0], "scale": [.08] * 3}, "fixed": {"scale": [.12] * 3},
        "thirdperson_righthand": {"translation": [0, 2, 0], "scale": [.07] * 3}, "firstperson_righthand": {"rotation": [0, 60, 0], "translation": [0, 2, 0], "scale": [.07] * 3}}})

def helm(loot_self):
    """Rings that turn around a small light: a chart of the sky that is also a wheel."""
    m = Mesh().lathe("d", [(6.4, 0), (6.4, 1.6), (4.6, 2.6), (2.6, 4), (2, 9), (3.4, 11), (4.4, 11.8)], 16, x=8, z=8, cap_top="d")
    def ring(r, tilt, way, t="g", thick=.42):
        a = Mesh(); p = [(r * math.cos(2 * math.pi * i / 22), 0, r * math.sin(2 * math.pi * i / 22)) for i in range(22)]
        for i in range(22): a.tube(t, p[i], p[(i + 1) % 22], thick, n=5)
        m.add(a.turn("z", tilt).turn("y", way).move(8, 20, 8))
    ring(7.4, 0, 0, thick=.55); ring(6.8, 90, 20); ring(6.2, 62, 100); ring(5.4, 28, 210); m.ball("l", 8, 20, 8, 1.9, n=12, rows=7)
    for i, (r, a, y) in enumerate(((3.6, 40, 1), (4.6, 160, -1.4), (5, 280, 1.8))): m.ball("s", 8 + r * math.cos(math.radians(a)), 20 + y, 8 + r * math.sin(math.radians(a)), .6 + .15 * i, n=8, rows=5)
    m.tube("g", (8, 11.6, 8), (8, 13, 8), 1.1, n=8)
    for a in range(0, 360, 45): x, z = 8 + 7.4 * math.cos(math.radians(a)), 8 + 7.4 * math.sin(math.radians(a)); m.tube("g", (x, 20, z), (8 + 9.2 * math.cos(math.radians(a)), 20, 8 + 9.2 * math.sin(math.radians(a))), .5, .35)
    m.write("star_helm", {"d": "star_planks", "g": "ingot_gold", "l": "flame", "s": "crystal_0"})
    write_json(A + "blockstates/star_helm.json", {"variants": {"": {"model": B + "star_helm"}}}); loot_self("star_helm")

# --- Beasts ------------------------------------------------------------------------------------
def ray():
    """Glides between the stars and looks like a piece of them."""
    N, L, E, C = (26, 30, 70), (92, 84, 190), (120, 226, 244), (214, 220, 250)
    def paint(k, f, x, y, w, h, r):
        if k == "head": return eyes(f, x, y, w, h, 1, E, dark=(8, 10, 24)) or mix(N, L, .3)
        if k == "horn": return mix(L, E, .5)
        if k == "tail": return mix(N, E, .8 if (y if f in ("top", "bottom") else x) % 5 == 0 else .1)
        if f == "bottom": return mix(C, L, .25 + .3 * r.random())
        if k == "wing" and f == "top" and (x + y) % 7 == 0: return E
        return (244, 246, 255) if (x * 5 + y * 11) % 29 == 0 else mix(N, L, r.random() * .35 + (.35 if k == "wing" and y % 4 == 0 else 0))
    b = Beast("void_ray", [128, 128], paint)
    b.part("body", [0, 14, 0], (-5, -2, -9, 10, 4, 18, "body"), (-3, -3, -5, 6, 1, 11, "body"))
    b.part("head", [0, 14, -9], (-4, -1.5, -4, 8, 3, 4, "head"), (-5, -1, -8, 1, 1, 5, "horn"), (4, -1, -8, 1, 1, 5, "horn"))
    b.part("wing_left", [5, 14, 0], (0, -1, -8, 7, 2, 15, "wing"), (7, -.75, -5, 6, 1, 11, "wing"), (13, -.5, -1, 5, 1, 7, "wing"))
    b.part("wing_right", [-5, 14, 0], (-7, -1, -8, 7, 2, 15, "wing"), (-13, -.75, -5, 6, 1, 11, "wing"), (-18, -.5, -1, 5, 1, 7, "wing"))
    b.part("tail0", [0, 14, 9], (-.5, -.5, 0, 1, 1, 20, "tail"), (-1.5, -.5, 17, 3, 1, 4, "horn"), rot=(6, 0, 0))
    return b

def lion():
    F, D_, G, S = (44, 50, 104), (26, 28, 62), (246, 206, 110), (240, 244, 255)
    def paint(k, f, x, y, w, h, r):
        if k == "head": return eyes(f, x, y, w, h, 2, G, dark=(10, 10, 26)) or mix(F, G, .15)
        if k == "snout": return D_ if f == "front" and y == 0 and 1 <= x <= w - 2 else mix(F, S, .5)
        if k == "mane": return G if (x * 3 + y * 5) % 4 == 0 else mix((196, 120, 60), G, r.random() * .7)
        if k == "tuft": return G
        if k == "leg": return G if y >= h - 2 else mix(F, D_, y / h)
        return S if (x * 7 + y * 13) % 31 == 0 else mix(F, D_, r.random() * .5 + (.3 if f == "bottom" else 0))
    b = Beast("astral_lion", [128, 128], paint)
    b.part("body", [0, 10, 0], (-5, -5, -10, 10, 10, 20, "body"), (-6.5, -6, -12, 13, 11, 7, "mane"), (-5, -7.5, -11.5, 10, 14, 6, "mane"))
    b.part("head", [0, 6, -12], (-4.5, -5, -6, 9, 9, 7, "head"), (-3, -.5, -9, 6, 4, 3, "snout"), (-7, -6, -2, 14, 10, 4, "mane"), (-5, -8, -2.5, 10, 14, 4, "mane"), (-6, -7, -1.5, 12, 12, 5, "mane"), (-6, -8.5, -3, 3, 3, 1, "body"), (3, -8.5, -3, 3, 3, 1, "body"))
    b.legs(3.2, 15, -7, 7.5, 4, 9, 4)
    b.part("tail0", [0, 7, 9.5], (-1, -1, 0, 2, 2, 12, "body"), (-2, -2, 12, 4, 4, 5, "tuft"), rot=(-24, 0, 0))
    return b

BEASTS = {"void_ray": ("Void Ray", "Leerenrochen"), "astral_lion": ("Astral Lion", "Sternenlöwe")}

def data():
    write_json(D + "loot_table/blocks/star_iron_ore.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": M + "star_iron_ore", "conditions": [{"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}]},
        {"type": "minecraft:item", "name": M + "star_iron", "functions": [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}]}]}]})
    for n, chance in (("void_ray", .5), ("astral_lion", .8)):
        write_json(D + f"loot_table/entities/{n}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance", "chance": chance}], "entries": [{"type": "minecraft:item", "name": M + "void_pearl"}]}]})
    write_json(D + "recipe/star_ship.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" W ", "IBI", "PIP"], "key": {"W": {"tag": "minecraft:wool"}, "I": {"item": M + "star_iron"}, "B": {"item": M + "dragon_boat"}, "P": {"item": M + "void_pearl"}}, "result": {"id": M + "star_ship", "count": 1}})

def pictures(item, loot_self):
    textures(item); ship_textures(); ship(); helm(loot_self)
    for b in (ray(), lion()): b.save(); write_json(A + f"models/item/{b.name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})

def run(item, loot_self):
    terrain(); regions(); dock().save(D + "structure/star_dock.nbt"); dock(True).save(D + "structure/star_dock_isle.nbt"); pictures(item, loot_self); data()
