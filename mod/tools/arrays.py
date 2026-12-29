"""Arrays, talismans and seals, teleportation, cracks in space and the void behind them: pictures, models, recipes, drops and texts. Figures come from craft/Glyph.java."""
import json, math, os, re, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, D, MC, write_json
import quality

M = "endlessheavens:"; B = M + "block/"; S = A + "textures/seal/"; T = A + "textures/block/"
KINDS = {"gathering": (127, 240, 216), "warding": (255, 216, 119), "healing": (140, 240, 140), "concealing": (180, 200, 240), "binding": (192, 112, 255), "killing": (240, 64, 80), "barrier": (102, 204, 255), "teleport": (168, 152, 255), "void": (138, 72, 255)}
INKS = {"fire": (196, 34, 24), "thunder": (104, 44, 176), "shield": (36, 74, 156), "escape": (24, 116, 88)}

def figures():
    text = open("src/main/java/dev/endlessheavens/craft/Glyph.java", encoding="utf8").read()
    return {m[1].lower(): [int(v) for v in re.findall(r"\d+", m[2])] for m in re.finditer(r"^    ([A-Z_]+)\(\d.*?((?:, \d+)+)\)[,;]$", text, re.M)}

def node(n):
    if n == 0: return 0, 0
    r, a = (.45 if n > 8 else .9), (n - 1) % 8 * math.pi / 4; return r * math.sin(a), -r * math.cos(a)

def check(fig):
    """No line twice, and no line that runs over a point it does not stop at."""
    for name, path in fig.items():
        edges = [frozenset(e) for e in zip(path, path[1:])]; assert len(set(edges)) == len(edges), name + " draws a line twice"
        for a, b in zip(path, path[1:]):
            (x0, y0), (x1, y1) = node(a), node(b); L = (x1 - x0) ** 2 + (y1 - y0) ** 2
            for n in set(path) - {a, b}:
                x, y = node(n); t = max(0, min(1, ((x - x0) * (x1 - x0) + (y - y0) * (y1 - y0)) / L)); assert math.hypot(x - x0 - t * (x1 - x0), y - y0 - t * (y1 - y0)) > .09, f"{name}: {a}-{b} runs over {n}"

def lines(d, path, cx, cy, r, w, fill):
    p = [(cx + node(n)[0] * r, cy + node(n)[1] * r) for n in path]; d.line(p, fill=fill, width=w, joint="curve")
    for x, y in p: d.ellipse((x - w * .75, y - w * .75, x + w * .75, y + w * .75), fill=fill)

# --- Light -------------------------------------------------------------------------------------
def light(name, alpha, clamp=True):
    a = np.clip(alpha, 0, 1); out = np.full((*a.shape, 4), 255, "uint8"); out[..., 3] = (a * 255).astype("uint8"); Image.fromarray(out, "RGBA").save(S + name + ".png"); write_json(S + name + ".png.mcmeta", {"texture": {"blur": True, "clamp": clamp}})

def tear(n=512, seed=5):
    """The outline of a crack: a jagged spindle. Returns how far every place is inside (1) or away from it."""
    r = random.Random(seed); k = 26; ys = np.linspace(-.95, .95, k); mid = [0]
    for i in range(1, k): mid.append(mid[-1] * .72 + r.uniform(-.1, .1))
    wide = [.015 + .17 * (1 - abs(y) ** 1.6) * r.uniform(.55, 1.25) for y in ys]; img = Image.new("L", (n, n)); d = ImageDraw.Draw(img); at = lambda x, y: ((x + 1) * n / 2, (y + 1) * n / 2)
    left = [at(m - w * r.uniform(.6, 1.2), y) for m, w, y in zip(mid, wide, ys)]; right = [at(m + w * r.uniform(.6, 1.2), y) for m, w, y in zip(mid, wide, ys)]; d.polygon([at(mid[0], -1)] + left + [at(mid[-1], 1)] + right[::-1], fill=255)
    for i in range(3, k - 3, 3):                                     # fine cracks that run away to both sides
        side = 1 if i % 2 else -1; x, y = mid[i] + side * wide[i] * .8, ys[i]; w = 7
        for _ in range(r.randrange(4, 8)):
            nx, ny = x + side * r.uniform(.04, .11), y + r.uniform(-.09, .09); d.line((at(x, y), at(nx, ny)), fill=255, width=max(1, w)); x, y = nx, ny; w -= 1
    return img

def lights():
    n = 128; v = np.abs(np.linspace(-1, 1, 64)); line = np.clip((.36 - v) * 7, 0, 1) + .5 * np.exp(-(v / .42) ** 2); u = np.linspace(-1, 1, n); ends = np.clip((1 - np.abs(u)) * 18, 0, 1); light("line", line[:, None] * ends[None])
    from particles import strokes, BIG
    wide = Image.new("L", (1024, 128)); d = ImageDraw.Draw(wide)
    for i in range(8):
        small = Image.new("L", (BIG, BIG)); strokes(ImageDraw.Draw(small), lambda x, y: ((x + 1) * BIG / 2, (y + 1) * BIG / 2), 0, 0, .74, 0, 300 + i); wide.paste(small.resize((92, 92), Image.LANCZOS), (i * 128 + 18, 14))
        for q in (0, 1): d.line((i * 128 + 126 + q, 30, i * 128 + 126 + q, 98), fill=150)
    d.rectangle((0, 2, 1023, 5), fill=230); d.rectangle((0, 122, 1023, 125), fill=230); d.rectangle((0, 116, 1023, 117), fill=120); a = np.asarray(wide, float) / 255; soft = np.asarray(wide.filter(ImageFilter.GaussianBlur(7)), float) / 255; light("band", np.maximum(a, soft * .8), False)
    n = 256; y, x = np.mgrid[0:n, 0:n] / n; h = math.sqrt(3); best = np.full((n, n), 9.0); second = best.copy()   # honeycomb that repeats
    for i in range(-1, 6):
        for j in range(-1, 6):
            dist = np.maximum(np.abs((x * 4 - i - (j % 2) * .5)), np.abs(x * 4 - i - (j % 2) * .5) * .5 + np.abs(y * 4 - j) * h / 2 * 1.0); second = np.minimum(second, np.maximum(best, dist)); best = np.minimum(best, dist)
    light("hex", np.clip(1 - (second - best) * 9, 0, 1) * .95 + .12, False)
    v = np.linspace(-1, 1, 256); x, y = np.meshgrid(v, v); light("shade", np.clip(1 - np.hypot(x, y * .8), 0, 1) ** 1.3)
    img = tear(); a = np.asarray(img.filter(ImageFilter.GaussianBlur(2)), float) / 255; wide_ = np.asarray(img.filter(ImageFilter.MaxFilter(15)).filter(ImageFilter.GaussianBlur(9)), float) / 255; far = np.asarray(img.filter(ImageFilter.GaussianBlur(26)), float) / 255
    light("crack", np.maximum(wide_ * .95, far * 1.1))
    # What can be seen through it: black, with a few far lights, and a burning edge
    r = np.random.default_rng(3); inner = np.asarray(img.filter(ImageFilter.MinFilter(9)).filter(ImageFilter.GaussianBlur(3)), float) / 255; rgb = np.zeros((512, 512, 3)); edge = np.clip(a - inner, 0, 1)[..., None]
    cloud = np.asarray(Image.fromarray((r.random((12, 12)) * 255).astype("uint8")).resize((512, 512), Image.BICUBIC), float)[..., None] / 255; rgb += np.array((70, 26, 130)) * cloud ** 2 + np.array((8, 4, 18)); stars = r.random((512, 512)) > .9975; rgb[stars] = (240, 230, 255)
    rgb = rgb * (1 - edge) + np.array((236, 214, 255)) * edge; Image.fromarray(np.dstack((np.clip(rgb, 0, 255), a * 255)).astype("uint8"), "RGBA").save(S + "crack_core.png"); write_json(S + "crack_core.png.mcmeta", {"texture": {"blur": True, "clamp": True}})

# --- Items -------------------------------------------------------------------------------------
def solid(img, n):
    """Made small without half-transparent edges."""
    a = np.asarray(img.convert("RGBa").resize((n, n), Image.BOX)).astype(float); f = np.maximum(a[..., 3:4], 1); rgb = np.clip(a[..., :3] * 255 / f, 0, 255); return Image.fromarray(np.dstack((rgb, np.where(a[..., 3] > 120, 255, 0))).astype("uint8"), "RGBA")

def plate_picture(path, c, n=64, lit=True, rim=True):
    """The stone plate from above."""
    k = 8; N = n * k; img = Image.new("RGBA", (N, N)); d = ImageDraw.Draw(img); q = N / 64; r = np.random.default_rng(9)
    oct_ = lambda e, cut: [(e + cut, e), (N - e - cut, e), (N - e, e + cut), (N - e, N - e - cut), (N - e - cut, N - e), (e + cut, N - e), (e, N - e - cut), (e, e + cut)]
    if rim: d.polygon(oct_(4 * q, 13 * q), fill=(22, 20, 30, 255)); d.polygon(oct_(5.5 * q, 12.4 * q), fill=(112, 108, 128, 255)); d.polygon(oct_(8 * q, 11.4 * q), fill=(44, 42, 56, 255))
    else: d.rectangle((0, 0, N, N), fill=(104, 100, 120, 255)); d.rectangle((3 * q, 3 * q, N - 3 * q, N - 3 * q), fill=(44, 42, 56, 255))
    noise = np.asarray(Image.fromarray((r.random((n // 2, n // 2)) * 255).astype("uint8")).resize((N, N), Image.BICUBIC), float) / 255; a = np.asarray(img).astype(float).copy(); a[..., :3] *= (.86 + .28 * noise)[..., None]; img = Image.fromarray(np.clip(a, 0, 255).astype("uint8"), "RGBA")
    e = 23.5 * q; glow = Image.new("L", (N, N)); g = ImageDraw.Draw(glow); m = N / 2; w = round(2.1 * q); g.ellipse((m - e, m - e, m + e, m + e), outline=255, width=round(1.1 * q)); lines(g, path, m, m, e * .98, w, 255)
    col = np.array(c, float) if lit else np.array(c, float) * .42 + 26; soft = np.asarray(glow.filter(ImageFilter.GaussianBlur(2.6 * q)), float) / 255; sharp = np.asarray(glow, float) / 255; a = np.asarray(img).astype(float).copy(); f = (soft * (.8 if lit else .25))[..., None]
    a[..., :3] = a[..., :3] * (1 - f) + col * f; hot = np.clip(col * .55 + 255 * .45, 0, 255) if lit else col; a[..., :3] = a[..., :3] * (1 - sharp[..., None]) + hot * sharp[..., None]; return Image.fromarray(np.clip(a, 0, 255).astype("uint8"), "RGBA")

def paper(path, ink, seal=False):
    k = 10; N = 32 * k; img = Image.new("RGBA", (N, N)); d = ImageDraw.Draw(img); p = lambda *v: tuple(round(x * k) for x in v); base = (236, 226, 204) if seal else (244, 210, 106)
    x0, x1 = (4, 28) if seal else (8, 24); d.rectangle(p(x0, 1, x1, 31), fill=tuple(int(v * .42) for v in base)); d.rectangle(p(x0 + 1, 2, x1 - 1, 30), fill=base); d.rectangle(p(x1 - 2.4, 2, x1 - 1, 30), fill=tuple(int(v * .86) for v in base)); d.rectangle(p(x0 + 1, 28.6, x1 - 1, 30), fill=tuple(int(v * .8) for v in base))
    for y in (3.4, 27.6): d.rectangle(p(x0 + 2.6, y - .45, x1 - 2.6, y + .45), fill=ink)
    m = (x0 + x1) / 2 * k; e = (8.6 if seal else 6.1) * k; layer = Image.new("RGBA", (N, N)); g = ImageDraw.Draw(layer); lines(g, path, 0, 0, 1, 1, (0, 0, 0, 0)) if False else None
    pts = [(m + node(n)[0] * e, 15.5 * k + node(n)[1] * e * (1 if seal else 1.45)) for n in path]; d.line(pts, fill=ink, width=round(1.35 * k), joint="curve"); [d.ellipse((x - .9 * k, y - .9 * k, x + .9 * k, y + .9 * k), fill=ink) for x, y in pts]
    if seal: d.rectangle(p(20.5, 22, 26, 27.4), fill=(190, 36, 40)); d.rectangle(p(21.7, 23.2, 24.8, 26.2), outline=(244, 226, 200), width=round(.8 * k))
    return solid(img, 32)

def items(item, fig):
    for k, c in KINDS.items(): quality.publish(k + "_array", solid(plate_picture(fig[k + "_array"], c, 32).crop((0, 0, 256, 256)), 32), item)
    for k, c in INKS.items(): quality.publish(k + "_talisman", paper(fig[k + "_talisman"], c), item)
    quality.publish("sealing_script", paper(fig["sealing_script"], (92, 40, 150), True), item)
    k = 10; img = Image.new("RGBA", (320, 320)); d = ImageDraw.Draw(img); p = lambda *q: [(x * k, y * k) for x, y in q]                # a shard of nothing
    d.polygon(p((17, 1.5), (25, 9), (22.5, 24), (13, 30.5), (7, 19), (9.5, 7)), fill=(16, 8, 28, 255)); d.polygon(p((17, 3), (23.6, 9.6), (17, 14)), fill=(196, 160, 255, 255)); d.polygon(p((17, 3), (17, 14), (10.8, 8)), fill=(128, 84, 220, 255)); d.polygon(p((10.8, 8), (17, 14), (8.4, 18.8)), fill=(86, 46, 170, 255))
    d.polygon(p((23.6, 9.6), (21.4, 23.2), (17, 14)), fill=(110, 66, 200, 255)); d.polygon(p((17, 14), (21.4, 23.2), (13.4, 28.8)), fill=(44, 20, 96, 255)); d.polygon(p((17, 14), (13.4, 28.8), (8.4, 18.8)), fill=(64, 32, 134, 255)); d.polygon(p((16, 5), (17.6, 6.4), (16.6, 11), (15.4, 9)), fill=(246, 236, 255, 255))
    item("void_shard", solid(img, 32))

# --- Blocks ------------------------------------------------------------------------------------
def blocks(fig, loot_self):
    import workshop as W
    from mesh import Mesh
    for f in ("array_side",): Image.fromarray(np.clip(np.random.default_rng(4).normal(1, .07, (32, 32, 1)) * np.array((62, 58, 74)), 0, 255).astype("uint8")).save(T + f + ".png")
    states = {}
    for k, c in KINDS.items():
        for lit in (False, True):
            n = f"array_{k}" + ("_on" if lit else ""); solid(plate_picture(fig[k + "_array"], c, 64, lit), 64).save(T + n + ".png"); states[f"kind={k},lit={str(lit).lower()}"] = {"model": B + n}
            side = lambda x1, x2: {"texture": "#side", "uv": [x1, 0, x2, 2]}
            def slab(a, b, top=None, cut=False):
                f = {s: side(2, 14) for s in ("north", "south", "east", "west")}; f["down"] = {"texture": "#side", "uv": [2, 2, 14, 14]}
                f["up"] = {"texture": "#side", "uv": [2, 2, 14, 14]}; return {"from": a, "to": b, "faces": f}
            face = {"from": [0, 1.52, 0], "to": [16, 1.52, 16], "faces": {"up": {"texture": "#top", "uv": [0, 0, 16, 16]}}, "shade": False}
            if lit: face["neoforge_data"] = {"block_light": 13, "sky_light": 13}
            write_json(A + f"models/block/{n}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"top": B + n, "side": B + "array_side", "particle": "#side"},
                "elements": [slab([1.4, 0, 4.4], [14.6, 1.44, 11.6]), slab([4.4, 0, 1.4], [11.6, 1.46, 14.6]), slab([2.8, 0, 2.8], [13.2, 1.48, 13.2]), face]})
    write_json(A + "blockstates/array.json", {"variants": states})

    # The table: dark wood, a stone plate with a figure that has only been begun, brush, ink, a lamp and a scroll
    solid(plate_picture(fig["gathering_array"][:6], (154, 140, 255), 64, True, False), 64).convert("RGB").save(T + "array_table_plate.png")
    img = Image.new("RGB", (16, 16), (238, 226, 196)); d = ImageDraw.Draw(img); r = random.Random(5)
    for x in range(2, 15, 3): [d.point((x, y), fill=(60, 44, 90)) for y in range(1, 15) if r.random() < .7]
    img.save(T + "array_table_scroll.png"); b = W.box; w = "wood"
    table = [b([0, 10.4, 0], [16, 12, 16], w), b([.8, 9, .8], [15.2, 10.4, 15.2], "trim")] + [b([x, 0, z], [x + 2.2, 9, z + 2.2], w) for x in (.8, 13) for z in (.8, 13)] + [b([1.4, 2.4, 1.9], [2.4, 3.6, 14.1], w), b([13.6, 2.4, 1.9], [14.6, 3.6, 14.1], w), b([2.4, 2.5, 7.2], [13.6, 3.5, 8.8], w)]
    table += [b([3, 12, 4.6], [12.6, 12.9, 14.2], "stone"), {"from": [3, 12.92, 4.6], "to": [12.6, 12.92, 14.2], "faces": {"up": {"texture": "#plate", "uv": [0, 0, 16, 16]}}, "neoforge_data": {"block_light": 14, "sky_light": 14}}]
    table += [b([1, 12, 1], [8.4, 12.25, 3.6], "scroll"), b([.6, 12, .7], [1.4, 12.9, 3.9], w), b([8, 12, .7], [8.8, 12.9, 3.9], w), b([10.4, 12, 1.2], [12.6, 12.9, 3.4], "ink"), b([13.6, 12, 1], [15.2, 12.5, 2.6], "trim"), b([13.9, 12.5, 1.3], [14.9, 14.6, 2.3], "lamp", light=15), b([13.6, 14.6, 1], [15.2, 15.1, 2.6], "trim"),
              b([13.9, 12, 5.4], [14.5, 12.6, 12], "shaft", turn=("y", 22.5, [14, 12, 9])), b([13.8, 11.95, 12], [14.6, 12.7, 13.6], "hair", turn=("y", 22.5, [14, 12, 9]))]
    write_json(A + "models/block/array_table.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"wood": B + "forge_wood", "trim": B + "forge_trim", "stone": B + "array_side", "plate": B + "array_table_plate", "scroll": B + "array_table_scroll",
        "ink": "minecraft:block/black_concrete", "lamp": "minecraft:block/shroomlight", "shaft": "minecraft:block/stripped_oak_log", "hair": "minecraft:block/white_wool", "particle": "#wood"}, "elements": table,
        "display": {"gui": {"rotation": [30, 35, 0], "scale": [.62, .62, .62]}}})
    write_json(A + "blockstates/array_table.json", {"variants": {f"facing={f}": {"model": B + "array_table", "y": y} for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270))}}); write_json(A + "models/item/array_table.json", {"parent": B + "array_table"})

    rng = np.random.default_rng(12); n = 32; v = W.noise(n, n, 8, 31) * .6 + W.noise(n, n, 3, 32) * .4; rgb = W.ramp(.1 + .7 * v, (18, 14, 28), (46, 38, 66), (84, 74, 112)); vein = np.abs(W.noise(n, n, 10, 77) - .5); rgb = np.where((vein < .013)[..., None], np.array((150, 92, 255)), np.where((vein < .034)[..., None], rgb * .6 + np.array((44, 20, 90)), rgb))
    Image.fromarray(np.clip(rgb, 0, 255).astype("uint8")).save(T + "void_rock.png"); write_json(A + "models/block/void_rock.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + "void_rock"}}); write_json(A + "models/item/void_rock.json", {"parent": B + "void_rock"})
    Image.fromarray(np.clip(W.ramp(.1 + .7 * v, (18, 14, 28), (46, 38, 66), (84, 74, 112)), 0, 255).astype("uint8")).save(T + "void_rock_plain.png"); write_json(A + "models/block/void_rock_plain.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + "void_rock_plain"}})
    write_json(A + "blockstates/void_rock.json", {"variants": {"": [{"model": B + n, "x": x, "y": y, "weight": k} for n, k in (("void_rock", 2), ("void_rock_plain", 3)) for x in (0, 90) for y in (0, 90, 180)]}})
    y = np.linspace(0, 1, 32)[:, None]; x = np.linspace(-1, 1, 32)[None]; t = np.clip(1.05 - y * .85 + .12 * np.sin(x * 9 + y * 14), 0, 1); Image.fromarray(np.clip(W.ramp(t, (40, 16, 92), (132, 80, 236), (238, 222, 255)), 0, 255).astype("uint8")).save(T + "void_crystal.png")
    m = Mesh(); [m.crystal("c", *q) for q in ((8, 0, 8, 2.2, 13, 6, .32, 4, 20), (5.2, 0, 9.4, 1.5, 8.4, 6, .34, 20, 200), (10.8, 0, 6.6, 1.6, 9.2, 6, .3, 18, 30), (9.6, 0, 11, 1.2, 6, 6, .34, 24, 290), (6.4, 0, 5, 1.1, 5.4, 6, .34, 26, 120))]; m.write("void_crystal", {"c": "void_crystal"})
    write_json(A + "blockstates/void_crystal.json", {"variants": {"": [{"model": B + "void_crystal", "y": y} for y in (0, 90, 180, 270)]}})
    [loot_self(n) for n in ("array_table", "void_rock")]
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    write_json(D + "loot_table/blocks/void_crystal.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [{"type": "minecraft:item", "name": M + "void_crystal", "conditions": [silk]},
        {"type": "minecraft:item", "name": M + "void_shard", "functions": [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}]}]}]})

# --- The void ----------------------------------------------------------------------------------
def void():
    from structures import entry, pool, scrolls, manuals, STONE, HERB
    write_json(D + "dimension_type/void_rift.json", {"ultrawarm": False, "natural": False, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": False, "has_raids": False, "has_skylight": False, "has_ceiling": False, "coordinate_scale": 1.0, "ambient_light": .35, "fixed_time": 18000,
        "logical_height": 256, "min_y": 0, "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": M + "void_rift", "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0})
    write_json(D + "dimension/void_rift.json", {"type": M + "void_rift", "generator": {"type": "minecraft:flat", "settings": {"biome": M + "void_rift", "lakes": False, "features": False, "layers": [{"block": "minecraft:air", "height": 1}], "structure_overrides": []}}})
    write_json(D + "worldgen/biome/void_rift.json", {"has_precipitation": False, "temperature": .5, "downfall": 0, "effects": {"sky_color": 0x140A24, "fog_color": 0x1C1030, "water_color": 0x5A3CC0, "water_fog_color": 0x24104A, "grass_color": 0x5C9A8C, "foliage_color": 0xB090E0,
        "ambient_sound": "minecraft:ambient.soul_sand_valley.loop", "mood_sound": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 2000}, "music": {"max_delay": 6000, "min_delay": 1200, "replace_current_music": True, "sound": "minecraft:music.end"},
        "particle": {"options": {"type": M + "mote", "color": 0xA880FF, "size": 1.1}, "probability": .006}}, "spawn_costs": {}, "carvers": {}, "features": [], "spawners": {}})
    pill = lambda n, w, lo=1, hi=1: entry(M + n + "_pill", w, lo, hi); arr = lambda n, w: entry(M + n + "_array", w)
    write_json(D + "loot_table/chests/rift.json", {"type": "minecraft:chest", "pools": [pool(3, 5, entry(M + "middle_spirit_stone", 5, 2, 6), entry(M + "high_spirit_stone", 1), entry(M + "void_shard", 5, 1, 3), entry(M + "beast_core", 3, 2, 5), entry("netherite_scrap", 2, 1, 2), pill("marrow_cleansing", 1), pill("spirit_ascent", 3, 1, 2), pill("heaven_ward", 2), HERB("blood_lotus", 3, 2, 5), HERB("fire_lily", 3, 2, 5)),
        pool(1, 1, *[arr(k, 2) for k in ("gathering", "warding", "healing", "concealing", "binding")], *[arr(k, 1) for k in ("killing", "barrier", "teleport")], *[entry(M + "spirit_" + k, 1) for k in ("sword", "saber", "spear", "glaive")]),
        pool(1, 1, entry("golden_apple", 5), *scrolls(2, "star_fall", "sword_array", "sword_rain"), *scrolls(1, "void_swallow", "still_world", "heaven_severing", "nine_suns", "world_turning"), *manuals(1, "nine_heavens", "nine_phoenix")), {**pool(1, 1, entry(M + "soul_lotus")), "conditions": [{"condition": "minecraft:random_chance", "chance": .1}]}]})
    for name, chance, goods in (("sect_library", .45, ("sealing_script", "gathering_array", "warding_array")), ("auction", .4, ("gathering_array", "healing_array", "concealing_array", "void_shard")), ("spirit_hall", .5, ("void_shard", "warding_array", "binding_array")), ("spirit_ruin", .5, ("void_shard", "killing_array", "barrier_array")), ("tomb", .35, ("sealing_script", "binding_array", "void_shard"))):
        p = D + f"loot_table/chests/{name}.json"; t = json.load(open(p, encoding="utf8")); t["pools"].append({"rolls": 1, "entries": [entry(M + g) for g in goods], "conditions": [{"condition": "minecraft:random_chance", "chance": chance}]}); write_json(p, t)
    write_json(D + "loot_modifiers/found_quality.json", {"type": M + "found_quality", "conditions": []}); write_json(MC.replace("minecraft", "neoforge") + "loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries": [M + "found_quality"]})

def recipes():
    write_json(D + "recipe/array_table.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PSA", "DDD", "W W"], "key": {"P": {"item": "minecraft:paper"}, "S": {"item": M + "spirit_stone"}, "A": {"item": "minecraft:amethyst_shard"}, "D": {"item": "minecraft:polished_deepslate"}, "W": {"tag": "minecraft:logs"}}, "result": {"id": M + "array_table", "count": 1}})
    for n in INKS:                                                   # without a table they come out badly
        p = D + f"recipe/{n}_talisman.json"; r = json.load(open(p, encoding="utf8")); r["result"]["components"] = {M + "quality": "flawed"}; write_json(p, r)

def run(item, loot_self):
    os.makedirs(S, exist_ok=True); fig = figures(); assert len(fig) == 14, fig.keys(); check(fig)
    lights(); items(item, fig); blocks(fig, loot_self); recipes()
