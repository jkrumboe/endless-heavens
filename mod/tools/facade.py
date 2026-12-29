"""The pictures of the building blocks, 32 pixels wide: calm surfaces with real light and shadow. Used by deco.py.
Standard of the mod: weapons, armour and emblems 128, things you look for or read 64, furniture 32 to 64, walls and roofs 32. See docs/quality.md."""
import math, random, zlib
import numpy as np
from PIL import Image
from common import A

N, K = 32, 4                             # pixels of a picture, and how much finer it is drawn before it is shrunk
WOOD, GOLD, RED = (84, 38, 30), (232, 184, 84), (166, 40, 32)
Y, X = (np.mgrid[0:N * K, 0:N * K] + .5) / K           # 0..32
def noise(cell, seed, sx=1, sy=1):
    """Soft spots, 0..1, that go on in the neighbour. sx, sy: stretches them."""
    m = N // cell; r = np.random.default_rng(zlib.crc32(str(seed).encode())); g = r.random((m * sy, m * sx)); u, v = X / N * m * sx, Y / N * m * sy; i, j = u.astype(int), v.astype(int); f, h = u - i, v - j; f, h = f * f * (3 - 2 * f), h * h * (3 - 2 * h); a, b, c, d = i % (m * sx), (i + 1) % (m * sx), j % (m * sy), (j + 1) % (m * sy)
    return (g[c, a] * (1 - f) + g[c, b] * f) * (1 - h) + (g[d, a] * (1 - f) + g[d, b] * f) * h
def flat(c): return np.ones((N * K, N * K, 1)) * np.array(c, float)
def put(img, mask, c): m = np.clip(mask, 0, 1)[..., None]; return img * (1 - m) + np.array(c, float) * m
def light(h, strength=.5):
    """Light from the upper left on a surface of the height h."""
    q = lambda a, ax: (np.roll(a, -1, ax) - np.roll(a, 1, ax)) * K / 2; return np.clip(1 + strength * (q(h, 0) + q(h, 1)) * .5, .45, 1.6)[..., None]
def lerp(t, *pts): return np.interp(t, [p[0] for p in pts], [p[1] for p in pts])
def grain(seed, amount=.05): r = np.random.default_rng(zlib.crc32(str(seed).encode())); return np.repeat(np.repeat(1 + r.uniform(-amount, amount, (N, N)), K, 0), K, 1)[..., None]
def done(img, alpha=None):
    a = np.clip(img, 0, 255).reshape(N, K, N, K, 3).mean((1, 3)); out = np.full((N, N, 4), 255, "uint8"); out[..., :3] = np.round(a)
    if alpha is not None: out[..., 3] = alpha
    return Image.fromarray(out, "RGBA")
def save(name, img): img.save(A + f"textures/block/{name}.png")
def edge(d, w=1.0): return np.clip(1 - d / w, 0, 1)
def frame(): return np.minimum(np.minimum(X, N - X), np.minimum(Y, N - Y))

# --- Wood --------------------------------------------------------------------------------------
def planks(c, count, seed, along="x", gap=.55, tone=.08):
    u, v = (X, Y) if along == "x" else (Y, X); w = N / count; row = (v // w).astype(int); r = random.Random(seed); k = np.array([1 + r.uniform(-tone, tone) for _ in range(count)])[row % count]
    lines = noise(8, seed, 1, 4) if along == "x" else noise(8, seed, 4, 1); fine = noise(16, seed + "f", 1, 16) if along == "x" else noise(16, seed + "f", 16, 1); q = v % w
    return flat(c) * (k * (.84 + .22 * lines + .16 * fine) * (1 - gap * edge(q, .9)) * (1 + .16 * edge(np.abs(q - 1.4), .8)) * (1 - .14 * edge(w - q, 1.2)))[..., None]
def pillar(c, seed, shine=.0):
    t = lerp(X / N, (0, .56), (.18, .84), (.42, 1.16), (.55, 1.12), (.8, .84), (1, .56)); return flat(c) * (t * (.93 + .14 * noise(16, seed, 12, 1)) + shine * np.exp(-((X - 11) / 1.3) ** 2))[..., None]
def pillar_end(c, seed):
    d = np.hypot(X - 16, Y - 16) + 1.4 * (noise(8, seed) - .5); t = .9 + .13 * np.sin(d * 2.1) - .22 * np.exp(-(d / 1.6) ** 2); a = np.arctan2(Y - 16, X - 16); img = flat([p * .65 + q * .35 for p, q in zip(c, (190, 130, 90))]) * t[..., None] * (1 - .22 * (np.abs(a - .7) < .035) * (d > 4))[..., None]
    e = frame(); return put(img, np.clip((2.6 - e) * 2, 0, 1), [v * .82 for v in c]) * (1 - .3 * edge(np.abs(e - 2.7), .7) - .18 * edge(e, .9))[..., None]

def gold(seed="gold", c=GOLD): return flat(c) * (.9 + .16 * noise(8, seed) + .1 * noise(16, seed + "s", 6, 1) + .13 * edge(np.abs((X + Y) % 16 - 5), 3))[..., None]
def scales(size=4.0):
    """Overlapping scales as a height."""
    h = np.zeros_like(X)
    for row in range(int(N / size * 2) + 2):
        oy = row * size / 2; ox = (row % 2) * size / 2; d = np.hypot((X - ox + size / 2) % size - size / 2, ((Y - oy + N / 2) % N - N / 2) * 1.0); h = np.where((d < size * .56) & ((Y - oy + N / 2) % N - N / 2 > -.3), 1 - (d / (size * .56)) ** 2 * .8, h)
    return h
def coil():
    s = (X + Y) % N; t = lerp(X / N, (0, .6), (.18, .86), (.45, 1.14), (.8, .86), (1, .6)); red = flat(RED) * (.95 + .1 * noise(16, "coil", 10, 1))[..., None]; g = gold("coil") * light(scales(4), .5) * 1.02
    img = np.where((s < 10)[..., None], g, red); return img * t[..., None] * (1 - .5 * edge(np.abs(s - 10.4), 1) - .5 * edge(np.abs(s - N + .4), 1) + .22 * edge(np.abs(s - 1.1), .7))[..., None]

def beam():
    """Paint in the colours of old palaces: a flower in a frame, clouds beside it, gold above and below."""
    ax, ay = np.abs(X - 16), np.abs(Y - 16); q = ax + ay * 1.25; img = flat((26, 112, 92)) * (.93 + .14 * noise(8, "beam"))[..., None]
    for cx, cy, r in ((3.5, 9.5, 3), (28.5, 9.5, 3), (3.5, 22.5, 3), (28.5, 22.5, 3)):                         # curled clouds
        d = np.hypot(X - cx, Y - cy); img = put(img, np.clip((r - d) * 2, 0, 1), (120, 200, 172)); img = put(img, np.clip((r - .9 - d) * 2, 0, 1), (34, 108, 150)); img = put(img, np.clip((r - 2 - d) * 2, 0, 1), (240, 236, 214))
    for r, c in ((13.6, (244, 236, 210)), (12.6, (28, 88, 142)), (9.8, GOLD), (8.8, RED)): img = put(img, np.clip((r - q) * 1.6, 0, 1), c)
    a, d = np.arctan2(Y - 16, X - 16), np.hypot(X - 16, Y - 16); img = put(img, np.clip((4.6 + 1.1 * np.cos(6 * a) - d) * 2, 0, 1), (250, 224, 190)); img = put(img, np.clip((1.5 - d) * 2, 0, 1), GOLD)
    e = np.minimum(Y, N - Y); img = put(img, np.clip((4 - e) * 3, 0, 1), (22, 54, 74)); img = put(img, np.clip((2.4 - e) * 3, 0, 1), GOLD); return img * (1 + .2 * edge(np.abs(Y - .8), .8) - .25 * edge(N - Y, .9) - .12 * edge(np.abs(e - 4.2), .7))[..., None]

def door(top):
    """Vermilion wood with rows of golden studs, a golden band, and a ring to knock with."""
    img = planks(RED, 4, "door", "y", .3, .04); e = np.minimum(X, N - X); e = np.minimum(e, Y) if top else np.minimum(e, N - Y); img = img * (1 - .42 * np.clip((2.2 - e) * 2, 0, 1) - .4 * edge(np.abs(X - 16), .8))[..., None]; band = Y - 25 if top else Y - 7
    img = np.where((np.abs(band) < 1.6)[..., None], gold("door") * (1 + .25 * edge(np.abs(band + 1.1), .6) - .3 * edge(np.abs(band - 1.2), .6))[..., None], img * (1 - .3 * edge(np.abs(band - 2.2), .8))[..., None])
    for cx in (6, 12, 20, 26):
        for cy in ((5, 11.6, 18.2) if top else (13, 19.4, 25.8)):
            d = np.hypot(X - cx, Y - cy); img = put(img, np.clip((2.3 - np.hypot(X - cx - .5, Y - cy - .7)) * 1.6, 0, 1) * .5, (40, 8, 10)); img = put(img, np.clip((1.75 - d) * 2.4, 0, 1), GOLD); img = img * (1 - .34 * (d < 1.75) * np.clip((X - cx + Y - cy) / 3, 0, 1))[..., None]; img = put(img, np.clip((.75 - np.hypot(X - cx + .5, Y - cy + .6)) * 2.4, 0, 1), (255, 244, 190))
    if not top: d = np.hypot(X - 25, Y - 3); img = put(img, np.clip((1.1 - np.abs(d - 2.6)) * 2, 0, 1), GOLD); img = put(img, np.clip((1.3 - np.hypot(X - 25, Y - .8)) * 2, 0, 1), (255, 226, 140))
    return img

# --- Stone, plaster and marble -------------------------------------------------------------------
def rock(c, seed, rough=.12): return flat(c) * (1 - rough + rough * (noise(8, seed) + noise(16, seed + "b", 2, 2) * .8 + noise(4, seed + "c", 1, 1) * .2))[..., None] * grain(seed, rough * .28)
def blocks(c, cells, seed, gap=.62, rough=.13):
    """cells: rectangles (x, y, w, h) that fill the picture and may run over its edge. Their corners are worn."""
    img = rock(c, seed, rough); h = np.zeros_like(X); r = random.Random(seed); tone = np.ones_like(X)
    for x, y, w, q in cells:
        u, v = (X - x) % N, (Y - y) % N; inside = (u < w) & (v < q); d = np.minimum(np.minimum(u, w - u), np.minimum(v, q - v)) - .5; corner = np.hypot(np.minimum(u, w - u), np.minimum(v, q - v)) < 1.3; d = np.where(corner, d - .7, d) + .35 * (noise(16, seed + "w", 3, 3) - .5); h = np.where(inside, np.clip(d / 1.3, 0, 1), h); tone = np.where(inside, 1 + r.uniform(-.09, .09), tone)
    return img * tone[..., None] * (1 - gap * .62 * (h < .18))[..., None] * light(h, .34)
def carved(c, seed):
    """A flower with four petals cut into a framed slab."""
    e = frame(); d, a = np.hypot(X - 16, Y - 16), np.arctan2(Y - 16, X - 16); petal = 7.4 + 3.2 * np.cos(4 * a); h = np.clip((e - .3) / .9, 0, 1) - .7 * np.exp(-((e - 3.6) / .75) ** 2) - .75 * np.exp(-((d - petal) / .8) ** 2) - .8 * np.exp(-((d - 2.4) / .6) ** 2)
    h -= .4 * np.exp(-(np.abs(np.sin(2 * a)) * d / 1.1) ** 2) * ((d > 3.2) & (d < petal - .6)); corner = np.hypot(np.minimum(X, N - X) - 6.8, np.minimum(Y, N - Y) - 6.8); h -= .55 * np.exp(-((corner - 1.6) / .55) ** 2); return rock(c, seed, .07) * light(h, .42) * (1 - .22 * np.clip(-h, 0, 1))[..., None]
def marble(seed="marble"):
    w = 5 * noise(4, seed) + 2.4 * noise(8, seed + "2"); p = (X + Y * 1.0 + 3.2 * w) % N; q = (X * 1.0 - Y + 4 * w + 9) % N; img = flat((234, 234, 231)) * (.965 + .05 * noise(4, seed + "3"))[..., None]; img = put(img, .55 * np.exp(-((p - 9) / .8) ** 2) * (.4 + noise(8, seed + "4")), (170, 174, 184)); return put(img, .34 * np.exp(-((q - 20) / .7) ** 2) * noise(8, seed + "5"), (186, 178, 168)) * grain(seed, .012)
def plaster(c, seed, brush=.05): return flat(c) * (.965 + brush * noise(8, seed) + brush * .7 * noise(16, seed + "b", 4, 1))[..., None] * grain(seed, .014)
def timbered():
    img = plaster((236, 228, 212), "timber"); wood = planks(WOOD, 2, "timber", "x", 0, .03) * 1.12; post = planks(WOOD, 2, "post", "y", 0, .03) * 1.08; bar = (Y < 6) | (Y > 26); img = img * (1 - .3 * edge(np.abs(Y - 6.6), 1.2) * (Y > 6) - .22 * edge(np.abs(X - 6.6), 1.2) * (X > 6))[..., None]
    img = np.where((X < 6)[..., None], post * (1 + .2 * edge(np.abs(X - .8), .8) - .34 * edge(np.abs(X - 5.4), .8))[..., None], img); return np.where(bar[..., None], wood * (1 + .2 * edge(np.abs(Y - .8), .7) + .2 * edge(np.abs(Y - 26.8), .7) - .34 * edge(np.abs(Y - 5.4), .8) - .3 * edge(N - Y, .8))[..., None], img)

# --- Roofs -------------------------------------------------------------------------------------
def tiles(c, seed):
    """Four rows of half-round tiles that run along x, each pushed a little under the next one."""
    row = (Y // 8).astype(int); v = Y % 8 / 8; s = (X + 8 * (row % 2)) % 16; r = random.Random(seed); tone = np.array([[1 + r.uniform(-.055, .055) for _ in range(3)] for _ in range(4)])[row, (((X + 8 * (row % 2)) // 16) % 2).astype(int)]
    t = lerp(v, (0, .5), (.1, .72), (.3, 1.08), (.48, 1.2), (.72, 1.0), (.9, .74), (1, .5)); img = flat(c) * (t * tone * (.95 + .09 * noise(8, seed)) * (1 - .4 * edge(s, 1) + .16 * edge(np.abs(s - 1.7), .9)))[..., None]; return img + 26 * (np.exp(-((v - .42) / .07) ** 2) * np.exp(-((s - 5) / 3) ** 2))[..., None]
def ends(c, seed):
    """Round tile ends with a small flower, seen from the front."""
    u, v = X % 8 - 4, Y % 6.4 - 3.1; d = np.hypot(u, v * 1.12); a = np.arctan2(v, u); h = np.clip((3.3 - d) * 1.2, 0, 1) - .55 * np.exp(-((d - 2.35) / .34) ** 2) + .4 * np.clip((1.3 + .35 * np.cos(5 * a) - d) * 2, 0, 1); return flat(c) * np.where(d < 3.4, 1.02, .42)[..., None] * light(h, .75) * (.95 + .08 * noise(8, seed))[..., None]
def ridge(c, seed): v = Y % 8 / 8; return flat(c) * (lerp(v, (0, .66), (.08, 1.22), (.3, 1.08), (.46, .7), (.54, .66), (.62, 1.04), (.85, .9), (1, .62)) * (1 - .24 * edge(X % 16, .9) + .1 * edge(np.abs(X % 16 - 1.6), .8)) * (.95 + .1 * noise(8, seed)))[..., None]
def rafters(): return planks([v * .92 for v in WOOD], 4, "rafters", "x", .5)
def masks():
    """What is left of a slope at a corner, and of a gable below the roof."""
    y, x = np.mgrid[0:N, 0:N]; low = lambda a: (N - y) / 2 <= a + 6.6 * (x + .5) / N; return {"outer": y >= x, "inner": y <= x, "gable": y >= N - 1 - x, "gable_low": low(1.4), "gable_high": low(8.2)}

# --- Small things --------------------------------------------------------------------------------
def lantern(c, seed):
    d = np.hypot(X - 16, Y - 16) / 15; rib = X % 5.333; img = flat(c) * (1 - np.clip(1 - d, 0, 1)[..., None] * .55) + flat((255, 226, 146)) * np.clip(1 - d, 0, 1)[..., None] * .55; return img * (1.04 - .2 * edge(np.minimum(rib, 5.333 - rib), .9) + .05 * noise(16, seed, 1, 6))[..., None]
def jar(): return flat((124, 72, 44)) * ((1 + .1 * noise(8, "jar") + .14 * np.exp(-((X - 9) / 2.4) ** 2)) * (1 - .3 * edge(np.abs(Y - 10.5), 1) - .3 * edge(np.abs(Y - 22.5), 1) + .13 * edge(np.abs(Y - 12.2), .8) + .13 * edge(np.abs(Y - 24.2), .8)))[..., None]
def cloth(c, seed): return flat(c) * (.86 + .2 * noise(8, seed, 2, 1) + .07 * ((X // 1 + Y // 1) % 2))[..., None]
def bronze():
    h = .5 * noise(8, "bronze"); x, y = X % 16, Y - 16; k = np.maximum(np.abs(x - 8), np.abs(y)); key = (np.abs(k - 5) < .7) & ~((x > 8) & (np.abs(y) < 2)) | (np.abs(k - 2.4) < .7) & ~((x < 8) & (np.abs(y) < 1)); h = h + .8 * key; band = edge(np.abs(np.abs(Y - 16) - 8.4), 1)
    return flat((146, 102, 52)) * (.88 + .2 * noise(8, "br2"))[..., None] * light(h + band, .3)
def plaque(marks):
    """Golden signs on blue lacquer in a golden frame."""
    e = np.minimum(np.minimum(X, N - X), np.minimum(Y - 4, 28 - Y)); img = flat((24, 42, 96)) * (.9 + .2 * noise(8, "plaque"))[..., None]; g = np.zeros((16, 16)); [g.__setitem__((y, x), 1) for x, y in marks]; big = np.asarray(Image.fromarray((g * 255).astype("uint8")).resize((N * K, N * K), Image.BICUBIC)) / 255
    img = img * (1 - .5 * np.clip((np.roll(big, (3, 3), (0, 1)) - .4) * 4, 0, 1))[..., None]; m = np.clip((big - .4) * 5, 0, 1)[..., None]; img = img * (1 - m) + gold("signs") * 1.08 * m
    return np.where((e < 2.4)[..., None], gold("frame") * (1 + .3 * edge(np.abs(e - .6), .7) - .35 * edge(np.abs(e - 2.2), .6))[..., None], img)

STONE, CITY = (138, 134, 127), (126, 126, 124)
def bricks(): return blocks(CITY, [(x + 8 * (r % 2), r * 8, 16, 8) for r in range(4) for x in (0, 16)], "bricks")
def flagstones(): return blocks(STONE, [(0, 0, 23, 15), (23, 0, 9, 15), (0, 15, 9, 17), (9, 15, 23, 17)], "flags", .5, .11)
