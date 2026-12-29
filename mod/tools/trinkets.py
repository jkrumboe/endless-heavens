"""Small things that people carry: rings, talismans, books, scrolls, pills, badges and jade slips. Made in the same workshop as the weapons (relic.py).
They stand upright, are about 14 high, and their front looks at +z."""
import json, math, os
from common import A, write_json
from relic import *
from relics import GOLD, JADE, M, LEVELS, lin, arch, runes, model, shoot, sheet, tassel, turned
from raiment import hull
from mesh import Mesh

INK, PAPER, RED = (34, 26, 34), (238, 228, 204), (196, 40, 44)
def block(s, cell, mat, color, a, b, rep=None): return s.put(cell, mat, color, Mesh().box("t", a, b), rep)
def gem(s, x, y, z, r, color, trim=GOLD): s.torus("gold", TRIM, trim, x, y, z, r * 1.25, r * .3, r * .4, 18, 6); s.ball("jade", GEM, color, x, y, z, r, r, r * .7, 14, 8); return s
def lie(s): return s.turned("x", 90)      # what was turned on the lathe now looks at us
def glyphs(s, color, x, y, w, z, first=0, n=1, mat=RUNE):
    """Signs one below the other, only in front."""
    for i in range(n): u1, v1, u2, v2 = sign_uv(first + i); yy = y - i * w * 2.15; s.quad("glyph", mat, color, [(x - w, yy + w, z), (x - w, yy - w, z), (x + w, yy - w, z), (x + w, yy + w, z)], ((u1, v1), (u1, v2), (u2, v2), (u2, v1)))
    return s

# --- Rings: the better, the more there is to see ---

RINGS = {"bronze": ((190, 122, 70), (128, 92, 220), 0), "silver": ((206, 216, 230), (90, 176, 244), 1), "jade": ((104, 198, 148), (250, 232, 150), 2), "star": ((74, 66, 132), (222, 196, 255), 3)}
def ring(kind):
    c, stone, n = RINGS[kind]; s = Shape(); R = 4.7; y = 5.2; band = "jade" if n == 2 else "gold"; edge = GOLD if n > 1 else mul(c, 1.12)
    s.torus(band, GEM if n == 2 else METAL, c, 0, y, 0, R, .62, 1.25, 44, 10)
    if n: [s.torus("gold", TRIM, edge, 0, y, z, R + .08, .3, .2, 44, 6) for z in (-1.15, 1.15)]
    for i in range((0, 5, 7, 9)[n]): a = math.radians(-90 + (i - ((0, 5, 7, 9)[n] - 1) / 2) * (26 if n < 3 else 24)); x, yy = math.cos(a), math.sin(a); s.ball("jade", GEM, stone, x * (R + .55), y + yy * (R + .55), 0, .38, .38, .38, 8, 5)
    top = y + R + .3; r = 1.75 + .3 * n
    s.lathe("gold", TRIM, edge, [(.9, top - .5), (r * .85, top + .1), (r * 1.12, top + .75), (r * 1.12, top + 1.05), (r * .9, top + 1.15)], 18)
    if n < 3: s.ball("jade", GEM, stone, 0, top + 1.1, 0, r, r * .92, r, 18, 10)
    else: s.put("jade", GEM, stone, Mesh().crystal("t", 0, 0, 0, r * .82, r * 2.1, 8, .4).move(0, top + .6, 0))
    for i in range(4 + n): a = 2 * math.pi * (i + .5) / (4 + n); x, z = math.cos(a), math.sin(a); s.sweep("gold", TRIM, edge, [(x * r * 1.1, top + .8, z * r * 1.1), (x * r * 1.12, top + 1.5, z * r * 1.12), (x * r * .82, top + 2.05, z * r * .82)], lambda t: .3 * (1 - .55 * t), .22, 6)
    if n > 0:                       # small clouds that carry the setting
        for k in (1, -1): s.sweep("gold", TRIM, edge, arch([(k * 1.2, top + .1), (k * 2.5, top - .1), (k * 3.3, top - .5), (k * 3.5, top + .1), (k * 2.9, top + .3)], 14), lambda t: .42 * (1 - .65 * t), .42, 6)
    if n > 1: [gem(s, k * 3.6, top - 1.7, 1.0, .5, (stone if n > 2 else (236, 120, 96)), edge) for k in (1, -1)]
    if n == 3:                      # stars on their way around the stone
        for tilt in (24, -24): s.add(Shape().torus("gold", TRIM, GOLD, 0, 0, 0, r * 1.75, .13, None, 40, 5, "y").turned("z", tilt).moved(0, top + 1.9, 0))
        for x, yy, z in ((3.9, 1.75, .6), (-3.7, 1.7, 1.2), (.6, 0, 4.4)): s.ball("jade", GEM, (255, 246, 200), x, top + 1.9 + (yy if x > 0 else 1.6), z * .8, .42, None, None, 9, 6)
    return s

# --- Pills ---

PILLS = {"qi_gathering": (70, 170, 210), "healing": (210, 74, 80), "clear_mind": (196, 190, 236), "body_tempering": (190, 112, 60), "spirit_ascent": (120, 200, 96), "raging_blood": (140, 18, 34), "heaven_ward": (232, 186, 66), "marrow_cleansing": (238, 236, 220), "bone_forging": (150, 90, 210), "nine_turns": (150, 50, 220)}
def pills(color, lines):
    """lines: 0, 1 for a silver cloud around each, 2 for three golden ones. Connoisseurs look for them."""
    s = Shape(); c = mix(color, (255, 255, 255), .1)
    for i, (x, y, z, r) in enumerate(((-3.7, 3.6, .6, 3.5), (3.8, 3.4, .3, 3.3), (0, 9.0, .1, 4.1), (.2, 3.4, -4.6, 3.3))):
        s.ball("jade", GEM, mul(c, 1 - .05 * i), x, y, z, r, None, None, 18, 11)
        for k in range((0, 1, 3)[lines]):
            lean = (-.55, .05, .6)[k] if lines == 2 else .12; path = []
            for q in range(29): a = 2 * math.pi * q / 28; h = lean + .13 * math.sin(a * 3 + i + k); w = math.sqrt(1 - h * h); path.append((x + w * math.cos(a) * r * 1.0, y + h * r, z + w * math.sin(a) * r * 1.0))
            t = Shape().sweep("gold", TRIM, (232, 244, 255) if lines == 1 else (255, 208, 96), [(px - x, py - y, pz - z) for px, py, pz in path[:-1]], .24, .24, 5, (0, 1, 0), True).turned("z", 24 + 14 * i); s.add(t.moved(x, y, z))
    return s

# --- Jars and stones ---

BATHS = {"iron_bone": ((214, 132, 66), 1), "snow_lotus": ((214, 238, 246), 2), "dragon_blood": ((198, 30, 40), 3)}
def jar(kind):
    """A clay jar, closed with cloth and cord, with a slip that says what is in it."""
    c, first = BATHS[kind]; clay = (150, 104, 78); s = Shape()
    s.lathe("leather", GRIP, clay, [(.02, 0), (2.7, 0), (3.0, .35), (4.4, 2.0), (5.3, 4.2), (5.4, 5.8), (4.7, 7.8), (3.3, 9.3), (2.7, 9.9), (2.8, 10.4)], 24, rep=(3, 2)); s.lathe("metal", GRIP, mul(clay, .72), [(4.86, 7.4), (4.98, 7.5), (4.72, 7.95), (4.6, 7.9)], 24); s.lathe("metal", GRIP, mul(clay, .72), [(3.0, .3), (3.2, .35), (3.5, .9), (3.4, .9)], 24)
    n = few(24, 8); s.loft("brocade", CLOTH, c, [[((r + (w * .3 if j % 2 else -w * .3)) * math.cos(2 * math.pi * j / n), y - (w * .5 if j % 2 else 0), -(r + (w * .3 if j % 2 else -w * .3)) * math.sin(2 * math.pi * j / n)) for j in range(n)] for r, y, w in ((4.0, 9.1, 1), (3.1, 10.5, .5), (2.9, 10.9, .1), (3.25, 11.7, .2), (3.1, 12.5, .1), (1.8, 13.0, 0), (.05, 13.1, 0))], rep=(2, 1))
    s.torus("silk", TRIM, GOLD, 0, 10.8, 0, 3.0, .26, .26, 26, 6, "y")
    for k in (-1, 1): s.sweep("silk", TRIM, GOLD, [(k * .2, 10.8, 3.1), (k * 1.3, 11.4, 3.3), (k * 1.7, 10.7, 3.4), (k * .3, 10.6, 3.3)], .16, .16, 5); s.sweep("silk", TRIM, GOLD, [(0, 10.7, 3.2), (k * .7, 9.6, 3.9), (k * .9, 8.4, 4.7)], .15, .15, 5)
    out = lambda x, y: math.sqrt(max(.1, float(np.interp(y, [2, 4.2, 5.8, 7.8], [4.4, 5.3, 5.4, 4.7])) ** 2 - x * x)); xs = lin(-1.7, 1.7, 5); ys = lin(2.7, 7.1, 5)
    for a, b in zip(xs, xs[1:]):
        for p, q in zip(ys, ys[1:]): s.quad("silk", CLOTH, PAPER, [(a, q, out(a, q) + .14), (a, p, out(a, p) + .14), (b, p, out(b, p) + .14), (b, q, out(b, q) + .14)])
    for x in (-1.7, 1.7): s.sweep("silk", CLOTH, mul(c, .75), [(x, y, out(x, y) + .14) for y in ys], .13, .1, 5)
    for y in (2.7, 7.1): s.sweep("silk", CLOTH, mul(c, .75), [(x, y, out(x, y) + .14) for x in xs], .13, .1, 5, (0, 0, 1))
    return glyphs(s, mix(mul(c, .7), INK, .35), 0, 4.95, 1.35, 5.66, first)

def cut(s, color, y, profile, n=8, turn=.5):
    """A gem with flat faces that each catch the light differently."""
    rings = [[(r * math.cos(2 * math.pi * (j + turn) / n), y + h, -r * math.sin(2 * math.pi * (j + turn) / n)) for j in range(n)] for r, h in profile]; m = Mesh().loft("t", rings, smooth=False)
    for i, (t, pts) in enumerate(m.faces): q = Mesh(); q.faces = [(t, pts)]; s.put("jade", GEM, mul(color, .78 + .34 * ((i * 5 + i // n * 3) % 7) / 7), q)
    return s
def grown(s, color, *stones):
    for x, z, r, h, lean, way in stones: s.put("jade", GEM, color, Mesh().crystal("t", 0, 0, 0, r, h, 6, .3, lean, way).move(x, .3, z))
    return s
STONES = {"spirit_stone": (92, 204, 236), "middle_spirit_stone": (74, 214, 128), "high_spirit_stone": (186, 112, 250), "supreme_spirit_stone": (255, 200, 84), "spatial_stone": (142, 106, 240)}
def stone(name):
    """Raw crystals first, then cut ones: how much Qi there is in them can be seen."""
    c = STONES[name]; s = Shape(); pale = mix(c, (255, 255, 255), .5)
    if name == "spirit_stone": grown(s, c, (-.6, 0, 2.7, 13, 4, 0), (3.0, .9, 1.7, 7.6, 16, -20)); return grown(s, pale, (-3.4, 1.0, 1.35, 5.6, -18, 20), (1.2, 2.6, 1.0, 3.8, 6, -90))
    if name == "middle_spirit_stone": grown(s, c, (0, -.4, 2.6, 14.5, 0, 0), (3.2, .3, 2.0, 11, 12, -15), (-3.2, .2, 1.9, 9.6, -13, 15)); return grown(s, pale, (-1.5, 2.3, 1.2, 5.6, -6, 60), (1.9, 2.4, 1.1, 4.6, 8, -60), (4.6, 1.8, .8, 3.4, 26, -20))
    if name == "spatial_stone":
        cut(s, c, 0, [(.05, 0), (3.6, 2.2), (5.0, 6.6), (3.9, 10.6), (1.9, 12.8), (.05, 13.3)], 7); q = Shape().ball("steel", METAL, (26, 16, 58), 0, 0, 0, 2.9, 2.9, .7, 24, 8)
        for i in range(4): q.torus("gold", TRIM, mix((206, 186, 255), (90, 60, 200), i / 4), 0, 0, .62 + .06 * (3 - i), 2.7 - i * .62, .14, None, 28, 5, start=30 * i)
        q.ball("jade", GEM, (255, 250, 255), 0, 0, .8, .42); s.add(q.moved(0, 6.8, 4.5)); s.torus("gold", TRIM, GOLD, 0, 6.8, 4.55, 3.05, .24, .3, 30, 6); return s
    high = name == "high_spirit_stone"; q = cut(Shape(), c, 0, [(.05, -3.4), (3.4, -1.9), (5.6, -.2), (5.6, .5), (3.7, 2.3), (.05, 2.5)], 8 if high else 10); cut(q, pale, 0, [(2.7, 2.25), (2.2, 2.75), (.05, 2.8)], 8 if high else 10); s.add(lie(q).moved(0, 6.6, 0)); s.torus("gold", TRIM, mix(c, (90, 60, 130), .5) if high else GOLD, 0, 6.6, .15, 5.6, .4, .5, 8 if high else 40, 6, start=22.5 if high else 0, end=382.5 if high else 360)
    if not high:
        for i in range(10): a = i * math.pi / 5; s.sweep("gold", TRIM, GOLD, [(math.cos(a) * 5.7, 6.6 + math.sin(a) * 5.7, .15), (math.cos(a) * 7.1, 6.6 + math.sin(a) * 7.1, .15)], lambda t: .5 * (1 - t) + .03, .3, 6)
        for t in (32, -32): s.add(Shape().torus("gold", TRIM, mul(GOLD, 1.1), 0, 0, 0, 7.4, .13, None, 40, 5, "y").turned("z", t).moved(0, 6.6, 0))
    return s

# --- Paper ---

def bend(s, deep, half, twist=0):
    """Paper is never quite flat."""
    def f(p): t = (p[1] - 7) / half; return (p[0], p[1], p[2] + deep * (1 - t * t) + twist * t * p[0])
    return s.like(s.map(f))
def leaf(s, w, y1, y2, color, edge, thick=.16):
    n = few(10, 3); ys = lin(y1, y2, n + 1)
    for a, b in zip(ys, ys[1:]): block(s, "silk", CLOTH, color, (-w, a, -thick), (w, b, thick))
    for k in (-1, 1): [block(s, "gold", TRIM, edge, (k * w - .13, a, -thick - .05), (k * w + .13, b, thick + .05)) for a, b in zip(ys, ys[1:])]
    for y in (y1, y2): block(s, "gold", TRIM, edge, (-w - .13, y - .13, -thick - .05), (w + .13, y + .13, thick + .05))
def brush(s, color, pts, w=.36, z=.2):
    """Ink that is still a little wet. Thick where the brush came down."""
    for a, b in zip(pts, pts[1:]):
        k = few(5, 2); path = [(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, z) for t in lin(0, 1, k + 1)]; s.sweep("silk", CLOTH, color, path, lambda t: w * (1 - .3 * math.sin(math.pi * t)), .1, 6, (0, 0, 1))
    for x, y in pts: s.ball("silk", CLOTH, color, x, y, z, w * 1.15, w * 1.15, .13, 8, 4)

def talisman(kind):
    import arrays; ink = arrays.INKS[kind]; path = arrays.figures()[kind + "_talisman"]; s = Shape(); w = 3.7; leaf(s, w, 0, 14, (248, 212, 104), (206, 152, 54))
    for y in (1.0, 13.0): brush(s, ink, [(-w + .9, y), (w - .9, y)], .17)
    glyphs(s, ink, 0, 11.7, .85, .24, {"fire": 0, "thunder": 1, "shield": 2, "escape": 3}[kind]); brush(s, ink, [(arrays.node(n)[0] * 2.5, 6.8 - arrays.node(n)[1] * 3.3) for n in path], .34)
    block(s, "silk", CLOTH, RED, (1.4, 1.5, .1), (2.9, 3.0, .26)); return bend(s, .9, 7, .035)

def script():
    import arrays; ink = (92, 40, 150); path = arrays.figures()["sealing_script"]; s = Shape(); w = 5.4; leaf(s, w, .4, 13.6, PAPER, (150, 110, 200))
    for y in (1.5, 12.5): brush(s, ink, [(-w + 1, y), (w - 1, y)], .2)
    brush(s, ink, [(arrays.node(n)[0] * 3.3, 7.2 - arrays.node(n)[1] * 3.3) for n in path], .38); block(s, "silk", CLOTH, RED, (2.6, 1.9, .1), (4.6, 3.9, .28)); [glyphs(s, ink, k * 4.3, 10.9, .62, .24, i, 3) for i, k in enumerate((-1, 1))]; return bend(s, .8, 7, .02)

def map_talisman():
    """A plate of jade with the lands and the sky cut into it."""
    s = Shape(); hull(s, "jade", GEM, (104, 200, 164), [(0, 1.5, .5), (1.6, 4.0, .85), (4, 4.9, 1.0), (9.5, 4.6, 1.0), (11.4, 3.3, .85), (12.2, 1.6, .6)], None, .7, True)
    out = [(0, -.1), (4.1, 1.5), (5.0, 4), (4.7, 9.5), (3.4, 11.5), (0, 12.4), (-3.4, 11.5), (-4.7, 9.5), (-5.0, 4), (-4.1, 1.5)]; s.sweep("gold", TRIM, GOLD, [(x, y, 0) for x, y in out], .3, .75, 6, (0, 0, 1), True)
    s.add(lie(Shape().lathe("steel", METAL, (40, 32, 84), [(.02, 1.12), (3.1, 1.1), (3.2, .8)][::-1], 24)).moved(0, 6.3, 0)); s.torus("gold", TRIM, GOLD, 0, 6.3, 1.05, 3.3, .28, .3, 30, 7); L = [(-1.9, 4.9), (-.9, 6.6), (.6, 6.1), (1.8, 7.8)]
    for path in (L, [(-.9, 6.6), (-.4, 8.2)], [(.6, 6.1), (1.2, 4.5)]): s.sweep("gold", TRIM, (190, 170, 255), [(x, y, 1.18) for x, y in path], .11, .08, 5)
    for x, y, c in ((*L[0], (255, 220, 110)), (*L[1], (255, 255, 255)), (*L[2], (255, 255, 255)), (*L[3], (255, 130, 110)), (-.4, 8.2, (140, 230, 255)), (1.2, 4.5, (140, 230, 255))): s.ball("jade", GEM, c, x, y, 1.22, .38, None, None, 9, 6)
    s.torus("gold", TRIM, GOLD, 0, 12.9, 0, .7, .2, None, 16, 6); s.sweep("silk", SWAY, RED, arch([(-.2, 13.2), (-1.5, 14.6), (0, 15.6), (1.5, 14.6), (.2, 13.2)], 18), .2, .2, 6); tassel(s, -.75, .4, RED, JADE, GOLD, 1, 2.0); return s

# --- Books and scrolls ---

def book(name, color, rich=1):
    """Two covers with pages between them, sewn along the back. rich: 0 plain, 1 with fittings, 2 with a stone."""
    s = Shape(); w, h, d = 4.9, 13.4, 1.25; c = mix(color, (255, 255, 255), .12)
    block(s, "silk", CLOTH, mul(PAPER, .93), (-w + .3, .35, -d), (w - .35, h - .35, d))
    for i in range(4): z = -d + .3 + i * .62; block(s, "silk", CLOTH, mul(PAPER, .72), (w - .4, .3, z), (w - .33, h - .3, z + .13)); block(s, "silk", CLOTH, mul(PAPER, .72), (-w + .3, h - .37, z), (w - .3, h - .32, z + .13))
    for k in (-1, 1): block(s, "brocade", CLOTH, c, (-w, 0, min(k * d, k * (d + .38))), (w, h, max(k * d, k * (d + .38))))
    s.sweep("leather", GRIP, mul(c, .62), [(-w, y, 0) for y in lin(0, h, 5)], .42, d + .42, 10, (0, 0, 1)); D = d + .4
    for k in (-1, 1): block(s, "leather", GRIP, mul(c, .62), (-w - .02, 0, min(k * d, k * (D + .06))), (-w + 1.45, h, max(k * d, k * (D + .06))))
    for y in lin(1.1, h - 1.1, 5): [s.sweep("silk", TRIM, GOLD if rich else PAPER, [(-w + 1.5, y, k * (D + .1)), (-w - .3, y, k * (D + .1)), (-w - .46, y, 0)], .13, .1, 5, (0, 1, 0)) for k in (-1, 1)]
    block(s, "silk", CLOTH, PAPER, (1.15, 4.6, D), (3.65, 12.4, D + .1)); [block(s, "gold", TRIM, GOLD, a, b) for a, b in (((1.0, 4.45, D), (3.8, 4.7, D + .16)), ((1.0, 12.3, D), (3.8, 12.55, D + .16)), ((1.0, 4.45, D), (1.22, 12.55, D + .16)), ((3.58, 4.45, D), (3.8, 12.55, D + .16)))]
    glyphs(s, INK, 2.4, 11.0, 1.0, D + .14, sum(map(ord, name)) % 4, 3, RUNE); block(s, "silk", CLOTH, RED, (1.7, 2.5, D), (3.1, 3.9, D + .14))
    if rich:
        for x, y in ((w, 0), (w, h)): t = 1 if y else -1; s.quad("gold", TRIM, GOLD, [(w + .04, y - t * 1.9, D + .05), (w + .04, y + t * .04, D + .05), (w - 1.9, y + t * .04, D + .05), (w - 1.9, y + t * .04, D + .05)][::t]); block(s, "gold", TRIM, GOLD, (w - .06, min(y, y - t * 1.5), -D), (w + .08, max(y, y - t * 1.5), D)); block(s, "gold", TRIM, GOLD, (w - 1.5, min(y, y + t * .08), -D), (w + .06, max(y, y + t * .08), D))
        s.sweep("gold", TRIM, mul(GOLD, .95), [(x, y, D + .04) for x, y, _ in arch([(-3.0, 3.0), (-1.6, 2.2), (-.3, 2.8), (-.5, 4.1), (-1.7, 4.2), (-1.7, 3.3)], 20)], lambda t: .2 * (1 - .5 * t), .12, 5)
    if rich > 1: gem(s, -1.3, 9.2, D + .1, .95, mix(color, (255, 255, 255), .55)); [s.sweep("gold", TRIM, GOLD, [(x - 1.3, y + 9.2, D + .06) for x, y, _ in arch([(k * 1.2, .2), (k * 1.9, .9), (k * 1.3, 1.7), (k * .7, 1.2)], 12)], lambda t: .17 * (1 - .5 * t), .1, 5) for k in (-1, 1)]
    return s

def scroll(back, glow, first):
    """Half unrolled, silk in the colour of the technique."""
    s = Shape(); silk = mix(back, glow, .42); w = 4.7
    n = few(8, 3); xs = lin(-w, w, n + 1); z = lambda x: .5 - .5 * math.cos(x / w * math.pi * .5) ** 1
    for a, b in zip(xs, xs[1:]):
        for cell, c, y1, y2, t in (("brocade", silk, 1.6, 12.4, .0), ("silk", mul(PAPER, 1.02), 3.0, 11.0, .07)): s.quad(cell, CLOTH, c, [(a, y2, z(a) + t), (a, y1, z(a) + t), (b, y1, z(b) + t), (b, y2, z(b) + t)]); t == 0 and s.quad(cell, CLOTH, mul(c, .8), [(b, y2, z(b) - .06), (b, y1, z(b) - .06), (a, y1, z(a) - .06), (a, y2, z(a) - .06)])
        for y in (3.0, 11.0): s.sweep("gold", TRIM, GOLD, [(a, y, z(a) + .1), (b, y, z(b) + .1)], .13, .08, 5, (0, 0, 1))
    for r, t in ((3.2, .17), (2.5, .09)): s.add(Shape().torus("silk", CLOTH, mul(back, .8), 0, 7, 0, r, t, .05, 28, 4).like(Shape().torus("silk", CLOTH, mul(back, .8), 0, 7, 0, r, t, .05, 28, 4).map(lambda p: (p[0], p[1], p[2] + z(p[0]) + .13))))
    for i in range(4): a = i * math.pi / 2; x = math.cos(a) * 2.86; s.ball("silk", CLOTH, mul(back, .8), x, 7 + math.sin(a) * 2.86, z(x) + .13, .22, .22, .06, 6, 3)
    glyphs(s, mul(back, .7), 0, 7, 1.7, .24, first % 4); block(s, "silk", CLOTH, RED, (2.9, 3.4, .3), (3.9, 4.4, .5))
    for k in (-1, 1): s.lathe("brocade", CLOTH, silk, [(.95, 1.5), (1.0, 2.0), (1.0, 12.0), (.95, 12.5)], 11, k * (w + .5), .3, (1, 2)); [s.lathe("gold", TRIM, GOLD, [(.3, a), (1.12, a + .1), (1.12, a + .75), (.3, a + .85)], 11, k * (w + .5), .3) for a in (1.0, 12.15)]; [s.lathe("wood", GRIP, (150, 84, 52), p, 8, k * (w + .5), .3) for p in ([(.02, -.7), (.6, -.5), (.62, -.1), (.36, .3), (.36, 1.1)], [(.36, 12.9), (.36, 13.7), (.62, 14.1), (.6, 14.5), (.02, 14.7)])]
    return s

# --- Badges and jade ---

BADGES = {"alchemy": (111, 216, 180), "smithing": (255, 154, 74), "arrays": (154, 140, 255)}
def badge(kind):
    c = BADGES[kind]; s = Shape(); y = 5.6; q = lambda prof, cell, mat, col, n=32: s.add(lie(Shape().lathe(cell, mat, col, prof, n)).moved(0, y, 0))
    q([(.02, -.6), (4.9, -.6), (5.3, -.2), (5.3, .3), (4.9, .75), (4.2, .8)], "gold", TRIM, GOLD); q([(4.25, .75), (3.9, .55), (.02, .7)], "jade", GEM, mix(mul(c, .62), INK, .15)); s.torus("gold", TRIM, mul(GOLD, 1.08), 0, y, .75, 4.25, .24, .24, 40, 6)
    for i in range(16): a = i * math.pi / 8; s.ball("gold", TRIM, mul(GOLD, 1.08), math.cos(a) * 4.8, y + math.sin(a) * 4.8, .72, .24, None, None, 7, 5)
    bright = (255, 244, 212); z = .95
    if kind == "alchemy":
        s.sweep("gold", TRIM, bright, [(-2.0, y + .5, z), (-1.7, y - .9, z), (-.8, y - 1.6, z), (.8, y - 1.6, z), (1.7, y - .9, z), (2.0, y + .5, z)], .34, .3, 7); s.ball("gold", TRIM, bright, 0, y - .5, z - .25, 1.75, 1.2, .55, 14, 7); s.sweep("gold", TRIM, bright, [(-2.4, y + .55, z), (2.4, y + .55, z)], .3, .34, 7)
        for x in (-1.2, 0, 1.2): s.sweep("gold", TRIM, bright, [(x, y + 1.1, z), (x + .3, y + 1.6, z), (x - .1, y + 2.1, z), (x + .2, y + 2.7, z)], lambda t: .2 * (1 - .6 * t), .14, 6)
        for x in (-1, 1): s.sweep("gold", TRIM, bright, [(x, y - 1.6, z), (x * 1.25, y - 2.4, z)], .22, .22, 6)
    elif kind == "smithing":
        t = Shape(); block(t, "gold", TRIM, bright, (-1.9, .7, z - .45), (1.9, 2.3, z + .35)); block(t, "gold", TRIM, bright, (1.8, .9, z - .35), (2.4, 2.1, z + .25)); t.sweep("wood", GRIP, (214, 160, 104), [(0, .8, z), (0, -2.9, z)], .33, .3, 8); t.ball("gold", TRIM, bright, 0, -2.9, z, .45, .45, .4, 9, 6); s.add(t.turned("z", -36).moved(-.1, y, 0))
    else:
        p = [(2.8 * math.cos(math.radians(90 + 144 * i)), y + 2.8 * math.sin(math.radians(90 + 144 * i)), z) for i in range(6)]; [s.sweep("gold", TRIM, bright, [a, b], .2, .16, 6) for a, b in zip(p, p[1:])]; [s.ball("jade", GEM, (255, 255, 255), *a, .36, .36, .3, 9, 6) for a in p[:5]]; s.ball("jade", GEM, (255, 255, 255), 0, y, z, .62, .62, .4, 12, 7)
    block(s, "gold", TRIM, GOLD, (-1.7, 10.7, -.35), (1.7, 11.5, .55)); block(s, "silk", CLOTH, RED, (-1.5, 11.4, -.15), (1.5, 14.2, .25)); block(s, "silk", CLOTH, (250, 216, 130), (-.35, 11.45, .2), (.35, 14.15, .33)); block(s, "gold", TRIM, GOLD, (-1.8, 14.0, -.3), (1.8, 14.6, .45))
    for k in (-1, 1): t = Shape(); block(t, "silk", CLOTH, mul(RED, .85), (-.75, -4.2, -.12), (.75, 0, .12)); s.add(t.turned("z", k * 24).moved(k * 2.6, 1.9, -.5))
    return s

def slip():
    s = Shape(); c = (112, 206, 164); hull(s, "jade", GEM, c, [(1.6, 2.5, .6), (2.1, 2.75, .8), (12.4, 2.75, .8), (12.9, 2.5, .6)], None, .5, True)
    for a, b in ((1.2, 2.5), (12.1, 13.3)): hull(s, "gold", TRIM, GOLD, [(a, 2.6, .75), (a + .2, 3.0, 1.0), (b - .2, 3.0, 1.0), (b, 2.6, .75)], None, .5, True)
    for k in (-1, 1): s.sweep("gold", TRIM, mix(GOLD, c, .3), [(k * 2.1, 3.0, .84), (k * 2.1, 11.6, .84)], .1, .1, 5)
    glyphs(s, (24, 96, 76), 0, 10.4, 1.15, .9, 0, 3); s.torus("gold", TRIM, GOLD, 0, 13.7, 0, .6, .2, None, 14, 6); s.sweep("silk", SWAY, RED, arch([(-.1, 13.9), (-1.0, 14.9), (0, 15.6), (1.0, 14.9), (.1, 13.9)], 14), .16, .16, 5); tassel(s, -.75, 1.5, RED, GOLD, GOLD, 1, 1.9); return s

# --- Everything ---

def shapes():
    """Name of the shape: how it is made, how its picture looks at it, whether it comes in qualities."""
    import sigils; out = {k + "_ring": (lambda k=k: ring(k), [("y", -24), ("x", 16)], False) for k in RINGS}
    for k, c in PILLS.items(): out[k + "_pill"] = (lambda c=c: pills(c, 0), [("y", -8), ("x", 8)], True)
    for k in BATHS: out[k + "_bath"] = (lambda k=k: jar(k), [("y", -10), ("x", 14)], True)
    for k in STONES: out[k] = (lambda k=k: stone(k), [("y", -16), ("x", 12)], False)
    for k in ("fire", "thunder", "shield", "escape"): out[k + "_talisman"] = (lambda k=k: talisman(k), [("y", -20), ("x", 8), ("z", -8)], True)
    out["sealing_script"] = (script, [("y", -16), ("x", 8), ("z", -5)], True); out["spatial_talisman"] = (map_talisman, [("y", -18), ("x", 8)], False); out["jade_slip"] = (slip, [("y", -24), ("x", 8), ("z", -14)], False)
    for k in BADGES: out[k + "_badge"] = (lambda k=k: badge(k), [("y", -20), ("x", 10)], False)
    out["handbook"] = (lambda: book("handbook", (178, 38, 46), 1), [("y", -30), ("x", 14)], False)
    for i, (k, c) in enumerate(sigils.MANUALS.items()): out["manual_" + k] = (lambda k=k, c=c: book(k, mul(c, 1.25), 0 if k == "breathing_basics" else 2 if k in ("heaven_swallowing", "nine_heavens", "nine_phoenix") else 1), [("y", -30), ("x", 14)], False)
    for i, k in enumerate(sigils.ORDER): out["scroll_" + k] = (lambda k=k, i=i: scroll(*sigils.LOOKS[k][:2], i), None, False)
    return out

def display(name):
    f = .56 if name.endswith("_ring") else .42 if name.endswith("_pill") else .6 if name.endswith(("_badge", "_bath", "stone")) else .66 if name.startswith(("manual_", "handbook")) else .78 if name.startswith("scroll_") else .72
    return {"thirdperson_righthand": turned(72, 180, 0, 0, 3.2, 1.6, f * .8), "thirdperson_lefthand": turned(72, 180, 0, 0, 3.2, 1.6, f * .8), "firstperson_righthand": turned(6, -14, -4, -.6, 4.8, .2, f * .72), "firstperson_lefthand": turned(6, 14, 4, -.6, 4.8, .2, f * .72),
            "fixed": turned(0, 180, 0, 0, 0, 0, .9), "ground": turned(0, 0, 0, 0, 3, 0, .2 + f * .45), "head": turned(0, 180, 0, 0, 13, 7, 1)}

def work(name, how, view, crafted):
    def put(n, f): [(rough(k), write(n + end, {"all": f()})) for k, end in enumerate(("", "_far", "_tiny"))]; rough(0)
    put(name, how); levels = ["common"] + ([k for k, _ in LEVELS] if crafted else []); path = A + f"models/item/{name}.json"; at = display(name)
    if view is None: return model(name, name, at)                       # scrolls keep the picture with their emblem
    pics = shoot([how()], view, 128, 4, levels)
    if name.endswith("_pill"):
        c = PILLS[name[:-5]]
        for i, k in ((1, "fine"), (2, "heavenly")): put(f"{name}_{k}", lambda: pills(c, i)); pics[k] = shoot([pills(c, i)], view, 128, 4, [k])[k]
    for k in levels:
        p = name if k == "common" else f"{name}_{k}"; pics[k].save(A + f"textures/item/{p}.png"); model(p, p, at, [{"predicate": {M + "quality": v}, "model": M + f"item/{name}_{q}"} for q, v in LEVELS] if crafted and k == "common" else None)

def run():
    """Several at once. Books and scrolls each are one item that shows many faces."""
    import subprocess, sys
    k = 6; ps = [subprocess.Popen([sys.executable, __file__, "part", str(i), str(k)]) for i in range(k)]; assert not any([p.wait() for p in ps]), "trinkets.py failed"
    for item, prefix in (("cultivation_manual", "manual_"), ("technique_scroll", "scroll_")):
        path = A + f"models/item/{item}.json"; old = json.load(open(path, encoding="utf8")); first = old["overrides"][0]["model"].split("/")[-1]; assert first.startswith(prefix); model(item, first, display(first), old["overrides"])

if __name__ == "__main__":
    import sys
    if sys.argv[1] == "part": [work(n, *q) for i, (n, q) in enumerate(shapes().items()) if i % int(sys.argv[3]) == int(sys.argv[2])]
    elif sys.argv[1] == "all": run()
    else:
        out = shapes(); pics = []
        for n in sys.argv[2:]:
            how, view, crafted = out[n]; s = how(); print(n, len(s.faces)); pics.append(shoot([s], view or [("y", -16), ("x", 8)], 256, 2)["common"])
            if n.endswith("_pill"): pics += [shoot([pills(PILLS[n[:-5]], i)], view, 256, 2, [k])[k] for i, k in ((1, "fine"), (2, "heavenly"))]
        sheet(pics, sys.argv[1], 256, 7)
