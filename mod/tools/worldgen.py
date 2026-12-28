"""Writes the Jianghu world type: terrain, regions, plants and ores. Run through gen_assets.py."""
import copy, glob, json, os, zipfile
from common import D, MC, write_json
M = "endlessheavens:"

# --- Terrain -----------------------------------------------------------------------------------
# Height is written as an offset: 0 means y=128, and each 1.0 is 64 blocks.
def h(y): return round((y - 128) / 64, 4)
def noise(name, xz, y=0.0): return {"type": "minecraft:shifted_noise", "noise": name, "shift_x": "minecraft:shift_x", "shift_y": 0.0, "shift_z": "minecraft:shift_z", "xz_scale": xz, "y_scale": y}
def flat(df): return {"type": "minecraft:flat_cache", "argument": {"type": "minecraft:cache_2d", "argument": df}}
def add(a, b): return {"type": "minecraft:add", "argument1": a, "argument2": b}
def mul(a, b): return {"type": "minecraft:mul", "argument1": a, "argument2": b}
def low(a, b): return {"type": "minecraft:min", "argument1": a, "argument2": b}
def spline(coordinate, *points):
    return {"coordinate": coordinate, "points": [{"location": l, "value": v, "derivative": 0.0} for l, v in points]}

HEAT, WET, HILLS, PILLARS, RIVER = (M + "jianghu/" + n for n in ("heat", "wet", "hills", "pillars", "river"))
T1, T2, V0 = -0.22, 0.24, 0.0      # borders between the regions
EDGE = 0.045                       # half width of the blend

def normal_world():
    """The settings of the normal world, read from the game that Gradle unpacks. They are not part of this project."""
    jars = glob.glob("build/moddev/artifacts/*client-extra*.jar")
    if not jars: raise SystemExit("Run ./gradlew createMinecraftArtifacts first: the settings of the normal world come from the game.")
    with zipfile.ZipFile(jars[0]) as z: return json.loads(z.read("data/minecraft/worldgen/noise_settings/overworld.json"))

def terrain():
    df = D + "worldgen/density_function/jianghu/"
    write_json(df + "heat.json", flat(noise("minecraft:temperature", 0.2)))
    write_json(df + "wet.json", flat(noise("minecraft:vegetation", 0.23)))
    write_json(df + "hills.json", flat(noise(M + "hills", 1.0)))
    write_json(df + "pillars.json", flat(noise(M + "pillars", 1.0)))
    write_json(df + "river.json", flat({"type": "minecraft:abs", "argument": noise(M + "river", 1.0)}))
    for name, octave, amps in (("hills", -7, [1.0, 0.6, 0.35, 0.15]), ("pillars", -6, [1.0, 0.7, 0.2]), ("river", -9, [1.0, 0.5, 0.25])):
        write_json(D + f"worldgen/noise/{name}.json", {"firstOctave": octave, "amplitudes": amps})
    cloud = spline(PILLARS, (-0.4, h(66)), (0.02, h(76)), (0.11, h(146)), (0.28, h(182)), (0.6, h(222)))
    ash = spline(HILLS, (-0.6, h(66)), (0.0, h(72)), (0.3, h(82)), (0.42, h(104)), (0.7, h(112)))
    plum = spline(HILLS, (-0.6, h(65)), (0.0, h(71)), (0.6, h(98)))
    jade = spline(HILLS, (-0.5, h(58)), (-0.14, h(60)), (-0.08, h(66)), (0.1, h(67)), (0.14, h(73)), (0.3, h(74)), (0.34, h(81)), (0.6, h(82)))
    bamboo = spline(HILLS, (-0.6, h(66)), (0.1, h(76)), (0.6, h(92)))
    marsh = spline(HILLS, (-0.6, h(60.5)), (0.0, h(63.4)), (0.6, h(67)))
    def by_wetness(dry, wet): return spline(WET, (V0 - EDGE, dry), (V0 + EDGE, wet))
    land = {"type": "minecraft:spline", "spline": spline(HEAT, (T1 - EDGE, by_wetness(ash, cloud)), (T1 + EDGE, by_wetness(jade, plum)),
                                                       (T2 - EDGE, by_wetness(jade, plum)), (T2 + EDGE, by_wetness(marsh, bamboo)))}
    river = {"type": "minecraft:spline", "spline": spline(RIVER, (0.0, h(54)), (0.022, h(58)), (0.045, h(66)), (0.075, h(110)), (0.12, h(400)))}
    write_json(df + "offset.json", flat(low(land, river)))
    write_json(df + "depth.json", add({"type": "minecraft:y_clamped_gradient", "from_y": -64, "to_y": 320, "from_value": 3.0, "to_value": -3.0}, M + "jianghu/offset"))

    ns = normal_world()
    r = ns["noise_router"]
    r["temperature"], r["vegetation"], r["depth"] = HEAT, WET, M + "jianghu/depth"
    r["initial_density_without_jaggedness"] = add(-0.703125, {"type": "minecraft:clamp", "input": mul(4.0, M + "jianghu/depth"), "min": -64.0, "max": 64.0})
    rough = mul(0.055, {"type": "minecraft:noise", "noise": "minecraft:gravel", "xz_scale": 1.6, "y_scale": 1.6})
    solid = add(M + "jianghu/depth", rough)
    caves = add("minecraft:overworld/caves/spaghetti_2d", "minecraft:overworld/caves/spaghetti_roughness_function")
    inner = {"type": "minecraft:range_choice", "input": M + "jianghu/depth", "min_inclusive": -1000000.0, "max_exclusive": 0.16, "when_in_range": solid,
             "when_out_of_range": low(solid, caves)}
    r["final_density"] = low({"type": "minecraft:squeeze", "argument": mul(0.64, {"type": "minecraft:interpolated", "argument": inner})}, "minecraft:overworld/caves/noodle")

    # Surface: our regions first, everything else as in the normal world.
    def block(name, **p): return {"type": "minecraft:block", "result_state": {"Name": "minecraft:" + name, **({"Properties": p} if p else {})}}
    def when(cond, then): return {"type": "minecraft:condition", "if_true": cond, "then_run": then}
    def seq(*rules): return {"type": "minecraft:sequence", "sequence": list(rules)}
    def biome(*names): return {"type": "minecraft:biome", "biome_is": [M + n for n in names]}
    floor = {"type": "minecraft:stone_depth", "add_surface_depth": False, "offset": 0, "secondary_depth_range": 0, "surface_type": "floor"}
    under = dict(floor, add_surface_depth=True)
    dry = {"type": "minecraft:water", "add_stone_depth": False, "offset": 0, "surface_depth_multiplier": 0}
    def patch(lo, hi=1.8): return {"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": lo, "max_threshold": hi}
    ours = seq(
        when(biome("ashen_wasteland"), seq(when(floor, seq(when(patch(0.35), block("gravel")), when(patch(0.0, 0.18), block("coarse_dirt")), block("tuff"))), when(under, block("tuff")))),
        when(biome("blood_marsh"), seq(when(floor, seq(when(patch(0.1), block("mud")), when(dry, block("grass_block", snowy="false")), block("mud"))), when(under, block("mud")))),
        when(biome("cloud_pillars"), seq(when(floor, seq(when(patch(0.45), block("stone")), when(dry, block("grass_block", snowy="false")), block("gravel"))), when(patch(0.1, 0.3), block("andesite")), block("stone"))),
        when(biome("bamboo_sea"), when(floor, when(dry, when(patch(0.2), block("podzol", snowy="false"))))))
    rules = ns["surface_rule"]["sequence"]
    surface = next(x for x in rules if x.get("if_true", {}).get("type") == "minecraft:above_preliminary_surface")
    surface["then_run"] = seq(ours, surface["then_run"])
    ns["spawn_target"] = [{"temperature": [T1 + EDGE, T2 - EDGE], "humidity": [V0 + EDGE, 0.5], "continentalness": [-2, 2], "erosion": [-2, 2], "weirdness": [-2, 2], "depth": 0.0, "offset": 0.0}]
    write_json(D + "worldgen/noise_settings/jianghu.json", ns)

    def box(t, v): return {"temperature": t, "humidity": v, "continentalness": [-2, 2], "erosion": [-2, 2], "weirdness": [-2, 2], "depth": 0.0, "offset": 0.0}
    cold, mid, hot, dryv, wetv = [-2, T1], [T1, T2], [T2, 2], [-2, V0], [V0, 2]
    preset = {"dimensions": {
        "minecraft:overworld": {"type": "minecraft:overworld", "generator": {"type": "minecraft:noise", "settings": M + "jianghu", "biome_source": {"type": "minecraft:multi_noise", "biomes": [
            {"biome": M + n, "parameters": box(t, v)} for n, t, v in (("ashen_wasteland", cold, dryv), ("cloud_pillars", cold, wetv), ("jade_lakes", mid, dryv),
                                                                     ("plum_valley", mid, wetv), ("blood_marsh", hot, dryv), ("bamboo_sea", hot, wetv))]}}},
        "minecraft:the_end": {"type": "minecraft:the_end", "generator": {"type": "minecraft:noise", "biome_source": {"type": "minecraft:the_end"}, "settings": "minecraft:end"}},
        "minecraft:the_nether": {"type": "minecraft:the_nether", "generator": {"type": "minecraft:noise", "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"}, "settings": "minecraft:nether"}}}}
    write_json(D + "worldgen/world_preset/jianghu.json", preset)
    write_json(MC + "tags/worldgen/world_preset/normal.json", {"values": [M + "jianghu"]})

# --- Plants, trees and ores --------------------------------------------------------------------
HERBS = {"spirit_grass": 5, "moon_orchid": 9, "jade_shoot": 7, "cloud_ginseng": 7, "blood_lotus": 7, "fire_lily": 7, "snow_lotus": 8, "purple_lingzhi": 8, "dragonbeard_fern": 8}   # one patch per this many chunks

def features():
    cf, pf = D + "worldgen/configured_feature/", D + "worldgen/placed_feature/"
    surface = [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]
    for herb, rarity in HERBS.items():
        write_json(cf + herb + ".json", {"type": "minecraft:random_patch", "config": {"tries": 24, "xz_spread": 5, "y_spread": 3, "feature": {
            "feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": {"Name": M + herb}}}},
            "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}, {"type": "minecraft:would_survive", "state": {"Name": M + herb}}]}}]}}})
        write_json(pf + herb + ".json", {"feature": M + herb, "placement": [{"type": "minecraft:rarity_filter", "chance": rarity}] + surface})
    targets = [{"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}, "state": {"Name": M + "spirit_stone_ore"}},
               {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}, "state": {"Name": M + "deepslate_spirit_stone_ore"}}]
    write_json(cf + "spirit_stone_ore.json", {"type": "minecraft:ore", "config": {"size": 6, "discard_chance_on_air_exposure": 0.0, "targets": targets}})
    write_json(pf + "spirit_stone_ore.json", {"feature": M + "spirit_stone_ore", "placement": [{"type": "minecraft:count", "count": 6}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": -48}, "max_inclusive": {"absolute": 72}}}, {"type": "minecraft:biome"}]})
    def state(n, **p): return {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:" + n, **({"Properties": p} if p else {})}}
    # Leaves have to reach above the trunk: it bends flat at the top and would lie bare otherwise.
    crown = {"type": "minecraft:blob_foliage_placer", "radius": 3, "offset": 2, "height": 3}
    loose = {"type": "minecraft:random_spread_foliage_placer", "radius": 3, "offset": 0, "foliage_height": 2, "leaf_placement_attempts": 70}
    def tree(name, log, leaves, height, rand, foliage, count, extra=None):
        write_json(cf + name + ".json", {"type": "minecraft:tree", "config": {"dirt_provider": state("dirt"), "decorators": extra or [], "force_dirt": False, "ignore_vines": True,
            "trunk_provider": state(log, axis="y"), "foliage_provider": state(leaves, **({"distance": "7", "persistent": "true", "waterlogged": "false"} if "leaves" in leaves else {})),
            "trunk_placer": {"type": "minecraft:bending_trunk_placer", "base_height": height, "height_rand_a": rand, "height_rand_b": 0, "min_height_for_leaves": 3, "bend_length": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2}},
            "foliage_placer": foliage,
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1}}})
        write_json(pf + name + ".json", {"feature": M + name, "placement": [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"}, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
            {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}, {"type": "minecraft:biome"}, {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": "minecraft:oak_sapling", "Properties": {"stage": "0"}}}}]})
    tree("cliff_pine", "spruce_log", "spruce_leaves", 5, 2, crown, 5)
    tree("blood_tree", "mangrove_log", "nether_wart_block", 5, 3, crown, 3)
    tree("lake_willow", "oak_log", "azalea_leaves", 4, 2, loose, 1)
    def thin(name, feature, count, *more): write_json(pf + name + ".json", {"feature": feature, "placement": [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"}, *more, {"type": "minecraft:biome"}]})
    ground = {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}
    thin("bamboo_forest", "minecraft:bamboo_some_podzol", 38, ground)
    thin("plum_trees", "minecraft:cherry", 2, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}, {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
         {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": "minecraft:cherry_sapling", "Properties": {"stage": "0"}}}})
    # Outside the Jianghu, normal worlds also get spirit stones and some herbs.
    bm = D + "neoforge/biome_modifier/"
    write_json(bm + "spirit_stones.json", {"type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "features": M + "spirit_stone_ore", "step": "underground_ores"})
    write_json(bm + "herbs_everywhere.json", {"type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "features": [M + "spirit_grass"], "step": "vegetal_decoration"})
    for herb, tag in (("moon_orchid", "is_forest"), ("jade_shoot", "is_jungle"), ("cloud_ginseng", "is_mountain"), ("fire_lily", "is_badlands")):
        write_json(bm + f"herb_{herb}.json", {"type": "neoforge:add_features", "biomes": f"#{M}vanilla_{tag}", "features": [M + herb], "step": "vegetal_decoration"})
    write_json(D + "tags/worldgen/biome/vanilla_is_forest.json", {"values": ["minecraft:" + b for b in ("forest", "birch_forest", "flower_forest", "dark_forest", "cherry_grove")]})
    write_json(D + "tags/worldgen/biome/vanilla_is_jungle.json", {"values": ["minecraft:" + b for b in ("jungle", "bamboo_jungle", "sparse_jungle")]})
    write_json(D + "tags/worldgen/biome/vanilla_is_mountain.json", {"values": ["minecraft:" + b for b in ("meadow", "grove", "windswept_hills", "windswept_forest", "stony_peaks")]})
    write_json(D + "tags/worldgen/biome/vanilla_is_badlands.json", {"values": ["minecraft:" + b for b in ("badlands", "wooded_badlands", "savanna_plateau", "windswept_savanna")]})

# --- Regions -----------------------------------------------------------------------------------
ORES = ["ore_dirt", "ore_gravel", "ore_granite_upper", "ore_granite_lower", "ore_diorite_upper", "ore_diorite_lower", "ore_andesite_upper", "ore_andesite_lower", "ore_tuff", "ore_coal_upper", "ore_coal_lower",
        "ore_iron_upper", "ore_iron_middle", "ore_iron_small", "ore_gold", "ore_gold_lower", "ore_redstone", "ore_redstone_lower", "ore_diamond", "ore_diamond_medium", "ore_diamond_large", "ore_diamond_buried",
        "ore_lapis", "ore_lapis_buried", "ore_copper", "underwater_magma", "disk_sand", "disk_clay", "disk_gravel", "ore_emerald"]
# The order must be the same in every region, so each one picks from this list.
PLANTS = ["minecraft:glow_lichen", M + "cliff_pine", M + "blood_tree", M + "lake_willow", M + "plum_trees", M + "bamboo_forest", "minecraft:flower_cherry", "minecraft:flower_meadow",
          "minecraft:patch_tall_grass_2", "minecraft:patch_grass_plain", "minecraft:patch_dead_bush", "minecraft:patch_waterlily", "minecraft:patch_sugar_cane", "minecraft:seagrass_river"]

def regions():
    beasts = lambda **w: [{"type": M + k, "weight": v, "minCount": 1, "maxCount": 1 if k != "spirit_fox" else 2} for k, v in w.items()]
    animals = lambda *n: [{"type": "minecraft:" + a, "weight": 8, "minCount": 2, "maxCount": 3} for a in n]
    monsters = [("spider", 80, 1, 3), ("zombie", 90, 2, 4), ("skeleton", 90, 2, 4), ("creeper", 80, 1, 2), ("enderman", 8, 1, 1), ("witch", 5, 1, 1)]
    def region(name, temp, rain, sky, fog, water, grass, foliage, plants, creatures, particle=None, music="meadow", tigers=0):
        effects = {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water, "grass_color": grass, "foliage_color": foliage,
                   "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000},
                   "music": {"max_delay": 24000, "min_delay": 12000, "replace_current_music": False, "sound": "minecraft:music.overworld." + music}}
        if particle: effects["particle"] = {"options": {"type": "minecraft:" + particle[0]}, "probability": particle[1]}
        write_json(D + f"worldgen/biome/{name}.json", {"has_precipitation": True, "temperature": temp, "downfall": rain, "effects": effects, "spawn_costs": {},
            "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]},
            "features": [[], ["minecraft:lake_lava_underground"], ["minecraft:amethyst_geode"], ["minecraft:monster_room", "minecraft:monster_room_deep"], [], [],
                         ["minecraft:" + o for o in ORES], [], ["minecraft:spring_water", "minecraft:spring_lava"], [p for p in PLANTS if p.split(":")[1] in plants or p == "minecraft:glow_lichen"] + [M + x for x in HERBS if x in plants and x != "spirit_grass"], ["minecraft:freeze_top_layer"]],
            "spawners": {"ambient": [], "axolotls": [], "misc": [], "water_ambient": [], "underground_water_creature": [], "water_creature": [],
                         "creature": creatures, "monster": [{"type": "minecraft:" + t, "weight": w, "minCount": a, "maxCount": b} for t, w, a, b in monsters] + (beasts(mist_tiger=tigers) if tigers else [])}})
    region("cloud_pillars", 0.45, 0.8, 0x9CC4E4, 0xD9E6EC, 0x5AA6B8, 0x6FA05A, 0x4F8A4A, ("cliff_pine", "patch_grass_plain", "patch_tall_grass_2", "flower_meadow", "cloud_ginseng", "snow_lotus"), animals("goat") + beasts(spirit_fox=5, qilin=1))
    region("bamboo_sea", 0.85, 0.9, 0x8FD0C0, 0xCDE8D0, 0x4FA88C, 0x5FBF4F, 0x54B048, ("bamboo_forest", "patch_grass_plain", "jade_shoot", "purple_lingzhi"), animals("panda", "chicken") + beasts(spirit_fox=4), tigers=60)
    region("plum_valley", 0.6, 0.7, 0x8AC6F0, 0xF2DDE8, 0x5FB7E0, 0x8FC06A, 0xB0CF80, ("plum_trees", "flower_cherry", "patch_grass_plain", "patch_tall_grass_2", "patch_sugar_cane", "seagrass_river", "moon_orchid"), animals("sheep", "rabbit", "cow", "horse") + beasts(spirit_fox=6, ironback_boar=3), music="cherry_grove")
    region("jade_lakes", 0.7, 0.8, 0x7FC8EA, 0xC8E8E4, 0x3FC7A6, 0x6CC26A, 0x72C470, ("lake_willow", "flower_meadow", "patch_grass_plain", "patch_tall_grass_2", "patch_waterlily", "patch_sugar_cane", "seagrass_river", "moon_orchid", "dragonbeard_fern"), animals("cow", "chicken", "sheep") + beasts(ironback_boar=4, qilin=1))
    region("ashen_wasteland", 0.8, 0.1, 0x8C8480, 0xA09690, 0x5A6468, 0x7A7462, 0x7A7462, ("patch_dead_bush", "fire_lily"), beasts(ironback_boar=5), ("white_ash", 0.02), "desert", 20)
    region("blood_marsh", 0.75, 0.9, 0x8A5A5C, 0x7A3E42, 0x8E1F2A, 0x6A4A3A, 0x7A3A34, ("blood_tree", "patch_dead_bush", "patch_waterlily", "patch_grass_plain", "blood_lotus"), [], ("crimson_spore", 0.01), "swamp", 60)
    everywhere = ["ashen_wasteland", "blood_marsh", "cloud_pillars", "bamboo_sea", "plum_valley", "jade_lakes"]
    for tag, names in (("is_overworld", everywhere), ("is_mountain", ["cloud_pillars"]), ("is_forest", ["bamboo_sea", "plum_valley"]), ("has_structure/mineshaft", everywhere), ("has_structure/trial_chambers", everywhere),
                       ("stronghold_biased_to", ["jade_lakes"]), ("has_structure/ruined_portal_standard", ["ashen_wasteland"])):
        write_json(MC + f"tags/worldgen/biome/{tag}.json", {"values": [M + n for n in names]})
    write_json(MC + "tags/worldgen/biome/has_structure/stronghold.json", {"values": [M + n for n in everywhere]})
    write_json(D + "tags/worldgen/biome/thin_qi.json", {"values": [M + "ashen_wasteland"]})
    write_json(D + "tags/worldgen/biome/corrupted_qi.json", {"values": [M + "blood_marsh"]})

def run():
    terrain()
    features()
    regions()
