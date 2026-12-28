"""Roads: the milestone, the houses beside them and where they are made. Run through gen_assets.py."""
import random
from PIL import Image, ImageDraw
from build import *
from common import A, D, write_json
from workshop import box
import interiors
from interiors import put, tea, dine, person, candle, small as vase
import murim
B = M + "block/"; T = A + "textures/block/"

def milestone(loot_self):
    """An old stone with a small roof. Red characters run down its face."""
    r = random.Random(23); n = 8; img = Image.new("RGB", (32 * n, 32 * n), (150, 152, 144)); d = ImageDraw.Draw(img)
    d.rectangle((2 * n, 2 * n, 30 * n - 1, 30 * n - 1), fill=(164, 166, 156), outline=(108, 112, 106), width=n)
    for x, tall, ink in ((16, 4, (150, 36, 30)), (8, 3, (78, 78, 76)), (24, 3, (78, 78, 76))):
        for k in range(tall):
            y = 5 + k * (24 / tall); w = 4.4 if x == 16 else 2.7
            for q in range(3): d.line(((x - w * r.uniform(.6, 1)) * n, (y + q * w * .62) * n, (x + w * r.uniform(.6, 1)) * n, (y + q * w * .62) * n), fill=ink, width=n)
            d.line((x * n, (y - .8) * n, (x + r.uniform(-.6, .6)) * n, (y + w * 1.4) * n), fill=ink, width=n); d.line(((x - w * .5) * n, (y + w * .8) * n, (x - w) * n - n, (y + w * 1.5) * n), fill=ink, width=n)
    img = img.resize((32, 32), Image.LANCZOS); px = img.load()
    for x in range(32):
        for y in range(32): k = r.uniform(.94, 1.04); moss = y > 25 - r.random() * 6 and r.random() < .4; c = px[x, y]; px[x, y] = (int(c[0] * .62), int(c[1] * .8), int(c[2] * .5)) if moss else tuple(min(255, int(v * k)) for v in c)
    img.save(T + "milestone.png")
    s = "stone"
    front = {"from": [3.5, 4, 5.94], "to": [12.5, 17, 5.94], "faces": {"north": {"texture": "#face", "uv": [0, 0, 16, 16]}}}; back = {"from": [3.5, 4, 10.06], "to": [12.5, 17, 10.06], "faces": {"south": {"texture": "#face", "uv": [0, 0, 16, 16]}}}
    write_json(A + "models/block/milestone.json", {"parent": "minecraft:block/block", "textures": {"face": B + "milestone", "stone": B + "chronicle_stone", "foot": B + "chronicle_foot", "particle": "#stone"},
        "elements": [front, back, box([3, 3, 6], [13, 17.5, 10], s), box([1.5, 0, 4], [14.5, 1.6, 12], "foot"), box([2.4, 1.6, 5], [13.6, 3, 11], "foot"), box([1.6, 17.5, 4.6], [14.4, 18.9, 11.4], "foot"), box([2.8, 18.9, 5.6], [13.2, 20, 10.4], "foot"), box([6.6, 20, 7], [9.4, 21.2, 9], s)],
        "display": {"gui": {"rotation": [20, 205, 0], "translation": [0, -1.6, 0], "scale": [.62, .62, .62]}}})
    write_json(A + "blockstates/milestone.json", {"variants": {f"facing={f}": {"model": B + "milestone", "y": y} for f, y in {"south": 180, "west": 270, "north": 0, "east": 90}.items()}})
    write_json(A + "models/item/milestone.json", {"parent": B + "milestone"}); loot_self("milestone")

# --- Houses. The road runs past the south side. ---
def ground(b, stones=()):
    """Grass with a worn way from the road to the door."""
    w, _, d = b.size
    b.fill(0, 0, 0, w - 1, 0, d - 1, ["grass_block", "grass_block", "grass_block", "moss_block"])
    for x, z in stones: b.set(x, 0, z, b.rng.choice([M + "flagstones", "gravel", "dirt_path"]))
def lamp(b, x, z): b.set(x, 1, z, "stone_brick_wall", up="true", waterlogged="false", north="none", south="none", east="none", west="none"); b.set(x, 2, z, M + "stone_lantern", facing="south")

def teahouse():
    """Four tables under a roof, tea on the stove and somebody who has heard everything."""
    b = Build(13, 16, 13); m = 6; ground(b, [(x, z) for x in range(4, 9) for z in range(10, 13)])
    style = TOWN
    b.fill(1, 1, 1, 11, 1, 9, style.floor); b.ring(1, 1, 1, 11, 9, full(style.base))
    for x in range(5, 8): b.stairs(x, 1, 10, style.base + "_stairs", "north")
    for x in (1, 4, 8, 11): [b.fill(x, 2, z, x, 5, z, style.pillar, axis="y") for z in (1, 9)]
    for z in (5,): [b.fill(x, 2, z, x, 5, z, style.pillar, axis="y") for x in (1, 11)]
    for x in range(2, 11):
        if x not in (4, 8): b.fill(x, 2, 1, x, 5, 1, style.wall)
        if x in (2, 3, 9, 10): b.set(x, 2, 9, M + "vermilion_railing")
    for x in (3, 9): b.fill(x, 3, 1, x, 4, 1, style.window)
    for z in (2, 3, 4): [b.fill(x, 2, z, x, 5, z, style.wall) for x in (1, 11)]
    for z in (3,): [b.fill(x, 3, z, x, 4, z, style.window) for x in (1, 11)]
    for z in (6, 7, 8): [b.set(x, 2, z, M + "vermilion_railing") for x in (1, 11)]
    b.ring(1, 6, 1, 11, 9, style.beam); b.fill(2, 6, 2, 10, 6, 8, "air"); b.roof(0, 6, 0, 12, 10, style.roof, lamps=style.lamp)
    for x in range(1, 12):
        for z in range(1, 10):
            if x in (1, 11) or z in (1, 9): b.set(x, 6, z, style.beam)
    for x in range(2, 6): b.set(x, 2, 4, M + "shop_counter", facing="south")
    b.set(2, 2, 2, "smoker", facing="south", lit="true"); interiors.barrel(b, 3, 2, 2, None); b.set(5, 2, 2, M + "wine_jars", facing="south"); b.set(3, 3, 4, M + "wine_jars", facing="south"); b.set(10, 2, 2, M + "curio_shelf", facing="south")
    b.mob(4, 2, 3, M + "merchant", Auctioneer=Byte(0), Grade=0)
    for x, z in ((3, 7), (9, 7)): dine(b, x, 2, z)
    tea(b, 8, 2, 3, "red", "we", "go_table")
    b.lantern(m, 5, 5, style.lamp); b.set(m, 6, 5, style.beam)
    b.mob(9, 2, 5, M + "citizen", Kind=0, Realm=1)
    lamp(b, 3, 11); lamp(b, 9, 11); murim.leaves(b, 0, 1, 11, "azalea"); murim.leaves(b, 12, 1, 11, "flowering_azalea")
    return b

def shrine():
    """An open roof over a stone lion and a bowl of ashes."""
    b = Build(13, 14, 13); ground(b, [(x, z) for x in range(5, 8) for z in range(9, 13)])
    murim.pavilion(b, 6, 0, 5, 4, TOWN)
    for x in range(3, 10):
        for z in range(2, 9): b.set(x, 0, z, M + "flagstones")
    b.set(6, 1, 3, M + "altar_table", facing="south"); b.set(6, 2, 3, "gold_block") if False else b.set(6, 2, 3, M + "blossom_vase", facing="south")
    b.set(5, 1, 3, M + "candle_stand", facing="south"); b.set(7, 1, 3, M + "candle_stand", facing="south")
    b.set(6, 1, 5, M + "incense_burner", facing="south"); b.set(4, 1, 6, M + "red_cushion", facing="north"); b.set(8, 1, 6, M + "red_cushion", facing="north"); b.set(6, 1, 7, M + "red_cushion", facing="north")
    for x in (4, 8): b.set(x, 1, 10, M + "stone_lion", facing="south")
    lamp(b, 2, 11); lamp(b, 10, 11); murim.blossom(b, 1, 0, 1); murim.leaves(b, 11, 1, 2, "flowering_azalea")
    return b

def camp():
    """Where those stay who did not reach the gate in time."""
    b = Build(13, 14, 13); ground(b, [(x, z) for x in range(4, 9) for z in range(4, 13) if (x + z) % 3])
    b.set(6, 0, 7, "cobblestone"); b.set(6, 1, 7, "campfire", facing="south", lit="true", signal_fire="false", waterlogged="false")
    b.set(4, 1, 7, M + "long_bench", facing="east"); b.set(8, 1, 7, M + "long_bench", facing="west"); b.set(6, 1, 9, M + "drum_stool", facing="north")
    for i, x in enumerate(range(3, 10)):                             # a tent of cloth over a beam
        for k in range(3):
            for z in (1 + k, 5 - k): b.set(x, 1 + k, z, "white_wool" if i % 3 else "red_wool")
    for x in range(3, 10): b.fill(x, 1, 2, x, 1, 4, "air"); b.fill(x, 2, 3, x, 2, 3, "air")
    b.fill(3, 1, 3, 3, 2, 3, "stripped_spruce_log", axis="y"); b.fill(9, 1, 3, 9, 2, 3, "stripped_spruce_log", axis="y")
    b.fill(4, 1, 3, 8, 1, 3, M + "red_rug", facing="south") if False else [b.set(x, 1, 3, "red_carpet") for x in range(4, 9)]
    b.set(10, 1, 5, "barrel", {"id": "minecraft:barrel", "LootTable": M + "chests/town"}, facing="up", open="false"); b.set(2, 1, 5, "hay_block", axis="y"); b.set(2, 1, 6, "hay_block", axis="x"); b.set(2, 2, 5, "hay_block", axis="z")
    murim.pine(b, 11, 0, 1); lamp(b, 10, 11)
    return b

def world():
    write_json(D + "worldgen/configured_feature/roads.json", {"type": M + "roads", "config": {}})
    write_json(D + "worldgen/placed_feature/roads.json", {"feature": M + "roads", "placement": []})
    write_json(D + "neoforge/biome_modifier/roads.json", {"type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "features": M + "roads", "step": "surface_structures"})

def run(loot_self):
    milestone(loot_self); world()
    made = Build.made   # the buildings that come after these stay as they are
    for f in (teahouse, shrine, camp): f().save(D + f"structure/road_{f.__name__}.nbt")
    Build.made = made
