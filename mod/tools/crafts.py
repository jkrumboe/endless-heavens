"""Pictures, models, recipes and drops for alchemy, forging, talismans and formations."""
import math, random
from PIL import Image, ImageDraw
import weapons
from common import A, D, write_json

M = "endlessheavens:"

def run(item, canvas, shade, save, loot_self):
    def pill(name, c):
        img, d = canvas()
        for x, y, r in ((5, 10, 3), (10, 11, 3), (8, 6, 4)):
            d.ellipse((x - r, y - r, x + r, y + r), fill=shade(c, .5)); d.ellipse((x - r + 1, y - r + 1, x + r - 1, y + r - 1), fill=shade(c, 1)); d.ellipse((x - r + 1, y - r + 1, x, y), fill=shade(c, 1.25)); d.point((x - r + 2, y - r + 2), fill=(255, 255, 255, 255))
        d.arc((5, 3, 11, 9), 200, 20, fill=shade(c, 1.5))
        item(name + "_pill", img)
    for n, c in (("qi_gathering", (70, 170, 210)), ("healing", (210, 74, 80)), ("clear_mind", (196, 190, 236)), ("body_tempering", (190, 112, 60)), ("spirit_ascent", (120, 200, 96)), ("raging_blood", (140, 18, 34)), ("heaven_ward", (232, 186, 66)), ("marrow_cleansing", (238, 236, 220)), ("bone_forging", (150, 96, 200))): pill(n, c)

    def talisman(name, ink, symbol):
        img, d = canvas()
        d.rectangle((4, 1, 11, 14), fill=(240, 208, 104, 255)); d.line((4, 14, 11, 14), fill=(196, 160, 66, 255)); d.line((11, 1, 11, 14), fill=(214, 178, 80, 255))
        d.line((5, 2, 10, 2), fill=ink); d.line((5, 13, 10, 13), fill=ink)
        for x, y in symbol: d.point((x, y), fill=ink)
        item(name + "_talisman", img)
    talisman("fire", (190, 34, 24, 255), [(7, 4), (8, 5), (6, 6), (7, 6), (8, 6), (9, 7), (6, 8), (7, 7), (8, 8), (9, 9), (6, 9), (6, 10), (7, 11), (8, 11), (9, 10), (7, 9)])
    talisman("thunder", (90, 40, 150, 255), [(9, 4), (8, 5), (7, 6), (6, 7), (7, 7), (8, 7), (9, 7), (8, 8), (7, 9), (6, 10), (6, 11), (9, 10), (10, 11)])
    talisman("shield", (40, 70, 140, 255), [(6, 4), (7, 4), (8, 4), (9, 4), (6, 5), (9, 5), (6, 6), (9, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9), (7, 6), (8, 6), (7, 11), (8, 11)])
    talisman("escape", (30, 110, 84, 255), [(7, 4), (8, 4), (9, 5), (9, 6), (8, 7), (7, 7), (6, 8), (6, 9), (7, 10), (8, 10), (9, 9), (8, 11), (6, 5)])

    weapons.run(item, write_json, A, D, M)

    # Block textures
    r = random.Random(8)
    def tex(name, base, extra=None, var=.08, size=16):
        img, d = canvas(size)
        for x in range(size):
            for y in range(size): d.point((x, y), fill=shade(base, r.uniform(1 - var, 1 + var)))
        if extra: extra(d)
        save(img, f"textures/block/{name}.png")
    def bronze(d):
        d.line((0, 0, 15, 0), fill=(214, 168, 92, 255)); d.line((0, 15, 15, 15), fill=(84, 56, 30, 255))
        for x in range(0, 16, 4): d.line((x, 5, x + 2, 5), fill=(96, 66, 36, 255)); d.point((x + 2, 6), fill=(96, 66, 36, 255)); d.point((x, 7), fill=(96, 66, 36, 255)); d.line((x, 8, x + 2, 8), fill=(212, 170, 96, 255))
        for x, y in ((3, 11), (9, 12), (13, 3), (6, 2)): d.point((x, y), fill=(82, 142, 116, 255))
    tex("cauldron_bronze", (156, 112, 58), bronze)
    tex("cauldron_brew", (72, 186, 176), lambda d: [d.ellipse((x, y, x + 2, y + 2), outline=(190, 255, 240, 255)) for x, y in ((3, 4), (9, 2), (7, 9), (12, 10), (2, 11))])
    def embers(d):
        for x, y in ((2, 3), (5, 8), (9, 2), (12, 6), (7, 12), (13, 13), (3, 13), (10, 9)): d.rectangle((x, y, x + 2, y + 1), fill=(255, 176, 58, 255)); d.point((x + 1, y), fill=(255, 240, 170, 255))
    tex("forge_embers", (176, 56, 20), embers, .2)
    def brick(d):
        for y in (0, 5, 10, 15): d.line((0, y, 15, y), fill=(30, 26, 32, 255))
        for i, y in enumerate((1, 6, 11)): [d.line((x, y, x, y + 3), fill=(30, 26, 32, 255)) for x in ((3, 11) if i % 2 else (7, 15))]
    tex("forge_brick", (74, 66, 76), brick)
    tex("forge_anvil", (112, 118, 130), lambda d: (d.line((0, 0, 15, 0), fill=(186, 194, 206, 255)), d.line((2, 6, 6, 5), fill=(70, 74, 84, 255)), d.line((9, 10, 13, 11), fill=(70, 74, 84, 255))))
    def disc(color, symbol, lit):
        def draw(d):
            line = shade(color, 1.35 if lit else .7)
            d.ellipse((1, 1, 30, 30), outline=line); d.ellipse((4, 4, 27, 27), outline=line)
            for a in range(0, 360, 45):
                x, y = 15.5 + 12.5 * math.cos(math.radians(a)), 15.5 + 12.5 * math.sin(math.radians(a)); d.rectangle((x - 1, y - 1, x + 1, y + 1), fill=line)
            if symbol == 0:   # yin and yang
                d.pieslice((9, 9, 22, 22), 90, 270, fill=line); d.ellipse((12, 9, 19, 15), fill=line); d.ellipse((12, 16, 19, 22), fill=(58, 60, 70, 255)); d.arc((9, 9, 22, 22), 0, 360, fill=line)
            elif symbol == 1: d.polygon(((15, 8), (22, 11), (21, 18), (15, 23), (9, 18), (9, 11)), outline=line); d.line((15, 11, 15, 20), fill=line); d.line((12, 14, 19, 14), fill=line)
            else:
                d.line((9, 9, 22, 22), fill=line, width=2); d.line((22, 9, 9, 22), fill=line, width=2)
        return draw
    states = {}
    for i, (kind, color) in enumerate((("gathering", (70, 196, 206)), ("protection", (222, 178, 74)), ("killing", (216, 54, 58)))):
        for lit in (False, True):
            n = f"formation_{kind}" + ("_on" if lit else "")
            tex(n, (66, 68, 78), disc(color, i, lit), .05, 32)
            write_json(A + f"models/block/{n}.json", {"parent": "minecraft:block/block", "textures": {"top": M + "block/" + n, "side": "minecraft:block/polished_deepslate", "particle": "#side"}, "elements": [
                {"from": [0, 0, 0], "to": [16, 2, 16], "faces": {f: {"texture": "#top" if f == "up" else "#side", "uv": [0, 0, 16, 16] if f in ("up", "down") else [0, 0, 16, 2]} for f in ("up", "down", "north", "south", "east", "west")}},
                {"from": [6, 2, 6], "to": [10, 3, 10], "faces": {f: {"texture": "#top", "uv": [6, 6, 10, 10]} for f in ("up", "north", "south", "east", "west")}}]})
            states[f"kind={kind},lit={str(lit).lower()}"] = {"model": M + "block/" + n}
    write_json(A + "blockstates/formation_core.json", {"variants": states}); write_json(A + "models/item/formation_core.json", {"parent": M + "block/formation_gathering_on"})

    def cube(x1, y1, z1, x2, y2, z2, t, top=None, light=False):
        e = {"from": [x1, y1, z1], "to": [x2, y2, z2], "faces": {}}
        for f in ("up", "down", "north", "south", "east", "west"):
            uv = [x1, z1, x2, z2] if f in ("up", "down") else [x1, 16 - y2, x2, 16 - y1] if f in ("north", "south") else [z1, 16 - y2, z2, 16 - y1]
            e["faces"][f] = {"texture": "#" + (top if top and f == "up" else t), "uv": uv}
        if light: e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        return e
    b = "bronze"
    pot = [cube(2, 5, 2, 14, 6, 14, b), cube(1, 6, 1, 15, 12, 3, b), cube(1, 6, 13, 15, 12, 15, b), cube(1, 6, 3, 3, 12, 13, b), cube(13, 6, 3, 15, 12, 13, b), cube(3, 6, 3, 13, 10, 13, "brew", light=True),
           cube(2, 0, 2, 4, 5, 4, b), cube(12, 0, 2, 14, 5, 4, b), cube(2, 0, 12, 4, 5, 14, b), cube(12, 0, 12, 14, 5, 14, b), cube(6, 12, 1, 10, 13, 2, b), cube(6, 14, 1, 10, 15, 2, b), cube(5, 12, 1, 6, 15, 2, b), cube(10, 12, 1, 11, 15, 2, b),
           cube(6, 14, 14, 10, 15, 15, b), cube(5, 12, 14, 6, 15, 15, b), cube(10, 12, 14, 11, 15, 15, b), cube(5, 0, 5, 11, 2, 11, "fire", light=True)]
    forge = [cube(0, 0, 0, 16, 7, 16, "brick"), cube(0, 7, 0, 16, 10, 2, "brick"), cube(0, 7, 2, 2, 10, 9, "brick"), cube(14, 7, 2, 16, 10, 9, "brick"), cube(2, 7, 2, 14, 8, 9, "fire", light=True),
             cube(3, 7, 10, 13, 9, 15, "anvil"), cube(5, 9, 11, 11, 11, 14, "anvil"), cube(2, 11, 10, 14, 14, 15, "anvil")]
    tx = {"bronze": M + "block/cauldron_bronze", "brew": M + "block/cauldron_brew", "fire": M + "block/forge_embers", "brick": M + "block/forge_brick", "anvil": M + "block/forge_anvil"}
    for n, e, p in (("alchemy_cauldron", pot, "bronze"), ("spirit_forge", forge, "brick")):
        write_json(A + f"models/block/{n}.json", {"parent": "minecraft:block/block", "textures": {**tx, "particle": "#" + p}, "elements": e})
        write_json(A + f"blockstates/{n}.json", {"variants": {"": {"model": M + "block/" + n}}}); write_json(A + f"models/item/{n}.json", {"parent": M + "block/" + n})
    for n in ("alchemy_cauldron", "spirit_forge", "formation_core"): loot_self(n)
    testing_stone(cube, tex, canvas, shade, save); chronicle(tex)
    write_json(D + "loot_table/blocks/chronicle_stele.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + "chronicle_stele"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}, {"condition": "minecraft:block_state_property", "block": M + "chronicle_stele", "properties": {"half": "lower"}}]}]})
    write_json(D + "loot_table/blocks/testing_stone.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + "testing_stone"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}, {"condition": "minecraft:block_state_property", "block": M + "testing_stone", "properties": {"half": "lower"}}]}]})

    def lotus(d):
        for x, y, c in ((2, 8, (190, 120, 220)), (13, 8, (190, 120, 220)), (4, 5, (222, 160, 240)), (11, 5, (222, 160, 240))): d.polygon(((8, 12), (x, y), ((x + 8) // 2, y - 1)), fill=(*c, 255))
        d.polygon(((8, 1), (11, 6), (8, 12), (5, 6)), fill=(248, 214, 255, 255)); d.line((8, 2, 8, 10), fill=(255, 255, 255, 255)); d.ellipse((7, 7, 9, 9), fill=(255, 224, 110, 255))
        d.line((3, 13, 12, 13), fill=(70, 170, 130, 255)); d.line((1, 12, 5, 12), fill=(96, 206, 160, 255)); d.line((10, 12, 14, 12), fill=(96, 206, 160, 255)); d.line((5, 14, 10, 14), fill=(44, 120, 96, 255))
    img, d = canvas(); lotus(d); item("soul_lotus", img)

    def swirl(d):
        for i in range(260):
            a, r = i * .17, i * .085; x, y = 16 + math.cos(a) * r, 16 + math.sin(a) * r; f = 1 - i / 340
            d.point((x, y), fill=(int(190 * f + 50), int(110 * f + 20), 255, 255)); d.point((31 - x, 31 - y), fill=(int(120 * f + 30), int(60 * f + 10), int(200 * f + 40), 255))
    tex("gate_seal", (46, 20, 78), swirl, .18, 32)
    write_json(A + "models/block/gate_seal.json", {"parent": "minecraft:block/block", "textures": {"all": M + "block/gate_seal", "particle": "#all"}, "elements": [cube(0, 0, 0, 16, 16, 16, "all", light=True)]})
    write_json(A + "blockstates/gate_seal.json", {"variants": {"": [{"model": M + "block/gate_seal", "x": x, "y": y} for x in (0, 180) for y in (0, 180)]}}); write_json(A + "models/item/gate_seal.json", {"parent": M + "block/gate_seal"})

    # Recipes
    def shaped(result, pattern, count=1, **key):
        write_json(D + f"recipe/{result}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": {k: {"item": v if ":" in v else "minecraft:" + v} for k, v in key.items()}, "result": {"id": M + result, "count": count}})
    def shapeless(result, count, *items):
        write_json(D + f"recipe/{result}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": v if ":" in v else "minecraft:" + v} for v in items], "result": {"id": M + result, "count": count}})
    shaped("alchemy_cauldron", ["C C", "CSC", "CFC"], C="copper_ingot", S=M + "spirit_stone", F="campfire")
    shaped("spirit_forge", ["III", "BSB", "BLB"], I="iron_ingot", B="bricks", S=M + "spirit_stone", L="lava_bucket")
    shaped("testing_stone", ["SAS", "DBD", "DDD"], S=M + "spirit_stone", A="amethyst_shard", B=M + "beast_core", D="polished_deepslate")
    shaped("formation_core", ["SAS", "AGA", "DDD"], S=M + "spirit_stone", A="amethyst_shard", G="gold_block", D="polished_deepslate")
    for n, herb in (("fire", "fire_lily"), ("thunder", "moon_orchid"), ("shield", "jade_shoot"), ("escape", "cloud_ginseng")): shapeless(n + "_talisman", 2, "paper", "paper", "red_dye", M + herb, M + "spirit_stone")

ELEMENTS = {"none": (74, 84, 92), "fire": (255, 106, 61), "water": (77, 157, 224), "wood": (107, 191, 89), "metal": (236, 226, 176), "earth": (206, 142, 84), "lightning": (245, 230, 99), "ice": (168, 232, 249), "shadow": (166, 112, 232)}
RUNES = (("..##..", "##..##", "..##..", ".#..#.", "#....#", "######"), ("#.##.#", "#....#", ".####.", "..##..", ".#..#.", "#....#"), ("######", "..#...", ".####.", "#.#..#", "#.#.#.", "..#..#"), (".#..#.", "######", ".#..#.", "..##..", ".####.", "#.##.#"), ("..##..", ".####.", "#.##.#", "..##..", ".#..#.", "##..##"))

def chronicle(tex):
    """A tall slab with columns of writing on both sides, a dragon-curved cap and the back of a tortoise as its foot."""
    r = random.Random(33); dark, gold = (52, 60, 60, 255), (214, 176, 92, 255)
    def writing(d):
        d.rectangle((0, 0, 47, 95), outline=(120, 128, 122, 255)); d.rectangle((2, 2, 45, 93), outline=gold)
        for x in range(6, 40, 6):                                   # columns, read from right to left
            y = 6
            while y < (88 if x > 8 else 62):
                for a, b, c, e in r.sample([(0, 0, 3, 0), (0, 2, 3, 2), (0, 4, 3, 4), (1, 0, 1, 4), (3, 1, 3, 4), (0, 1, 0, 3), (2, 0, 2, 3)], 4): d.line((x + a, y + b, x + c, y + e), fill=dark)
                y += 7
        d.rectangle((6, 78, 11, 87), fill=(170, 52, 44, 255)); d.line((7, 80, 10, 80), fill=(236, 200, 170, 255)); d.line((8, 82, 8, 86), fill=(236, 200, 170, 255)); d.line((7, 84, 10, 84), fill=(236, 200, 170, 255))
    tex("chronicle_face", (152, 160, 152), writing, .05, 96)
    tex("chronicle_stone", (138, 146, 138), lambda d: [d.arc((x, y, x + 10, y + 10), 0, 300, fill=(112, 120, 112, 255)) for x in (0, 11, 22) for y in (0, 11, 22)], .07, 32)
    tex("chronicle_foot", (86, 100, 92), lambda d: [d.polygon([(x + 4, y), (x + 9, y + 3), (x + 9, y + 8), (x + 4, y + 11), (x, y + 8), (x, y + 3)], outline=(56, 68, 62, 255)) for x in (0, 10, 21) for y in (0, 11, 22)], .07, 32)
    sides = ("north", "south", "east", "west")
    def box(a, b, t, faces=(*sides, "up", "down"), uv=None): return {"from": a, "to": b, "faces": {f: {"texture": "#" + t, **({"uv": uv} if uv else {})} for f in faces}}
    parts = [box([1, 0, 3], [15, 4, 13], "foot"), box([2, 4, 4], [14, 5, 12], "foot"), box([6, 1, 13], [10, 5, 15.5], "foot"), box([3, 5, 6], [13, 25, 10], "face", ("north", "south"), [0, 0, 8, 16]), box([3, 5, 6], [13, 25, 10], "stone", ("east", "west"), [0, 0, 4, 16]),
             box([2, 25, 5.5], [14, 28, 10.5], "stone", uv=[0, 0, 12, 3]), box([3.5, 28, 5.5], [12.5, 30, 10.5], "stone", uv=[2, 4, 11, 6]), box([5.5, 30, 6], [10.5, 31.5, 10], "stone", uv=[4, 7, 9, 9]), box([1, 26, 6], [2, 29, 10], "stone", uv=[0, 0, 4, 3]), box([14, 26, 6], [15, 29, 10], "stone", uv=[0, 0, 4, 3])]
    write_json(A + "models/block/chronicle_stele.json", {"parent": "minecraft:block/block", "textures": {**{k: M + "block/chronicle_" + k for k in ("face", "stone", "foot")}, "particle": "#stone"}, "elements": parts})
    write_json(A + "models/block/chronicle_stele_upper.json", {"textures": {"particle": M + "block/chronicle_stone"}})
    write_json(A + "blockstates/chronicle_stele.json", {"variants": {f"half={h},facing={f}": {"model": M + "block/chronicle_stele" + ("" if h == "lower" else "_upper"), "y": y} for h in ("lower", "upper") for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270))}})
    write_json(A + "models/item/chronicle_stele.json", {"parent": M + "block/chronicle_stele", "display": {"gui": {"rotation": [20, 25, 0], "translation": [0, -3.5, 0], "scale": [.48, .48, .48]}, "ground": {"scale": [.3, .3, .3]}, "fixed": {"translation": [0, -5, 0], "scale": [.5, .5, .5]}, "thirdperson_righthand": {"translation": [0, 2, 1], "scale": [.3, .3, .3]}, "firstperson_righthand": {"scale": [.3, .3, .3]}}})

def testing_stone(cube, tex, canvas, shade, save):
    """A dark pillar with five runes on every side. They light up from below, in the colour of the root."""
    r = random.Random(21)
    def veins(d):
        for _ in range(4):
            x, y = r.randrange(32), r.randrange(32)
            for _ in range(16): d.point((x % 32, y % 32), fill=(74, 88, 100, 255)); x += r.choice((-1, 0, 1)); y += 1
    tex("testing_stone", (40, 46, 56), veins, .1, 32)
    tex("testing_stone_base", (92, 96, 108), lambda d: (d.rectangle((0, 0, 31, 31), outline=(128, 134, 148, 255)), d.rectangle((3, 3, 28, 28), outline=(62, 66, 76, 255))), .06, 32)
    for name, c in ELEMENTS.items():
        img, d = canvas(32)
        for i, rows in enumerate(RUNES):
            ox, oy = i % 4 * 8 + 1, i // 4 * 8 + 1
            for y, row in enumerate(rows):
                for x, q in enumerate(row):
                    if q == "#": d.point((ox + x, oy + y), fill=shade(c, 1 if name == "none" or (x + y) % 3 else 1.25))
        save(img, f"textures/block/testing_rune_{name}.png")
    img, d = canvas(32)
    for x0, y0, way in ((9, 0, 1), (22, 6, -1), (12, 16, 1)):
        x, y = x0, y0
        while y < min(32, y0 + 18): d.point((x, y), fill=(8, 8, 12, 255)); d.point((x + 1, y), fill=(8, 8, 12, 255)); (r.random() < .3) and d.point((x - 1, y), fill=(120, 132, 146, 255)); y += r.choice((0, 1, 1)); x = max(1, min(30, x + r.choice((0, way, way, -way))))
    save(img, "textures/block/testing_crack.png")
    all_ = ("up", "down", "north", "south", "east", "west"); sides = all_[2:]
    def box(a, b, t, uv, faces=all_, light=False):
        e = {"from": a, "to": b, "faces": {f: {"texture": "#" + t, "uv": uv} for f in faces}}
        if light: e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        return e
    body = [box([1, 0, 1], [15, 3, 15], "base", [0, 0, 16, 4], sides), box([1, 0, 1], [15, 3, 15], "base", [0, 0, 16, 16], ("up", "down")), box([3, 3, 3], [13, 18, 13], "stone", [0, 0, 10, 15], sides), box([3, 18, 3], [13, 29, 13], "stone", [4, 4, 14, 15], sides),
            box([2, 28, 2], [14, 30, 14], "base", [0, 0, 16, 2], sides), box([2, 28, 2], [14, 30, 14], "base", [0, 0, 16, 16], ("up", "down")), box([5, 30, 5], [11, 31, 11], "stone", [0, 0, 6, 6], ("up", "north", "south", "east", "west"))]
    variants = {}
    for name in ELEMENTS:
        for lit in range(6):
            n = "testing_stone" if name == "none" or lit == 0 else f"testing_stone_{name}_{lit}"
            variants[f"half=lower,element={name},lit={lit}"] = {"model": M + "block/" + n}; variants[f"half=upper,element={name},lit={lit}"] = {"model": M + "block/testing_stone"}
            if n == "testing_stone" and (name != "none" or lit): continue
            parts = list(body)
            for i in range(5):
                on = i < lit; y = 4 + i * 4.8; u, v = i % 4 * 4, i // 4 * 4
                parts.append(box([5.5, y, 2.95], [10.5, y + 4.6, 13.05], "on" if on else "off", [u, v, u + 4, v + 4], ("north", "south"), on)); parts.append(box([2.95, y, 5.5], [13.05, y + 4.6, 10.5], "on" if on else "off", [u, v, u + 4, v + 4], ("east", "west"), on))
            if name in ("lightning", "ice", "shadow") and lit >= 3: parts.append(box([2.9, 3, 2.9], [13.1, 28, 13.1], "crack", [0, 0, 16, 16], sides))
            write_json(A + f"models/block/{n}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"stone": M + "block/testing_stone", "base": M + "block/testing_stone_base", "off": M + "block/testing_rune_none", "on": M + "block/testing_rune_" + name, "crack": M + "block/testing_crack", "particle": "#stone"}, "elements": parts})
    write_json(A + "blockstates/testing_stone.json", {"variants": variants})
    write_json(A + "models/item/testing_stone.json", {"parent": M + "block/testing_stone_water_5", "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -3.5, 0], "scale": [.45, .45, .45]}, "ground": {"scale": [.3, .3, .3]}, "fixed": {"translation": [0, -5, 0], "scale": [.5, .5, .5]}, "thirdperson_righthand": {"translation": [0, 2, 1], "scale": [.3, .3, .3]}, "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [.2, .2, .2]}}})
