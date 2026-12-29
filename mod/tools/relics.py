"""All weapons as real shapes. Upright, 16 long, the grip at the bottom. Run through crafts.py; alone it draws a sheet: python tools/relics.py out.png"""
import json, math, os
from relic import *

STEEL, GOLD, JADE, WOOD, RED = (196, 210, 224), (232, 186, 92), (96, 214, 166), (122, 74, 46), (204, 40, 46)

def lin(a, b, n): return [a + (b - a) * i / (n - 1) for i in range(n)]
def ramp(points): return lambda t: float(np.interp(t, [p[0] for p in points], [p[1] for p in points]))

# --- Parts that many weapons share ---

def blade(s, left, right, thick, color, cell="damask", edge=None, steps=26, ridge=.5, bevel=.3, mat=METAL):
    """left, right: outlines, functions of 0..1 giving (x, y). Ground on both sides, with a ridge in the middle."""
    edge = edge or mix(color, (255, 255, 255), .45); th = thick if callable(thick) else lambda t: thick; rows = []
    for i in range(steps + 1):
        t = i / steps; a, b = left(t), right(t); q = th(t); at = lambda k, z: (a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, z); r1, r2 = ridge * bevel * 2 * .62, 1 - (1 - ridge) * bevel * 2 * .62
        rows.append([at(0, 0), at(r1, q * .72), at(ridge, q), at(r2, q * .72), at(1, 0), at(r2, -q * .72), at(ridge, -q), at(r1, -q * .72)])
    us = (0, .25, .5, .75, 1, .75, .5, .25, 0)
    for i in range(steps):
        for j in range(8):
            p = [rows[i][j], rows[i][(j + 1) % 8], rows[i + 1][(j + 1) % 8], rows[i + 1][j]]; uv = [(us[j], 1 - i / steps), (us[j + 1], 1 - i / steps), (us[j + 1], 1 - (i + 1) / steps), (us[j], 1 - (i + 1) / steps)]
            n = cross(sub(p[1], p[0]), sub(p[3], p[0])); n2 = cross(sub(p[2], p[1]), sub(p[3], p[2])); n = norm([x + y for x, y in zip(n, n2)]); want = 1 if j < 4 else -1
            if n[2] * want < 0: n = tuple(-v for v in n); p = p[::-1]; uv = uv[::-1]
            hone = j in (0, 3, 4, 7); m = Mesh(); m.faces = [("t", [(q, w, n, (1, 1, 1)) for q, w in zip(p, uv)])]; s.put("steel" if hone else cell, mat, edge if hone else color, m)

def runes(s, color, y1, y2, w, z, x=lambda t: 0, *_, **__):
    """Signs along both sides of a blade, as many as fit."""
    zf = z if callable(z) else lambda t: z; w *= 1.3; steps = max(1, round((y2 - y1) / (2.3 * w)))
    for k in (1, -1):
        for i in range(steps):
            a, b = i / steps, (i + 1) / steps; m = (a + b) / 2; h = min(w, (y2 - y1) / steps * .46); ym = y1 + (y2 - y1) * m; ya, yb = ym - h, ym + h; u1, v1, u2, v2 = sign_uv(i * 3 + i // 4)
            p = [(x(a) - w * k, ya, zf(a) * k), (x(a) + w * k, ya, zf(a) * k), (x(b) + w * k, yb, zf(b) * k), (x(b) - w * k, yb, zf(b) * k)]; m = Mesh(); m.faces = [("t", [(q, uv, (0, 0, k), (1, 1, 1)) for q, uv in zip(p, [(u1, v2), (u2, v2), (u2, v1), (u1, v1)])])]; s.put("glyph", RUNE, color, m)

def gem(s, x, y, z, r, color, trim=GOLD, both=True, setting=1.28):
    for k in (1, -1) if both else (1,):
        s.torus("gold", TRIM, trim, x, y, z * k, r * setting, r * .3, r * .36, 14, 6); s.ball("jade", GEM, color, x, y, z * k, r, r, r * .62, 12, 7)

def grip(s, y1, y2, r, color, cord, turns=None, belly=.1):
    """Wound with cord, a little thicker in the middle."""
    prof = lambda t: r * (1 + belly * math.sin(math.pi * t)); s.lathe("leather", GRIP, mul(color, .8), [(prof(t) * .94, y1 + (y2 - y1) * t) for t in lin(0, 1, 7)], 12)
    turns = turns or max(3, round((y2 - y1) / (r * 1.15)))
    for way in (1, -1):
        n = turns * 9; path = [(math.cos(way * i / 9 * 2 * math.pi) * prof(i / n) * .97, y1 + (y2 - y1) * i / n, math.sin(way * i / 9 * 2 * math.pi) * prof(i / n) * .97) for i in range(n + 1)]
        s.sweep("silk", GRIP, cord if way > 0 else mul(cord, .82), path, r * .24, r * .12, 5, (0, 1, 0))

def tassel(s, x, y, color, bead=JADE, trim=GOLD, side=1, long=2.2):
    X = x + side * .75; path = [(x, y, 0), (x + side * .35, y - .12, .04), (X, y - .55, .04), (X, y - .8, 0)]; s.sweep("silk", SWAY, mul(color, .85), path, .06, .06, 5)
    s.ball("jade", SWAY, bead, X, y - 1.0, 0, .24); s.lathe("gold", SWAY, trim, [(.1, y - 1.36), (.2, y - 1.3), (.2, y - 1.22), (.08, y - 1.16)], 10, X)
    s.lathe("wood", SWAY, color, [(.3, y - 1.36 - long), (.27, y - 1.36 - long * .6), (.2, y - 1.36 - .2), (.12, y - 1.3)], 12, X, 0, (3, 1)); s.lathe("wood", SWAY, mul(color, .7), [(.02, y - 1.3 - long * .96), (.27, y - 1.3 - long)], 12, X)

def collar(s, y, r, h, color=GOLD, cell="gold", lip=1.22): s.lathe(cell, TRIM, color, [(r * .9, y), (r * lip, y + h * .12), (r * lip, y + h * .3), (r, y + h * .42), (r, y + h * .7), (r * lip * .96, y + h * .84), (r * .9, y + h)], 14)

def pommel(s, y, r, color, gemc=None):
    s.lathe("gold", TRIM, color, [(0.02, y - r * 1.05), (r * .6, y - r * .9), (r, y - r * .25), (r * 1.02, y + r * .1), (r * .7, y + r * .7), (r * .5, y + r)], 14)
    if gemc: s.ball("jade", GEM, gemc, 0, y - r * 1.0, 0, r * .42)

def shaft(s, y1, y2, r, wood, trim, bands=3):
    s.lathe("wood", GRIP, wood, [(r, y1 + (y2 - y1) * t) for t in lin(0, 1, 9)], 12, rep=(1, 4)); s.lathe("gold", TRIM, trim, [(.02, y1 - .55), (r * .7, y1 - .3), (r * 1.4, y1), (r * 1.4, y1 + .35), (r, y1 + .45)], 12)
    for i in range(bands): y = y1 + (y2 - y1) * (i + 1) / (bands + 1); s.lathe("gold", TRIM, trim, [(r, y - .14), (r * 1.22, y - .1), (r * 1.22, y + .1), (r, y + .14)], 12)

def arch(points, k=18):
    c = curve([(i / (len(points) - 1), *p) for i, p in enumerate(points)]); return [(*c(t), 0) for t in lin(0, 1, k)]

def cloud_guard(s, y, w, color, thick=.34, high=.32):
    """Two clouds that roll outwards."""
    for k in (1, -1):
        p = arch([(0, y), (k * w * .45, y - .04), (k * w * .85, y + .1), (k * w, y + .42), (k * w * .84, y + .66), (k * w * .66, y + .5), (k * w * .72, y + .32)], 22); s.sweep("gold", TRIM, color, p, lambda t: high * (1 - .62 * t), lambda t: thick * (1 - .35 * t), 8)
        q = arch([(k * w * .35, y - .1), (k * w * .6, y - .42), (k * w * .84, y - .3), (k * w * .74, y - .08)], 12); s.sweep("gold", TRIM, mul(color, .92), q, lambda t: high * .5 * (1 - .6 * t), thick * .6, 7)
    s.ball("gold", TRIM, color, 0, y + .02, 0, .62, .46, thick * 1.45)

def wing_guard(s, y, w, color, n=4, up=1.1, thick=.2):
    for k in (1, -1):
        for i in range(n):
            f = 1 - i * .17; s.sweep("feather", TRIM, mul(color, 1 - .07 * i), arch([(k * .2, y - .12 * i), (k * w * .5 * f, y - .1 - .12 * i), (k * w * f, y + up * f - .3 * i)], 12), lambda t, f=f: .26 * f * (1 - t) ** .6 + .02, thick * (1 - .1 * i), 6)
    s.ball("gold", TRIM, color, 0, y, 0, .6, .5, .46)

# --- Weapons ---

def straight(w, y0, y1, point=.1, waist=.12):
    f = lambda t: w * (1 - waist * t - .03 * math.sin(t * math.pi)) if t < 1 - point else w * (1 - waist) * max(.0, 1 - ((t - 1 + point) / point) ** 1.5)
    return (lambda t: (-f(t), y0 + (y1 - y0) * t)), (lambda t: (f(t), y0 + (y1 - y0) * t))

def jian(steel=STEEL, trim=GOLD, wrap=(66, 44, 58), silk=RED, stone=JADE, rune=(110, 214, 255), w=.62, guard="cloud", cell="damask", y0=4.4):
    s = Shape(); l, r = straight(w, y0, 15.8, .09); th = ramp(((0, .24), (.8, .17), (1, .03))); blade(s, l, r, th, steel, cell, steps=30)
    if rune: runes(s, rune, y0 + 1.2, y0 + 7.2, w * .34, lambda t: th(t * .55 + .1) + .012, tiles=1)
    s.lathe("gold", TRIM, trim, [(.5, y0 - .1), (.62, y0 + .1), (.52, y0 + .5), (.36, y0 + .72)], 12); s.faces[-36:] = [(t, [((p[0] * 1.25, p[1], p[2] * .72), uv, n, c) for p, uv, n, c in pts]) for t, pts in s.faces[-36:]]
    (cloud_guard if guard == "cloud" else wing_guard)(s, y0 - .12, 1.75, trim); gem(s, 0, y0 - .1, .42, .27, stone, trim); collar(s, y0 - .86, .36, .4, trim); grip(s, 1.5, y0 - .8, .33, wrap, mix(trim, wrap, .35)); collar(s, 1.18, .37, .36, trim); pommel(s, .86, .52, trim, stone)
    if silk: tassel(s, 0, .5, silk, stone, trim)
    return s

def dao(steel=STEEL, trim=GOLD, wrap=(86, 36, 36), silk=RED, edge=None, rings=0, rune=None, stone=(255, 120, 80), y0=4.3, cell="damask", moon=False):
    s = Shape(); L = 15.8 - y0; back = curve(((0, -.52, y0), (.3, -.5, y0 + L * .3), (.62, -.22, y0 + L * .62), (.84, .42, y0 + L * .86), (1, 1.32, y0 + L))); front = curve(((0, .5, y0), (.3, .72, y0 + L * .28), (.62, 1.3, y0 + L * .58), (.84, 1.78, y0 + L * .8), (.95, 1.72, y0 + L * .93), (1, 1.36, y0 + L)))
    th = ramp(((0, .24), (.85, .16), (1, .02))); blade(s, back, front, th, steel, cell, edge or mix(steel, (255, 255, 255), .55), 30, .26, .34)
    mid = lambda t, k: tuple(a + (b - a) * k for a, b in zip(back(t), front(t)))
    for k in (1, -1): s.sweep("metal", METAL, mul(steel, .62), [(*mid(t, .33), .2 * k * (1 - .35 * t)) for t in lin(.05, .74, 14)], .055, .03, 5)
    if rune: runes(s, rune, y0 + 1.0, y0 + 6.6, .24, lambda t: th(t * .55) * .9 + .02, lambda t: mid(.09 + t * .5, .52)[0])
    for i in range(rings): x, y = back(.36 + i * .15); s.torus("gold", TRIM, trim, x - .24, y, 0, .34, .075, None, 18, 6)
    if moon:   # a crescent grows out of the back
        s.torus("gold", TRIM, trim, .1, y0 - .1, 0, 1.45, .3, .2, 26, 8, "z", 196, 344, lambda t: .15 + math.sin(t * math.pi)); gem(s, 0, y0 - .16, .34, .36, stone, trim)
    else: s.lathe("gold", TRIM, trim, [(.3, y0 - .42), (1.12, y0 - .34), (1.22, y0 - .16), (1.05, y0 - .04), (.4, y0 + .06)], 20); s.torus("gold", TRIM, mul(trim, .85), 0, y0 - .2, 0, 1.14, .1, None, 22, 6, "y"); s.lathe("gold", TRIM, trim, [(.52, y0 - .1), (.56, y0 + .3), (.4, y0 + .5)], 12)
    collar(s, y0 - .82, .38, .42, trim); grip(s, 1.6, y0 - .76, .35, wrap, mix(trim, wrap, .3)); collar(s, 1.26, .4, .38, trim); s.torus("gold", TRIM, trim, 0, .72, 0, .52, .13, None, 20, 8); tassel(s, .2, .3, silk, stone, trim, 1, 1.6)
    return s

def spear(steel=STEEL, trim=GOLD, wood=(140, 40, 38), silk=RED, rune=None, stone=JADE):
    s = Shape(); shaft(s, .6, 12.3, .27, wood, trim, 4)
    f = curve(((0, .16, 12.4), (.1, .24, 12.6), (.34, .86, 13.35), (.5, .74, 13.9), (.8, .34, 15.1), (1, 0, 15.95))); th = ramp(((0, .2), (.35, .26), (1, .02))); blade(s, lambda t: (-f(t)[0], f(t)[1]), f, th, steel, steps=22)
    for k in (1, -1): s.sweep("metal", TRIM, trim, arch([(k * .2, 12.3), (k * .85, 12.35), (k * 1.05, 12.9), (k * .8, 13.1)], 12), lambda t: .15 * (1 - .8 * t), .12, 6)
    s.lathe("gold", TRIM, trim, [(.3, 11.7), (.42, 11.85), (.42, 12.05), (.3, 12.2), (.36, 12.5), (.2, 12.7)], 12)
    s.lathe("wood", SWAY, silk, [(.86, 10.05), (.95, 10.5), (.74, 11.2), (.36, 11.75)], 18, rep=(3, 1)); s.lathe("wood", SWAY, mul(silk, .6), [(.1, 10.4), (.84, 10.05)], 18)
    if rune: runes(s, rune, 12.9, 14.6, .18, lambda t: .27 - .1 * t, tiles=1, steps=4)
    return s

def glaive(steel=STEEL, trim=GOLD, wood=(40, 62, 72), silk=JADE, rune=None, stone=(110, 236, 200)):
    s = Shape(); shaft(s, .6, 10.2, .3, wood, trim, 4)
    back = curve(((0, -.28, 10.4), (.2, -.42, 11.3), (.36, -.95, 12.1), (.42, -.42, 12.3), (.7, .0, 13.8), (.9, .75, 15.2), (1, 1.5, 15.95))); front = curve(((0, .34, 10.4), (.2, 1.25, 11.2), (.45, 2.05, 12.6), (.7, 2.2, 14.1), (.9, 1.9, 15.4), (1, 1.52, 15.95)))
    th = ramp(((0, .3), (.8, .18), (1, .02))); blade(s, back, front, th, steel, "damask", None, 32, .26, .36); mid = lambda t, k: tuple(a + (b - a) * k for a, b in zip(back(t), front(t)))
    for k in (1, -1): s.sweep("gold", TRIM, trim, [(mid(t, .4)[0] + .12 * math.sin(t * 26), mid(t, .4)[1], (th(t) * .93) * k) for t in lin(.08, .78, 30)], .07, .05, 5)     # a dragon runs along the steel
    # Its head holds the blade
    s.ball("scales", TRIM, trim, .05, 10.35, 0, .62, .66, .52, 14, 8)
    for k in (1, -1):
        s.sweep("gold", TRIM, trim, [(.1 - .1 * t, 10.6 - t * 1.0, k * (.36 + .32 * t)) for t in lin(0, 1, 6)], lambda t: .13 * (1 - .8 * t), None, 6, (1, 0, 0)); s.ball("jade", GEM, stone, .34, 10.52, k * .38, .12)
        s.sweep("gold", TRIM, mul(trim, 1.1), [(.42, 10.75 + .4 * t, k * (.26 - .05 * t)) for t in lin(0, 1, 4)], lambda t: .09 * (1 - .9 * t), None, 5, (1, 0, 0))
    collar(s, 9.3, .36, .5, trim); tassel(s, -.3, 9.4, silk, stone, trim, -1, 1.5)
    if rune: runes(s, rune, 11.6, 14.2, .26, lambda t: .28 - .08 * t, lambda t: .75 + t * .35, steps=5)
    return s

def dagger(steel=(170, 178, 208), trim=(176, 184, 206), wrap=(48, 38, 66), stone=(178, 112, 246), fang=False):
    s = Shape(); y0 = 6.7
    if fang:
        back = curve(((0, -.5, y0), (.4, -.9, y0 + 3.2), (.75, -.3, y0 + 6.2), (1, 1.1, y0 + 8.4))); front = curve(((0, .55, y0), (.35, .35, y0 + 2.6), (.75, .85, y0 + 5.9), (1, 1.12, y0 + 8.4)))
        blade(s, back, front, ramp(((0, .26), (1, .02))), steel, "damask", mix(steel, stone, .5), 24, .5, .4)
        for i in range(3): x, y = back(.22 + i * .17); s.sweep("steel", METAL, mul(steel, 1.2), [(x + .1, y, 0), (x - .3, y + .1, 0), (x - .55, y + .5, 0)], lambda t: .17 * (1 - t) + .01, .08, 5)
        wing_guard(s, y0 - .1, 2.0, trim, 5, 1.5, .24); runes(s, stone, y0 + .7, y0 + 5.4, .2, lambda t: .25 - .1 * t, lambda t: -.05 - .22 * math.sin(t * 3), steps=8)
    else:
        f = curve(((0, .36, y0), (.12, .62, y0 + .7), (.5, .5, y0 + 4), (1, 0, y0 + 8.2))); blade(s, lambda t: (-f(t)[0], f(t)[1]), f, ramp(((0, .24), (1, .02))), steel, "damask", None, 22); runes(s, stone, y0 + 1, y0 + 5, .16, lambda t: .235 - .1 * t, steps=6)
        for k in (1, -1): s.sweep("metal", TRIM, trim, arch([(0, y0 - .1), (k * .8, y0 - .28), (k * 1.35, y0 + .3)], 12), lambda t: .24 * (1 - .75 * t), .2, 7)
    gem(s, 0, y0 - .1, .34, .28, stone, trim); collar(s, y0 - .8, .33, .36, trim); grip(s, 3.6, y0 - .72, .3, wrap, mix(trim, wrap, .4)); s.torus("metal", TRIM, trim, 0, 2.95, 0, .62, .13, None, 22, 8); s.torus("jade", GEM, stone, 0, 2.95, 0, .3, .06, None, 14, 5)
    return s

def hammer(steel=(150, 160, 178), trim=(224, 166, 80), wood=(96, 60, 42), stone=(255, 142, 50), rock=False):
    s = Shape(); shaft(s, .7, 10.6, .33, wood, trim, 2); grip(s, 1.2, 4.6, .36, (74, 42, 36), mix(trim, (70, 40, 34), .4)); c = 12.2
    def head(rx, w1, w2, ch, cell, mat, color, rep=None):
        """An eight-sided block along x."""
        ring = lambda x, h: [(x, c + h * a, h * b * .92) for a, b in ((1 - ch, 1), (1, 1 - ch), (1, -1 + ch), (1 - ch, -1), (-1 + ch, -1), (-1, -1 + ch), (-1, 1 - ch), (-1 + ch, 1))]; s.put(cell, mat, color, _outward(Mesh().loft("t", [ring(-rx, w2), ring(-rx + .18, w1), ring(rx - .18, w1), ring(rx, w2)], smooth=False, cap_top="t", cap_bottom="t"), (0, c, 0)), rep)
    head(1.75, 1.32, 1.3, .3, "stone" if rock else "metal", METAL, steel)
    for k in (1, -1):
        ring = lambda x, h, ch=.34: [(k * x, c + h * a, h * b * .92) for a, b in ((1 - ch, 1), (1, 1 - ch), (1, -1 + ch), (1 - ch, -1), (-1 + ch, -1), (-1, -1 + ch), (-1, 1 - ch), (-1 + ch, 1))]
        s.put("gold", TRIM, trim, _outward(Mesh().loft("t", [ring(1.3, 1.36), ring(1.36, 1.5), ring(1.72, 1.5), ring(1.82, 1.4)], smooth=False), (0, c, 0))); s.put("steel", METAL, mix(steel, (255, 255, 255), .25), _outward(Mesh().loft("t", [ring(1.8, 1.42), ring(2.35, 1.56), ring(2.5, 1.44), ring(2.52, 1.3)], smooth=False, cap_top="t"), (0, c, 0)))
        s.torus("gold", TRIM, trim, 0, c, k * 1.2, .76, .15, .14, 24, 7); s.ball("jade", GEM, stone, 0, c, k * 1.18, .58, .58, .3, 16, 8)
        for a in range(8): t = a * math.pi / 4; s.ball("metal", TRIM, trim, math.cos(t) * 1.02, c + math.sin(t) * 1.02, k * 1.2, .09, None, None, 6, 4)
    s.lathe("gold", TRIM, trim, [(.4, 10.3), (.62, 10.5), (.62, 10.85), (.44, 11)], 14); s.lathe("gold", TRIM, trim, [(.6, 13.4), (.5, 13.7), (.24, 14.0), (.1, 14.5), (.01, 14.8)], 12)
    if rock:
        for i, (x, z, h, lean) in enumerate(((-1.1, .4, 1.5, 24), (-.55, -.5, 1.2, 10), (.7, .45, 1.4, -14), (1.25, -.3, 1.7, -28), (-1.5, -.3, .9, 40))): s.put("jade", GEM, mix(stone, (255, 226, 150), .2 + .1 * (i % 3)), Mesh().crystal("t", 0, 0, 0, .26, h, 6, .4, lean, i * 40).move(x, c + 1.1, z))
        for k in (1, -1): runes(s, stone, c - .95, c + .95, .3, 1.235, lambda t, k=k: k * 1.02, 4)
    tassel(s, 0, .4, mix(stone, RED, .5), stone, trim, 1, 1.2); return s

def _outward(m, c):
    """Turns every face away from the middle."""
    f = []
    for t, pts in m.faces:
        mid = [sum(p[0][i] for p in pts) / len(pts) - c[i] for i in range(3)]
        f.append((t, pts) if sum(a * b for a, b in zip(mid, pts[0][2])) >= 0 else (t, [(p, uv, tuple(-v for v in n), k) for p, uv, n, k in reversed(pts)]))
    m.faces = f; return m

def staff(wood=(160, 104, 58), trim=GOLD, stone=(116, 220, 240)):
    s = Shape(); s.lathe("wood", GRIP, wood, [(.27 + .05 * (math.sin(t * 40) > .8) + .02 * math.sin(t * 17), .5 + 12.2 * t) for t in lin(0, 1, 40)], 12, rep=(1, 3)); s.lathe("gold", TRIM, trim, [(.02, .02), (.2, .2), (.4, .5), (.4, .95), (.28, 1.1)], 12); s.lathe("gold", TRIM, trim, [(.3, 12.1), (.46, 12.3), (.46, 12.6), (.3, 12.75), (.42, 12.95), (.2, 13.1)], 14)
    s.torus("gold", TRIM, trim, 0, 14.3, 0, 1.36, .17, .2, 36, 8); s.torus("gold", TRIM, mul(trim, .85), 0, 14.3, 0, 1.06, .06, None, 30, 5); s.ball("jade", GEM, stone, 0, 14.3, 0, .5, None, None, 16, 10); s.torus("gold", TRIM, trim, 0, 14.3, 0, .68, .055, None, 24, 5, "y")
    for k in (1, -1):
        s.sweep("gold", TRIM, trim, arch([(0, 13), (k * .5, 13.35), (k * .55, 13.9), (k * .3, 14.05)], 12), lambda t: .13 * (1 - .7 * t), .1, 6); s.sweep("gold", TRIM, trim, arch([(k * 1.3, 14.6), (k * 1.75, 15.0), (k * 1.55, 15.5), (k * 1.3, 15.3)], 12), lambda t: .13 * (1 - .75 * t), .1, 6)
        for x, y, r in ((1.42, 13.62, .36), (1.02, 13.12, .3)): s.torus("metal", SWAY, mul(trim, 1.1), k * x, y - .1, 0, r, .06, None, 18, 5)
    s.lathe("gold", TRIM, trim, [(.22, 15.55), (.26, 15.7), (.12, 15.9), (.01, 16)], 10); return s

def flute(body=(116, 196, 146), trim=GOLD, silk=(236, 120, 156), stone=JADE):
    s = Shape(); s.lathe("jade", GRIP, body, [(.36, 1.8 + 12.6 * t) for t in lin(0, 1, 9)], 16, rep=(1, 3))
    for y in (1.6, 4.4, 11.4, 14.1): s.lathe("gold", TRIM, trim, [(.36, y), (.46, y + .08), (.46, y + .42), (.36, y + .5)], 16)
    for y in (3.0, 12.9): s.lathe("jade", GRIP, mul(body, 1.12), [(.36, y - .12), (.41, y), (.36, y + .12)], 14)
    for i in range(6): s.torus("gold", TRIM, trim, 0, 5.6 + i * .86, .34, .15, .035, None, 12, 5); s.ball("leather", GRIP, (22, 26, 26), 0, 5.6 + i * .86, .32, .13, .13, .06, 10, 4)
    s.torus("gold", TRIM, trim, 0, 12.2, .33, .22, .045, None, 14, 5); s.ball("leather", GRIP, (22, 26, 26), 0, 12.2, .3, .2, .17, .08, 12, 4)
    s.lathe("gold", TRIM, trim, [(.2, 1.35), (.4, 1.5), (.4, 1.62)], 14); s.lathe("gold", TRIM, trim, [(.4, 14.5), (.4, 14.66), (.18, 14.85), (.01, 14.9)], 14); tassel(s, 0, 1.5, silk, stone, trim, 1, 2.6); return s

def fan(rib=(110, 70, 48), trim=GOLD, silk=(236, 120, 150), leaf=None, wide=68):
    s = Shape(); c = 3.4; R, r0 = 10.6, 3.6; n = 17; at = lambda d, r, z=0: (math.sin(math.radians(d)) * r, c + math.cos(math.radians(d)) * r, z); ang = lambda i: -wide + 2 * wide * i / n
    if leaf is None:
        for i in range(n):          # folded paper: every fold catches the light differently
            z1, z2 = (.16, -.16) if i % 2 else (-.16, .16); rows = [at(ang(i), r0, z1), at(ang(i + 1), r0, z2), at(ang(i + 1), R, z2), at(ang(i), R, z1)]; u1, u2 = i / n, (i + 1) / n
            s.quad("paint", CLOTH, (255, 255, 255), rows, ((u1, 1), (u2, 1), (u2, 0), (u1, 0))); s.quad("gold", TRIM, trim, [at(ang(i), R - .02, z1 * 1.05), at(ang(i + 1), R - .02, z2 * 1.05), at(ang(i + 1), R + .28, z2), at(ang(i), R + .28, z1)])
        for i in range(n + 1): z = .16 if i % 2 else -.16; s.sweep("wood", GRIP, rib, [at(ang(i), .2, z * .6), at(ang(i), r0, z), at(ang(i), R * .62, z)], lambda t: .13 - .07 * t, .045, 5)
    else:
        for row, (k, rr, m) in enumerate(((1, R + .5, 11), (.86, R * .8, 10), (.72, R * .58, 9))):
            for i in range(m):
                d = -wide + 2 * wide * (i + (.5 if row % 2 else 0)) / (m - 1 + row % 2); L = rr - 1.2; col = mix(leaf, (248, 240, 180), .12 * ((i * 3 + row) % 4)); z = .12 * row; f = lambda t: .98 * math.sin(math.pi * min(1, t * .92 + .08)) ** .8 * (1.25 - .25 * row)
                sh = Shape(); 
                for side in (1, -1):
                    for q in range(8): t1, t2 = q / 8, (q + 1) / 8; b = lambda t: z + .5 * t * t * .5; sh.quad("leaf", CLOTH, col, [(0, 1.2 + L * t1, b(t1) + .1), (side * f(t1), 1.2 + L * t1, b(t1)), (side * f(t2), 1.2 + L * t2, b(t2)), (0, 1.2 + L * t2, b(t2) + .1)], ((.5, 1 - t1), (.5 + side * .5, 1 - t1), (.5 + side * .5, 1 - t2), (.5, 1 - t2)))
                s.add(sh.turned("z", -d).moved(0, c))
        for i in range(9): d = -wide + 2 * wide * i / 8; s.sweep("wood", GRIP, rib, [at(d, .2, .3), at(d, 4.4, .42)], lambda t: .13 - .06 * t, .06, 5)
        for d in (-44, -15, 15, 44): p = at(d, 6.4, .62); s.ball("jade", GEM, (255, 180, 210), *p, .26, .26, .2, 10, 6)
    for k in (-1, 1): s.sweep("gold" if leaf else "wood", TRIM if leaf else GRIP, trim if leaf else mul(rib, .8), [at(k * wide, .0), at(k * wide, 5), at(k * wide, R)], lambda t: .3 - .1 * t, .16, 7)
    gem(s, 0, c, .3, .3, JADE, trim); tassel(s, 0, c - .3, silk, JADE, trim, 1, 1.4); return s

def dawn():
    """The sun rises where the hand ends."""
    s = jian((255, 226, 150), (255, 206, 104), (150, 92, 34), (250, 246, 238), (255, 150, 60), (255, 120, 40), .78, "wing", "damask")
    for k in (1, -1): s.torus("gold", TRIM, (255, 214, 120), 0, 4.28, k * .3, 1.02, .1, .1, 30, 6)
    for i in range(12): a = math.radians(i * 30 + 15); s.sweep("metal", TRIM, (255, 196, 84), [(math.cos(a) * 1.05, 4.28 + math.sin(a) * 1.05, 0), (math.cos(a) * (1.75 if i % 2 else 1.45), 4.28 + math.sin(a) * (1.75 if i % 2 else 1.45), 0)], lambda t: .17 * (1 - t) + .01, .1, 5)
    return s

def clouds():
    s = jian((150, 206, 255), (226, 236, 250), (44, 84, 156), (70, 140, 226), (150, 230, 255), (214, 246, 255), .74)
    for k in (1, -1):
        for y, w in ((5.2, 1.25), (5.9, 1.0)): s.sweep("gold", TRIM, (232, 240, 252), arch([(k * .5, y - .4), (k * w, y - .1), (k * w * 1.05, y + .5), (k * w * .75, y + .62), (k * w * .72, y + .36)], 16), lambda t: .16 * (1 - .7 * t), .14, 6)
    return s

IRON, DULL = (150, 154, 162), (142, 126, 104)
WEAPONS = {
    "spirit_sword": lambda: jian((186, 214, 232)), "spirit_spear": lambda: spear(rune=(120, 226, 255)), "spirit_fan": fan, "spirit_saber": lambda: dao((188, 198, 212), rune=(255, 150, 96)), "spirit_glaive": lambda: glaive(rune=(130, 246, 210)),
    "spirit_dagger": dagger, "spirit_hammer": hammer, "spirit_staff": staff, "spirit_flute": flute,
    "cloud_parting_sword": clouds, "thousand_night_fang": lambda: dagger((92, 78, 140), (190, 176, 224), (30, 24, 46), (214, 124, 255), True),
    "moon_drinker": lambda: dao((112, 34, 48), (214, 84, 78), (28, 20, 28), (230, 40, 50), (255, 96, 92), 3, (255, 70, 80), (255, 60, 76), moon=True), "mountain_heart": lambda: hammer((122, 128, 142), (244, 190, 92), (70, 50, 46), (255, 120, 40), True),
    "evergreen_fan": lambda: fan((96, 70, 46), (244, 218, 124), (250, 236, 250), (122, 204, 112)), "ninth_dawn": dawn,
    "iron_jian": lambda: jian(IRON, DULL, (78, 58, 48), None, (150, 150, 150), None, .56, cell="metal"), "iron_dao": lambda: dao(IRON, DULL, (66, 50, 44), (120, 56, 52), stone=(150, 150, 150), cell="metal"), "iron_qiang": lambda: spear(IRON, DULL, (118, 84, 56), (150, 60, 52)),
}
LONG = {"spirit_spear", "iron_qiang", "spirit_glaive", "spirit_staff"}
VIEW = [("y", -28), ("z", -45)]           # how the pictures look at a weapon
GREAT = {"great_cloud_sword": "cloud_parting_sword", "great_shadow_fang": "thousand_night_fang", "great_moon_saber": "moon_drinker", "great_mountain_hammer": "mountain_heart", "great_dawn_sword": "ninth_dawn", "great_iron_sword": "spirit_sword"}

def turn(name): return [("y", -8 if "fan" in name else -28), ("z", -45)]

def sheet(pictures, out, size=128, cols=6):
    img = Image.new("RGBA", (cols * (size + 8), -(-len(pictures) // cols) * (size + 8)), (92, 98, 112, 255))
    for i, p in enumerate(pictures): img.alpha_composite(p.resize((size, size)), (i % cols * (size + 8) + 4, i // cols * (size + 8) + 4))
    img.save(out)

# --- Everything the game needs ---

LEVELS = (("flawed", .05), ("fine", .15), ("heavenly", .25)); M = "endlessheavens:"

def turned(x, y, z, tx, ty, tz, s): return {"rotation": [x, y, z], "translation": [tx, ty, tz], "scale": [s, s, s]}

def model(name, picture, display, overrides=None):
    """A flat picture on screens, the real shape everywhere else (client/RelicRenderer.java draws it)."""
    from common import write_json
    m = {"loader": "neoforge:separate_transforms", "gui_light": "front", "textures": {"particle": M + "item/" + picture}, "base": {"parent": "minecraft:builtin/entity", "gui_light": "front", "textures": {"particle": M + "item/" + picture}, "display": display}, "perspectives": {"gui": {"parent": M + "item/flat", "textures": {"layer0": M + "item/" + picture}}}, "display": display}
    if overrides: m["overrides"] = overrides
    write_json(A + f"models/item/{name}.json", m)

def held(n):
    f = 1.35 if n in LONG else .8 if "dagger" in n or "fang" in n or "flute" in n else 1.12 if "hammer" in n or "mountain" in n else .95 if "fan" in n else 1.12; up = 4.0 + 3.2 * (f - .85) if n not in LONG else 3.2; g = .68 * (.6 + .4 * f); rise = 4.6 if n in LONG else 6.4
    return {"thirdperson_righthand": turned(0, -90, 55, 0, up, .5, f), "thirdperson_lefthand": turned(0, 90, -55, 0, up, .5, f), "firstperson_righthand": turned(-24, -14, 57, 1.2, rise, .6, g), "firstperson_lefthand": turned(-24, -14, -33, 1.2, rise, .6, g), "fixed": turned(0, 180, 0, 0, 0, 0, 1), "ground": turned(0, 0, 0, 0, 2, 0, .6)}     # the shape itself leans by 45 degrees, and the game mirrors y and z for the left hand

def publish(name, shapes, view, display, crafted):
    from common import write_json
    levels = ["common"] + ([k for k, _ in LEVELS] if crafted else []); pics = shoot(shapes, view, 128, 4, levels)
    for k in levels: p = name if k == "common" else f"{name}_{k}"; pics[k].save(A + f"textures/item/{p}.png"); model(p, p, display, [{"predicate": {M + "quality": v}, "model": M + f"item/{name}_{q}"} for q, v in LEVELS] if crafted and k == "common" else None)

def common_files():
    from common import write_json
    os.makedirs(A + "textures/relic", exist_ok=True); Image.fromarray((atlas() * 255).astype("uint8"), "RGBA").save(A + "textures/relic/materials.png", optimize=True)
    rng = np.random.default_rng(3); f = np.clip(1 - np.abs(noise(rng, 4, 3)) * 2.6, 0, 1) ** 2 * .8 + np.clip(1 - np.abs(noise(rng, 8, 6)) * 3, 0, 1) ** 3 * .5 + .1; f = np.clip(f, 0, 1)
    Image.fromarray((np.dstack([f] * 3 + [np.ones_like(f)]) * 255).astype("uint8"), "RGBA").save(A + "textures/relic/flow.png")
    for n in ("materials", "flow"): write_json(A + f"textures/relic/{n}.png.mcmeta", {"texture": {"blur": True, "clamp": n == "materials"}})
    face = {"texture": "#layer0", "uv": [0, 0, 16, 16]}; write_json(A + "models/item/flat.json", {"gui_light": "front", "ambientocclusion": False, "render_type": "minecraft:translucent", "textures": {"particle": "#layer0"}, "elements": [{"from": [0, 0, 8], "to": [16, 16, 8.01], "shade": False, "faces": {"south": face}}]})

def jobs():
    import raiment
    out = [("weapon", n) for n in WEAPONS] + [("great", n) for n in GREAT] + [("garment", n) for n in raiment.PIECES]; return out

def work(kind, n):
    import raiment
    if kind == "weapon": s = WEAPONS[n](); write(n, {"blade": s}); rough(1); write(n + "_far", {"blade": WEAPONS[n]()}); rough(2); write(n + "_tiny", {"blade": WEAPONS[n]()}); rough(0); publish(n, [s], turn(n), held(n), n.startswith("spirit_"))
    elif kind == "great": shoot([WEAPONS[GREAT[n]]()], [("y", -28)], 128, 4)["common"].save(A + f"textures/item/{n}.png"); model(n, n, {"ground": turned(0, 0, 0, 0, 2, 0, .6), "thirdperson_righthand": turned(0, 0, 0, 0, 4, 0, .6), "firstperson_righthand": turned(0, 0, 0, 1, 3, 0, .5)})
    else: p = raiment.PIECES[n](); write(n, p, raiment.PIVOTS); rough(1); write(n + "_far", raiment.PIECES[n]()); rough(2); write(n + "_tiny", raiment.PIECES[n]()); rough(0); publish(n, raiment.dressed([n]), raiment.turns(), {"ground": turned(0, 0, 0, 0, 2, 0, .6), "fixed": turned(0, 180, 0, 0, 0, 0, 1), "thirdperson_righthand": turned(0, -90, 25, 0, 4, 1, .6), "firstperson_righthand": turned(0, 30, 0, 1, 3, 0, .5)}, not n.startswith("iron") and n in raiment.COMMON)

def run():
    """Several at once, or it would take a minute."""
    import subprocess, sys
    k = 6; common_files(); ps = [subprocess.Popen([sys.executable, __file__, "part", str(i), str(k)]) for i in range(k)]; assert not any([p.wait() for p in ps]), "relics.py failed"

if __name__ == "__main__":
    import sys
    if sys.argv[1] == "part": [work(*j) for i, j in enumerate(jobs()) if i % int(sys.argv[3]) == int(sys.argv[2])]
    elif sys.argv[1] == "all": run()
    else: names = sys.argv[2:] or list(WEAPONS); sheet([shoot([WEAPONS[n]()], turn(n), 192, 3)["common"] for n in names], sys.argv[1], 192)
