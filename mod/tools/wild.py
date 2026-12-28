"""The wild: six more beasts, nests, herbs with age, vein stones and the bath tub. Run through gen_assets.py."""
import math, random
from PIL import Image, ImageDraw
from common import A, D, write_json
from beasts import Beast, eyes, mix
from workshop import box
import quality
M = "endlessheavens:"; B = M + "block/"; T = A + "textures/block/"

# --- Beasts. North is in front, 24 is the ground, up is negative. ---

def tortoise():
    S, L, G, D_, X = (70, 96, 92), (150, 206, 204), (206, 232, 226), (40, 58, 60), (112, 134, 104)
    def paint(k, f, x, y, w, h, r):
        if k in ("shell", "dome", "top"):
            if f in ("top", "bottom"): u, v = (x % 5, y % 5)
            else: u, v = (x % 5, y % 3)
            edge = u == 0 or v == 0
            if f == "bottom": return mix(X, (190, 180, 140), .6)
            return D_ if edge else mix(L, G, .9 if u == 2 and v in (1, 2) else r.random() * .5) if f == "top" or k != "shell" else mix(S, L, .35)
        if k == "head": return eyes(f, x, y, w, h, 1, (240, 214, 110), dark=(20, 28, 30)) or mix(X, S, r.random() * .5)
        if k == "leg": return (206, 198, 160) if y >= h - 1 and f == "front" and x % 2 == 0 else mix(X, S, r.random() * .6 + (.2 if (x + y) % 3 == 0 else 0))
        return mix(X, S, r.random() * .5)
    b = Beast("mirror_tortoise", [128, 96], paint)
    b.part("body", [0, 16, 0], (-8, -2, -9, 16, 4, 18, "shell"), (-7, -5, -7, 14, 3, 14, "dome"), (-4, -7, -4, 8, 2, 8, "top"))
    b.part("head", [0, 16, -9], (-2.5, -2.5, -6, 5, 5, 7, "head"))
    b.legs(6, 18, -6, 6, 4, 6, 4)
    b.part("tail0", [0, 17, 9], (-1, -1, 0, 2, 2, 5, "tail"), rot=(-20, 0, 0))
    return b

def crane():
    W, K, R, Y, G = (248, 248, 244), (38, 40, 52), (206, 44, 48), (214, 196, 120), (196, 204, 210)
    def paint(k, f, x, y, w, h, r):
        if k == "beak": return Y
        if k == "head": return R if f == "top" else eyes(f, x, y, w, h, 1, (60, 40, 30)) or (K if y >= h - 1 else W)
        if k == "neck": return K if y > h * .35 and f != "back" else W
        if k == "leg": return K if y % 4 else (70, 72, 84)
        if k == "fold": return K if (x if f in ("right", "left") else y) >= (w if f in ("right", "left") else h) - 5 and f != "front" else mix(W, G, .6 if y % 3 == 2 else 0)
        if k == "wing": return K if (x > w - 5 if f in ("top", "bottom") else False) or f in ("top", "bottom") and y > h - 3 else mix(W, G, .7 if x % 3 == 2 else 0)
        if k == "wing_r": return K if (x < 4 if f in ("top", "bottom") else False) or f in ("top", "bottom") and y > h - 3 else mix(W, G, .7 if x % 3 == 0 else 0)
        if k == "tail": return K if (y if f in ("top", "bottom") else 9) > 3 else W
        return mix(W, G, .5 if f == "bottom" else r.random() * .25)
    b = Beast("cloud_crane", [128, 64], paint)
    b.part("body", [0, 10, 0], (-3, -3, -6, 6, 6, 12, "body"))
    b.part("neck", [0, 9, -5], (-1, -10, -1, 2, 11, 2, "neck"), rot=(18, 0, 0))
    b.part("head", [0, -.5, -8], (-1.5, -2, -3, 3, 3, 4, "head"), (-.5, -1, -8, 1, 1, 5, "beak"))
    b.legs(1.6, 13, 1, 1, 1, 11, 1)
    b.parts = [p for p in b.parts if not p["name"].startswith("leg_back")]   # two legs are enough
    b.part("folded", [0, 8, 0], (3, -1.5, -5, 1, 5, 13, "fold"), (-4, -1.5, -5, 1, 5, 13, "fold"))
    b.part("wing_left", [3, 8, -1], (0, -.5, -4, 17, 1, 8, "wing"))
    b.part("wing_right", [-3, 8, -1], (-17, -.5, -4, 17, 1, 8, "wing_r"))
    b.part("tail0", [0, 8.5, 5.5], (-2, -.5, 0, 4, 1, 6, "tail"), rot=(-12, 0, 0))
    return b

def deer():
    N, L, S, A_, C = (74, 84, 128), (176, 186, 220), (250, 240, 190), (206, 226, 255), (226, 230, 246)
    def paint(k, f, x, y, w, h, r):
        if k == "antler": return mix(A_, (255, 255, 235), .8 if y % 3 == 0 else .2)
        if k == "head": return eyes(f, x, y, w, h, 2, (180, 220, 255), dark=(18, 20, 34)) or (S if f == "front" and y == 0 and x in (w // 2 - 1, w // 2) else mix(N, L, .25))
        if k == "snout": return (30, 30, 44) if f == "front" and y == 0 else C
        if k == "ear": return N
        if k == "leg": return (40, 42, 62) if y >= h - 2 else mix(N, L, .15 + .5 * (y / h))
        if k == "tail": return C
        if f == "bottom" or f in ("left", "right", "front") and y > h - 3: return C
        star = (x * 7 + y * 11) % 23 == 0
        return S if star else mix(N, L, r.random() * .18 + (.12 if f != "top" else 0))
    b = Beast("star_deer", [128, 64], paint)
    b.part("body", [0, 9, 0], (-3.5, -4, -8, 7, 8, 16, "body"))
    b.part("neck", [0, 7, -6], (-1.5, -9, -2, 3, 11, 4, "body"), rot=(24, 0, 0))
    b.part("head", [0, -1.5, -9.5], (-2.5, -3, -4, 5, 5, 6, "head"), (-1.5, -.5, -7, 3, 2, 3, "snout"), (-5, -4, 0, 3, 2, 1, "ear"), (2, -4, 0, 3, 2, 1, "ear"),
           (1, -8, 0, 1, 5, 1, "antler"), (-2, -8, 0, 1, 5, 1, "antler"), (2, -11, 1, 1, 5, 1, "antler"), (-3, -11, 1, 1, 5, 1, "antler"), (3, -9, 0, 3, 1, 1, "antler"), (-6, -9, 0, 3, 1, 1, "antler"),
           (5, -12, 0, 1, 3, 1, "antler"), (-6, -12, 0, 1, 3, 1, "antler"), (3, -13, 2, 1, 3, 1, "antler"), (-4, -13, 2, 1, 3, 1, "antler"))
    b.legs(2.3, 13, -6, 6.5, 2, 11, 2)
    b.part("tail0", [0, 6, 8], (-1, 0, 0, 2, 4, 1, "tail"), rot=(24, 0, 0))
    return b

def hare():
    W, P, G, J = (242, 244, 250), (238, 186, 196), (196, 204, 226), (120, 232, 214)
    def paint(k, f, x, y, w, h, r):
        if k == "head": return eyes(f, x, y, w, h, 1, (226, 70, 86), dark=(96, 20, 34)) or (P if f == "front" and y == h - 2 and x in (w // 2 - 1, w // 2) else J if f == "front" and y == 0 and x in (w // 2 - 1, w // 2) else W)
        if k == "ear": return P if f == "front" and 0 < y < h - 1 and w > 1 and x == w // 2 - (w > 2) else G if y == 0 else W
        if k == "tail": return W
        return mix(W, G, r.random() * .5 + (.3 if f == "bottom" else 0))
    b = Beast("moon_hare", [64, 32], paint)
    b.part("body", [0, 19.5, 0], (-2.5, -2.5, -3, 5, 5, 7, "body"), (-3, -2, 0, 6, 5, 4, "body"))
    b.part("head", [0, 17, -3], (-2.5, -3, -3, 5, 4, 4, "head"), (-2.4, -9, 0, 2, 6, 1, "ear"), (.4, -9, 0, 2, 6, 1, "ear"))
    b.legs(1.6, 21, -2, 2.5, 2, 3, 2)
    b.part("tail0", [0, 18.5, 4], (-1, -1, 0, 2, 2, 2, "tail"))
    return b

def wolf():
    F, D_, I, E = (212, 226, 242), (92, 114, 150), (246, 250, 255), (110, 220, 255)
    def paint(k, f, x, y, w, h, r):
        if k == "head": return eyes(f, x, y, w, h, 2, E, dark=(16, 24, 44)) or (D_ if f == "top" or f in ("left", "right") and y < 2 else E if f == "front" and y == 0 and x in (w // 2 - 1, w // 2) else F)
        if k == "snout": return (26, 30, 44) if f == "front" and y == 0 else I
        if k == "ear": return D_
        if k == "mane": return mix(D_, F, .8 if (x * 3 + y * 2) % 5 == 0 else r.random() * .3)
        if k == "leg": return I if y >= h - 3 else mix(F, D_, .3)
        if k == "tail": t = (y if f in ("top", "bottom") else 6) / 12; return mix(D_, I, t)
        if f == "bottom": return I
        return mix(D_, F, r.random() * .25 + (0 if f == "top" else min(1, y / h * 1.4)))
    b = Beast("frost_wolf", [128, 64], paint)
    b.part("body", [0, 11.5, 0], (-3.5, -3.5, -3, 7, 7, 12, "body"), (-4.5, -4.5, -9, 9, 9, 7, "mane"))
    b.part("head", [0, 9, -8.5], (-3.5, -4, -5, 7, 6, 6, "head"), (-1.5, -1, -9, 3, 3, 4, "snout"), (-3.5, -7, -1, 2, 3, 1, "ear"), (1.5, -7, -1, 2, 3, 1, "ear"))
    b.legs(2.6, 15, -5.5, 7, 3, 9, 3)
    b.part("tail0", [0, 9.5, 8.5], (-1.5, -1.5, 0, 3, 3, 11, "tail"), rot=(-38, 0, 0))
    return b

def serpent():
    R, K, G, Y = (146, 34, 40), (40, 24, 30), (226, 176, 92), (250, 214, 90)
    def paint(k, f, x, y, w, h, r):
        if k == "head": return eyes(f, x, y, w, h, 0, Y, dark=(16, 8, 10)) or (G if f == "top" and (x == w // 2 or y == 0) else mix(R, K, .3 if (x + y) % 3 == 0 else 0))
        if k == "horn": return G
        if k == "tongue": return (230, 60, 90)
        if f == "bottom": return mix(G, (240, 220, 170), .5)
        if f in ("left", "right") and y >= h - 1: return G
        d = abs((y if f == "top" else x) % 6 - 3) + (abs(x - w // 2) if f == "top" else y)
        return K if d % 5 == 0 else mix(R, K, r.random() * .25)
    b = Beast("marsh_serpent", [128, 96], paint)
    b.part("head", [0, 14, -12], (-3, -2, -7, 6, 4, 8, "head"), (2, -4, -1, 1, 2, 3, "horn"), (-3, -4, -1, 1, 2, 3, "horn"), (-.5, .5, -10, 1, 1, 3, "tongue"))
    b.part("neck", [0, 21, -9], (-2.5, -9, -2, 5, 10, 5, "body"), rot=(18, 0, 0))
    for i in range(7): s = (6, 7, 7, 6, 5, 4, 2)[i]; b.part(f"seg{i}", [0, 24 - s / 2, -8 + i * 7], (-s / 2, -s / 2, -1, s, s, 8, "body"))
    return b

BEASTS = {"mirror_tortoise": ("Mirror Tortoise", "Spiegelschildkröte"), "cloud_crane": ("Cloud Crane", "Wolkenkranich"), "star_deer": ("Star Deer", "Sternhirsch"), "moon_hare": ("Moon Hare", "Mondhase"),
          "frost_wolf": ("Frost Wolf", "Frostwolf"), "marsh_serpent": ("Marsh Serpent", "Sumpfschlange")}

# --- Herbs: three new ones, and what age does to all of them ---

def new_herbs():
    def lotus(d):
        d.line((8, 15, 8, 8), fill=(96, 140, 124, 255))
        for x, y in ((3, 13), (13, 13), (5, 15), (11, 15)): d.line((8, 14, x, y), fill=(120, 170, 150, 255))
        for dx, top, c in ((-6, 6, (178, 208, 236)), (6, 6, (178, 208, 236)), (-4, 3, (214, 232, 250)), (4, 3, (214, 232, 250)), (0, 1, (250, 252, 255))): d.polygon(((8 + dx, top), (8 + dx // 2 - 2, 10), (8 + dx // 2 + 2, 10)), fill=c + (255,))
        d.point((8, 9), fill=(150, 236, 255, 255)); d.point((7, 9), fill=(255, 236, 160, 255))
    def lingzhi(d):
        d.line((8, 15, 8, 8), fill=(120, 70, 60, 255), width=2); d.line((8, 12, 4, 9), fill=(120, 70, 60, 255))
        for x, y, w in ((8, 5, 6), (4, 8, 3)):
            d.ellipse((x - w, y - 2, x + w, y + 2), fill=(112, 52, 128, 255)); d.arc((x - w, y - 2, x + w, y + 2), 0, 180, fill=(232, 196, 120, 255)); d.line((x - w + 2, y - 1, x + w - 3, y - 1), fill=(176, 100, 190, 255))
    def beard(d):
        d.line((8, 15, 8, 3), fill=(36, 104, 84, 255))
        for i, y in enumerate((4, 6, 8, 10, 12)):
            w = 3 + i
            for s in (-1, 1): d.line((8, y, 8 + s * w // 2, y - 1), fill=(66, 160, 118, 255)); d.line((8 + s * w // 2, y - 1, 8 + s * w, y + 2), fill=(66, 160, 118, 255)); d.point((8 + s * w, y + 2), fill=(250, 214, 110, 255))
        d.point((8, 2), fill=(250, 214, 110, 255))
    return {"snow_lotus": lotus, "purple_lingzhi": lingzhi, "dragonbeard_fern": beard}

HERBS = {"snow_lotus": ("Snow Lotus", "Schneelotus"), "purple_lingzhi": ("Purple Lingzhi", "Purpur-Lingzhi"), "dragonbeard_fern": ("Dragonbeard Fern", "Drachenbartfarn")}
RARITY = {"snow_lotus": 8, "purple_lingzhi": 8, "dragonbeard_fern": 8}

def aged(name):
    """A herb that has seen centuries: deeper colours, a rim of gold, and in the end threads of light."""
    young = Image.open(T + name + ".png").convert("RGBA")
    for age in (1, 2, 3):
        r = random.Random(name + str(age)); img = young.copy(); px = img.load(); old = young.load()
        for x in range(16):
            for y in range(16):
                c = old[x, y]
                if c[3] == 0: continue
                rim = any(not (0 <= x + a < 16 and 0 <= y + b < 16) or old[x + a, y + b][3] == 0 for a, b in ((0, -1), (1, 0), (-1, 0)))
                deep = tuple(int(max(0, min(255, (v - 128) * (1 + .1 * age) + 128 - 5 * age))) for v in c[:3])
                gold = (.0, .22, .5)[age - 1] if rim else 0
                px[x, y] = tuple(int(v) for v in mix(deep, (255, 222, 128), gold)) + (255,)
        free = [(x, y) for x in range(1, 15) for y in range(0, 13) if old[x, y][3] == 0]
        for x, y in r.sample(free, (0, 3, 8)[age - 1]): px[x, y] = (255, 240, 180, 255) if r.random() < .6 else (160, 255, 226, 255)
        img.save(T + f"{name}_{age}.png")

def herbs():
    for name in [*OLD, *HERBS]:
        aged(name)
        for age, size in ((1, 17), (2, 20), (3, 24)):
            lo, hi = 8 - size / 2, 8 + size / 2
            face = lambda a, b: {"from": a, "to": b, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": False}, "shade": False}
            flat = {"uv": [0, 0, 16, 16], "texture": "#cross"}
            write_json(A + f"models/block/{name}_{age}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"cross": B + f"{name}_{age}", "particle": B + f"{name}_{age}"},
                "elements": [{**face([lo, 0, 8], [hi, size, 8]), "faces": {"north": flat, "south": flat}}, {**face([8, 0, lo], [8, size, hi]), "faces": {"west": flat, "east": flat}}]})
            write_json(A + f"models/item/{name}_{age}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": B + f"{name}_{age}"}})
        write_json(A + f"blockstates/{name}.json", {"variants": {f"age={a}": {"model": B + name + (f"_{a}" if a else "")} for a in range(4)}})
        write_json(A + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": B + name}, "overrides": [{"predicate": {M + "age": a / 10}, "model": M + f"item/{name}_{a}"} for a in (1, 2, 3)]})
OLD = ("spirit_grass", "moon_orchid", "jade_shoot", "cloud_ginseng", "blood_lotus", "fire_lily")

def growing():
    write_json("src/main/resources/data/minecraft/tags/entity_type/can_breathe_under_water.json", {"values": [M + "mirror_tortoise"]})
    bm = D + "neoforge/biome_modifier/"
    for herb, tag in (("snow_lotus", "is_snowy"), ("purple_lingzhi", "is_forest"), ("dragonbeard_fern", "is_wet")):
        write_json(bm + f"herb_{herb}.json", {"type": "neoforge:add_features", "biomes": f"#{M}vanilla_{tag}", "features": [M + herb], "step": "vegetal_decoration"})
    write_json(D + "tags/worldgen/biome/vanilla_is_snowy.json", {"values": ["minecraft:" + b for b in ("snowy_plains", "snowy_taiga", "snowy_slopes", "grove", "ice_spikes")]})
    write_json(D + "tags/worldgen/biome/vanilla_is_wet.json", {"values": ["minecraft:" + b for b in ("swamp", "mangrove_swamp", "river", "lush_caves")]})
    write_json(D + "worldgen/configured_feature/nest.json", {"type": M + "nest", "config": {}})
    write_json(D + "worldgen/placed_feature/nest.json", {"feature": M + "nest", "placement": [{"type": "minecraft:rarity_filter", "chance": 40}, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]})
    write_json(bm + "nests.json", {"type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "features": M + "nest", "step": "vegetal_decoration"})
    write_json(bm + "nests_above.json", {"type": "neoforge:add_features", "biomes": [M + b for b in ("heavenly_plains", "maple_sea", "star_forest", "thunder_peaks")], "features": M + "nest", "step": "vegetal_decoration"})

# --- Blocks ---

def noise(name, size, base, spread, seed, extra=None):
    r = random.Random(seed); img = Image.new("RGBA", (size, size)); px = img.load()
    for x in range(size):
        for y in range(size): c = extra(x, y, r) if extra else base; px[x, y] = tuple(max(0, min(255, int(v + r.uniform(-spread, spread)))) for v in c[:3]) + (255,)
    img.save(T + name + ".png"); return img

def nest(loot_self):
    r = random.Random(8); n = 4; img = Image.new("RGBA", (32 * n, 32 * n), (74, 54, 36, 255)); d = ImageDraw.Draw(img)
    for _ in range(230):
        x, y, a, l = r.uniform(0, 128), r.uniform(0, 128), r.uniform(-.7, .7) + (math.pi / 2 if r.random() < .25 else 0), r.uniform(20, 60); c = r.choice(((138, 104, 66), (112, 80, 50), (164, 130, 84), (92, 66, 42), (180, 152, 100)))
        for ox in (-128, 0, 128): d.line((x + ox, y, x + ox + math.cos(a) * l, y + math.sin(a) * l), fill=c + (255,), width=r.choice((3, 4, 5)))
    img.resize((32, 32), Image.LANCZOS).save(T + "beast_nest.png")
    noise("beast_nest_bed", 16, (196, 184, 150), 16, 4, lambda x, y, r: (222, 214, 190) if (x * 5 + y * 3) % 7 == 0 else (176, 156, 114))
    noise("beast_core_glow", 16, (150, 60, 220), 20, 5, lambda x, y, r: mix((255, 240, 200), (214, 92, 60), min(1, math.hypot(x - 7.5, y - 7.5) / 8)))
    ring = [box([0, 0, 0], [16, 5, 3], "twig"), box([0, 0, 13], [16, 5, 16], "twig"), box([0, 0, 3], [3, 5, 13], "twig"), box([13, 0, 3], [16, 5, 13], "twig"), box([-2, 1, 2], [0, 4, 14], "twig"), box([16, 1, 2], [18, 4, 14], "twig"), box([2, 1, -2], [14, 4, 0], "twig"), box([2, 1, 16], [14, 4, 18], "twig"), box([3, 0, 3], [13, 1.5, 13], "bed")]
    prize = [box([4, 1.5, 5], [7, 4, 8], "core"), box([8, 1.5, 8], [11, 4.4, 11], "core"), box([9, 1.5, 4], [11, 3, 6], "bone")]
    for name, parts in (("beast_nest", ring), ("beast_nest_full", ring + prize)):
        write_json(A + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"twig": B + "beast_nest", "bed": B + "beast_nest_bed", "core": B + "beast_core_glow", "bone": "minecraft:block/bone_block_side", "particle": B + "beast_nest"}, "elements": parts})
    write_json(A + "blockstates/beast_nest.json", {"variants": {"full=false": {"model": B + "beast_nest"}, "full=true": {"model": B + "beast_nest_full"}}})
    write_json(A + "models/item/beast_nest.json", {"parent": B + "beast_nest_full"}); loot_self("beast_nest")

def vein_stone(loot_self):
    """A raw pillar through which the breath of the earth can be seen."""
    r = random.Random(77); n = 8
    for name, glow in (("vein_stone", (112, 236, 206)), ("vein_stone_owned", (255, 208, 104))):
        img = Image.new("RGB", (32 * n, 32 * n), (88, 98, 104)); d = ImageDraw.Draw(img)
        for _ in range(60): x, y = r.randrange(256), r.randrange(256); s = r.randrange(16, 60); k = r.randrange(74, 116); d.polygon([(x + math.cos(a) * s * r.uniform(.6, 1), y + math.sin(a) * s * r.uniform(.6, 1)) for a in (0, 1.2, 2.4, 3.6, 5)], fill=(k - 6, k + 3, k + 8))
        def vein(x, y, a, l, w):
            for _ in range(l):
                nx, ny = x + math.cos(a) * 9, y + math.sin(a) * 9
                d.line((x, y, nx, ny), fill=tuple(int(v * .55) for v in glow), width=w + 7); d.line((x, y, nx, ny), fill=glow, width=w); x, y = nx, ny; a += r.uniform(-.5, .5)
                if w > 3 and r.random() < .16: vein(x, y, a + r.choice((-.9, .9)), l // 2, w - 2)
        vein(60, 256, -1.4, 30, 7); vein(180, 256, -1.8, 30, 7); vein(20, 120, -.6, 14, 4)
        img.resize((32, 32), Image.LANCZOS).save(T + name + ".png")
        write_json(A + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"s": B + name, "particle": B + name},
            "elements": [box([3.5, 0, 4], [12.5, 13, 12], "s"), box([4.5, 13, 4.6], [11.4, 21, 11], "s"), box([6, 21, 5.6], [10.4, 27, 9.8], "s"), box([1, 0, 8], [5, 7, 14], "s"), box([11, 0, 2], [15, 9, 7], "s"), box([9, 0, 11], [13.4, 5, 15], "s")],
            "display": {"gui": {"rotation": [20, 205, 0], "translation": [0, -2.4, 0], "scale": [.5, .5, .5]}}})
    write_json(A + "blockstates/vein_stone.json", {"variants": {"owned=false": {"model": B + "vein_stone"}, "owned=true": {"model": B + "vein_stone_owned"}}})
    write_json(A + "models/item/vein_stone.json", {"parent": B + "vein_stone"}); loot_self("vein_stone")

WATERS = {"water": (92, 150, 176), "iron_bone": (150, 92, 44), "snow_lotus": (176, 220, 236), "dragon_blood": (150, 22, 34)}
def tub(loot_self):
    r = random.Random(31); n = 4; img = Image.new("RGB", (32 * n, 32 * n)); d = ImageDraw.Draw(img)
    for i in range(8):
        c = r.uniform(.86, 1.1); d.rectangle((i * 16, 0, i * 16 + 15, 127), fill=tuple(int(v * c) for v in (146, 98, 60))); d.line((i * 16, 0, i * 16, 127), fill=(78, 48, 30), width=2)
        for _ in range(5): x, y = i * 16 + r.randrange(4, 14), r.randrange(110); d.line((x, y, x + r.uniform(-1, 1), y + r.randrange(12, 40)), fill=tuple(int(v * c * .86) for v in (146, 98, 60)))
    img.resize((32, 32), Image.LANCZOS).save(T + "tub_wood.png")
    noise("tub_hoop", 16, (196, 158, 84), 14, 3)
    for k, c in WATERS.items():
        noise("bath_" + k, 32, c, 5, 9, lambda x, y, r, c=c: mix(c, (255, 255, 255), .26 if math.sin(x * .5 + 2 * math.sin(y * .3)) + math.sin(y * .45 + x * .1) > 1.3 else 0))
    walls = [box([-3, 0, -3], [19, 1.5, 19], "wood"), box([-3, 1.5, -3], [19, 14, -1], "wood"), box([-3, 1.5, 17], [19, 14, 19], "wood"), box([-3, 1.5, -1], [-1, 14, 17], "wood"), box([17, 1.5, -1], [19, 14, 17], "wood"),
             box([-3.4, 3, -3.4], [19.4, 4.4, 19.4], "hoop"), box([-3.4, 10.4, -3.4], [19.4, 11.8, 19.4], "hoop"), box([1, 1.5, 11], [15, 5, 17], "wood")]
    inner = {"north": 0, "south": 0, "west": 0, "east": 0}
    # The hoops would close the tub from above, so they are frames
    frame = lambda y: [box([-3.4, y, -3.4], [19.4, y + 1.4, -3], "hoop"), box([-3.4, y, 19], [19.4, y + 1.4, 19.4], "hoop"), box([-3.4, y, -3], [-3, y + 1.4, 19], "hoop"), box([19, y, -3], [19.4, y + 1.4, 19], "hoop")]
    walls = [w for w in walls if w["from"][0] != -3.4] + frame(3) + frame(10.4)
    states = {}
    for i, k in enumerate((None, *WATERS)):
        name = "bath_tub" + ("_" + k if k else "")
        water = [{"from": [-1, 11, -1], "to": [17, 11, 17], "faces": {"up": {"texture": "#water", "uv": [0, 0, 16, 16]}}}] if k else []
        write_json(A + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"wood": B + "tub_wood", "hoop": B + "tub_hoop", "water": B + "bath_" + (k or "water"), "particle": B + "tub_wood"}, "elements": walls + water,
            "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 1, 0], "scale": [.46, .46, .46]}}})
        for f, y in {"south": 180, "west": 270, "north": 0, "east": 90}.items(): states[f"bath={i},facing={f}"] = {"model": B + name, "y": y}
    write_json(A + "blockstates/bath_tub.json", {"variants": states}); write_json(A + "models/item/bath_tub.json", {"parent": B + "bath_tub"}); loot_self("bath_tub")

def items(item, canvas):
    def pot(c, name):
        big = Image.new("RGBA", (128, 128)); d = ImageDraw.Draw(big)
        d.ellipse((18, 34, 110, 118), fill=(58, 44, 40, 255)); d.ellipse((24, 38, 104, 112), fill=(120, 84, 62, 255)); d.ellipse((34, 46, 72, 84), fill=(156, 112, 82, 255))
        d.rectangle((40, 24, 88, 44), fill=(58, 44, 40, 255)); d.rectangle((44, 26, 84, 42), fill=c + (255,)); d.ellipse((38, 14, 90, 34), fill=(58, 44, 40, 255)); d.ellipse((43, 17, 85, 30), fill=tuple(min(255, v + 50) for v in c) + (255,))
        d.rectangle((48, 66, 80, 98), fill=(232, 214, 170, 255), outline=(90, 50, 40, 255), width=3); d.line((56, 74, 72, 74), fill=c + (255,), width=5); d.line((64, 70, 64, 94), fill=c + (255,), width=5); d.line((55, 86, 73, 86), fill=c + (255,), width=5)
        img = big.resize((32, 32), Image.LANCZOS); return img
    for k in ("iron_bone", "snow_lotus", "dragon_blood"): crafted(k + "_bath", pot(WATERS[k], k), item)
    big = Image.new("RGBA", (128, 128)); d = ImageDraw.Draw(big)
    for w, c in ((22, (52, 70, 40)), (16, (150, 178, 92)), (6, (206, 224, 146))): d.line((22, 106, 106, 22), fill=c + (255,), width=w)
    for t in (.12, .45, .8): x, y = 22 + 84 * t, 106 - 84 * t; d.line((x - 9, y - 9, x + 9, y + 9), fill=(84, 104, 54, 255), width=5)
    for t in (.3, .56, .68): x, y = 22 + 84 * t, 106 - 84 * t; d.ellipse((x - 5, y - 5, x + 5, y + 5), fill=(40, 44, 30, 255))
    d.line((34, 96, 50, 118), fill=(176, 40, 44, 255), width=6); d.ellipse((44, 108, 60, 124), fill=(214, 60, 56, 255)); d.line((56, 118, 64, 127), fill=(176, 40, 44, 255), width=5)
    item("beast_whistle", big.resize((32, 32), Image.LANCZOS))

def crafted(name, img, item):
    """With a picture for every quality, like pills."""
    quality.publish(name, img, item)

def recipes():
    write_json(D + "recipe/beast_whistle.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:bamboo"}, {"item": "minecraft:bamboo"}, {"item": M + "beast_core"}, {"item": "minecraft:string"}], "result": {"id": M + "beast_whistle", "count": 1}})
    write_json(D + "recipe/bath_tub.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["P P", "PIP", "PPP"], "key": {"P": {"tag": "minecraft:planks"}, "I": {"item": "minecraft:copper_ingot"}}, "result": {"id": M + "bath_tub", "count": 1}})

def pictures():
    """The part that has to come before the qualities are drawn."""
    for make in (tortoise, crane, deer, hare, wolf, serpent):
        b = make(); b.save()
        write_json(A + f"models/item/{b.name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})

def run(item, canvas, loot_self):
    pictures(); herbs(); growing(); nest(loot_self); vein_stone(loot_self); tub(loot_self); items(item, canvas); recipes()
