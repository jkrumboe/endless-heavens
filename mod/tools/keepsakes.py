"""Single things a player keeps for a long time or looks forward to: the handbook, plans for halls, letters, beast cores and the soul lotus. 64 pixels."""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
import flora, sigils
from common import A

GOLD, PAPER, INK = (232, 184, 84), (240, 228, 198), (54, 40, 44)
def paint(f, n=64, k=8):
    """Drawn eight times as large; coordinates go from 0 to 64. Gets a dark rim like all other things in the inventory."""
    img = Image.new("RGBA", (n * k, n * k)); f(img, ImageDraw.Draw(img), lambda *p: [(x * k, y * k) for x, y in p], k); a = np.array(img).astype(float); al = a[..., 3:] / 255; w = al.reshape(n, k, n, k).mean((1, 3)); c = (a[..., :3] * al).reshape(n, k, n, k, 3).sum((1, 3)) / np.maximum(al.reshape(n, k, n, k, 1).sum((1, 3)), .01); on = w > .45
    p = np.pad(on, 1); rim = (p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]) & ~on; out = np.zeros((n, n, 4), "uint8"); out[on, :3] = np.clip(c, 0, 255)[on]; out[on, 3] = 255; out[rim] = (24, 18, 24, 255); return Image.fromarray(out, "RGBA")
def mul(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)
def sheet(img, box, c, seed, k):
    """A sheet with a soft light and a few fibres."""
    x1, y1, x2, y2 = (int(v * k) for v in box); h, w = y2 - y1, x2 - x1; r = np.random.default_rng(seed); soft = np.asarray(Image.fromarray((r.random((7, 7)) * 255).astype("uint8")).resize((w, h), Image.BICUBIC)) / 255; y = np.linspace(1.05, .93, h)[:, None]; img.paste(Image.fromarray(np.clip(np.array(c) * (y * (.95 + .09 * soft))[..., None], 0, 255).astype("uint8")).convert("RGBA"), (x1, y1))

def core(crust=((58, 8, 20), (138, 24, 34), (206, 62, 48)), glow=((214, 58, 30), (255, 142, 48), (255, 232, 150), (255, 252, 226))):
    """A round core that still burns inside, with veins that harden to a shell."""
    n, S = 64, 6; y, x = (np.mgrid[0:n * S, 0:n * S] + .5) / S; u, v = (x - 32) / 25, (y - 32) / 25; q = np.hypot(u, v); z = np.sqrt(np.clip(1 - q * q, 0, 1)); r = np.random.default_rng(4); pts = r.uniform(-1, 1, (16, 2)); d = np.sort(np.hypot(u[..., None] * (1.35 - .35 * z)[..., None] - pts[:, 0], v[..., None] * (1.35 - .35 * z)[..., None] - pts[:, 1]), -1); vein = np.clip((d[..., 1] - d[..., 0]) / .13, 0, 1)
    heat = np.exp(-((u + .12) ** 2 + (v + .1) ** 2) / .3); shell = flora.ramp(np.clip(.25 + .5 * z - .25 * (u + v), 0, 1), *crust); fire = flora.ramp(np.clip(heat * 1.1 + .1, 0, 1), *glow); a = np.clip(1 - vein + heat * .75, 0, 1)[..., None]; c = shell * (1 - a) + fire * a
    c = c + 190 * np.exp(-((u + .42) ** 2 + (v + .48) ** 2) / .012)[..., None] + np.array((120, 40, 90)) * (np.clip(q - .8, 0, 1) * 3 * np.clip(u + v, 0, 1))[..., None]; px = np.zeros((n * S, n * S, 4), "uint8"); px[..., :3] = np.clip(c, 0, 255); px[..., 3] = (q < 1) * 255; big = Image.fromarray(px, "RGBA"); return paint(lambda img, d, P, k: img.paste(big.resize(img.size, Image.BILINEAR), (0, 0)))

def letter():
    """A letter on good paper, folded, with a cord and a red seal."""
    def f(img, d, P, k):
        sheet(img, (6, 14, 58, 50), PAPER, 3, k); d.polygon(P((6, 14), (58, 14), (32, 35)), fill=mul(PAPER, .97)); d.line(P((6, 14), (32, 35), (58, 14)), fill=mul(PAPER, .66), width=k); d.line(P((6, 50), (25, 31)), fill=mul(PAPER, .8), width=k // 2); d.line(P((58, 50), (39, 31)), fill=mul(PAPER, .8), width=k // 2); d.line(P((6.6, 14.8), (57.4, 14.8)), fill=(255, 250, 232), width=k)
        d.rectangle([v * k for v in (6, 47.6, 58, 50)], fill=mul(PAPER, .78)); d.rectangle([v * k for v in (6, 40, 58, 42)], fill=(178, 40, 44)); d.line(P((6, 40.3), (58, 40.3)), fill=(230, 96, 84), width=k // 2)
        for x in (12, 15.5): [d.line(P((x, 20 + i * 4), (x, 22.4 + i * 4)), fill=INK, width=k) for i in range(4 if x < 14 else 3)]
        pts = [(32 + (10 + .8 * math.sin(i * 2.7)) * math.cos(i * math.pi / 12), 37 + (10 + .8 * math.cos(i * 3.1)) * math.sin(i * math.pi / 12)) for i in range(24)]; d.polygon(P(*[(x + .8, y + 1.2) for x, y in pts]), fill=(92, 14, 22)); d.polygon(P(*pts), fill=(196, 34, 40)); d.ellipse([v * k for v in (25, 30, 39, 44)], fill=(168, 22, 32)); d.arc([v * k for v in (24.4, 29.4, 39.6, 44.6)], 170, 300, fill=(246, 120, 104), width=k)
        [d.line(P(*p), fill=(255, 206, 150), width=int(1.3 * k)) for p in (((28, 34), (36, 34)), ((32, 32), (32, 42)), ((28, 38), (36, 38)), ((29, 42), (35, 42)))]
    return paint(f)

HALLS = {"quarters": (214, 84, 70), "training": (222, 164, 78), "library": (112, 150, 240), "garden": (108, 196, 96), "pool": (176, 130, 246)}
def plan(kind):
    """White ink on blue paper between two rods, as builders draw it. What is special about the hall is drawn in colour."""
    c, W = HALLS[kind], (222, 236, 250)
    def f(img, d, P, k):
        L = lambda *p, w=1.0, col=W: d.line(P(*p), fill=col, width=int(w * k), joint="curve"); sheet(img, (9, 9, 55, 55), (48, 84, 138), 7, k)
        for i in range(1, 8): d.line(P((9 + i * 5.75, 9), (9 + i * 5.75, 55)), fill=(66, 104, 158), width=k // 2); d.line(P((9, 9 + i * 5.75), (55, 9 + i * 5.75)), fill=(66, 104, 158), width=k // 2)
        if kind != "training": L((13, 27), (17, 24.5), (22, 18), (42, 18), (47, 24.5), (51, 27), w=1.3); L((13, 27), (51, 27), w=1.1); L((20, 18), (24, 14.4), (40, 14.4), (44, 18))
        if kind == "quarters":
            L((17, 27), (17, 46), (47, 46), (47, 27)); [L((x, 27), (x, 46)) for x in (26, 38)]; d.rectangle([v * k for v in (28.6, 32, 35.4, 46)], fill=c); [d.rectangle([v * k for v in (x, 32, x + 4.4, 38)], outline=c, width=k) for x in (19.4, 40.2)]
        if kind == "library":
            L((17, 27), (17, 46), (47, 46), (47, 27)); [L((17, y), (47, y)) for y in (33.4, 39.7)]; r = random.Random(2)
            for y in (33.4, 39.7, 46): [d.rectangle([v * k for v in (x, y - r.uniform(3.4, 4.8), x + 1.7, y - .5)], fill=c if i % 3 else W) for i, x in enumerate(np.arange(18.6, 45, 2.6))]
        if kind == "training":
            L((13, 46), (51, 46), w=1.4); L((16, 46), (16, 42), (48, 42), (48, 46)); [(L((x, 42), (x, 20), w=1.4), L((x - 5, 26), (x + 5, 26), w=1.4, col=c), L((x - 4, 32), (x + 4, 32), w=1.2, col=c), d.ellipse([v * k for v in (x - 2, 16, x + 2, 20)], fill=c)) for x in (22, 42)]; L((28, 38), (36, 18), w=1.6, col=c); L((28.4, 31.8), (32.6, 33.6), w=1.4, col=W)
        if kind == "garden":
            L((17, 27), (17, 46), (47, 46), (47, 27)); [(L((x, 45), (x, 34), w=1.2, col=c), [d.ellipse([v * k for v in (x + s * 2 - 1.8, y - 1.1, x + s * 2 + 1.8, y + 1.1)], fill=c) for s in (-1, 1) for y in (36, 39.4, 42.6)], d.ellipse([v * k for v in (x - 1.4, 31, x + 1.4, 34)], fill=(255, 214, 130))) for x in (23, 32, 41)]
        if kind == "pool":
            [L((x, 27), (x, 42)) for x in (17, 47)]; [d.ellipse([v * k for v in (32 - w, 41 - w * .36, 32 + w, 41 + w * .36)], outline=W if i % 2 == 0 else c, width=int(1.2 * k)) for i, w in enumerate((17, 12.6, 8))]; d.polygon(P((32, 27.6), (35, 34), (32, 42), (29, 34)), fill=c); d.polygon(P((32, 27.6), (32, 42), (29, 34)), fill=mul(c, 1.25))
        L((14, 50.4), (50, 50.4), w=.7); [L((x, 49.3), (x, 51.5), w=.7) for x in (14, 23, 32, 41, 50)]; d.rectangle([v * k for v in (47, 11, 52.4, 16.4)], fill=(196, 40, 44)); L((48.4, 13.7), (51, 13.7), w=.8, col=(255, 214, 190))
        for x in (5, 55):                                         # the rods
            for i in range(4 * k): t = i / (4 * k); d.line((x * k + i, 6 * k, x * k + i, 58 * k), fill=mul((150, 96, 54), .6 + .75 * math.sin(math.pi * (t * .8 + .1))))
            for y in (3, 57): d.rectangle([v * k for v in (x - .4, y, x + 4.4, y + 4)], fill=GOLD); d.line(P((x + .6, y), (x + .6, y + 4)), fill=(255, 238, 170), width=k)
    return paint(f)

def run(item):
    sigils.MANUALS["handbook"] = (158, 34, 42); book = sigils.book_item("handbook"); del sigils.MANUALS["handbook"]; item("handbook", book); item("sect_letter", letter()); item("beast_core", core()); [item("blueprint_" + n, plan(n)) for n in HALLS]
    look, p = flora.soul(); glow = flora.Plant(); glow.faces = [("g" if t in "gi" else "t", f) for t, f in p.faces]; img = flora.atlas(None, **look); item("soul_lotus", flora.picture(glow, {"t": img, "g": img}, rim=(52, 22, 84)))

def formation(kind, c, lit):
    """The face of a formation core: a ring with eight knots, and the sign of its kind in the middle. Lit it glows."""
    n, k = 64, 8; m = Image.new("L", (n * k, n * k)); d = ImageDraw.Draw(m); P = lambda *p: [(x * k, y * k) for x, y in p]; ring = lambda r, w: d.ellipse([v * k for v in (32 - r, 32 - r, 32 + r, 32 + r)], outline=255, width=int(w * k))
    ring(29, 1.6); ring(23.4, 1); ring(14.8, .8)
    for i in range(24): a = i * math.pi / 12; d.line(P(*[(32 + r * math.cos(a), 32 + r * math.sin(a)) for r in (23.4, 25.6)]), fill=255, width=int(.8 * k))
    for i in range(8): a = i * math.pi / 4; x, y = 32 + 26.2 * math.cos(a), 32 + 26.2 * math.sin(a); d.polygon(P((x, y - 3.4), (x + 3.4, y), (x, y + 3.4), (x - 3.4, y)), fill=0); d.polygon(P((x, y - 2.5), (x + 2.5, y), (x, y + 2.5), (x - 2.5, y)), fill=255)
    if kind == "gathering":
        box = lambda x, y, r: [v * k for v in (x - r, y - r, x + r, y + r)]; ring(11, 1); d.pieslice(box(32, 32, 11), 90, 270, fill=255); d.ellipse(box(32, 26.5, 5.5), fill=255); d.ellipse(box(32, 37.5, 5.5), fill=0); d.ellipse(box(32, 26.5, 1.7), fill=0); d.ellipse(box(32, 37.5, 1.7), fill=255)
    elif kind == "protection":
        for q, w in ((1, 1.6), (.66, .9)): p = [(32 + x * q, 31.4 + y * q) for x, y in ((0, -11), (9, -7.6), (8.4, 2), (5, 8), (0, 12), (-5, 8), (-8.4, 2), (-9, -7.6), (0, -11))]; d.line(P(*p), fill=255, width=int(w * k), joint="curve")
        d.polygon(P((32, 26), (35, 31.4), (32, 37), (29, 31.4)), fill=255)
    else:
        for s in (-1, 1): f = lambda *p: [((32 + s * x) * k, (32 + y) * k) for x, y in p]; d.polygon(f((-10.4, -10.4), (-7.2, -9.4), (6, 3.8), (3.8, 6), (-9.4, -7.2)), fill=255); d.line(f((1.6, 8), (8, 1.6)), fill=255, width=int(1.6 * k)); d.line(f((5.6, 5.6), (10, 10)), fill=255, width=int(2 * k))
    glow = np.asarray(m.filter(ImageFilter.GaussianBlur(2.2 * k)).resize((n, n), Image.BOX), float)[..., None] / 255; a = np.asarray(m.resize((n, n), Image.LANCZOS), float)[..., None] / 255; r = np.random.default_rng(3); y, x = np.mgrid[0:n, 0:n]; e = np.minimum(np.minimum(x, 63 - x), np.minimum(y, 63 - y))[..., None]
    stone = np.array((62, 64, 74)) * (1 + r.uniform(-.05, .05, (n, n, 1))) * np.where(e < 1, .7, np.where(e < 2, 1.25, 1)); c = np.array(c, float)
    if lit: img = stone * .85 + c * glow * .75; img = img * (1 - a) + np.clip(c * 1.15 + 62, 0, 255) * a
    else: img = stone * (1 - .35 * np.roll(a, (1, 1), (0, 1))); img = img * (1 - a) + c * .68 * a
    return Image.fromarray(np.clip(img, 0, 255).astype("uint8")).convert("RGBA")
