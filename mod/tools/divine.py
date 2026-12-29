"""The divine beasts and what they leave, the cores of all beasts, and the chests of hidden places."""
import math
import numpy as np
from PIL import Image
import flora, keepsakes
from beasts import Beast, eyes, mix
from common import A, D, write_json

M = "endlessheavens:"
BEASTS = {"vermilion_bird": ("Vermilion Bird", "Zinnobervogel"), "white_tiger": ("White Tiger", "Weißer Tiger"), "black_tortoise": ("Black Tortoise", "Schwarze Schildkröte")}

def bird():
    R, O, Y, D_, W = (206, 36, 30), (246, 116, 34), (255, 214, 96), (110, 14, 28), (255, 244, 206)
    def paint(k, f, x, y, w, h, r):
        if k == "beak": return (246, 196, 84) if y == 0 else (206, 140, 50)
        if k == "claw": return (232, 186, 90) if y % 3 else (178, 122, 52)
        if k == "head": return eyes(f, x, y, w, h, 1, (255, 236, 130), dark=(40, 6, 12)) or mix(R, O, .5 if f == "top" else r.random() * .3)
        if k == "crest": return mix(O, W, 1 - y / max(1, h - 1)) if f not in ("top", "bottom") else W
        if k in ("wing", "wing_r", "plume"):
            along = (x if k == "wing" else w - 1 - x) / max(1, w - 1) if k != "plume" else 0; back = y / max(1, h - 1) if f in ("top", "bottom") else .5
            c = mix(R, O, min(1, back * 1.1)); c = mix(c, Y, max(0, back - .6) * 2.2); c = mix(c, D_, max(0, .3 - back) * 1.4)
            return mix(c, D_, .45) if x % 3 == 2 and back > .3 else mix(c, W, .25 * along * back)
        if k == "tail":
            t = (y if f in ("top", "bottom") else x) / max(1, (h if f in ("top", "bottom") else w) - 1); return mix(O, Y, t) if f in ("top", "bottom") and abs(x - (w - 1) / 2) < .8 else mix(R, O, t)
        if k == "eyespot": e = max(abs(x - (w - 1) / 2) / w, abs(y - (h - 1) / 2) / h) * 2; return (40, 150, 150) if e < .35 else Y if e < .7 else O
        if f == "bottom": return mix(O, Y, .5)
        return mix(mix(R, D_, .25 if (x + 2 * y) % 5 == 0 else 0), O, r.random() * .25 + (y / h * .4 if f != "top" else 0))
    b = Beast("vermilion_bird", [256, 128], paint)
    b.part("body", [0, 11, 0], (-4, -4, -7, 8, 8, 10, "body"), (-3, -3, 3, 6, 6, 5, "body"), (-3, -3.5, -9, 6, 6, 3, "body"))
    b.part("neck", [0, 9, -7], (-2, -9, -2, 4, 11, 4, "body"), rot=(22, 0, 0))
    b.part("head", [0, 0, -10.5], (-2.5, -4, -3.5, 5, 5, 6, "head"), (-1, -1.6, -7.5, 2, 2, 4, "beak"), (-.5, -10, -1, 1, 6, 2, "crest"), (-.5, -9, 1.4, 1, 6, 2, "crest"), (-.5, -7, 3.6, 1, 5, 2, "crest"))
    b.legs(2, 14, 1, 1, 2, 8, 2)
    b.parts = [p for p in b.parts if not p["name"].startswith("leg_back")]
    b.part("folded", [0, 8, -1], (4, -2, -5, 1, 6, 14, "body"), (-5, -2, -5, 1, 6, 14, "body"), (4.2, 0, 6, 1, 3, 9, "body"), (-5.2, 0, 6, 1, 3, 9, "body"))
    b.part("wing_left", [4, 8, -2], (0, -1, -5, 13, 2, 9, "wing"), (3, -.5, 3, 11, 1, 6, "wing"), (13, -.5, -4, 11, 1, 13, "wing"), (24, -.4, -1, 8, 1, 10, "wing"))
    b.part("wing_right", [-4, 8, -2], (-13, -1, -5, 13, 2, 9, "wing_r"), (-14, -.5, 3, 11, 1, 6, "wing_r"), (-24, -.5, -4, 11, 1, 13, "wing_r"), (-32, -.4, -1, 8, 1, 10, "wing_r"))
    for i, (x, turn, up, long) in enumerate(((0, 0, -4, 22), (1.6, 12, -10, 19), (-1.6, -12, -10, 19), (2.6, 24, -16, 15), (-2.6, -24, -16, 15))):
        b.part(f"tail{i}", [x, 9, 7], (-1.5, -.5, 0, 3, 1, long, "tail"), (-2.5, -.7, long, 5, 1, 5, "eyespot"), rot=(up, turn, 0))
    return b

def tiger():
    W, K, G, I, P = (244, 244, 238), (34, 36, 46), (222, 178, 84), (108, 214, 240), (206, 140, 140)
    def stripe(a, y): return (a + int(2 * math.sin(y * .8))) % 6 == 0
    def paint(k, f, x, y, w, h, r):
        if k == "head":
            e = eyes(f, x, y, w, h, 4, I, dark=(12, 20, 30))
            if e: return e
            if f == "front" and (x == w // 2 and y <= 3 or y in (0, 2) and abs(x - w // 2) <= 1): return G
            return K if f in ("left", "right", "top") and stripe(x if f != "top" else y, y if f != "top" else x) else W
        if k == "snout": return P if f == "front" and y == 0 and 1 <= x <= w - 2 else K if f == "front" and y == h - 1 else W
        if k == "tusk": return (250, 244, 220)
        if k == "ear": return K if y == 0 else P if f == "front" else W
        if k == "gold": return mix(G, (255, 236, 160), .7 if (x + y) % 3 == 0 else r.random() * .3)
        if k == "mane": return mix(W, (204, 214, 226), .8 if (x * 3 + y) % 4 == 0 else r.random() * .3)
        if k == "leg": return K if y in (2, 5) and f != "front" else mix(W, I, .5) if y == h - 1 else W
        if k == "tail": return K if (y if f in ("top", "bottom") else x) % 5 < 2 else W
        if f == "bottom": return W
        return K if (stripe(x, y) if f in ("left", "right") else stripe(y, x)) and not (f in ("left", "right") and y > h - 3) else W
    b = Beast("white_tiger", [256, 128], paint)
    b.part("body", [0, 9, 0], (-5.5, -5, -3, 11, 10, 14, "body"), (-6.5, -6.5, -12, 13, 12, 10, "body"), (-7, -7.5, -13, 14, 11, 3, "mane"), (-4, -8, -8, 8, 2, 5, "gold"), (-2.5, -6.5, 0, 5, 2, 7, "gold"))
    b.part("head", [0, 5, -13], (-5.5, -6, -7, 11, 10, 8, "head"), (-3, -.5, -10.5, 6, 4, 4, "snout"), (-2.4, 3, -10, 1, 3, 1, "tusk"), (1.4, 3, -10, 1, 3, 1, "tusk"), (-6, -9, -3, 3, 4, 2, "ear"), (3, -9, -3, 3, 4, 2, "ear"), (-7, -2, -4, 2, 6, 4, "mane"), (5, -2, -4, 2, 6, 4, "mane"))
    b.legs(3.6, 13, -8.5, 7.5, 5, 11, 5)
    b.part("tail0", [0, 5, 10.5], (-1.5, -1.5, 0, 3, 3, 10, "tail"), (-1.5, -3.5, 9, 3, 3, 9, "tail"), (-2, -4, 17, 4, 4, 5, "mane"), rot=(-24, 0, 0))
    return b

def tortoise():
    S, L, J, D_, X, V, E = (30, 42, 50), (58, 92, 104), (112, 208, 214), (14, 20, 28), (66, 88, 88), (40, 110, 92), (255, 206, 84)
    def paint(k, f, x, y, w, h, r):
        if k == "shell":
            u, v = x % 6, y % 6; edge = u == 0 or v == 0
            if f == "bottom": return mix(X, (150, 150, 120), .5)
            return J if edge and (x * 5 + y * 3) % 11 < 3 else D_ if edge else mix(S, L, .85 if 2 <= u <= 3 and 2 <= v <= 3 else r.random() * .4)
        if k == "horn": return mix(L, J, 1 - y / max(1, h - 1)) if f not in ("top", "bottom") else J
        if k == "head": return eyes(f, x, y, w, h, 1, J, dark=(6, 12, 18)) or mix(X, S, r.random() * .5 + (.3 if (x + y) % 4 == 0 else 0))
        if k == "beak": return (40, 50, 52)
        if k == "beard": return mix(V, J, y / max(1, h - 1))
        if k == "leg": return (196, 200, 172) if y >= h - 1 and f == "front" and x % 2 == 0 else mix(X, S, .5 if (x + y * 2) % 4 == 0 else r.random() * .3)
        if k == "snake": return (208, 220, 170) if f == "bottom" else D_ if ((x if f != "top" else y) + 2 * (y if f != "top" else x)) % 5 == 0 else mix(V, S, r.random() * .35)
        if k == "snakehead": return eyes(f, x, y, w, h, 0, E, dark=(10, 10, 10)) or mix(V, S, .2 * r.random())
        if k == "tongue": return (222, 60, 82)
        return mix(X, S, r.random() * .5)
    b = Beast("black_tortoise", [256, 128], paint)
    b.part("body", [0, 14, 0], (-10, -3, -12, 20, 6, 24, "shell"), (-9, -7, -10, 18, 4, 20, "shell"), (-6, -10, -7, 12, 3, 14, "shell"), *[(x - 1, -13 - (z == 0), z - 1, 2, 4, 2, "horn") for x, z in ((0, -5), (0, 0), (0, 5))], *[(x - 1, -9, z - 1, 2, 3, 2, "horn") for x in (-7.5, 7.5) for z in (-7, 0, 7)])
    b.part("head", [0, 13, -12], (-3.5, -4, -9, 7, 7, 9, "head"), (-2, 0, -11, 4, 3, 3, "beak"), (-3, -7, -4, 1, 4, 1, "horn"), (2, -7, -4, 1, 4, 1, "horn"), (-1.5, 3, -9, 3, 4, 1, "beard"))
    b.legs(7.5, 16, -8.5, 8.5, 6, 8, 6)
    # The snake that lives on its back: it rises behind the shell and looks over it
    way = ((0, 15, 11, 60), (0, 9, 14.5, 95), (0, 2.5, 14, 112), (0, -3, 11.5, 140), (0, -6.5, 7, 170), (0, -7, 1, 185))
    for i, (x, y, z, turn) in enumerate(way): s = (5, 5, 4, 4, 4, 3)[i]; b.part(f"seg{i}", [x, y, z], (-s / 2, -s / 2, -1, s, s, 8, "snake"), rot=(turn, 0, 0))
    b.part("seg6", [0, -6.5, -6], (-2.5, -2, -6, 5, 4, 7, "snakehead"), (-.5, .5, -9, 1, 1, 3, "tongue"), rot=(18, 0, 0))
    return b

# --- Cores: the same shape for all, and the fire inside is that of the element ---

FIRE = {"unknown": None, "plain": ((54, 54, 62), (106, 108, 120), (168, 172, 186), (150, 156, 176), (206, 212, 226), (238, 242, 250), (255, 255, 255)),
    "fire": ((70, 14, 6), (158, 40, 14), (232, 96, 34), (240, 88, 20), (255, 160, 44), (255, 230, 130), (255, 252, 220)), "water": ((8, 26, 70), (18, 66, 142), (54, 128, 206), (36, 120, 214), (90, 184, 246), (176, 230, 255), (244, 252, 255)),
    "wood": ((10, 44, 20), (28, 96, 42), (84, 158, 66), (64, 160, 60), (142, 212, 92), (214, 246, 156), (250, 255, 230)), "metal": ((62, 54, 40), (132, 118, 84), (204, 190, 144), (196, 178, 120), (234, 220, 168), (252, 246, 214), (255, 255, 250)),
    "earth": ((48, 26, 14), (110, 68, 36), (168, 118, 68), (190, 120, 54), (226, 168, 92), (250, 218, 150), (255, 248, 222)), "lightning": ((60, 50, 12), (150, 128, 24), (232, 208, 66), (232, 200, 40), (250, 232, 96), (240, 250, 255), (180, 226, 255)),
    "ice": ((26, 62, 84), (76, 138, 168), (156, 212, 230), (130, 206, 236), (188, 236, 250), (232, 252, 255), (255, 255, 255)), "shadow": ((14, 8, 24), (42, 24, 66), (86, 54, 118), (110, 50, 160), (160, 90, 214), (218, 162, 246), (250, 230, 255)),
    "divine": ((92, 44, 8), (176, 104, 20), (238, 186, 66), (255, 176, 40), (255, 218, 104), (255, 246, 188), (255, 255, 250))}

def cores(item):
    over = []
    for i, (name, c) in enumerate(FIRE.items()):
        if c is None: continue
        item("beast_core_" + name, keepsakes.core(c[:3], c[3:])); over.append({"predicate": {M + "kind": i / 100}, "model": M + "item/beast_core_" + name})
    write_json(A + "models/item/beast_core.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/beast_core"}, "overrides": over})

# --- Trophies ---

def feather():
    def f(img, d, P, k):
        spine = [(14 + 40 * t, 58 - 52 * t + 9 * math.sin(math.pi * t)) for t in np.linspace(0, 1, 60)]
        for i, (x, y) in enumerate(spine[9:], 9):
            t = i / 59; wide = 13 * math.sin(math.pi * min(1, (t - .1) / .92)) ** .7; c = tuple(int(v) for v in flora.ramp(np.array([t]), (150, 16, 26), (226, 52, 30), (255, 150, 44), (255, 226, 120))[0])
            for side in (-1, 1): dx, dy = side * .72 * wide, side * .62 * wide; dark = .82 if i % 6 == 0 else 1 if side < 0 else .92; d.line(P((x, y), (x + dx + 3, y + dy - 5)), fill=keepsakes.mul(c, dark), width=int(2.2 * k))
        d.line(P(*spine), fill=(255, 240, 190), width=int(1.5 * k), joint="curve")
        for r, c in ((5.4, (255, 226, 120)), (3.8, (36, 140, 146)), (1.8, (14, 40, 70))): x, y = 48.5, 15; d.ellipse([v * k for v in (x - r, y - r, x + r, y + r)], fill=c)
    return keepsakes.paint(f)

def fang():
    def f(img, d, P, k):
        for q in range(5):
            for i in range(120): t = i / 119; x, y, r = 20 + 30 * t ** 1.5, 16 + 42 * t - 6 * math.sin(math.pi * t), 11.5 * (1 - t) ** .62 + .4; u = q / 4; c = mix((178, 170, 150), (255, 252, 240), u); d.ellipse([v * k for v in (x - r * (1 - .18 * q) - .05 * r * q, y - r * (1 - .18 * q), x + r * (1 - .18 * q) - .1 * r * q, y + r * (1 - .18 * q))], fill=tuple(int(v) for v in c))
        d.polygon(P((6, 12), (30, 3), (34, 14), (10, 24)), fill=(206, 156, 62)); d.polygon(P((6, 12), (30, 3), (31, 6), (7, 15)), fill=(255, 226, 138)); d.line(P((9, 20), (33, 10.5)), fill=(140, 92, 34), width=int(1.4 * k))
        for t in (.25, .5, .75): x, y = 8 + 24 * t, 18 - 9.6 * t; d.ellipse([v * k for v in (x - 1.8, y - 1.8, x + 1.8, y + 1.8)], fill=(96, 206, 236))
    return keepsakes.paint(f)

def scale():
    def f(img, d, P, k):
        for i, (q, c) in enumerate(((1, (20, 32, 42)), (.86, (44, 76, 90)), (.68, (26, 46, 58)), (.54, (72, 132, 146)), (.34, (34, 66, 80)), (.2, (140, 232, 236)))):
            p = [(32 + 26 * q * math.cos(a), 33 + 28 * q * math.sin(a)) for a in (math.radians(60 * n - 90) for n in range(6))]; d.polygon(P(*p), fill=c); d.line(P(p[4], p[5], p[0], p[1]), fill=keepsakes.mul(c, 1.35), width=int(1.3 * k), joint="curve")
        for n in range(6): a = math.radians(60 * n - 90); d.line(P((32 + 9 * math.cos(a), 33 + 9 * math.sin(a)), (32 + 24 * math.cos(a), 33 + 26 * math.sin(a))), fill=(100, 190, 200), width=int(.9 * k))
    return keepsakes.paint(f)

def loot():
    from structures import entry, pool, scrolls, manuals, HERB
    pill = lambda n, w, lo=1, hi=1: entry(M + n + "_pill", w, lo, hi); arr = lambda n, w: entry(M + n + "_array", w)
    core = lambda e, realm, w, divine=False: entry(M + "beast_core", w, 1, 3, {M + "beast_core": {"element": e, "realm": realm, "divine": divine}})
    weapons = [entry(M + "spirit_" + k, 1) for k in ("sword", "saber", "spear", "glaive", "fan", "staff")]; chance = lambda c, *e: {**pool(1, 1, *e), "conditions": [{"condition": "minecraft:random_chance", "chance": c}]}
    write_json(D + "loot_table/chests/hidden.json", {"type": "minecraft:chest", "pools": [
        pool(3, 5, entry(M + "middle_spirit_stone", 6, 2, 6), entry(M + "high_spirit_stone", 2, 1, 2), entry(M + "void_shard", 2, 1, 2), pill("marrow_cleansing", 1), pill("spirit_ascent", 3, 1, 2), pill("bone_forging", 1), pill("heaven_ward", 1), HERB("blood_lotus", 2, 2, 4), HERB("snow_lotus", 2, 2, 4), HERB("purple_lingzhi", 2, 2, 4)),
        pool(1, 2, *[core(e, 2, 1) for e in ("fire", "water", "wood", "metal", "earth", "ice", "lightning")]),
        pool(1, 1, *weapons, *[arr(k, 1) for k in ("gathering", "warding", "healing", "teleport", "barrier")], *scrolls(2, "sword_array", "white_tiger", "phoenix_flight", "black_tortoise"), *manuals(2, "nine_heavens", "heaven_swallowing", "nine_phoenix")), chance(.15, entry(M + "soul_lotus"))]})
    write_json(D + "loot_table/chests/divine.json", {"type": "minecraft:chest", "pools": [
        pool(4, 6, entry(M + "high_spirit_stone", 5, 2, 4), entry(M + "middle_spirit_stone", 4, 6, 14), pill("marrow_cleansing", 2), pill("bone_forging", 2), pill("spirit_ascent", 3, 2, 3), entry("netherite_scrap", 2, 1, 3), entry("enchanted_golden_apple", 1)),
        pool(1, 1, *weapons), pool(1, 1, *scrolls(1, "white_tiger", "phoenix_flight", "black_tortoise", "nine_suns", "world_turning", "heaven_severing", "still_world")), chance(.5, entry(M + "soul_lotus"))]})

def run(item):
    for make in (bird, tiger, tortoise):
        b = make(); b.save(); write_json(A + f"models/item/{b.name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"}); write_json(D + f"loot_table/entities/{b.name}.json", {"type": "minecraft:entity", "pools": []})
    cores(item); item("vermilion_feather", feather()); item("white_tiger_fang", fang()); item("black_tortoise_scale", scale()); loot()
