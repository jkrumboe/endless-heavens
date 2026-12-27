"""The Spirit World: floating islands above a sea of clouds. Run through gen_assets.py."""
import math, random
from PIL import Image
from common import A, D, MC, write_json
from worldgen import M, h, noise, flat, add, mul, low, spline, HERBS as KINDS
from build import *
from structures import throne, library, dormitory, person, wall, entry, pool, scrolls, manuals, STONE, HERB, structure_set, add_structure, GREAT, bed, table

HEAT, WET, MASK, SMALL = (M + "spirit/" + n for n in ("heat", "wet", "mask", "small"))
HILLS = M + "jianghu/hills"
BIOMES = ["heavenly_plains", "maple_sea", "star_forest", "thunder_peaks"]

def high(a, b): return {"type": "minecraft:max", "argument1": a, "argument2": b}
def curve(s): return {"type": "minecraft:spline", "spline": s}

def terrain():
    df = D + "worldgen/density_function/spirit/"
    write_json(df + "heat.json", flat(noise("minecraft:temperature", 0.42))); write_json(df + "wet.json", flat(noise("minecraft:vegetation", 0.42)))
    write_json(df + "mask.json", flat(noise(M + "islands", 1.0))); write_json(df + "small.json", flat(noise(M + "islets", 1.0)))
    write_json(D + "worldgen/noise/islands.json", {"firstOctave": -8, "amplitudes": [1.0, 0.55, 0.3, 0.12]})
    write_json(D + "worldgen/noise/islets.json", {"firstOctave": -6, "amplitudes": [1.0, 0.5, 0.2]})
    plains = spline(HILLS, (-0.6, h(92)), (0.0, h(99)), (0.6, h(110)))
    maple = spline(HILLS, (-0.6, h(92)), (0.0, h(102)), (0.6, h(122)))
    star = spline(HILLS, (-0.5, h(90)), (-0.1, h(96)), (0.0, h(106)), (0.3, h(108)), (0.4, h(118)))
    peaks = spline(HILLS, (-0.5, h(94)), (-0.05, h(104)), (0.1, h(136)), (0.35, h(170)), (0.6, h(196)))
    def by_wet(a, b): return spline(WET, (-0.05, a), (0.05, b))
    inland = spline(HEAT, (-0.05, by_wet(peaks, star)), (0.05, by_wet(maple, plains)))
    top = curve(spline(MASK, (-0.06, h(88)), (0.02, h(92)), (0.18, inland)))
    bottom = curve(spline(MASK, (-0.05, h(110)), (0.0, h(91)), (0.1, h(74)), (0.3, h(52)), (0.7, h(22))))
    small_top = curve(spline(SMALL, (0.3, h(130)), (0.38, h(152)), (0.7, h(160))))
    small_bottom = curve(spline(SMALL, (0.3, h(170)), (0.38, h(150)), (0.55, h(132)), (0.8, h(112))))
    for n, f in (("top", top), ("bottom", bottom), ("small_top", small_top), ("small_bottom", small_bottom)): write_json(df + n + ".json", flat(f))
    height = {"type": "minecraft:y_clamped_gradient", "from_y": -64, "to_y": 320, "from_value": 3.0, "to_value": -3.0}
    rough = mul(0.06, {"type": "minecraft:noise", "noise": "minecraft:gravel", "xz_scale": 1.6, "y_scale": 1.6})
    spikes = mul(0.22, {"type": "minecraft:noise", "noise": M + "pillars", "xz_scale": 3.0, "y_scale": 0.4})
    def island(t, b): return low(add(add(height, M + "spirit/" + t), rough), add(mul(-1.0, add(height, M + "spirit/" + b)), spikes))
    solid = high(island("top", "bottom"), island("small_top", "small_bottom"))
    router = {k: 0.0 for k in ("barrier", "continents", "erosion", "depth", "ridges", "fluid_level_floodedness", "fluid_level_spread", "lava", "vein_gap", "vein_ridged", "vein_toggle", "initial_density_without_jaggedness")}
    router |= {"temperature": HEAT, "vegetation": WET, "final_density": {"type": "minecraft:squeeze", "argument": mul(0.64, {"type": "minecraft:interpolated", "argument": solid})}}

    def block(name, **p): return {"type": "minecraft:block", "result_state": {"Name": "minecraft:" + name, **({"Properties": p} if p else {})}}
    def when(cond, then): return {"type": "minecraft:condition", "if_true": cond, "then_run": then}
    def seq(*rules): return {"type": "minecraft:sequence", "sequence": list(rules)}
    def biome(*n): return {"type": "minecraft:biome", "biome_is": [M + x for x in n]}
    floor = {"type": "minecraft:stone_depth", "add_surface_depth": False, "offset": 0, "secondary_depth_range": 0, "surface_type": "floor"}
    under = dict(floor, add_surface_depth=True)
    def patch(lo, hi=1.8): return {"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": lo, "max_threshold": hi}
    high_up = {"type": "minecraft:y_above", "anchor": {"absolute": 150}, "surface_depth_multiplier": 2, "add_stone_depth": False}
    grass = block("grass_block", snowy="false")
    surface = seq(
        when(biome("thunder_peaks"), seq(when(high_up, seq(when(floor, seq(when(patch(0.1), block("snow_block")), block("calcite"))), block("calcite"))), when(floor, seq(when(patch(0.25), block("stone")), grass)), when(under, block("stone")))),
        when(biome("star_forest"), seq(when(floor, seq(when(patch(0.3), block("podzol", snowy="false")), when(patch(-0.05, 0.06), block("moss_block")), grass)), when(under, block("dirt")))),
        when(biome("maple_sea"), seq(when(floor, seq(when(patch(0.35), block("coarse_dirt")), grass)), when(under, block("dirt")))),
        when(floor, grass), when(under, block("dirt")))
    write_json(D + "worldgen/noise_settings/spirit_world.json", {"aquifers_enabled": False, "ore_veins_enabled": False, "disable_mob_generation": False, "legacy_random_source": False, "sea_level": 0,
        "default_block": {"Name": "minecraft:stone"}, "default_fluid": {"Name": "minecraft:water", "Properties": {"level": "0"}}, "noise": {"min_y": 0, "height": 256, "size_horizontal": 1, "size_vertical": 2},
        "noise_router": router, "spawn_target": [], "surface_rule": surface})
    write_json(D + "dimension_type/spirit_world.json", {"ultrawarm": False, "natural": True, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": True, "has_raids": False, "has_skylight": True, "has_ceiling": False,
        "coordinate_scale": 1.0, "ambient_light": 0.08, "logical_height": 256, "min_y": 0, "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": M + "spirit_world",
        "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7}, "monster_spawn_block_light_limit": 0})
    def box(t, v): return {"temperature": t, "humidity": v, "continentalness": [-2, 2], "erosion": [-2, 2], "weirdness": [-2, 2], "depth": 0.0, "offset": 0.0}
    lo, hi = [-2, 0], [0, 2]
    write_json(D + "dimension/spirit_world.json", {"type": M + "spirit_world", "generator": {"type": "minecraft:noise", "settings": M + "spirit_world", "biome_source": {"type": "minecraft:multi_noise", "biomes": [
        {"biome": M + n, "parameters": box(t, v)} for n, t, v in (("thunder_peaks", lo, lo), ("star_forest", lo, hi), ("maple_sea", hi, lo), ("heavenly_plains", hi, hi))]}}})

def features():
    cf, pf = D + "worldgen/configured_feature/", D + "worldgen/placed_feature/"
    def state(n, **p): return {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:" + n, **({"Properties": p} if p else {})}}
    square, here = {"type": "minecraft:in_square"}, {"type": "minecraft:biome"}
    ground = {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}
    def tree(name, log, leaves, base, rand, radius, foliage, count):
        props = {"distance": "7", "persistent": "true", "waterlogged": "false"} if "leaves" in leaves else {}
        write_json(cf + name + ".json", {"type": "minecraft:tree", "config": {"dirt_provider": state("dirt"), "decorators": [], "force_dirt": False, "ignore_vines": True, "trunk_provider": state(log, axis="y"), "foliage_provider": state(leaves, **props),
            "trunk_placer": {"type": "minecraft:fancy_trunk_placer", "base_height": base, "height_rand_a": rand, "height_rand_b": 0},
            "foliage_placer": {"type": "minecraft:fancy_foliage_placer", "radius": radius, "offset": foliage, "height": foliage},
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "upper_size": 0, "min_clipped_height": 4}}})
        write_json(pf + name + ".json", {"feature": M + name, "placement": [count, square, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}, {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}, here,
            {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": "minecraft:oak_sapling", "Properties": {"stage": "0"}}}}]})
    tree("maple_tree", "dark_oak_log", "oak_leaves", 8, 5, 2, 4, {"type": "minecraft:count", "count": 2})
    tree("star_tree", "stripped_warped_stem", "oak_leaves", 12, 8, 3, 4, {"type": "minecraft:count", "count": 2})
    tree("heaven_tree", "cherry_log", "cherry_leaves", 14, 8, 3, 4, {"type": "minecraft:rarity_filter", "chance": 3})
    # Vanilla's water lakes can look up biomes too far away while a chunk is made, so this uses the pools from lush caves.
    write_json(cf + "spirit_lake.json", {"type": "minecraft:waterlogged_vegetation_patch", "config": {"replaceable": "#minecraft:lush_ground_replaceable", "ground_state": state("clay"), "surface": "floor", "depth": 3, "vertical_range": 5,
        "extra_bottom_block_chance": 0.8, "extra_edge_column_chance": 0.7, "vegetation_chance": 0.12, "xz_radius": {"type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 7},
        "vegetation_feature": {"feature": {"type": "minecraft:simple_block", "config": {"to_place": state("sea_pickle", pickles="2", waterlogged="true")}}, "placement": []}}})
    write_json(pf + "spirit_lake.json", {"feature": M + "spirit_lake", "placement": [{"type": "minecraft:rarity_filter", "chance": 5}, square, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, here]})
    write_json(cf + "crystal_spire.json", {"type": "minecraft:block_column", "config": {"direction": "up", "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}, "prioritize_tip": True, "layers": [
        {"height": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 6}, "provider": state("amethyst_block")}, {"height": 1, "provider": state("amethyst_cluster", facing="up", waterlogged="false")}]}})
    near = {"type": "minecraft:random_offset", "xz_spread": {"type": "minecraft:clamped_normal", "mean": 0.0, "deviation": 1.6, "min_inclusive": -4, "max_inclusive": 4}, "y_spread": 0}
    solid = {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:solid", "offset": [0, -1, 0]}}
    write_json(pf + "crystal_spire.json", {"feature": M + "crystal_spire", "placement": [{"type": "minecraft:rarity_filter", "chance": 7}, square, {"type": "minecraft:count", "count": 14}, near, ground, here, solid]})
    write_json(pf + "spirit_stone_rich.json", {"feature": M + "spirit_stone_ore", "placement": [{"type": "minecraft:count", "count": 16}, square, {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 24}, "max_inclusive": {"absolute": 180}}}, here]})

PLANTS = [M + x for x in ("maple_tree", "star_tree", "heaven_tree", "crystal_spire")] + ["minecraft:flower_cherry", "minecraft:flower_meadow", "minecraft:patch_tall_grass_2", "minecraft:patch_grass_plain", "minecraft:patch_large_fern", "minecraft:patch_waterlily"]

def regions():
    def region(name, temp, sky, fog, water, grass, leaves, plants, herbs, creatures, particle=None):
        spawn = lambda k, w, n=1: {"type": M + k, "weight": w, "minCount": 1, "maxCount": n}
        effects = {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water, "grass_color": grass, "foliage_color": leaves, "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000},
                   "music": {"max_delay": 14000, "min_delay": 6000, "replace_current_music": False, "sound": "minecraft:music.overworld.cherry_grove"}}
        if particle: effects["particle"] = {"options": {"type": "minecraft:" + particle[0]}, "probability": particle[1]}
        write_json(D + f"worldgen/biome/{name}.json", {"has_precipitation": True, "temperature": temp, "downfall": 0.7, "effects": effects, "spawn_costs": {}, "carvers": {}, "features": [[], [M + "spirit_lake"], [], [], [], [],
            ["minecraft:ore_iron_middle", "minecraft:ore_iron_small", "minecraft:ore_gold", "minecraft:ore_diamond_medium", M + "spirit_stone_rich"], [], ["minecraft:spring_water"], [p for p in PLANTS if p.split(":")[1] in plants] + [M + x for x in KINDS if x in herbs], []],
            "spawners": {"ambient": [], "axolotls": [], "misc": [], "water_ambient": [], "underground_water_creature": [], "water_creature": [], "creature": [spawn(k, w, 2) for k, w in creatures],
                         "monster": [spawn("rogue_cultivator", 60, 2), spawn("mist_tiger", 40)]}})
    region("heavenly_plains", 0.7, 0x7EC8F5, 0xE6EEF8, 0x4FD0E0, 0x6FD8A8, 0x7FE0B0, ("heaven_tree", "crystal_spire", "flower_meadow", "flower_cherry", "patch_tall_grass_2", "patch_grass_plain"), ("spirit_grass", "moon_orchid", "cloud_ginseng"), (("spirit_fox", 6), ("qilin", 3)), ("cherry_leaves", 0.0006))
    region("maple_sea", 0.6, 0x8AB8E8, 0xF4E2D0, 0x4FA8D0, 0xC8A850, 0xE0642A, ("maple_tree", "patch_grass_plain", "patch_large_fern"), ("spirit_grass", "fire_lily"), (("spirit_fox", 8), ("ironback_boar", 6)))
    region("star_forest", 0.5, 0x4A5CB8, 0x8A94D8, 0x3A6AE0, 0x3E8A8A, 0x4AC8C0, ("star_tree", "crystal_spire", "patch_grass_plain", "patch_large_fern"), ("spirit_grass", "jade_shoot", "blood_lotus"), (("spirit_fox", 6), ("qilin", 2)), ("end_rod", 0.0008))
    region("thunder_peaks", 0.35, 0x6A78A0, 0xA8B0C8, 0x4A7AB8, 0x7A9A7A, 0x6A8A6A, ("crystal_spire", "patch_grass_plain"), ("cloud_ginseng",), (("ironback_boar", 5),), ("white_ash", 0.004))
    # No vanilla biome tags on purpose: they would bring mineshafts and strongholds up here.

# --- Buildings ---------------------------------------------------------------------------------
HEAVEN = Style("prismarine_brick", "quartz_pillar", "calcite", "birch", base="smooth_quartz", floor="polished_diorite", banner="yellow")

def portal(b, cx, y0, cz, r, frame, gold):
    for x in range(cx - r - 3, cx + r + 4):
        for y in range(1, y0 + r + 4):
            q = math.hypot(x - cx, y - y0)
            for z in (cz - 1, cz, cz + 1):
                if r <= q < r + 2.6: b.set(x, y, z, "gold_block" if z != cz and int(math.degrees(math.atan2(y - y0, x - cx)) + 360) % 45 < gold else b.rng.choice(frame))
                elif q < r and z == cz: b.set(x, y, z, M + "gate_seal")

def heaven_gate():
    b = Build(37, 24, 37, clear=False)
    for x in range(37):
        for z in range(37):
            r = math.hypot(x - 18, z - 18)
            if r > 18: continue
            for y in range(1, 24): b.set(x, y, z, "air")
            b.set(x, 0, z, "gold_block" if abs(r - 13) < .5 and (x + z) % 3 == 0 else "polished_diorite" if abs(r - 13) < .5 or r > 17 else b.rng.choice(["smooth_quartz", "calcite", "quartz_bricks", "calcite"]))
            if r > 17.2 and (abs(x - 18) > 3): b.set(x, 1, z, "quartz_slab", type="bottom", waterlogged="false")
    b.fill(9, 1, 3, 27, 1, 8, "quartz_bricks")
    for x in range(9, 28): b.stairs(x, 1, 9, "quartz_stairs", "north")
    portal(b, 18, 11, 5, 7, ["quartz_bricks", "smooth_quartz", "quartz_block"], 14)
    for a in range(30, 331, 60):
        x, z = round(18 + 15 * math.sin(math.radians(a))), round(18 + 15 * math.cos(math.radians(a)))
        if z < 9: continue
        b.set(x, 1, z, "chiseled_quartz_block"); b.fill(x, 2, z, x, 6, z, "quartz_pillar", axis="y"); b.set(x, 7, z, "chiseled_quartz_block"); b.lantern(x, 8, z, hanging=False)
    return b

def nine_heavens():
    """The palace of the greatest sect anyone from below has ever seen."""
    b = Build(63, 46, 63)
    pave = ["polished_diorite", "smooth_quartz", "calcite", "polished_diorite"]
    b.fill(0, 0, 0, 62, 0, 62, ["grass_block", "grass_block", "moss_block"])
    S = HEAVEN
    wall(b, 2, 1, 2, 60, 60, S, 5)
    b.fill(26, 1, 57, 36, 9, 62, "air"); b.paste(gate(S, 9), 31 - 7, 0, 58)
    b.fill(27, 0, 20, 35, 0, 62, pave); b.fill(12, 0, 30, 50, 0, 50, pave); b.ring(12, 0, 30, 50, 50, "gold_block")
    b.paste(hall(27, 16, S, 7, upper=(4, 5), furnish=throne("nine_heavens", 5, "lantern", "yellow", "quartz")), 16, 0, 3)
    for x in (6, 45):                                          # pagodas
        base = hall(9, 9, S, 4, upper=(1, 3), furnish=library("spirit_hall") if x == 6 else dormitory("yellow")); b.paste(base, x, 0, 6)
        b.fill(x + 6, 15, 12, x + 6, 22, 12, "gold_block")
    b.paste(hall(13, 9, S, 4, furnish=library("sect_library")), 4, 0, 24, 3); b.paste(hall(13, 9, S, 4, furnish=dormitory("white")), 45, 0, 24, 1)
    for x0 in (15, 41):                                         # still pools
        b.fill(x0, 0, 36, x0 + 6, 0, 44, "water", level="0"); b.ring(x0 - 1, 0, 35, x0 + 7, 45, "smooth_quartz")
        b.set(x0 + 2, 1, 38, "lily_pad"); b.set(x0 + 5, 1, 42, "lily_pad")
    for x, z in ((24, 32), (38, 32), (24, 48), (38, 48)):
        b.fill(x, 1, z, x, 7, z, "quartz_pillar", axis="y"); b.set(x, 8, z, "chiseled_quartz_block"); b.set(x, 9, z, "sea_lantern"); b.set(x, 10, z, "quartz_slab", type="bottom", waterlogged="false")
    b.set(31, 1, 34, M + "alchemy_cauldron"); b.set(28, 1, 34, M + "spirit_forge")
    for x, z in ((8, 54), (54, 54), (8, 46), (54, 46)): cherry(b, x, z)
    person(b, 31, 1, 45, "nine_heavens", 1, 4)
    for x, z, r in ((28, 55, 3), (34, 55, 3), (20, 33, 3), (42, 33, 3), (26, 41, 4), (36, 41, 3)): person(b, x, 1, z, "nine_heavens", 0, r)
    return b

def sky_market():
    b = Build(37, 20, 37)
    b.fill(0, 0, 0, 36, 0, 36, ["grass_block", "grass_block", "moss_block"]); S = HEAVEN
    pave = ["polished_diorite", "calcite", "smooth_quartz", "stone_bricks"]
    b.fill(16, 0, 0, 20, 0, 36, pave); b.fill(0, 0, 16, 36, 0, 20, pave); b.fill(11, 0, 11, 25, 0, 25, pave)
    for i, (x, z, t) in enumerate(((1, 1, 0), (24, 1, 0), (1, 24, 2), (24, 24, 2))):
        b.paste(hall(8, 7, S, 4, furnish=(dormitory("yellow"), lambda h, x1, y, z1, x2, z2: (h.set(x1, y, z1, M + "alchemy_cauldron"), h.chest(x2, y, z1, "herbalist")), lambda h, x1, y, z1, x2, z2: (h.set(x1, y, z1, M + "spirit_forge"), h.chest(x2, y, z1, "spirit_hall")), dormitory("light_blue"))[i]), x, 0, z, t)
    for x, z, c in ((12, 13, "yellow"), (24, 13, "light_blue"), (12, 23, "pink"), (24, 23, "lime")):   # stalls
        for a in (x - 1, x + 1): b.fill(a, 1, z, a, 3, z, "birch_fence")
        b.fill(x - 1, 4, z - 1, x + 1, 4, z + 1, c + "_wool"); b.set(x, 1, z, "barrel", facing="up", open="false"); b.lantern(x, 3, z)
    b.fill(17, 1, 17, 19, 1, 19, "smooth_quartz"); b.set(18, 1, 18, "water", level="0"); b.fill(18, 2, 18, 18, 2, 18, "air")
    b.mob(12, 1, 14, M + "merchant"); b.mob(24, 1, 14, M + "merchant"); b.mob(18, 1, 22, M + "merchant", Auctioneer=Byte(1))
    person(b, 14, 1, 20, "nine_heavens", 0, 3); person(b, 22, 1, 17, "nine_heavens", 0, 4)
    for x, z in ((14, 3), (22, 33), (3, 14), (33, 22)): lamp_post(b, x, z)
    return b

def fallen_palace():
    """Whoever lived here was stronger than anyone you know. Something was stronger still."""
    b = Build(41, 22, 41, clear=False)
    old = ["quartz_bricks", "calcite", "smooth_quartz", "diorite", "mossy_cobblestone"]
    for x in range(41):
        for z in range(41):
            r = math.hypot(x - 20, z - 20) + b.rng.random() * 3
            if r > 21: continue
            b.fill(x, 1, z, x, 14, z, "air"); b.set(x, 0, z, b.rng.choice(old) if r < 17 else b.rng.choice(["grass_block", "moss_block", "gravel"]))
    for i in range(6, 35):
        for x, z in ((i, 6), (i, 34), (6, i), (34, i)):
            t = max(0, int(4 + 3 * math.sin(i * .7 + x) + b.rng.random() * 2 - (3 if abs(i - 20) < 4 else 0)))
            if abs(i - 20) < 3: continue
            if t: b.fill(x, 1, z, x, t, z, old)
    for x in (11, 17, 23, 29):
        for z in (11, 17, 23, 29):
            t = b.rng.randrange(1, 9); b.fill(x, 1, z, x, t, z, "quartz_pillar", axis="y")
            if t < 5: b.fill(x + 1, 1, z, x + 1 + t // 2, 1, z, "quartz_pillar", axis="x")
    for t in range(16):                                          # the blade that ended it all
        b.fill(20 + t // 5, 1 + t, 20, 21 + t // 5, 1 + t, 20, "blackstone" if t < 11 else "gold_block" if t == 11 else "crimson_hyphae", **({"axis": "y"} if t > 11 else {}))
    b.fill(17, 11, 20, 26, 11, 20, "gold_block")
    for x, z in ((14, 14), (26, 26)): b.chest(x, 1, z, "spirit_ruin")
    b.chest(20, 1, 23, "spirit_ruin")
    b.mob(20, 1, 15, M + "rogue_cultivator", Realm=5); b.mob(13, 1, 25, M + "rogue_cultivator", Realm=4); b.mob(27, 1, 14, M + "rogue_cultivator", Realm=3)
    return b

def buildings():
    heaven_gate().save(D + "structure/heaven_gate.nbt")
    names = {"nine_heavens": (nine_heavens, ["heavenly_plains", "maple_sea"], 3), "sky_market": (sky_market, ["heavenly_plains", "maple_sea", "star_forest"], 3), "fallen_palace": (fallen_palace, BIOMES, 3)}
    for n, (f, biomes, w) in names.items():
        GREAT[n] = w; add_structure(n, f, 0, 0, biomes, [], "beard_thin"); del GREAT[n]
    structure_set("spirit_places", 15, 7, [(n, w) for n, (_, _, w) in names.items()])
    p = D + "tags/worldgen/structure/places.json"
    import json; d = json.load(open(p, encoding="utf8")); d["values"] += [M + n for n in names if M + n not in d["values"]]; write_json(p, d)
    pill = lambda n, w, lo=1, hi=2: entry(M + n + "_pill", w, lo, hi)
    for n, pools in {"spirit_hall": [pool(3, 5, STONE(5, 6, 16), pill("spirit_ascent", 2), pill("heaven_ward", 2), entry("diamond", 2, 1, 3), HERB("cloud_ginseng", 3, 2, 5))],
                     "spirit_ruin": [pool(3, 6, STONE(5, 8, 24), entry(M + "beast_core", 3, 2, 5), entry("diamond", 3, 2, 5), entry("netherite_scrap", 2, 1, 3), pill("marrow_cleansing", 1), pill("heaven_ward", 2)),
                                     pool(1, 1, entry("golden_apple", 5), *scrolls(3, "star_fall", "sword_array"), *manuals(1, "nine_heavens", "nine_phoenix"))]}.items():
        write_json(D + f"loot_table/chests/{n}.json", {"type": "minecraft:chest", "pools": pools})
    write_json(D + "loot_table/entities/sky_dragon.json", {"type": "minecraft:entity", "pools": [pool(1, 1, entry(M + "cultivation_manual", 1, component={M + "manual": "nine_heavens"})), pool(1, 1, STONE(1, 40, 64)), pool(1, 1, entry(M + "beast_core", 1, 12, 20)), pool(2, 2, *scrolls(1, "star_fall", "sword_array"))]})

# --- The dragon's texture ----------------------------------------------------------------------
def dragon():
    img, r = Image.new("RGBA", (128, 128)), random.Random(4)
    BLUE, DEEP, GOLD, BELLY, MANE = (42, 118, 186), (20, 58, 120), (236, 190, 84), (240, 224, 176), (238, 246, 255)
    def box(u, v, w, h_, d, paint):
        for f, fx, fy, fw, fh in (("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d), ("right", u, v + d, d, h_), ("front", u + d, v + d, w, h_), ("left", u + d + w, v + d, d, h_), ("back", u + 2 * d + w, v + d, w, h_)):
            for x in range(fw):
                for y in range(fh):
                    c = paint(f, x, y, fw, fh)
                    if c and fx + x < 128 and fy + y < 128: k = r.uniform(.93, 1.06); img.putpixel((fx + x, fy + y), tuple(min(255, int(q * k)) for q in c) + (255,))
    def scales(f, x, y, w, h_):
        if f == "bottom" or (f in ("left", "right", "front", "back") and y >= h_ - 2): return BELLY if (x if f == "bottom" else y) % 2 else (216, 190, 130)
        return GOLD if (x + 2 * (y % 2)) % 4 == 0 and y % 3 == 0 else DEEP if (x + y) % 3 == 0 else BLUE
    def skull(f, x, y, w, h_):
        if f in ("left", "right") and 3 <= y <= 4 and (x in (6, 7) if f == "right" else x in (2, 3)): return (255, 236, 90) if y == 3 else (30, 10, 10)
        if f in ("front", "back") and 2 <= y <= 4 and x in (1, 2, 7, 8): return (255, 236, 90) if y == 3 else (30, 10, 10)
        return scales(f, x, y, w, h_)
    solid = lambda c: lambda *a: c
    fin = lambda f, x, y, w, h_: GOLD if f in ("left", "right") and (y > h_ - 3 or x % 3 != y % 3 or y > 1) else (250, 226, 150)
    hair = lambda f, x, y, w, h_: None if f in ("left", "right") and y % 3 == 2 and x < 5 else MANE if (x + y) % 3 else (190, 214, 240)
    box(0, 0, 10, 9, 10, skull); box(0, 20, 7, 4, 10, scales); box(40, 0, 2, 2, 2, solid(GOLD)); box(48, 0, 3, 2, 4, solid(MANE)); box(36, 20, 6, 2, 9, lambda f, x, y, w, h_: (190, 60, 70) if f == "top" else BELLY)
    box(64, 0, 2, 2, 13, lambda f, x, y, w, h_: (250, 236, 200) if (x + y) % 4 else GOLD); box(64, 20, 1, 1, 18, solid(GOLD)); box(0, 36, 1, 12, 10, hair)
    box(24, 36, 8, 8, 8, scales); box(56, 40, 1, 4, 8, fin); box(0, 60, 3, 8, 3, scales); box(14, 60, 4, 2, 5, solid(GOLD)); box(36, 56, 1, 14, 16, hair)
    img.save(A + "textures/entity/sky_dragon.png")

def run():
    terrain(); features(); regions(); buildings(); dragon()
