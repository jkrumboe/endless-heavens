"""The alchemy cauldron and the spirit forge: their blocks, and the pictures of the two games. Run through gen_assets.py."""
import math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, write_json

M = "endlessheavens:block/"
T, G = A + "textures/block/", A + "textures/gui/"

def noise(w, h, cell, seed, wrap=True):
    """Smooth clouds between 0 and 1 that can be put next to each other."""
    r = np.random.default_rng(seed); out = np.zeros((h, w)); total = 0; amp = 1
    while cell >= 1:
        gx, gy = max(1, round(w / cell)), max(1, round(h / cell)); g = r.random((gy, gx)); y, x = np.arange(h) / h * gy, np.arange(w) / w * gx
        y0, x0 = y.astype(int), x.astype(int); fy, fx = (y - y0)[:, None], (x - x0)[None]; fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx); y1, x1 = (y0 + 1) % gy, (x0 + 1) % gx
        out += amp * ((g[y0][:, x0] * (1 - fx) + g[y0][:, x1] * fx) * (1 - fy) + (g[y1][:, x0] * (1 - fx) + g[y1][:, x1] * fx) * fy); total += amp; amp *= .55; cell /= 2
    return out / total

def ramp(v, *stops):
    v = np.clip(v, 0, 1); pos = np.linspace(0, 1, len(stops)); return np.dstack([np.interp(v, pos, [s[i] for s in stops]) for i in range(3)])
def picture(rgb, alpha=None):
    h, w = rgb.shape[:2]; a = np.full((h, w), 255.) if alpha is None else np.clip(alpha, 0, 1) * 255
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), a]).astype("uint8"), "RGBA")
def big(w, h, k): i = Image.new("RGBA", (w * k, h * k)); return i, ImageDraw.Draw(i)
def lit(img, mask, light=(-.5, -.8), strength=1.2, blur=6):
    """Gives a flat shape a rounded look: light from the upper left."""
    m = np.asarray(mask.filter(ImageFilter.GaussianBlur(blur)), float) / 255; gy, gx = np.gradient(m); s = (gx * light[0] * -1 + gy * light[1] * -1) * blur * strength
    c = np.asarray(img, float).copy(); c[..., :3] = np.clip(c[..., :3] * (1 + s[..., None]) + np.clip(s, 0, 1)[..., None] * 60, 0, 255); return Image.fromarray(c.astype("uint8"), "RGBA")

BRONZE = ((30, 22, 16), (84, 58, 30), (150, 106, 54), (206, 160, 88))
JADE = (74, 142, 116)

def meander(d, x, y, s, c, w=1):
    """One square curl of the old bronze patterns."""
    d.line([(x, y + s), (x, y), (x + s, y), (x + s, y + s * .75), (x + s * .3, y + s * .75), (x + s * .3, y + s * .35), (x + s * .65, y + s * .35)], fill=c, width=w)

def block_textures():
    n = 64; v = noise(n, n, 16, 3); patina = noise(n, n, 20, 9)
    def bronze(draw=None):
        rgb = ramp(.3 + .45 * v, *BRONZE); p = np.clip((patina - .55) * 5, 0, .75)[..., None]; img = picture(rgb * (1 - p) + np.array(JADE) * (.7 + .5 * v[..., None]) * p)
        if draw: draw(ImageDraw.Draw(img))
        return img
    dark, gold = (38, 28, 20, 255), (226, 184, 108, 255)
    bronze().save(T + "cauldron_bronze.png")
    def band(d):                                       # curls all around, in the middle of the picture
        for y in (22, 42): d.rectangle((0, y, 63, y + 1), fill=gold); d.line((0, y + 2, 63, y + 2), fill=dark)
        for x in range(0, 64, 16): meander(d, x + 3, 27, 10, dark, 2); meander(d, x + 2, 26, 10, gold, 1)
    bronze(band).save(T + "cauldron_band.png")
    def face(d):                                       # the glutton mask of the old vessels, 64 x 32
        for o, c in ((1, dark), (0, gold)):
            for s in (-1, 1):
                f = lambda x, y: (32 + s * x + o, y + o)
                d.line([f(0, 6), f(3, 10), f(3, 24)], fill=c, width=2); d.line([f(5, 9), f(12, 6), f(22, 8), f(27, 4), f(24, 2)], fill=c, width=2)
                d.line([f(6, 26), f(12, 28), f(20, 26), f(24, 20), f(28, 20)], fill=c, width=2); d.line([f(3, 24), f(7, 23), f(8, 20)], fill=c, width=2)
        for s in (-1, 1): x = 32 + s * 13; d.ellipse((x - 5, 12, x + 5, 20), fill=dark, outline=gold); d.ellipse((x - 2, 14, x + 2, 18), fill=(120, 240, 200, 255))
    bronze(face).save(T + "cauldron_face.png")

    s, frames = 32, 16; yy, xx = np.mgrid[0:s, 0:s] / s * 2 * math.pi; brew, coals, flames = [], [], []
    base, crack = noise(s, s, 10, 5), noise(s, s, 7, 6)
    for i in range(frames):
        t = 2 * math.pi * i / frames
        w = .5 + .25 * np.sin(xx + 1.6 * np.sin(yy + t) + 3 * base) + .25 * np.sin(2 * yy - 1.3 * np.sin(xx - t) + 4 * crack)
        brew.append(picture(ramp(w, (12, 66, 70), (28, 132, 126), (88, 206, 180), (222, 255, 236))))
        g = np.clip(1 - abs(base - .5) * 5, 0, 1) * (.75 + .25 * np.sin(t + 9 * crack)); lump = np.clip((crack - .35) * 3, 0, 1)
        coals.append(picture(ramp(g * (1.1 - .5 * lump), (34, 22, 22), (128, 34, 14), (232, 96, 24), (255, 206, 96), (255, 250, 210))))
        y, x = np.mgrid[0:s, 0:s]; up = 1 - y / s; lick = noise(s, s, 9, 11)
        lick = np.roll(lick, -2 * i, 0); width = (1 - up) ** .8 * (.52 + .1 * np.sin(4 * up * math.pi + t)); d = abs((x - s / 2 + .5) / s + .07 * np.sin(up * 7 - t)) / np.maximum(.01, width * (.55 + .9 * lick))
        flames.append(picture(ramp(1.15 - d - .35 * up, (190, 40, 10), (244, 110, 26), (255, 196, 80), (255, 250, 214)), (d < 1).astype(float)))
    for name, f, time in (("cauldron_brew", brew, 4), ("forge_embers", coals, 5), ("workshop_flame", flames, 2)):
        strip = Image.new("RGBA", (s, s * frames)); [strip.paste(p, (0, s * i)) for i, p in enumerate(f)]; strip.save(T + name + ".png"); write_json(T + name + ".png.mcmeta", {"animation": {"frametime": time, "interpolate": name != "workshop_flame"}})

    # The forge: dressed stone, soot, steel and wood
    v = noise(n, n, 12, 21); rgb = ramp(.25 + .5 * v, (34, 31, 38), (74, 68, 78), (118, 110, 116)); row = 16
    for y in range(n):
        for x in range(n):
            q = y % row; o = (x + (y // row % 2) * 16) % 32
            if q in (0, 1) or o in (0, 1): rgb[y, x] *= .38
            elif q == 2 or o == 2: rgb[y, x] *= 1.4
            elif q == row - 1 or o == 31: rgb[y, x] *= .72
    picture(rgb).save(T + "forge_brick.png")
    img = picture(ramp(.2 + .3 * v, (34, 31, 38), (74, 68, 78), (118, 110, 116))); d = ImageDraw.Draw(img); d.rectangle((0, 0, 63, 5), fill=(120, 88, 48, 255)); d.line((0, 0, 63, 0), fill=gold); d.line((0, 6, 63, 6), fill=dark)
    for x in range(2, 64, 10): meander(d, x, 1, 4, gold)
    img.save(T + "forge_trim.png")
    steel = noise(n, n, 24, 31) * .5 + np.repeat(noise(n, 1, 6, 32), n, 0) * .5; img = picture(ramp(steel, (52, 57, 68), (104, 112, 126), (170, 180, 194), (226, 234, 240))); d = ImageDraw.Draw(img)
    r = np.random.default_rng(4); [d.line((x, y, x + int(r.integers(3, 12)), y + int(r.integers(-2, 3))), fill=(70, 76, 90, 255)) for x, y in r.integers(0, 58, (14, 2)).tolist()]; img.save(T + "forge_anvil.png")
    grain = np.repeat(noise(n, 1, 8, 41), n, 0) * .7 + noise(n, n, 10, 42) * .3; img = picture(ramp(grain, (44, 28, 18), (92, 60, 36), (146, 102, 62))); d = ImageDraw.Draw(img)
    for y in (12, 13, 50, 51): d.line((0, y, 63, y), fill=(58, 60, 70, 255) if y % 2 else (120, 124, 136, 255))
    img.save(T + "forge_wood.png")
    yy, xx = np.mgrid[0:n, 0:n] - 31.5; rad = np.hypot(xx, yy) + 5 * noise(n, n, 20, 43); picture(ramp(.5 + .3 * np.sin(rad * 1.1), (70, 44, 26), (150, 106, 64), (186, 142, 92))).save(T + "forge_wood_end.png")

def box(a, b, t, faces=None, uv=None, light=0, turn=None, **own):
    x1, y1, z1, x2, y2, z2 = *a, *b; e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {}}
    def c(u1, v1, u2, v2):
        # What sticks out of the block takes its picture from the nearest place inside: cut off to nothing, it would flicker
        def fit(p, q):
            if q - p >= 16: return 0, 16
            by = max(0, -p) - max(0, q - 16); return p + by, q + by
        (u1, u2), (v1, v2) = fit(u1, u2), fit(v1, v2); return [round(v, 3) for v in (u1, v1, u2, v2)]
    for f in faces or ("up", "down", "north", "south", "east", "west"):
        auto = c(x1, z1, x2, z2) if f in ("up", "down") else c(x1, 16 - y2, x2, 16 - y1) if f in ("north", "south") else c(z1, 16 - y2, z2, 16 - y1)
        e["faces"][f] = {"texture": "#" + own.get(f, t), "uv": uv or auto}
    if light: e["neoforge_data"] = {"block_light": light, "sky_light": light}
    if turn: axis, angle, origin = turn; e["rotation"] = {"origin": origin, "axis": axis, "angle": angle}
    return e

def round_(r, y1, y2, t, uv=None, **o):
    """A solid with eight sides, made of four crossing plates."""
    q = r * .4142; out = []
    for i, angle in enumerate((0, 45)):
        turn = ("y", angle, [8, 8, 8]) if angle else None; e = i * .012
        out += [box([8 - q, y1 - e, 8 - r], [8 + q, y2 + e, 8 + r], t, ("north", "south", "up", "down"), turn=turn, **o), box([8 - r, y1 - e - .006, 8 - q], [8 + r, y2 + e + .006, 8 + q], t, ("east", "west", "up", "down"), turn=turn, **o)]
    return out

def plate(r, y, t, light=0, **o):
    """A flat round surface out of strips that lie side by side, so nothing overlaps and flickers."""
    out = []; n = 8
    for i in range(n):
        a, b = -r + 2 * r * i / n, -r + 2 * r * (i + 1) / n; w = math.sqrt(max(0, r * r - min(abs(a), abs(b)) ** 2 if a * b >= 0 else r * r)); out.append(box([8 + a, y - .2, 8 - w], [8 + b, y, 8 + w], t, ("up",), light=light))
    return out

def pipe(r, thick, y1, y2, t):
    """The same, but hollow."""
    q = r * .4142; out = []
    for i, angle in enumerate((0, 45)):
        turn = ("y", angle, [8, 8, 8]) if angle else None; e = i * .012
        for a, b in (([8 - q, 8 - r], [8 + q, 8 - r + thick]), ([8 - q, 8 + r - thick], [8 + q, 8 + r]), ([8 - r, 8 - q], [8 - r + thick, 8 + q]), ([8 + r - thick, 8 - q], [8 + r, 8 + q])): out.append(box([a[0], y1, a[1]], [b[0], y2 + e, b[1]], t, turn=turn))
    return out

def models():
    b = "bronze"
    pot = round_(6.6, 0, .8, "brick") + [{**e, "faces": {k: v for k, v in e["faces"].items() if k != "up"}} for e in round_(4.2, .8, 1.5, "fire", light=15)] + plate(4.3, 1.5, "fire", 15)
    for x, z in ((8, 2.9), (3.6, 11.2), (12.4, 11.2)):                                              # three legs, like the vessels of old
        pot += [box([x - 1, 1.6, z - 1], [x + 1, 6.6, z + 1], b), box([x - 1.35, .8, z - 1.35], [x + 1.35, 1.8, z + 1.35], b), box([x - 1.35, 4.6, z - 1.35], [x + 1.35, 6.2, z + 1.35], b)]
    pot += round_(4.8, 4.6, 5.6, b) + round_(6.1, 5.6, 6.8, b) + round_(6.7, 6.8, 10.2, "band") + round_(6, 10.2, 11, b) + plate(5.45, 11.6, "brew", 13) + pipe(5.9, .8, 11, 12.2, b) + pipe(6.8, 1.5, 12.2, 13, b)
    for s in (-1, 1):                                                                              # the handles stand on the rim
        x = 8 + s * 6.1; pot += [box([x - .5, 13, z], [x + .5, 15.2, z + 1], b) for z in (5.6, 9.4)] + [box([x - .6, 15, 5.4], [x + .6, 16, 10.6], b), box([x - .75, 15.6, 5], [x + .75, 16.2, 5.9], b), box([x - .75, 15.6, 10.1], [x + .75, 16.2, 11], b)]
        pot += [box([8 + s * 6.7 - .45, 8, 7], [8 + s * 6.7 + .45, 9.8, 9], b)]
    for z, f in ((14.75, "south"), (1.25, "north")): pot.append(box([5.4, 6.6, min(z, z - .15)], [10.6, 10.4, max(z, z - .15)], "face", uv=[0, 0, 16, 8]))
    for angle in (45, -45): pot.append(box([4.6, 1.4, 8], [11.4, 6.2, 8], "flame", ("north", "south"), [0, 0, 16, 16], 15, ("y", angle, [8, 8, 8])))

    k = "brick"
    forge = [box([0, 0, 0], [16, 7, 8.6], k), box([0, 7, 0], [16, 9.4, 1.8], k), box([0, 7, 1.8], [2, 9.4, 8.6], k), box([14, 7, 1.8], [16, 9.4, 8.6], k), box([2, 7, 7.4], [14, 8, 8.6], k),
             box([-.2, 9.4, -.1], [2.2, 10.2, 8.8], "trim"), box([13.8, 9.4, -.1], [16.2, 10.2, 8.8], "trim"), box([2.2, 9.4, -.1], [13.8, 10.2, 2], "trim"), box([1.4, 10.2, 0], [14.6, 13.4, 1.8], k), box([3, 13.4, 0], [13, 16, 1.8], k), box([2.6, 15.2, -.1], [13.4, 16.2, 2], "trim"),
             box([2, 7, 1.8], [14, 8.5, 7.4], "fire", light=15), box([4.6, 1.2, 8.5], [11.4, 5.2, 8.7], "fire", ("south",), light=15), box([4, .6, 8.6], [4.8, 5.8, 9], "anvil"), box([11.2, .6, 8.6], [12, 5.8, 9], "anvil"), box([4, 5.2, 8.6], [12, 6, 9], "anvil")]
    for x, z, a in ((8, 4.4, 45), (8, 4.4, -45)): forge.append(box([x - 4.5, 8.2, z], [x + 4.5, 12.6, z], "flame", ("north", "south"), [0, 0, 16, 16], 15, ("y", a, [x, 8, z])))
    forge += [box([4.6, 0, 9.8], [10.4, 5, 15.2], "wood", up="end", down="end"), box([5, 5, 10.4], [10, 6, 14.6], "anvil"), box([6, 6, 11.2], [9, 7.6, 13.8], "anvil"), box([4, 7.6, 10.5], [11, 9.8, 14.5], "anvil"), box([2.4, 8.2, 11.5], [4, 9.8, 13.5], "anvil"), box([1.2, 8.9, 12], [2.4, 9.8, 13], "anvil"),
              box([6.2, 9.8, 11.4], [8.8, 11.2, 12.9], "steel", turn=("y", 22.5, [7.5, 10, 12])), box([7.1, 10.2, 12.9], [7.9, 10.9, 16], "wood", turn=("y", 22.5, [7.5, 10, 12])),
              box([12, 0, 10.8], [15.6, 4.4, 11.4], "wood"), box([12, 0, 14.2], [15.6, 4.4, 14.8], "wood"), box([12, 0, 11.4], [12.6, 4.4, 14.2], "wood"), box([15, 0, 11.4], [15.6, 4.4, 14.2], "wood"), box([12.6, .4, 11.4], [15, 3.6, 14.2], "water", light=6),
              box([1.2, 0, 9.4], [1.8, 8.4, 9.9], "steel", turn=("x", -22.5, [1.5, 0, 9.6])), box([2.2, 0, 9.4], [2.8, 8.4, 9.9], "steel", turn=("x", -22.5, [2.5, 0, 9.6]))]
    tx = {"bronze": "cauldron_bronze", "band": "cauldron_band", "face": "cauldron_face", "brew": "cauldron_brew", "fire": "forge_embers", "flame": "workshop_flame", "brick": "forge_brick", "trim": "forge_trim", "anvil": "forge_anvil", "steel": "forge_anvil", "wood": "forge_wood", "end": "forge_wood_end", "water": "cauldron_brew"}
    for n, e, p in (("alchemy_cauldron", pot, "bronze"), ("spirit_forge", forge, "brick")):
        write_json(A + f"models/block/{n}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {**{k: M + v for k, v in tx.items()}, "particle": "#" + p}, "elements": e, "display": {"gui": {"rotation": [28, 35, 0], "scale": [.66, .66, .66]}}})
        write_json(A + f"blockstates/{n}.json", {"variants": {f"facing={f}": {"model": M + n, "y": y} for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270))}}); write_json(A + f"models/item/{n}.json", {"parent": M + n})

# --- Pictures of the games, four times as fine as they are shown ---

def games():
    K = 4
    def grid(w, h): y, x = np.mgrid[0:h * K, 0:w * K] / K; return x, y
    # Soft shapes that get their colour in the game
    x, y = grid(34, 60); up = 1 - y / 60; mid = 17 + 3 * np.sin(up * 5); wide = 15 * np.clip(1 - up, 0, 1) ** .7 * np.clip(up * 9 + .35, 0, 1); d = abs(x - mid) / np.maximum(wide, .01)
    a = np.clip(1.15 - d, 0, 1) ** .9 * np.clip((1 - up) * 2.4, 0, 1) * np.clip(up * 7, 0, 1); picture(np.full((*d.shape, 3), 255.), a).save(G + "flame.png")
    x, y = grid(64, 64); r = np.hypot(x - 32, y - 32); a = np.exp(-((r - 30) / .9) ** 2) + .28 * np.exp(-((r - 29) / 3) ** 2); picture(np.full((*r.shape, 3), 255.), a * (r < 32)).save(G + "ring.png")
    x, y = grid(24, 24); r = np.hypot(x - 12, y - 12) / 11.5; shine = np.exp(-((x - 8) ** 2 + (y - 7.5) ** 2) / 9); v = 1.05 - .75 * np.hypot(x - 9, y - 9) / 13; picture(np.clip(v[..., None] * 255 + shine[..., None] * 200, 0, 255).repeat(3, 2), np.clip((1 - r) * 14, 0, 1)).save(G + "pearl.png")
    x, y = grid(88, 88); r, an = np.hypot(x - 44, y - 44), np.arctan2(y - 44, x - 44); a = sum(np.clip(np.sin(3 * an + r * .16 + q) - .62, 0, 1) * 2.2 * s for q, s in ((0, 1), (1.7, .5), (3.1, .7))) * np.clip((44 - r) / 16, 0, 1) * np.clip(r / 9, .15, 1)
    picture(np.full((*r.shape, 3), 255.), a).save(G + "swirl.png")
    x, y = grid(20, 20); r = np.hypot(x - 10, y - 10) * (1 + .12 * np.sin(5 * np.arctan2(y - 10, x - 10))); v = np.clip(1 - np.hypot(x - 7.5, y - 7.5) / 12, 0, 1); picture(ramp(v, (26, 14, 34), (78, 44, 98), (150, 104, 176), (226, 200, 244)), np.clip((8.6 - r) * 3, 0, 1) * .95 + .35 * np.clip(1 - abs(r - 9) / 1.2, 0, 1)).save(G + "impurity.png")

    # The cauldron, cut open. The opening is 132 x 82 and starts at 24, 20.
    k = 8; w, h = 180, 144; img, d = big(w, h, k); mask = Image.new("L", img.size); m = ImageDraw.Draw(mask); at = lambda *q: [v * k for v in q]
    def belly(grow):                                   # the outline, wide in the middle and narrow at the neck
        side = [(66 + 8 * math.sin(min(1, t / .16) * math.pi / 2) - 8 if t < .16 else 66 * max(0, 1 - ((t - .16) / .84) ** 3.4) ** .55, 16 + t * 88) for t in np.linspace(0, 1, 60)]
        return [((90 + s * (q + grow)) * k, (y + (grow if y > 60 else 0) * (y - 60) / 44) * k) for s, pts in ((-1, side), (1, side[::-1])) for q, y in pts]
    handles = [[(90 + s * p, q) for p, q in ((62, 12), (62, 3), (78, 3), (78, 12))] for s in (-1, 1)]
    for c in handles: m.line([v * k for p in c for v in p], fill=255, width=6 * k, joint="curve")
    for s in (-1, 1): m.polygon(at(90 + s * 34, 104, 90 + s * 52, 96, 90 + s * 60, 142, 90 + s * 46, 142), fill=255)
    m.polygon(belly(11), fill=255); m.rounded_rectangle(at(8, 8, 172, 20), 5 * k, fill=255)
    v = np.asarray(Image.fromarray((noise(w * 2, h * 2, 60, 2) * 255).astype("uint8")).resize(img.size, Image.BICUBIC), float) / 255; pat = np.asarray(Image.fromarray((noise(w * 2, h * 2, 44, 8) * 255).astype("uint8")).resize(img.size, Image.BICUBIC), float) / 255
    p = np.clip((pat - .56) * 5, 0, .7)[..., None]; body = picture(ramp(.28 + .4 * v, *BRONZE) * (1 - p) + np.array(JADE) * (.65 + .4 * v[..., None]) * p, np.asarray(mask, float) / 255)
    d = ImageDraw.Draw(body); gold, dark = (228, 188, 112, 255), (34, 25, 18, 255)
    for x in range(14, 164, 11): meander(d, x * k, 10.6 * k + k * .7, 6 * k, dark, k); meander(d, x * k, 10.6 * k, 6 * k, gold, int(k * .7))
    d.line(at(10, 9.4, 170, 9.4), fill=gold, width=k // 2); d.line(at(10, 18.8, 170, 18.8), fill=gold, width=k // 2)
    for s in (-1, 1):                                  # rivets along the wall, and claws on the legs
        for t in range(6): q, yy = belly(6)[(8 + t * 7) if s < 0 else (119 - 8 - t * 7)]; d.ellipse((q - 1.5 * k, yy - 1.5 * k, q + 1.5 * k, yy + 1.5 * k), fill=gold, outline=dark)
        for t in (0, 5, 10): d.line(at(90 + s * (47 + t), 134, 90 + s * (48 + t), 141), fill=gold, width=k)
    body = lit(body, mask, strength=2.4, blur=16); d = ImageDraw.Draw(body); hole = Image.new("L", img.size, 255); ImageDraw.Draw(hole).polygon(belly(0), fill=0)
    d.line(belly(0) + belly(0)[:1], fill=gold, width=int(1.2 * k)); d.line(belly(1.3), fill=dark, width=k // 2)
    a = np.minimum(np.asarray(body)[..., 3], np.asarray(hole)); out = np.asarray(body).copy(); out[..., 3] = a; Image.fromarray(out, "RGBA").resize((w * K, h * K), Image.LANCZOS).save(G + "cauldron_open.png")

    def shape(name, w, h, parts, after=None, strength=2, blur=10):
        img, d = big(w, h, k); mask = Image.new("L", img.size); m = ImageDraw.Draw(mask)
        for pts, stops, seed, cell in parts:
            one = Image.new("L", img.size); ImageDraw.Draw(one).polygon([v * k for p in pts for v in p], fill=255); m.bitmap((0, 0), one, fill=255)
            v = np.asarray(Image.fromarray((noise(w * 2, h * 2, cell, seed) * 255).astype("uint8")).resize(img.size, Image.BICUBIC), float) / 255; img.alpha_composite(lit(picture(ramp(v, *stops), np.asarray(one, float) / 255), one, strength=strength, blur=blur))
        if after: after(ImageDraw.Draw(img))
        img.resize((w * K, h * K), Image.LANCZOS).save(G + name + ".png")
    steel, wood = ((46, 50, 62), (92, 100, 116), (150, 160, 178)), ((48, 30, 18), (98, 64, 38), (150, 106, 66))
    shape("anvil", 200, 72, [([(46, 44), (154, 44), (162, 72), (38, 72)], wood, 3, 20), ([(66, 20), (134, 20), (128, 34), (150, 46), (50, 46), (72, 34)], steel, 4, 40), ([(2, 7), (30, 2), (198, 2), (198, 18), (150, 24), (52, 24), (30, 16)], steel, 5, 60)],
          lambda d: (d.line(at(30, 2.6, 197, 2.6), fill=(214, 224, 236, 255), width=k), [meander(d, x * k, 10 * k, 6 * k, (196, 154, 86, 255), k // 2) for x in range(64, 134, 11)], d.line(at(43, 52, 157, 52), fill=(60, 62, 74, 255), width=3 * k)))
    shape("trough", 228, 56, [([(4, 12), (224, 12), (214, 56), (14, 56)], wood, 6, 24), ([(2, 6), (226, 6), (225, 14), (3, 14)], wood, 7, 14), ([(8, 8), (220, 8), (219, 13), (9, 13)], ((20, 60, 84), (58, 138, 168), (190, 236, 246)), 8, 16)],
          lambda d: [d.line(at(x, 14, x + (114 - x) * .08, 56), fill=(70, 72, 84, 255), width=4 * k) for x in (30, 114, 198)] + [d.line(at(x, 24, x + 3, 50), fill=(44, 27, 16, 255), width=k // 2) for x in range(16, 216, 18)])
    shape("hammer", 50, 46, [([(18, 24), (49, 15), (50, 21), (19, 33)], wood, 9, 12), ([(4, 20), (22, 20), (23, 24), (21, 38), (24, 44), (2, 44), (5, 38), (3, 24)], steel, 10, 14)],
          lambda d: (d.line(at(4, 27, 22, 27), fill=(214, 172, 94, 255), width=k), d.line(at(5, 36, 21, 36), fill=(214, 172, 94, 255), width=k), d.line(at(3, 43.4, 23, 43.4), fill=(230, 238, 246, 255), width=k // 2)), blur=6)

def run(): os.makedirs(G, exist_ok=True); block_textures(); models(); games()
