"""Everything that is sealed: the rings of the great seal, the chains, and the dark stone the Sealed Gate is built of. Run through gen_assets.py."""
import math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, D, MC, write_json
from sigils import E, N, TAU, around, light, motif
import workshop as W
import deco

B = "endlessheavens:block/"
S, T = A + "textures/seal/", A + "textures/block/"
# Where one ring ends and the next begins, from the outside to the core. The same numbers are in client/SealPainter.java.
EDGES = (1.0, .84, .69, .54, .39, .22)

# --- The seal ----------------------------------------------------------------------------------
def soft(img, path, size=512, glow=.008, strength=.75):
    """White with a glow, drawn smoothly at every size."""
    light(img, size, glow, strength).save(path); write_json(path + ".mcmeta", {"texture": {"blur": True, "clamp": True}})

def ring(k):
    """One ring with its pattern, and one piece of the channel that has to line up at the top."""
    from particles import strokes, BIG
    e = E(.985); out, inn = EDGES[k], EDGES[k + 1]; mid, wide = (out + inn) / 2, out - inn; at = lambda x, y: ((x * .985 + 1) * BIG / 2, (y * .985 + 1) * BIG / 2)
    if k == 0:
        small = Image.new("L", (BIG, BIG)); d = ImageDraw.Draw(small)
        for j, a in enumerate(around(28)): strokes(d, at, math.cos(a) * mid, math.sin(a) * mid, .043, a + math.pi / 2, 900 + j)
        e.img.paste(small.resize((N, N), Image.LANCZOS)); e.d = ImageDraw.Draw(e.img)
    elif k == 4:
        for turn in (0, 36):
            a = around(5, -90 + turn); [e.line([(math.cos(a[j]) * (out - .02), math.sin(a[j]) * (out - .02)), (math.cos(a[(j + 2) % 5]) * (out - .02), math.sin(a[(j + 2) % 5]) * (out - .02))], .01, 210) for j in range(5)]
        e.dot(0, 0, inn + .012, 0)
    else:
        kind, n = {1: ("trigram", 8), 2: ("stone", 14), 3: ("flame", 12)}[k]
        for j, a in enumerate(around(n, -90 + 180 / n)): e.at(math.cos(a) * mid, math.sin(a) * mid, wide * .33, math.degrees(a) + 90); motif(e, kind, j)
        e.at()
        if k == 1: [e.dot(math.cos(a) * mid, math.sin(a) * mid, .014) for a in around(8) if abs(a + math.pi / 2) > .1]
    for r, w in ((out - .008, .01), (inn + .012, .009), (out - .026, .004)): e.ring(0, 0, r, w)
    # The channel: a clear window with a bright bar in it, and small teeth beside it that show which way is up
    h = {0: .075, 1: .07, 2: .062, 3: .055, 4: .05}[k]; e.poly([(-h, -out + .014), (h, -out + .014), (h, -inn - .014), (-h, -inn - .014)], 0, 255, .009)
    e.poly([(-.02, -out), (.02, -out), (.02, -inn), (-.02, -inn)], 255, 255, .004); e.poly([(0, -mid - .042), (.042, -mid), (0, -mid + .042), (-.042, -mid)], 255, 255, .006); e.dot(0, -mid, .015, 0)
    for q in (-1, 1): e.poly([(q * h, -mid - .03), (q * (h + .035), -mid), (q * h, -mid + .03)], 255, 255, .004)
    return e.img

def core():
    """The two halves of the world, with an eye each."""
    e = E(.985); r = .185; e.dot(0, 0, r, 235); e.d.pieslice([*e.p(-r, -r), *e.p(r, r)], -90, 90, fill=45); e.dot(0, -r / 2, r / 2, 235); e.dot(0, r / 2, r / 2, 45); e.dot(0, -r / 2, .03, 45); e.dot(0, r / 2, .03, 235)
    e.ring(0, 0, r, .009); e.ring(0, 0, .212, .006); e.poly([(-.02, -.215), (.02, -.215), (0, -.17)], 255, 255, .004)
    return e.img

def veil():
    """Qi that turns around the middle: what lies behind the seal."""
    n = 512; v = np.linspace(-1, 1, n); x, y = np.meshgrid(v, v); r, a = np.hypot(x, y), np.arctan2(y, x)
    q = W.noise(512, 512, 90, 21); u = ((a / TAU + 1.25 * np.log(r + .06) / 2) % 1 * 511).astype(int); s = np.clip(r * 511, 0, 511).astype(int); cloud = q[s, u] * .5 + W.noise(512, 512, 60, 4)[np.clip(((y + 1) * 255), 0, 511).astype(int), np.clip(((x + 1) * 255), 0, 511).astype(int)] * .5
    arms = .5 + .5 * np.cos(3 * a + 9 * np.log(r + .06)); t = np.clip(.14 + .75 * arms ** 2.2 * cloud * 1.5 + .5 * np.exp(-(r / .16) ** 2), 0, 1) * np.clip((1 - r) * 14, 0, 1)
    out = np.full((n, n, 4), 255, "uint8"); out[..., 3] = (t * 255).astype("uint8"); Image.fromarray(out, "RGBA").save(S + "veil.png"); write_json(S + "veil.png.mcmeta", {"texture": {"blur": True, "clamp": True}})

def disc():
    v = np.linspace(-1, 1, 256); x, y = np.meshgrid(v, v); out = np.full((256, 256, 4), 255, "uint8"); out[..., 3] = (np.clip((1 - np.hypot(x, y)) * 30, 0, 1) * 255).astype("uint8"); Image.fromarray(out, "RGBA").save(S + "disc.png"); write_json(S + "disc.png.mcmeta", {"texture": {"blur": True, "clamp": True}})

def chain():
    """Two links seen from the front and one from the side, over and over."""
    k = 8; img = Image.new("L", (32 * k, 64 * k)); d = ImageDraw.Draw(img); c = 16 * k
    for y0 in (-32, 0, 32, 64):
        y = y0 * k; d.rounded_rectangle((c - 9 * k, y + 2 * k, c + 9 * k, y + 26 * k), 9 * k, outline=255, width=int(3.4 * k)); d.rounded_rectangle((c - 7 * k, y + 4 * k, c + 7 * k, y + 24 * k), 7 * k, outline=150, width=k)
        d.rounded_rectangle((c - 2 * k, y + 19 * k, c + 2 * k, y + 41 * k), 2 * k, fill=230)
    a = np.asarray(img.filter(ImageFilter.GaussianBlur(k)), float); a = np.maximum(np.asarray(img, float), a * .8); out = np.full((64, 32, 4), 255, "uint8"); out[..., 3] = np.asarray(Image.fromarray(a.astype("uint8")).resize((32, 64), Image.LANCZOS))
    Image.fromarray(out, "RGBA").save(S + "chain.png"); write_json(S + "chain.png.mcmeta", {"texture": {"blur": True}})

# --- The stone ---------------------------------------------------------------------------------
DARK, MID, PALE = (22, 21, 32), (46, 45, 64), (84, 82, 108)
VIOLET, GOLD = (196, 132, 255), (232, 188, 96)
def stone(seed, lo=.18, hi=.62): v = W.noise(128, 128, 30, seed) * .7 + W.noise(128, 128, 6, seed + 50) * .3; return W.picture(W.ramp(lo + (hi - lo) * v, DARK, MID, PALE)).convert("RGBA")
def bevel(d, box, up=(112, 110, 140, 255), down=(12, 11, 18, 255), w=3):
    x1, y1, x2, y2 = box; d.rectangle((x1, y1, x2, y1 + w), fill=up); d.rectangle((x1, y1, x1 + w, y2), fill=(88, 86, 112, 255)); d.rectangle((x1, y2 - w, x2, y2), fill=down); d.rectangle((x2 - w, y1, x2, y2), fill=(18, 17, 26, 255))
def save(img, name): img.resize((32, 32), Image.LANCZOS).save(T + name + ".png")
def glyph(d, x, y, s, seed, fill, turn=0, w=1):
    """One of the invented characters of the seal."""
    from particles import strokes, BIG
    m = Image.new("L", (BIG, BIG)); strokes(ImageDraw.Draw(m), lambda a, b: ((a + 1) * BIG / 2, (b + 1) * BIG / 2), 0, 0, .8, turn, seed); m = m.filter(ImageFilter.MaxFilter(9 if w > 1 else 5)).resize((s, s), Image.LANCZOS); d.paste(Image.new("RGBA", (s, s), fill), (x - s // 2, y - s // 2), m)

def glowing(name, img, marks, color, folder=True):
    """A stone and the lines in it, which shine in the dark: two pictures and a model with both."""
    halo = marks.filter(ImageFilter.GaussianBlur(5)); base = img.copy(); base.paste(Image.new("RGBA", img.size, (*[int(c * .55) for c in color], 255)), (0, 0), halo.point(lambda v: int(v * .7))); base.paste(Image.new("RGBA", img.size, (*color, 255)), (0, 0), marks); save(base, name)
    a = np.maximum(np.asarray(marks, float), np.asarray(halo, float) * .35); g = np.zeros((128, 128, 4), "uint8"); g[..., :3] = color; g[..., 3] = a.astype("uint8"); save(Image.fromarray(g, "RGBA"), name + "_glow")

def lit_cube(name, en, de, side, end=None, axis=False):
    """A cube with a second, bright skin on it."""
    end = end or side; f = lambda t: {q: {"texture": t if q not in ("up", "down") else t + "e", "uv": [0, 0, 16, 16], "cullface": q} for q in deco.ALL}
    glow = {q: {**v, "neoforge_data": {"block_light": 13, "sky_light": 13, "ambient_occlusion": False}} for q, v in f("#g").items()}
    model = lambda n, x=None: write_json(A + f"models/block/{n}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": B + side, "s": B + side, "se": B + end, "g": B + side + "_glow", "ge": B + end + "_glow"},
        "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": f("#s")}, {"from": [0, 0, 0], "to": [16, 16, 16], "faces": glow}]})
    model(name); deco.item(name); deco.named(name, en, de)
    deco.states(name, {"axis=y": {"model": B + name}, "axis=z": {"model": B + name, "x": 90}, "axis=x": {"model": B + name, "x": 90, "y": 90}} if axis else {"": {"model": B + name}})

def blocks():
    # Plain bricks and paving
    img = stone(1); d = ImageDraw.Draw(img)
    for x1, y1, x2, y2 in ((0, 0, 62, 62), (64, 0, 127, 62), (-32, 64, 30, 127), (32, 64, 94, 127), (96, 64, 160, 127)): bevel(d, (x1, y1, x2, y2))
    save(img, "sealstone_bricks")
    img = stone(2, .1, .5); d = ImageDraw.Draw(img); bevel(d, (0, 0, 127, 127)); d.polygon(((64, 14), (114, 64), (64, 114), (14, 64)), outline=(12, 11, 18, 255), width=4); d.polygon(((64, 20), (108, 64), (64, 108), (20, 64)), outline=(96, 94, 122, 255), width=2); save(img, "sealstone_tiles")
    for n, en, de in (("sealstone_bricks", "Sealstone Bricks", "Siegelsteinziegel"), ("sealstone_tiles", "Sealstone Tiles", "Siegelsteinfliesen")):
        deco.model(n, {"all": n}, parent="minecraft:block/cube_all"); deco.states(n, {"": {"model": B + n}}); deco.item(n); deco.named(n, en, de)
    deco.plain_stairs("sealstone_stairs", "sealstone_bricks"); deco.named("sealstone_stairs", "Sealstone Stairs", "Siegelsteintreppe"); deco.slab("sealstone_slab", "sealstone_bricks"); deco.named("sealstone_slab", "Sealstone Slab", "Siegelsteinstufe", slab=True)
    # Carved with a character
    img = stone(3); d = ImageDraw.Draw(img); bevel(d, (0, 0, 127, 127)); d.rectangle((14, 14, 113, 113), outline=(12, 11, 18, 255), width=4); m = Image.new("L", (128, 128)); g = Image.new("RGBA", (128, 128)); glyph(g, 64, 64, 92, 77, (255, 255, 255, 255), w=2); m = g.getchannel("A")
    glowing("carved_sealstone", img, m, VIOLET); lit_cube("carved_sealstone", "Carved Sealstone", "Gemeißelter Siegelstein", "carved_sealstone")
    # The channel in the floor that carries the power of the seal
    img = stone(4, .1, .5); d = ImageDraw.Draw(img); bevel(d, (0, 0, 127, 127)); m = Image.new("L", (128, 128)); q = ImageDraw.Draw(m); q.ellipse((22, 22, 105, 105), outline=255, width=7); q.ellipse((52, 52, 75, 75), fill=255)
    for a, b in (((64, 0), (64, 22)), ((64, 105), (64, 127)), ((0, 64), (22, 64)), ((105, 64), (127, 64))): q.line((a, b), fill=255, width=9)
    glowing("sealstone_channel", img, m, VIOLET); lit_cube("sealstone_channel", "Sealstone Channel", "Siegelsteinrinne", "sealstone_channel")
    # A pillar with a line of small characters on every side
    img = stone(5); d = ImageDraw.Draw(img); shade = np.asarray(img, float).copy(); shade[..., :3] *= (.62 + .62 * np.sin(np.linspace(.12, math.pi - .12, 128)))[None, :, None]; img = Image.fromarray(np.clip(shade, 0, 255).astype("uint8"), "RGBA"); d = ImageDraw.Draw(img)
    for x in (30, 95): d.line((x, 0, x, 127), fill=(12, 11, 18, 255), width=4); d.line((x + 4, 0, x + 4, 127), fill=(104, 102, 130, 255), width=2)
    g = Image.new("RGBA", (128, 128)); glyph(g, 64, 34, 48, 5, (255, 255, 255, 255), w=2); glyph(g, 64, 96, 48, 9, (255, 255, 255, 255), w=2); glowing("sealstone_pillar", img, g.getchannel("A"), VIOLET)
    img = stone(6); d = ImageDraw.Draw(img); bevel(d, (0, 0, 127, 127)); m = Image.new("L", (128, 128)); ImageDraw.Draw(m).ellipse((34, 34, 93, 93), outline=255, width=6); glowing("sealstone_pillar_top", img, m, VIOLET); lit_cube("sealstone_pillar", "Sealstone Pillar", "Siegelsteinsäule", "sealstone_pillar", "sealstone_pillar_top", True)
    # The ring of the gate: black bronze, plain or with gold
    def metal(seed): v = W.noise(128, 128, 26, seed); p = np.clip((W.noise(128, 128, 34, seed + 9) - .55) * 4, 0, .5)[..., None]; return W.picture(W.ramp(.12 + .5 * v, (16, 14, 20), (52, 44, 52), (118, 96, 82)) * (1 - p) + np.array((44, 84, 80)) * p).convert("RGBA")
    img = metal(7); d = ImageDraw.Draw(img); [W.meander(d, x, y, 38, (12, 10, 14, 255), 6) or W.meander(d, x - 2, y - 2, 38, (128, 106, 84, 255), 3) for x in (14, 76) for y in (14, 76)]; save(img, "gate_ring")
    deco.model("gate_ring", {"all": "gate_ring"}, parent="minecraft:block/cube_all"); deco.states("gate_ring", {"": {"model": B + "gate_ring"}}); deco.item("gate_ring"); deco.named("gate_ring", "Gate Ring", "Torring")
    img = metal(8); d = ImageDraw.Draw(img)
    for r, c, w in ((60, (12, 10, 14, 255), 5), (56, (150, 116, 66, 255), 4)): d.ellipse((64 - r, 64 - r, 64 + r, 64 + r), outline=c, width=w)
    g = Image.new("RGBA", (128, 128)); glyph(g, 64, 64, 84, 41, (255, 255, 255, 255), w=2); glowing("gate_ring_rune", img, g.getchannel("A"), (255, 208, 120)); lit_cube("gate_ring_rune", "Gate Ring Rune", "Torring mit Rune", "gate_ring_rune")
    # White, for the gate above
    v = W.noise(128, 128, 30, 31); img = W.picture(W.ramp(.45 + .5 * v, (150, 158, 176), (214, 220, 230), (252, 252, 250))).convert("RGBA"); d = ImageDraw.Draw(img); bevel(d, (0, 0, 127, 127), (255, 255, 255, 255), (140, 146, 164, 255)); [W.meander(d, x, y, 38, (156, 164, 184, 255), 5) for x in (14, 76) for y in (14, 76)]; save(img, "heaven_ring")
    deco.model("heaven_ring", {"all": "heaven_ring"}, parent="minecraft:block/cube_all"); deco.states("heaven_ring", {"": {"model": B + "heaven_ring"}}); deco.item("heaven_ring"); deco.named("heaven_ring", "Heavenly Gate Ring", "Himmlischer Torring")
    img = W.picture(W.ramp(.5 + .5 * v, (170, 176, 190), (226, 230, 236), (255, 255, 252))).convert("RGBA"); d = ImageDraw.Draw(img); d.ellipse((6, 6, 121, 121), outline=(214, 172, 86, 255), width=6); g = Image.new("RGBA", (128, 128)); glyph(g, 64, 64, 84, 23, (255, 255, 255, 255), w=2)
    glowing("heaven_ring_rune", img, g.getchannel("A"), (240, 178, 60)); lit_cube("heaven_ring_rune", "Heavenly Gate Rune", "Himmlischer Torring mit Rune", "heaven_ring_rune")

def anchor():
    """A stele that holds one chain. Broken, it is cracked and dark."""
    from mesh import Mesh
    img = stone(11, .2, .7); d = ImageDraw.Draw(img); bevel(d, (0, 0, 127, 127)); save(img, "seal_anchor")
    v = stone(12, .3, .8); g = Image.new("RGBA", (128, 128)); [glyph(g, 64, y, 40, s, (255, 255, 255, 255), w=2) for y, s in ((22, 13), (64, 29), (106, 52))]; d = ImageDraw.Draw(v); d.rectangle((28, 0, 100, 127), fill=(20, 18, 30, 255)); d.rectangle((28, 0, 100, 127), outline=(150, 118, 70, 255), width=4)
    dead = v.copy(); dead.paste(Image.new("RGBA", v.size, (74, 72, 90, 255)), (0, 0), g.getchannel("A")); d = ImageDraw.Draw(dead); d.line((30, 20, 58, 44, 50, 70, 88, 96, 96, 127), fill=(6, 5, 9, 255), width=5); d.line((58, 44, 96, 30), fill=(6, 5, 9, 255), width=4); save(dead, "seal_anchor_dead"); glowing("seal_anchor_face", v, g.getchannel("A"), VIOLET)
    def shape(face, glow):
        m = Mesh(); m.box("s", (1, 0, 1), (15, 3, 15)); m.box("s", (2.5, 3, 2.5), (13.5, 5, 13.5))
        side = lambda y, w: [(8 - w, y, 8 - w), (8 + w, y, 8 - w), (8 + w, y, 8 + w), (8 - w, y, 8 + w)]
        lo, hi = side(5, 4.2), side(23, 3.1)
        for j in range(4): a, b = lo[j], lo[(j + 1) % 4]; c, e = hi[(j + 1) % 4], hi[j]; m.face(face, [b, a, e, c], [(0, 1), (1, 1), (1, 0), (0, 0)])
        m.box("b", (4.2, 23, 4.2), (11.8, 24.4, 11.8)); top = side(24.4, 3)
        for j in range(4): m.face("s", [top[(j + 1) % 4], top[j], (8, 29.5, 8)], [(0, 1), (1, 1), (.5, 0)])
        for x, z in ((2.2, 2.2), (13.8, 2.2), (2.2, 13.8), (13.8, 13.8)): m.tube("b", (x, 3, z), (x, 7.5, z), .8, .5, n=6)
        return m
    t = {"s": "seal_anchor", "f": "seal_anchor_face", "x": "seal_anchor_dead", "b": "chest_bronze_lid" if os.path.exists(T + "chest_bronze_lid.png") else "cauldron_bronze"}
    shape("f", True).write("seal_anchor", t); shape("x", False).write("seal_anchor_broken", t, item=False)
    write_json(A + "blockstates/seal_anchor.json", {"variants": {"broken=false": {"model": B + "seal_anchor"}, "broken=true": {"model": B + "seal_anchor_broken"}}})
    for n in ("gate_heart", "seal_veil"): write_json(A + f"models/block/{n}.json", {"textures": {"particle": B + "gate_ring_rune"}, "elements": []}); write_json(A + f"blockstates/{n}.json", {"variants": {"": {"model": B + n}}}); write_json(A + f"models/item/{n}.json", {"parent": B + "gate_ring_rune"})

def recipes():
    shaped = lambda out, n, rows, **key: write_json(D + f"recipe/{out}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": rows, "key": {k: {"item": v if ":" in v else "minecraft:" + v} for k, v in key.items()}, "result": {"id": "endlessheavens:" + out, "count": n}})
    cut = lambda src, out, n=1: write_json(D + f"recipe/{out}_from_cutting.json", {"type": "minecraft:stonecutting", "ingredient": {"item": "endlessheavens:" + src}, "result": {"id": "endlessheavens:" + out, "count": n}})
    s = "endlessheavens:sealstone_bricks"; shaped("sealstone_bricks", 8, ["ddd", "dad", "ddd"], d="polished_deepslate", a="amethyst_shard"); [cut("sealstone_bricks", o, n) for o, n in (("sealstone_tiles", 1), ("carved_sealstone", 1), ("sealstone_channel", 1), ("sealstone_pillar", 1), ("sealstone_stairs", 1), ("sealstone_slab", 2))]
    shaped("gate_ring", 4, ["bc", "cb"], b=s, c="copper_ingot"); shaped("gate_ring_rune", 4, ["rr", "rg"], r="endlessheavens:gate_ring", g="glowstone_dust"); shaped("heaven_ring", 4, ["bc", "cb"], b="endlessheavens:white_marble", c="copper_ingot"); shaped("heaven_ring_rune", 4, ["rr", "rg"], r="endlessheavens:heaven_ring", g="glowstone_dust")

def run():
    os.makedirs(S, exist_ok=True); [soft(ring(k), S + f"ring_{k}.png") for k in range(5)]; soft(core(), S + "core.png"); veil(); disc(); chain(); blocks(); anchor(); recipes()

if __name__ == "__main__":     # an overview for checking
    import sys; run(); out = Image.new("RGBA", (1560, 1040), (16, 14, 24, 255))
    def put(path, c, x, y, q, turn=0): i = Image.open(path).convert("RGBA").resize((q, q), Image.LANCZOS).rotate(turn); out.paste(Image.new("RGBA", (q, q), (*c, 255)), (x, y), i.getchannel("A"))
    for j, turns in enumerate(((0,) * 5, (45, -90, 135, 90, -45))):
        put(S + "veil.png", (90, 40, 160), j * 520, 0, 512); [put(S + f"ring_{k}.png", (206, 150, 255) if j else (255, 214, 130), j * 520, 0, 512, t) for k, t in enumerate(turns)]; put(S + "core.png", (255, 230, 180), j * 520, 0, 512)
    for i, n in enumerate(("sealstone_bricks", "sealstone_tiles", "carved_sealstone", "sealstone_channel", "sealstone_pillar", "sealstone_pillar_top", "gate_ring", "gate_ring_rune", "heaven_ring", "heaven_ring_rune", "seal_anchor", "seal_anchor_face", "seal_anchor_dead")):
        t = Image.open(T + n + ".png").convert("RGBA").resize((96, 96), 0); [out.paste(t, (10 + i % 7 * 215 + a * 96, 530 + i // 7 * 215 + b * 96)) for a in range(2) for b in range(2)]
    put(S + "chain.png", (220, 180, 255), 1100, 40, 256); out.convert("RGB").save(sys.argv[1])
