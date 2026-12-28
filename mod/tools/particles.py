"""Pictures of the mod's own particles. White, because the game colours them. Run through gen_assets.py."""
import math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, write_json

BIG = 512

def field(n):
    v = (np.arange(n) + .5) / n * 2 - 1
    return np.meshgrid(v, v)   # x to the right, y down, both -1..1

def picture(alpha, light=None):
    """Alpha 0..1 with an optional brightness 0..1."""
    a = np.clip(alpha, 0, 1); l = np.ones_like(a) if light is None else np.clip(light, 0, 1)
    out = np.zeros((*a.shape, 4)); out[..., :3] = (l * 255)[..., None]; out[..., 3] = a * 255
    return Image.fromarray(out.astype("uint8"), "RGBA")

def drawn(size, f, glow=0, strength=.55):
    """Draws in white at high resolution on a -1..1 canvas, scales down and adds a soft glow."""
    img = Image.new("L", (BIG, BIG)); d = ImageDraw.Draw(img)
    P = lambda x, y: ((x + 1) * BIG / 2, (y + 1) * BIG / 2)
    f(d, P)
    a = np.asarray(img, float) / 255
    if glow: a = np.maximum(a, np.clip(np.asarray(img.filter(ImageFilter.GaussianBlur(glow * BIG / 2)), float) / 255 * strength * 2, 0, .8))
    img = Image.fromarray((np.clip(a, 0, 1) * 255).astype("uint8")).resize((size, size), Image.LANCZOS)
    return picture(np.asarray(img, float) / 255)

def noise(n, seed, scales=((4, .5), (8, .3), (16, .2))):
    r = np.random.default_rng(seed); out = np.zeros((n, n))
    for s, w in scales: out += w * np.asarray(Image.fromarray((r.random((s, s)) * 255).astype("uint8")).resize((n, n), Image.BICUBIC), float) / 255
    return out

def wisp(i, n=32):
    x, y = field(n); bend = .3 * np.sin(y * 3 + i * 1.7) * (1 - y) / 2
    w = np.clip(.62 * (1 - ((y - .25) / 1.2) ** 2), .02, 1) * np.where(y < .25, np.clip((y + 1.02) / 1.27, 0, 1) ** .8, 1)
    return picture(np.exp(-((x - bend) / w) ** 2 * 2.6) * np.clip((1 - np.abs(y)) * 2.6, 0, 1) ** 1.2)

def mote(n=32):
    x, y = field(n); r = np.hypot(x, y)
    return picture(np.clip(1.25 * np.exp(-r * r * 9) + .35 * np.exp(-r * r * 2.6), 0, 1) * np.clip((1 - r) * 3, 0, 1))

def ember(i, n=32):
    x, y = field(n); r = np.hypot(x * (1.2 + .3 * (i % 2)), y + .12 * x * (i - 1)); return picture(np.exp(-r ** 2.2 * 4.5) * 1.3 * np.clip((1 - r) * 3, 0, 1))

def drop(n=32):
    x, y = field(n); r = np.hypot(x / np.clip(.62 * np.clip((y + .95) / 1.2, .02, 1), .02, 1), np.clip(y - .15, 0, 9) / .62)
    return picture(np.clip((1 - r) * 4, 0, 1) * np.clip((y + .95) * 5, 0, 1), .72 + .5 * np.exp(-((x + .2) ** 2 + (y - .1) ** 2) * 14))

def leaf(i, n=64):
    def f(d, P):
        k = (.44, .34, .52)[i]
        pts = [P(k * math.sin(t * math.pi) * (1 - .25 * t) + .1 * math.sin(t * 3), -.86 + 1.6 * t) for t in np.linspace(0, 1, 30)] + [P(-k * math.sin(t * math.pi) * (1 - .25 * t) + .1 * math.sin(t * 3), -.86 + 1.6 * t) for t in np.linspace(1, 0, 30)]
        d.polygon(pts, fill=255); d.line([P(.02, .7), P(.1, .97)], fill=255, width=26)
    img = drawn(n, f); a = np.asarray(img, float)[..., 3] / 255; x, y = field(n)
    vein = np.maximum(np.exp(-((x - .1 * np.sin((y + .86) / 1.6 * 3)) / .06) ** 2), .6 * np.exp(-(((y * 5 - np.abs(x) * 4) % 1.6 - .8) / .16) ** 2))
    return picture(a, .72 + .28 * vein + .1 * (x > 0))

def petal(i, n=64):
    def f(d, P):
        k = (.62, .5, .7)[i]
        pts = []
        for t in np.linspace(0, 1, 30): pts.append((k * math.sin(t * math.pi) ** .8 * (.55 + .5 * (1 - t)), -.8 + 1.65 * t))
        d.polygon([P(*p) for p in pts] + [P(-a, b) for a, b in reversed(pts)], fill=255); d.polygon([P(-.16, -.95), P(.16, -.95), P(0, -.55)], fill=0)
    img = drawn(n, f); a = np.asarray(img, float)[..., 3] / 255; x, y = field(n)
    return picture(a, .80 + .22 * (1 - y) / 2 - .14 * np.exp(-(x / .07) ** 2) * (y > -.3))

def metal(n=32):
    x, y = field(n); s = np.exp(-(np.abs(x) * 7) ** 1.1) * np.exp(-(y * 1.3) ** 2) + np.exp(-(np.abs(y) * 9) ** 1.1) * np.exp(-(x * 2.2) ** 2)
    return picture(s * 1.2 * np.clip((1 - np.hypot(x, y)) * 4, 0, 1))

def pebble(i, n=32):
    r = random.Random(i); pts = [(math.cos(a) * (.55 + .32 * r.random()), math.sin(a) * (.5 + .32 * r.random())) for a in np.linspace(0, 2 * math.pi, 8)[:-1]]
    img = drawn(n, lambda d, P: d.polygon([P(*p) for p in pts], fill=255)); a = np.asarray(img, float)[..., 3] / 255; x, y = field(n)
    return picture(a, .78 - .28 * (x * .5 + y * .8))

def spark(i, n=64):
    r = random.Random(40 + i)
    def f(d, P):
        def bolt(x, y, a, length, w):
            pts = [(x, y)]
            for _ in range(length): a2 = a + r.uniform(-1, 1); x += math.cos(a2) * .22; y += math.sin(a2) * .22; pts.append((x, y))
            d.line([P(*p) for p in pts], fill=255, width=w, joint="curve"); return pts
        a = r.uniform(0, 6.28); p = bolt(-math.cos(a) * .8, -math.sin(a) * .8, a, 8, 20)
        for q in (p[3], p[5]): bolt(*q, a + r.choice((-1.1, 1.1)), 3, 12)
    return drawn(n, f, .1)

def frost(n=64):
    def f(d, P):
        for k in range(6):
            a = k * math.pi / 3; c, s = math.cos(a), math.sin(a); d.line([P(0, 0), P(c * .85, s * .85)], fill=255, width=26)
            for t in (.42, .64):
                for e in (-.9, .9): d.line([P(c * t, s * t), P(c * t + math.cos(a + e) * .24, s * t + math.sin(a + e) * .24)], fill=255, width=18)
    return drawn(n, f, .08)

def ink(i, n=64):
    x, y = field(n); r = np.hypot(x, y); k = noise(n, 70 + i)
    return picture(np.clip((1 - r) * 1.7, 0, 1) * np.clip((k - .28) * 3.2, 0, 1), .75 + .5 * (k - .3))

def mist(i, n=64):
    x, y = field(n); r = np.hypot(x, y); return picture(np.clip(1 - r, 0, 1) ** 1.2 * np.clip(noise(n, 90 + i) * 1.7 - .1, 0, 1))

def ring(n=256):
    x, y = field(n); r = np.hypot(x, y); a = np.arctan2(y, x)
    return picture((np.exp(-((r - .88) / .045) ** 2) + .5 * np.exp(-((r - .74) / .1) ** 2) * (.6 + .4 * np.sin(a * 9 + np.sin(a * 4) * 2)) + .16 * np.clip(r, 0, 1) ** 3) * (r < .985))

def strokes(d, P, cx, cy, s, turn, seed):
    """One invented character, in the manner of old seals."""
    r = random.Random(seed); c, q = math.cos(turn), math.sin(turn)
    at = lambda x, y: P(cx + (x * c - y * q) * s, cy + (x * q + y * c) * s); w = max(3, int(BIG * s * .085))
    line = lambda *p: d.line([at(*v) for v in p], fill=255, width=w, joint="curve")
    top = r.randrange(4); mid = r.randrange(5); low = r.randrange(4)
    if top == 0: line((-.7, -.75), (.7, -.75)); line((0, -.98), (0, -.4))
    if top == 1: line((-.6, -.45), (-.6, -.85), (.6, -.85), (.6, -.45)); line((-.2, -.6), (.2, -.6))
    if top == 2: line((0, -.95), (-.7, -.4)); line((0, -.95), (.7, -.4)); line((-.3, -.5), (.3, -.5))
    if top == 3: line((-.7, -.6), (.7, -.6)); line((-.3, -.92), (-.3, -.35)); line((.3, -.92), (.3, -.35))
    if mid == 0: line((-.75, -.15), (.75, -.15)); line((-.5, .15), (.5, .15))
    if mid == 1: line((-.55, -.2), (.55, -.2), (.55, .25), (-.55, .25), (-.55, -.2)); line((-.55, .02), (.55, .02))
    if mid == 2: line((-.75, .02), (.75, .02)); line((-.45, -.25), (-.2, -.1)); line((.45, -.25), (.2, -.1))
    if mid == 3: line((0, -.3), (0, .3)); line((-.7, -.05), (-.25, -.05)); line((.25, -.05), (.7, -.05))
    if mid == 4: line((-.6, -.22), (.6, .2)); line((.6, -.22), (-.6, .2))
    if low == 0: line((0, .25), (0, .95)); line((-.7, .92), (.7, .92)); line((-.4, .55), (.4, .55))
    if low == 1: line((-.1, .3), (-.7, .95)); line((.1, .3), (.7, .95))
    if low == 2: line((-.6, .4), (-.6, .9), (.6, .9), (.6, .4)); line((0, .4), (0, .9))
    if low == 3: line((-.75, .45), (.75, .45)); [line((x, .65), (x * 1.25, .93)) for x in (-.55, -.18, .18, .55)]

def rune(i, n=64): return drawn(n, lambda d, P: strokes(d, P, 0, 0, .82, 0, 7 + i), .09)

TRIGRAMS = [(1, 1, 1), (1, 1, 0), (1, 0, 1), (1, 0, 0), (0, 0, 0), (0, 0, 1), (0, 1, 0), (0, 1, 1)]

def seal(n=256, trigrams=True, written=True):
    """What lies under those who move Qi: only circles, then the eight trigrams, then characters as well."""
    def f(d, P):
        def circle(r, w): d.ellipse([*P(-r, -r), *P(r, r)], outline=255, width=w)
        for r, w in ((.97, 7), (.91, 3), (.68, 5), (.36, 5), (.32, 2)) if written else ((.97, 7), (.91, 3), (.36, 5), (.32, 2)) if trigrams else ((.97, 6), (.9, 2)): circle(r, w)
        if not trigrams: [d.ellipse([*P(math.cos(a) * .935 - .022, math.sin(a) * .935 - .022), *P(math.cos(a) * .935 + .022, math.sin(a) * .935 + .022)], fill=255) for a in (k * math.pi / 4 for k in range(8))]; return
        for k in range(16 if written else 0): a = k * math.pi / 8 + .196; strokes(d, P, math.cos(a) * .795, math.sin(a) * .795, .075, a + math.pi / 2, 100 + k)
        for k, tri in enumerate(TRIGRAMS):
            a = k * math.pi / 4; c, s = math.cos(a), math.sin(a)
            for j, whole in enumerate(tri):
                r = .44 + j * .075
                for u, v in (((-.13, .13),) if whole else ((-.13, -.03), (.03, .13))): d.line([P(c * r - s * u, s * r + c * u), P(c * r - s * v, s * r + c * v)], fill=255, width=11)
        for k in (0, math.pi / 4): d.polygon([P(math.cos(k + j * math.pi / 2) * .68, math.sin(k + j * math.pi / 2) * .68) for j in range(4)], outline=170, width=2)
        d.pieslice([*P(-.26, -.26), *P(.26, .26)], 90, 270, fill=255); d.ellipse([*P(-.26, -.26), *P(.26, .26)], outline=255, width=4)
        d.ellipse([*P(-.13, -.26), *P(.13, 0)], fill=255); d.ellipse([*P(-.13, 0), *P(.13, .26)], fill=0); d.ellipse([*P(-.04, -.17), *P(.04, -.09)], fill=0); d.ellipse([*P(-.04, .09), *P(.04, .17)], fill=255)
    return drawn(n, f, .02, .5)

def slash(n=128):
    """A crescent with a bright edge and torn streaks behind it, like one stroke of a wide brush."""
    x, y = field(n); r = np.hypot(x, y - .1); inner = np.hypot(x / 1.04, y - .62); body = np.clip((.95 - r) * 24, 0, 1) * np.clip((inner - .98) * 5, 0, 1)
    torn = np.interp(r.ravel(), np.linspace(0, 1.5, 64), np.random.default_rng(8).random(64)).reshape(r.shape); edge = np.exp(-((.925 - r) / .035) ** 2); fine = sum(np.exp(-((r - q) / .008) ** 2) * w for q, w in ((.86, .5), (.8, .35), (.73, .25)))
    return picture(np.clip(body * (.16 + .55 * torn * np.clip((r - .5) * 2, 0, 1) + 1.1 * edge + fine), 0, 1))

def sword(n=128):
    import sigils
    e = sigils.E(.97); sigils.sword(e, 0, .02, 0, 1, 150); e.line([(0, -.7), (0, .3)], .03); return sigils.light(e.img, n, .035, 1)

def lotus(n=256):
    def f(d, P):
        for ring_, (count, inner, outer, wide, tone) in enumerate(((12, .5, .98, .17, 110), (9, .3, .76, .17, 165), (6, .12, .5, .15, 225))):
            for k in range(count):
                a = k * 2 * math.pi / count + ring_ * .3; c, s = math.cos(a), math.sin(a)
                pts = [(inner + (outer - inner) * t, wide * math.sin(math.pi * t ** .8)) for t in np.linspace(0, 1, 16)]
                shape = [P(c * u - s * v, s * u + c * v) for u, v in pts] + [P(c * u + s * v, s * u - c * v) for u, v in reversed(pts)]
                d.polygon(shape, fill=tone // 2); d.line(shape + shape[:1], fill=tone, width=7)
        d.ellipse([*P(-.13, -.13), *P(.13, .13)], fill=255)
    return drawn(n, f, .03, .45)

def beam(n=64):
    x, y = field(n); return picture((np.exp(-(x * 2.4) ** 2) * .55 + np.exp(-(x * 7) ** 2) * .6) * np.clip((y + 1) * .8, 0, 1) * np.clip((1.02 - y) * 14, 0, 1) * (.8 + .4 * noise(n, 5)))

def flare(n=128):
    x, y = field(n); r = np.hypot(x, y); a = np.arctan2(y, x)
    return picture((np.exp(-r * r * 14) * 1.2 + np.exp(-(np.abs(x) * 26)) * np.exp(-(y * 1.8) ** 2) * .8 + np.exp(-(np.abs(y) * 26)) * np.exp(-(x * 1.8) ** 2) * .8 + .22 * np.exp(-r * 3) * (1 + np.sin(a * 12))) * np.clip((1 - r) * 3, 0, 1))

ALL = {"wisp": [wisp(i) for i in range(4)], "mote": [mote()], "gather": ["mote"], "rune": [rune(i) for i in range(10)], "ember": [ember(i) for i in range(3)], "drop": [drop()], "leaf": [leaf(i) for i in range(3)],
       "metal": [metal()], "pebble": [pebble(i) for i in range(3)], "spark": [spark(i) for i in range(5)], "frost": [frost()], "petal": [petal(i) for i in range(3)], "ink": [ink(i) for i in range(4)], "mist": [mist(i) for i in range(4)],
       "ring": [ring()], "seal": [seal()], "circle": [seal(trigrams=False, written=False)], "trigrams": [seal(written=False)], "slash": [slash()], "sword": [sword()], "lotus": [lotus()], "beam": [beam()], "flare": [flare()]}

def run():
    os.makedirs(A + "textures/particle", exist_ok=True)
    for name, pics in ALL.items():
        used = []
        for i, p in enumerate(pics):
            if isinstance(p, str): used.append("endlessheavens:" + p + "_0"); continue
            p.save(A + f"textures/particle/{name}_{i}.png"); used.append(f"endlessheavens:{name}_{i}")
        write_json(A + f"particles/{name}.json", {"textures": used})
    os.makedirs(A + "textures/entity", exist_ok=True)
    slash(256).save(A + "textures/entity/qi_wave.png"); sword(128).save(A + "textures/entity/qi_sword.png")

if __name__ == "__main__":   # an overview for checking
    import sys; run(); flat = [p for v in ALL.values() for p in v if not isinstance(p, str)]
    out = Image.new("RGBA", (10 * 132, (len(flat) + 9) // 10 * 132), (40, 44, 60, 255))
    for i, p in enumerate(flat): q = p.resize((128, 128), Image.NEAREST); out.alpha_composite(q, (i % 10 * 132, i // 10 * 132))
    out.save(sys.argv[1])
