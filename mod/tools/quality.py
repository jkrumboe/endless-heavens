"""The four qualities of everything that is made: duller and cracked, plain, bright, or edged with gold. The names are in craft/Quality.java."""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, write_json

M = "endlessheavens:"
LEVELS = (("flawed", .05), ("fine", .15), ("heavenly", .25))   # what Quality.picture() has to reach, a little below the number itself
GOLD = (255, 214, 106)

def mask(img): return np.asarray(img.getchannel("A")) > 127
def around(m):
    """The pixels that touch the drawing from outside."""
    g = np.zeros_like(m)
    p = np.pad(m, 1)
    for dx, dy in ((0, 1), (0, -1), (1, 0), (-1, 0)): g |= np.roll(np.roll(p, dx, 1), dy, 0)[1:-1, 1:-1]
    return g & ~m

def sparkle(img, spots, color=(255, 250, 220)):
    d = ImageDraw.Draw(img)
    for x, y, r in spots:
        d.line((x - r, y, x + r, y), fill=(*GOLD, 255)); d.line((x, y - r, x, y + r), fill=(*GOLD, 255)); d.point((x, y), fill=(*color, 255))

def made(img, level, seed):
    """How the same thing looks when it is worse or better."""
    n = img.size[0]; r = random.Random(seed); a = np.asarray(img).astype(float).copy(); m = mask(img); ys, xs = np.nonzero(m)
    if level == "flawed":
        grey = a[..., :3].mean(-1, keepdims=True); a[..., :3] = (a[..., :3] * .45 + grey * .55) * .72 * np.array((1.04, .98, .88)); out = Image.fromarray(a.astype("uint8"), "RGBA"); d = ImageDraw.Draw(out)
        for _ in range(3 if n > 32 else 2):                         # cracks
            i = r.randrange(len(xs)); x, y = xs[i], ys[i]; turn = r.random() * 6.3
            for _ in range(n // 8): 
                if 0 <= int(x) < n and 0 <= int(y) < n and m[int(y), int(x)]: d.point((int(x), int(y)), fill=(26, 20, 24, 255))
                turn += r.uniform(-.8, .8); x += math.cos(turn); y += math.sin(turn)
        ey, ex = np.nonzero(m & np.roll(~m, 1, 0))
        for _ in range(n // 16):                                    # a piece is missing at the edge
            if len(ex): i = r.randrange(len(ex)); d.point((int(ex[i]), int(ey[i])), fill=(0, 0, 0, 0))
        return out
    if level == "fine":
        a[..., :3] = np.clip((a[..., :3] - 118) * 1.14 + 136, 0, 255); rim = around(m); a[rim] = (*[190, 226, 255], 255)
        out = Image.fromarray(a.astype("uint8"), "RGBA"); d = ImageDraw.Draw(out); return out
    a[..., :3] = np.clip((a[..., :3] - 112) * 1.18 + 148 + np.array((16, 8, -8)), 0, 255); a[around(m)] = (*GOLD, 255); out = Image.fromarray(a.astype("uint8"), "RGBA")
    k = max(1, n // 24); free = [(int(n * u), int(n * v), k) for u, v in ((.14, .2), (.86, .34), (.24, .84))]; sparkle(out, free); return out

def publish(name, img, item, pictures=None):
    """The base model shows the ordinary picture, and leads to the others. pictures: own drawings instead of changed ones."""
    path = A + f"models/item/{name}.json"
    if img is not None: item(name, img)
    import json; base = json.load(open(path, encoding="utf8")); img = img or Image.open(A + f"textures/item/{name}.png").convert("RGBA")
    base["overrides"] = [{"predicate": {M + "quality": v}, "model": M + f"item/{name}_{k}"} for k, v in LEVELS]; write_json(path, base)
    for i, (k, _) in enumerate(LEVELS):
        (pictures[k] if pictures else made(img, k, name + k)).save(A + f"textures/item/{name}_{k}.png"); write_json(A + f"models/item/{name}_{k}.json", {"parent": M + "item/" + name, "textures": {"layer0": M + f"item/{name}_{k}"}})

# --- Pills ---

def ball(px, cx, cy, r, c, level, seed):
    """A round pill with light from the upper left. Its lines are what connoisseurs look for."""
    n = px.shape[0]; y, x = np.mgrid[0:n, 0:n] + .5; u, v = (x - cx) / r, (y - cy) / r; q = u * u + v * v; inside = q <= 1; z = np.sqrt(np.clip(1 - q, 0, 1))
    lit = np.clip(-.48 * u - .6 * v + .64 * z, 0, 1); shine = np.clip(-.42 * u - .52 * v + .74 * z, 0, 1) ** 26; rim = np.clip(1 - z, 0, 1) ** 3 * np.clip(.5 * u + .6 * v, 0, 1)
    c = np.array(c, float); gloss = {"flawed": .12, "common": .55, "fine": .9, "heavenly": 1}[level]
    if level == "flawed": c = (c * .5 + c.mean() * .5) * .8 * np.array((1.05, .97, .85))
    if level == "heavenly": c = np.clip(c * 1.12 + 14, 0, 255)
    rgb = c * (.34 + .86 * lit)[..., None] + 255 * gloss * shine[..., None] + (np.array((150, 190, 255)) if level != "heavenly" else np.array(GOLD)) * (.45 * gloss * rim)[..., None]
    if level in ("fine", "heavenly"):                               # clouds that run around the pill
        for k, off in enumerate((0,) if level == "fine" else (-.42, .06, .52)):
            w = v * .86 + u * .5 - off - .13 * np.sin(u * 5.2 + k * 2 + seed); band = np.clip(1 - np.abs(w) / (.085 if level == "fine" else .1), 0, 1) ** .8 * (.55 + .45 * lit)
            rgb = rgb * (1 - band[..., None]) + np.array((236, 246, 255) if level == "fine" else (255, 226, 120)) * band[..., None]
    if level == "flawed":
        r_ = np.random.default_rng(seed + 5)
        for _ in range(7): a, b, s = r_.uniform(-.7, .7), r_.uniform(-.7, .7), r_.uniform(.08, .2); rgb[(u - a) ** 2 + (v - b) ** 2 < s * s] *= .55
        rgb[np.abs(u * .7 - v * .5 + .16 * np.sin(v * 7)) < .05] *= .35
    px[inside, :3] = np.clip(rgb, 0, 255)[inside]; px[inside, 3] = 255

def pill(name, c, item):
    S = 8; out = {}; seed = sum(map(ord, name))
    for level in ("common", "flawed", "fine", "heavenly"):
        px = np.zeros((32 * S, 32 * S, 4)); dark = tuple(v * .16 for v in c)
        for cx, cy, r in ((9.5, 20.5, 6.6), (22.8, 21.6, 6.2), (15.8, 12.6, 8.2)):
            y, x = np.mgrid[0:32 * S, 0:32 * S] / S; ring = np.hypot(x - cx, y - cy) <= r + 1; px[ring] = (*(dark if level != "heavenly" else (176, 116, 30)), 255); ball(px, cx * S, cy * S, r * S, c, level, seed + int(cx))
        rgb = Image.fromarray(px.astype("uint8"), "RGBA").resize((32, 32), Image.BOX); a = np.asarray(rgb).copy(); keep = a[..., 3] > 110; f = np.maximum(a[..., 3:4] / 255, .01); b = np.asarray(Image.fromarray((px * np.array((1, 1, 1, 1))).astype("uint8"), "RGBA").convert("RGBa").resize((32, 32), Image.BOX)).astype(float)
        a[..., :3] = np.clip(b[..., :3] / f, 0, 255); a[..., 3] = np.where(keep, 255, 0); img = Image.fromarray(a, "RGBA")
        if level == "heavenly": sparkle(img, ((27, 6, 2), (4, 9, 1), (29, 14, 1)))
        out[level] = img
    publish(name + "_pill", out["common"], item, out)

def weapons(item, names): [publish(n, None, item) for n in names]
