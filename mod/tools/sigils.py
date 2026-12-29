"""One emblem for every technique. The same drawing becomes its icon, its scroll and its own seal. The shapes that appear are in arts.py. Run through gen_assets.py."""
import math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A, write_json

N = 1024
TAU = 2 * math.pi

class E:
    """White on nothing, x to the right and y down, both -1..1. Tones 0..255 are how bright a place is."""
    def __init__(self, base=1): self.base = base; self.img = Image.new("L", (N, N)); self.d = ImageDraw.Draw(self.img); self.m = (0, 0, 1, 0)
    def at(self, cx=0, cy=0, s=1, turn=0): self.m = (cx, cy, s, math.radians(turn)); return self
    def p(self, x, y): cx, cy, s, a = self.m; c, q = math.cos(a), math.sin(a); b = self.base; return ((b * (cx + (x * c - y * q) * s) + 1) * N / 2, (b * (cy + (x * q + y * c) * s) + 1) * N / 2)
    def r(self, r): return r * self.m[2] * self.base * N / 2
    def line(self, pts, w=.035, tone=255):
        q = [self.p(*v) for v in pts]; k = max(2, self.r(w)); self.d.line(q, fill=tone, width=round(k), joint="curve")
        for x, y in (q[0], q[-1]): self.d.ellipse((x - k / 2, y - k / 2, x + k / 2, y + k / 2), fill=tone)
    def poly(self, pts, fill=95, edge=255, w=.035):
        if fill is not None: self.d.polygon([self.p(*v) for v in pts], fill=fill)
        if edge: self.line([*pts, pts[0]], w, edge)
    def dot(self, x, y, r, tone=255): (a, b), k = self.p(x, y), self.r(r); self.d.ellipse((a - k, b - k, a + k, b + k), fill=tone)
    def ring(self, x, y, r, w=.035, tone=255): (a, b), k = self.p(x, y), self.r(r); self.d.ellipse((a - k, b - k, a + k, b + k), outline=tone, width=max(2, round(self.r(w))))
    def arc(self, x, y, r, a, b, w=.035, tone=255): self.line([(x + math.cos(math.radians(t)) * r, y + math.sin(math.radians(t)) * r) for t in np.linspace(a, b, 40)], w, tone)
    def spiral(self, x, y, r, start=0, turns=1.6, side=1, w=.035, tone=255): self.line([(x + math.cos(start + side * t * turns * TAU) * r * (1 - .86 * t), y + math.sin(start + side * t * turns * TAU) * r * (1 - .86 * t)) for t in np.linspace(0, 1, 60)], w, tone)
    def brush(self, pts, w0, w1=0, wm=None, tone=255):
        """A stroke that swells and thins out."""
        q = curve(pts); n = len(q) - 1; wm = max(w0, w1) if wm is None else wm
        for i, (x, y) in enumerate(q): t = i / n; self.dot(x, y, max(.004, (w0 * (1 - t) + w1 * t) + (wm - (w0 + w1) / 2) * math.sin(math.pi * t)) if wm else 0, tone)
    def union(self, parts, fill=95, w=.035):
        """Limbs (x1, y1, r1, x2, y2, r2) that grow together into one outline."""
        for grow, tone in ((w, 255), (0, fill)):
            for x1, y1, r1, x2, y2, r2 in parts:
                for t in np.linspace(0, 1, 40): self.dot(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, r1 + (r2 - r1) * t + grow, tone)

def curve(pts, steps=26):
    """A smooth line through all points."""
    p = [np.array(v, float) for v in (pts[0], *pts, pts[-1])]; out = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        for t in np.linspace(0, 1, steps, endpoint=False): out.append(tuple(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)))
    return [*out, tuple(pts[-1])]

def around(n, start=-90): return [math.radians(start + 360 * k / n) for k in range(n)]

# --- Things that several emblems use ---

def sword(e, x, y, turn, s, fill=130):
    """A straight sword that points up."""
    old = e.m; cx, cy, k, a = old; q = (cx + (x * math.cos(a) - y * math.sin(a)) * k, cy + (x * math.sin(a) + y * math.cos(a)) * k); e.at(q[0], q[1], k * s, math.degrees(a) + turn); w = .045 if s < .5 else .03
    e.poly([(0, -1), (.095, -.82), (.08, .42), (-.08, .42), (-.095, -.82)], fill, 255, w); e.line([(0, -.8), (0, .4)], w * .8)
    e.poly([(-.3, .36), (-.2, .46), (.2, .46), (.3, .36), (.24, .54), (0, .52), (-.24, .54)], 255, 255, w); e.line([(0, .54), (0, .84)], .085); e.ring(0, .92, .075, .04); e.m = old

def hand(e, claws=False):
    parts = [(-.16, .3, .27, .16, .3, .27), (0, .5, .24, 0, .68, .2)]; tips = ((-.36, .12, -.52, -.42, .085), (-.14, .02, -.19, -.74, .092), (.09, 0, .12, -.8, .092), (.31, .08, .43, -.6, .082), (.32, .42, .74, .06, .09))
    parts += [(x1, y1, r * 1.12, x2, y2, r) for x1, y1, x2, y2, r in tips]; e.union(parts, 95, .035)
    for x1, y1, x2, y2, r in tips:
        dx, dy = x2 - x1, y2 - y1; l = math.hypot(dx, dy); nx, ny = -dy / l, dx / l
        for t in (.42, .74): a, b = x1 + dx * t, y1 + dy * t; e.line([(a - nx * r * .7, b - ny * r * .7), (a + nx * r * .7, b + ny * r * .7)], .02, 210)
        if claws: e.poly([(x2 - nx * r * .8, y2 - ny * r * .8), (x2 + dx / l * .24, y2 + dy / l * .24), (x2 + nx * r * .8, y2 + ny * r * .8)], 200, 255, .025)

def leaf(e, x, y, turn, s, fill=110):
    old = e.m; cx, cy, k, a = old; e.at(cx + (x * math.cos(a) - y * math.sin(a)) * k, cy + (x * math.sin(a) + y * math.cos(a)) * k, k * s, math.degrees(a) + turn)
    side = [(.36 * math.sin(math.pi * t ** .8), -t) for t in np.linspace(0, 1, 24)]; e.poly(side + [(-u, v) for u, v in reversed(side)], fill, 255, .05); e.line([(0, .12), (0, -.85)], .045)
    for t in (.3, .5, .68): [e.line([(0, -t), (q * .3 * math.sin(math.pi * (t + .12) ** .8), -t - .16)], .03) for q in (-1, 1)]
    e.m = old

def flame(e, x, y, s, lean=0, fill=95):
    pts = curve([(-.34, .32), (-.42, -.02), (-.2, -.34), (-.2 + lean, -.66), (.02 + lean, -1), (.12 + lean * .6, -.6), (.34, -.3), (.4, .04), (.32, .32), (0, .46), (-.34, .32)]); e.poly([(x + a * s, y + b * s) for a, b in pts], fill, 255, .035)

def drop(e, x, y, s, tone=200): e.poly([(x + a * s, y + b * s) for a, b in curve([(0, -1), (.3, -.2), (.42, .3), (0, .7), (-.42, .3), (-.3, -.2), (0, -1)])], tone, 255, .02)

def cloud(e, x, y, s, w=.035):
    e.spiral(x - .3 * s, y, .22 * s, math.pi / 2, 1.4, 1, w); e.spiral(x + .32 * s, y + .02 * s, .2 * s, math.pi / 2, 1.4, -1, w); e.spiral(x, y - .1 * s, .27 * s, math.pi / 2, 1.5, 1, w); e.brush([(x - .8 * s, y + .22 * s), (x - .3 * s, y + .25 * s), (x + .3 * s, y + .25 * s), (x + .85 * s, y + .2 * s)], 0, 0, w * .7)

# --- The emblems ---

def qi_palm(e): hand(e); e.spiral(0, .33, .2, 0, 2, 1, .035)
def blood_palm(e):
    e.at(0, -.06, .94); hand(e, True); e.dot(0, .32, .17); e.dot(.07, .27, .14, 95); e.at()
    for x, y, s in ((-.3, .72, .14), (.3, .8, .17), (0, .88, .1)): drop(e, x, y, s, 255)
def flash_step(e):
    for i, (y, x0, x1) in enumerate(((-.46, -.55, .3), (.02, -.9, .46), (.5, -.62, .2))):
        e.brush([(x0, y + .12), (x0 * .3, y + .02), (x1 - .1, y + .08), (x1 + .16, y + .02)], 0, .045, .075); e.spiral(x1 + .16, y - .17, .2, math.pi / 2, 1.5, -1, .06)
        e.brush([(x0 + .2, y + .26), (x0 * .1, y + .17), (x1 - .1, y + .22)], 0, 0, .025, 170)
def sword_wave(e):
    e.d.ellipse([*e.p(-.95, -.95), *e.p(.95, .95)], fill=255); e.d.ellipse([*e.p(-.98, -.72), *e.p(.86, 1.06)], fill=0)
    for r, t in ((.8, 200), (.66, 130), (.52, 90)): e.arc(-.04, .1, r, 205, 345, .025, t)
    sword(e, -.08, .22, 38, .74)
def iron_body(e):
    edge = curve([(0, -.95), (.4, -.78), (.76, -.72), (.76, .05), (.5, .58), (0, .95), (-.5, .58), (-.76, .05), (-.76, -.72), (-.4, -.78), (0, -.95)]); e.poly(edge, 70, 255, .06)
    inside = Image.new("L", (N, N)); ImageDraw.Draw(inside).polygon([e.p(x * .86, y * .86) for x, y in edge], fill=255); f = E(e.base); s = .24                  # the plates of a tortoise shell
    for j in range(-4, 5):
        for i in range(-4, 5): x, y = (i + j % 2 / 2) * s * 1.732, j * s * 1.5; f.poly([(x + math.cos(a) * s * .93, y + math.sin(a) * s * .93) for a in around(6)], 120, 235, .025); f.ring(x, y, s * .45, .02, 190)
    e.img.paste(f.img, (0, 0), inside); e.d = ImageDraw.Draw(e.img); e.line([(x * .86, y * .86) for x, y in edge], .025)
def dragon_uppercut(e):
    way = curve([(-.62, .95), (-.1, .86), (.42, .62), (.36, .3), (-.2, .16), (-.52, -.08), (-.42, -.4), (-.08, -.54)], 40); n = len(way) - 1; wide = lambda t: .012 + .13 * min(1, t * 1.7) ** .8 * (1 - .22 * max(0, t - .75) * 4)
    nor = []
    for i in range(n + 1): (a, b), (c, d) = way[max(0, i - 1)], way[min(n, i + 1)]; l = math.hypot(c - a, d - b); nor.append((-(d - b) / l, (c - a) / l))
    for i in range(10, n - 6, 9): (x, y), (u, v), w = way[i], nor[i], wide(i / n); (x2, y2) = way[max(0, i - 7)]; e.poly([(x - u * w, y - v * w), (x2 - u * (w + .11), y2 - v * (w + .11)), (x2 - u * w * .9, y2 - v * w * .9)], 170, 255, .016)
    for i, side in ((88, 1), (190, -1)):                                                                                                      # legs with claws
        (x, y), (u, v) = way[i], nor[i]; a = (x + u * side * .3, y + v * side * .22 + .1); e.brush([(x, y), a], .07, .045, .06)
        for k in (-.5, .1, .7): g = math.atan2(v * side, u * side) + k; e.brush([a, (a[0] + math.cos(g) * .1, a[1] + math.sin(g) * .1), (a[0] + math.cos(g + .35) * .19, a[1] + math.sin(g + .35) * .19)], .026, .003, .02)
    for grow, tone in ((.028, 255), (0, 80)):
        for i, (x, y) in enumerate(way): e.dot(x, y, wide(i / n) + grow, tone)
    for i in range(14, n - 4, 7):                                                                                                              # scales and belly
        (x, y), (u, v), w = way[i], nor[i], wide(i / n); g = math.atan2(-u, v)
        for k in (-.55, 0): e.arc(x + u * w * k, y + v * w * k, w * .34, math.degrees(g) - 80, math.degrees(g) + 80, .012, 225)
        e.line([(x + u * w * .45, y + v * w * .45), (x + u * w * .98, y + v * w * .98)], .014, 235)
    e.at(.08, -.56, .5, -14)
    for y0, x1, y1 in ((-.1, -.95, -.2), (.08, -1.0, .1), (.24, -.86, .42), (.36, -.6, .66)): e.brush([(-.2, y0), ((x1 - .2) / 2, y0 + (y1 - y0) * .2), (x1, y1)], .1, .004, .07, 215)
    for x, y in ((-.72, -.78), (-.42, -.92)): e.brush([(-.02, -.28), (x * .5, -.42), (x, y)], .06, .008, .04)
    e.brush([(-.42, -.52), (-.62, -.46), (-.8, -.56)], .03, .004, .025)
    e.poly(curve([(-.34, .02), (-.18, -.28), (.1, -.36), (.3, -.24), (.58, -.26), (.8, -.32), (.98, -.14), (.92, .02), (.62, .04), (.36, .12), (.1, .2), (-.2, .24), (-.34, .02)]), 110, 255, .05)
    e.poly(curve([(.02, .24), (.34, .3), (.62, .24), (.86, .26), (.72, .42), (.36, .5), (0, .46), (-.2, .32), (.02, .24)]), 110, 255, .045)
    for x, y, d in ((.86, .03, .13), (.66, .05, .1), (.5, .08, .08), (.76, .27, -.11), (.58, .26, -.08)): e.poly([(x - .04, y), (x + .01, y + d), (x + .04, y)], 255, 255, .01)
    e.dot(.24, -.1, .085); e.dot(.26, -.09, .038, 0); e.brush([(.04, -.24), (.22, -.27), (.4, -.14)], .03, .01, .03); e.dot(.84, -.16, .03, 0)
    e.brush([(.86, -.12), (1.16, -.3), (1.2, -.62), (1.02, -.78)], .03, .004, .024); e.brush([(.8, .0), (1.12, .1), (1.3, -.06)], .026, .004, .02); e.at()
    e.ring(.74, .02, .1, .03); e.dot(.74, .02, .05); [e.brush([(.74 + math.cos(a) * .14, .02 + math.sin(a) * .14), (.74 + math.cos(a + .5) * .22, .02 + math.sin(a + .5) * .22)], .022, .003, .015) for a in around(6)]
def needle_rain(e):
    for k in range(7):
        a = math.radians(-45 + 15 * k); l = 1.5 + .12 * math.cos(k * 2.1); at = lambda t, o=0: (math.sin(a) * t + math.cos(a) * o, -.88 + math.cos(a) * t - math.sin(a) * o); e.poly([at(.34), at(.42, .042), at(l * .8, .034), at(l), at(l * .8, -.034), at(.42, -.042)], 150, 255, .018); e.ring(*at(.27), .055, .025); e.line([at(l * .45), at(l * .86)], .014)
    for r in (.2, .3): e.arc(0, -.88, r, 15, 165, .02, 160)
def petal_blades(e):
    for a in around(5):
        e.at(0, 0, 1, math.degrees(a) + 90); s = [(0, -.14), (.24, -.34), (.31, -.62), (.15, -.92), (0, -.8)]; e.poly(curve(s) + [(-x, y) for x, y in reversed(curve(s))], 100, 255, .035); [e.brush([(q * .02, -.2), (q * .1, -.45), (q * .15, -.7)], .012, .003, .012, 220) for q in (-1, 0, 1)]
        e.at(0, 0, 1, math.degrees(a) + 126); e.brush([(-.2, -.86), (.02, -.74), (.16, -.52)], .004, .004, .035); e.line([(0, -.1), (0, -.34)], .02); e.dot(0, -.37, .045)
    e.at(); e.dot(0, 0, .13); e.dot(0, 0, .07, 90)
def lions_roar(e):
    for r, n, s in ((.72, 14, .2), (.52, 11, .18)):
        for k, a in enumerate(around(n)): x, y = math.cos(a) * r, math.sin(a) * r - .02; e.dot(x, y, s + .02); e.dot(x, y, s - .012, 60); e.spiral(x, y, s * .74, a, 1.5, 1 if math.cos(a) > 0 else -1, .03, 235)
    e.poly(curve([(-.42, -.32), (0, -.5), (.42, -.32), (.5, .1), (.4, .5), (0, .72), (-.4, .5), (-.5, .1), (-.42, -.32)]), 95, 255, .035)
    for q in (-1, 1):
        e.brush([(q * .06, -.14), (q * .24, -.32), (q * .44, -.24)], .04, .012, .05); e.poly([(q * .08, -.04), (q * .2, -.14), (q * .36, -.06), (q * .22, .02)], 255, 255, .012); e.dot(q * .21, -.055, .042, 0); e.brush([(q * .1, .16), (q * .3, .12), (q * .44, .26)], .02, .006, .024); e.spiral(q * .36, .32, .09, 0, 1.2, q, .022, 220)
    e.poly(curve([(-.16, .08), (0, .02), (.16, .08), (.09, .19), (0, .22), (-.09, .19), (-.16, .08)]), 255, 255, .01); e.poly(curve([(-.27, .28), (0, .24), (.27, .28), (.22, .52), (0, .62), (-.22, .52), (-.27, .28)]), 8, 255, .035)
    for q in (-1, 1): e.poly([(q * .22, .29), (q * .16, .46), (q * .1, .28)], 255, 255, .01); e.poly([(q * .17, .55), (q * .13, .42), (q * .07, .58)], 255, 255, .01)
    e.line([(0, -.42), (0, -.2)], .03); e.line([(-.07, -.35), (.07, -.35)], .025); e.line([(-.07, -.27), (.07, -.27)], .025)
def sword_rain(e):
    for x, y, s in ((-.7, .06, .42), (.7, .02, .42), (-.36, .24, .54), (.36, .2, .54), (0, .32, .68)): sword(e, x, y, 180, s)
    cloud(e, 0, -.68, 1)
def star_fall(e):
    for o, w, t in ((-.2, .05, 190), (0, .1, 255), (.2, .05, 190), (-.36, .025, 140), (.36, .025, 140)): e.brush([(-.2 + o * .8, .24 + o * .8), (.3 + o * .75, -.28 + o * .55), (.92 + o * .3, -.94 + o * .2 + abs(o) * .5)], w, .003, w * .8, t)
    e.dot(-.26, .28, .4, 255); e.dot(-.26, .28, .36, 70); pts = []
    for k, a in enumerate(around(16)): r = (.35, .13, .24, .13)[k % 4]; pts.append((-.26 + math.cos(a) * r, .28 + math.sin(a) * r))
    e.poly(pts, 255, 255, .01)
    for x, y, r in ((-.8, -.5, .09), (-.4, -.78, .06), (.66, .3, .07), (.5, .74, .05)): e.line([(x - r, y), (x + r, y)], .018); e.line([(x, y - r), (x, y + r)], .018)
    e.brush([(-.95, .8), (-.3, .9), (.4, .82)], 0, 0, .03)
def domain(e):
    for k, a in enumerate(around(12)): e.at(0, 0, 1, math.degrees(a) + 90); flame(e, 0, -.66, .3 if k % 2 else .38, .08, 90)
    e.at(); e.dot(0, 0, .6); e.dot(0, 0, .565, 40); r = .5; e.dot(0, 0, r); e.d.pieslice([*e.p(-r, -r), *e.p(r, r)], -90, 90, fill=40); e.dot(0, -r / 2, r / 2); e.dot(0, r / 2, r / 2, 40); e.dot(0, -r / 2, .085, 40); e.dot(0, r / 2, .085); e.ring(0, 0, r, .025)
def mountain_crush(e):
    for pts in ([(-.98, .5), (-.6, -.22), (-.42, -.02), (-.1, .5)], [(.98, .5), (.62, -.32), (.42, -.06), (.1, .5)], [(-.56, .5), (-.24, -.4), (-.06, -.92), (.1, -.74), (.3, -.32), (.56, .5)]): e.poly(pts, 85, 255, .04)
    for x, y, u, v in ((-.12, -.6, -.3, -.1), (.12, -.52, .34, .2), (-.2, -.2, -.36, .24), (-.66, .02, -.78, .3), (.66, -.06, .8, .3), (.2, 0, .3, .36)): e.brush([(x, y), ((x + u) / 2 + .03, (y + v) / 2), (u, v)], .02, .003, .018, 200)
    e.line([(.02, -.8), (-.06, -.46), (.08, -.24), (-.05, .02), (.07, .22), (0, .5)], .05)
    for x, y, u, v in ((0, .54, 0, .98), (-.24, .56, -.42, .94), (.24, .56, .42, .94), (-.5, .58, -.86, .84), (.5, .58, .86, .84)): e.brush([(x, y), ((x + u) / 2 + .05, (y + v) / 2), (u, v)], .045, .004, .03)
def spring_rain(e):
    e.brush([(0, .72), (.03, .3), (-.02, -.1)], .05, .03, .04); leaf(e, 0, .1, -52, .68); leaf(e, 0, .02, 48, .74); leaf(e, -.02, -.06, -4, .46)
    for r, t in ((.36, 255), (.62, 200), (.88, 140)): e.line([(math.cos(a) * r, .76 + math.sin(a) * r * .24) for a in np.linspace(0, TAU, 60)], .025, t)
    for x, y, s in ((-.72, -.7, .13), (.7, -.76, .13), (-.38, -.86, .1), (.36, -.9, .1), (.88, -.3, .1), (-.9, -.26, .1)): drop(e, x, y, s, 190)
def sword_array(e):
    for k, a in enumerate(around(8)): sword(e, math.cos(a) * .56, math.sin(a) * .56, math.degrees(a) + 90, .4 if k % 2 else .46)
    e.ring(0, 0, .2, .03); e.ring(0, 0, .13, .018, 180); e.dot(0, 0, .07); [e.arc(0, 0, .95, math.degrees(a) + 9, math.degrees(a) + 36, .02, 190) for a in around(8)]
def shadow_step(e):
    for x, u, v, w in ((-.4, -.86, .7, .06), (.4, .8, .78, .06), (-.2, -.5, .98, .07), (.2, .44, .98, .07), (.52, .96, .34, .035), (-.52, -.96, .22, .035)): e.brush([(x, .1), ((x + u) / 2, .42), (u, v)], w, .004, w, 175)
    e.poly(curve([(0, -.95), (.3, -.76), (.46, -.4), (.5, .02), (.62, .36), (.22, .56), (0, .8), (-.22, .56), (-.62, .36), (-.5, .02), (-.46, -.4), (-.3, -.76), (0, -.95)]), 90, 255, .04); e.poly(curve([(0, -.6), (.24, -.44), (.3, -.12), (.2, .18), (0, .32), (-.2, .18), (-.3, -.12), (-.24, -.44), (0, -.6)]), 5, 255, .03)
    for q in (-1, 1): e.poly([(q * .05, -.1), (q * .23, -.24), (q * .19, -.08)], 255, 255, .012); e.brush([(q * .34, -.5), (q * .4, 0), (q * .3, .42)], .004, .004, .016, 200)
    e.poly([(-.2, .06), (0, .02), (.2, .06), (.13, .2), (0, .3), (-.13, .2)], 140, 235, .018)
def wildfire(e):
    flame(e, -.52, .34, .62, -.06); flame(e, .52, .34, .62, .06); flame(e, 0, .22, 1.12, .04); leaf(e, 0, .56, 4, .84, 150)
    for x, y in ((-.6, -.55), (.62, -.5), (-.34, -.82), (.4, -.84), (.86, -.12), (-.86, -.14)): e.poly([(x, y - .07), (x + .035, y), (x, y + .07), (x - .035, y)], 255, 255, .01)
    e.brush([(-.95, .86), (-.4, .76), (.2, .86), (.95, .78)], 0, 0, .035)
def magma_burst(e):
    for x, u, v, w in ((0, 0, -.98, .1), (-.06, -.4, -.8, .055), (.06, .42, -.78, .055), (-.1, -.74, -.42, .035), (.1, .76, -.4, .035)): e.brush([(x, -.02), (x + (u - x) * .3, v * .72), (u, v), (u * 1.22 + .001, v + .16 + abs(u) * .2)], w, .006, w * .8)
    e.poly([(-.95, .84), (-.52, .36), (-.24, -.02), (-.1, .04), (.08, -.01), (.24, -.02), (.54, .38), (.95, .84)], 70, 255, .04)
    for q in ([(0, .02), (.05, .28), (-.05, .5), (.04, .84)], [(-.12, .04), (-.24, .34), (-.4, .54), (-.42, .84)], [(.14, .02), (.26, .32), (.38, .52), (.46, .84)]): e.brush(q, .035, .05, .045)
    for x, y, r in ((-.6, -.76, .06), (.64, -.8, .05), (.88, -.1, .045), (-.9, -.08, .05)): e.poly([(x + math.cos(a) * r, y + math.sin(a) * r) for a in around(5, 20)], 200, 255, .015)
def golden_bell(e):
    body = curve([(-.3, -.6), (0, -.7), (.3, -.6), (.46, -.36), (.52, .1), (.6, .5), (.74, .72)]); e.ring(0, -.78, .13, .05); e.poly([*body, (.4, .8), (0, .7), (-.4, .8), *curve([(-.74, .72), (-.6, .5), (-.52, .1), (-.46, -.36), (-.3, -.6)])], 85, 255, .045)
    for y, w in ((-.42, .43), (-.34, .46), (.16, .535), (.24, .55), (.56, .64)): e.line([(-w * math.cos(t), y + .07 * math.sin(t)) for t in np.linspace(0, math.pi, 30)], .024)
    for q in (-1, 1):
        for i in range(3):
            for j in range(2): e.dot(q * (.13 + .13 * j), -.17 + .13 * i, .042)
    e.line([(0, -.28), (0, .2)], .024, 200); [e.arc(x, .47 - abs(x) * .06, .09, 180, 360, .02) for x in (-.44, -.22, 0, .22, .44)]; e.dot(0, .84, .085)
    for q in (-1, 1): e.arc(0, 0, .8, 90 - q * 90 - 26, 90 - q * 90 + 18, .028, 220); e.arc(0, 0, .95, 90 - q * 90 - 20, 90 - q * 90 + 12, .02, 150)
def mirror_blades(e):
    for k in (-2, 2, -1, 1, 0): a = math.radians(k * 24); sword(e, math.sin(a) * .6, .46 - math.cos(a) * .6, k * 24, .72 if k == 0 else .64)
    for r, y, t in ((.9, .6, 255), (.66, .72, 210), (.4, .82, 160)): e.brush([(-r, y), (-r / 2, y + .05), (0, y - .02), (r / 2, y + .05), (r, y)], 0, 0, .026, t)
def verdant_tide(e):
    e.poly(curve([(-.98, .72), (-.7, .3), (-.42, -.2), (0, -.52), (.42, -.42), (.6, -.12), (.44, .1), (.3, -.1), (.08, -.14), (-.08, .1), (0, .42), (.36, .62), (.98, .6), (.98, .8), (0, .86), (-.98, .72)]), 90, 255, .035)
    for k in (0, 1, 2): o = .13 * (k + 1); e.brush([(-.84 + o * 1.2, .74), (-.5 + o * .8, .22), (-.24 + o * .5, -.16 + o * .5), (.06 + o * .2, -.38 + o * .55)], .006, .006, .02, 220)
    for x, y, r in ((.62, -.1, .07), (.5, .12, .06), (.72, -.28, .05), (.34, .02, .045), (.62, .1, .035)): e.ring(x, y, r, .025)
    leaf(e, -.5, -.36, -34, .5); leaf(e, .06, -.6, 8, .4); leaf(e, .62, -.48, 52, .4); e.brush([(-.98, .92), (-.3, .98), (.4, .9), (.98, .96)], 0, 0, .024, 180)

# --- The emblems of 3.4 ---

def fist_(e, s=1, x=0, y=0):
    """From the front."""
    e.poly(curve([(x - .52 * s, y - .3 * s), (x, y - .44 * s), (x + .52 * s, y - .3 * s), (x + .58 * s, y + .2 * s), (x + .34 * s, y + .5 * s), (x - .36 * s, y + .5 * s), (x - .58 * s, y + .16 * s), (x - .52 * s, y - .3 * s)]), 95, 255, .04)
    for k in range(4): u = x + (-.4 + .265 * k) * s; e.ring(u, y - .24 * s, .13 * s, .03); e.line([(u + .13 * s, y - .16 * s), (u + .13 * s, y + .08 * s)], .024)
    e.brush([(x - .5 * s, y + .16 * s), (x - .1 * s, y + .08 * s), (x + .28 * s, y + .2 * s)], .1 * s, .07 * s, .1 * s); e.brush([(x - .44 * s, y + .16 * s), (x - .1 * s, y + .1 * s), (x + .24 * s, y + .2 * s)], .06 * s, .04 * s, .06 * s, 95)
def star8(e, x, y, r, tone=255):
    for a in around(4, 0): e.brush([(x, y), (x + math.cos(a) * r, y + math.sin(a) * r)], .3 * r, .002, .1 * r, tone)
def gale_kick(e):
    e.poly(curve([(-.86, -.62), (-.5, -.8), (-.1, -.36), (.36, .1), (.72, .0), (.94, .12), (.86, .34), (.4, .5), (.14, .42), (-.4, -.1), (-.86, -.62)]), 95, 255, .04); e.line([(.4, .5), (.88, .32)], .06); e.line([(-.72, -.7), (-.54, -.42)], .04); e.line([(.2, -.03), (.06, .34)], .04)
    for r, a, b in ((.98, 100, 175), (.8, 95, 165), (.62, 100, 160)): e.arc(.05, -.1, r, a, b, .035, 220)
    e.spiral(-.62, .42, .2, 0, 1.5, 1, .035); e.spiral(.6, -.5, .24, math.pi, 1.6, 1, .035); e.brush([(.02, -.6), (.3, -.78), (.8, -.8)], 0, 0, .035)
def stone_spikes(e):
    for x, w, h, l in ((-.66, .16, .6, -.18), (.66, .16, .66, .18), (-.34, .18, 1.02, -.08), (.36, .18, 1.1, .08), (0, .22, 1.66, 0)): e.poly([(x - w, .74), (x + l, .74 - h), (x + w, .74)], 85, 255, .04); e.line([(x + l, .74 - h), (x + w * .2, .4), (x + w * .1, .74)], .024, 210)
    e.brush([(-.98, .8), (-.4, .76), (.3, .82), (.98, .78)], 0, 0, .04)
    for x, y in ((-.8, -.1), (.82, -.2), (-.5, -.52), (.5, -.62)): e.poly([(x - .06, y + .02), (x, y - .06), (x + .07, y), (x + .01, y + .07)], 200, 255, .014)
def finger_ray(e):
    e.union([(-.52, .5, .24, -.2, .3, .25), (-.16, .16, .1, .3, -.2, .085), (-.02, .3, .1, .22, .3, .11), (-.12, .48, .1, .12, .5, .1), (-.5, .22, .09, -.18, -.06, .08), (-.78, .74, .2, -.6, .6, .2)], 95, .035)
    e.brush([(.38, -.27), (.66, -.5), (.98, -.76)], .02, .004, .05); star8(e, .42, -.3, .3)
    for r in (.2, .34, .48): e.arc(.36, -.26, r, -78, 4, .024, 210)
def turtle_breath(e):
    e.poly(curve([(-.72, .22), (-.5, -.3), (0, -.52), (.5, -.3), (.72, .22), (0, .36), (-.72, .22)]), 85, 255, .045); e.poly([(math.cos(a) * .22, -.12 + math.sin(a) * .2) for a in around(6)], 130, 255, .03)
    for a in around(6): e.line([(math.cos(a) * .22, -.12 + math.sin(a) * .2), (math.cos(a) * .52, -.08 + math.sin(a) * .38)], .028)
    e.union([(.72, .12, .1, .9, -.02, .11)], 95, .03); e.dot(.93, -.05, .03); [e.union([(x, .36, .1, x * 1.16, .52, .1)], 95, .03) for x in (-.5, .5)]
    for q in (-1, 1): e.spiral(q * .5, -.74, .16, math.pi / 2, 1.5, q, .03)
    e.brush([(0, -.62), (.06, -.78), (0, -.96)], .02, .004, .03); [e.arc(0, .5, r, 20, 160, .026, 210) for r in (.28, .42)]
def tiger_claws(e):
    for k, x in enumerate((-.52, -.16, .2, .56)): d = (.1, -.06, -.06, .1)[k]; e.brush([(x + .24, -.86 + d), (x + .06, -.3), (x - .2, .3), (x - .34, .9 - d)], .012, .004, .1); e.brush([(x + .2, -.7 + d), (x + .03, -.24), (x - .2, .34)], 0, 0, .045, 60)
    for x, y in ((-.86, -.5), (.86, .5), (-.8, -.78), (.76, .78)): e.brush([(x - .09, y + .09), (x + .09, y - .09)], .004, .004, .03)
def cloud_hands(e):
    e.d.ellipse([*e.p(-.6, -.6), *e.p(.6, .6)], fill=255); e.dot(0, 0, .565, 50); e.d.pieslice([*e.p(-.52, -.52), *e.p(.52, .52)], 90, 270, fill=255); e.dot(0, -.26, .26); e.dot(0, .26, .26, 50); e.dot(0, -.26, .07, 50); e.dot(0, .26, .07)
    for q in (0, 180): e.at(0, 0, 1, q); e.brush([(-.78, .3), (-.9, -.1), (-.7, -.56), (-.3, -.82)], .03, .02, .075); e.spiral(-.16, -.8, .16, math.pi, 1.3, 1, .035); [e.brush([(-.74, .3), (-.8 + .12 * k, .5), (-.72 + .14 * k, .68)], .035, .012, .03) for k in range(3)]
    e.at()
def frozen_moon(e):
    e.dot(-.08, 0, .86); e.dot(-.08, 0, .82, 90); e.dot(.24, -.1, .7); e.dot(.24, -.1, .665, 0)
    for a in around(6): c, s = math.cos(a), math.sin(a); e.line([(.24, -.1), (.24 + c * .46, -.1 + s * .46)], .04); [e.line([(.24 + c * t, -.1 + s * t), (.24 + c * t + math.cos(a + k) * .14, -.1 + s * t + math.sin(a + k) * .14)], .03) for t in (.18, .3) for k in (-.9, .9)]
    for x, y, r in ((-.62, .1, .07), (-.5, .46, .1), (-.6, -.3, .05)): e.ring(x, y, r, .02, 200)
    star8(e, .8, .7, .14); star8(e, .62, .92, .08)
def thousand_fists(e):
    for a in around(16): e.brush([(math.cos(a) * .66, math.sin(a) * .66), (math.cos(a) * .97, math.sin(a) * .97)], .004, .004, .03, 200)
    for x, y in ((-.58, -.52), (.58, -.52), (-.6, .54), (.6, .54)): fist_(e, .42, x, y)
    fist_(e, .82)
def spirit_chains(e):
    def link(x, y, turn, flat):
        e.at(x, y, 1, turn)
        if flat: e.poly([(-.05, -.15), (.05, -.15), (.05, .15), (-.05, .15)], 200, 255, .03)
        else: e.d.polygon([e.p(math.cos(a) * .1, math.sin(a) * .17) for a in np.linspace(0, TAU, 30)], fill=0); e.line([(math.cos(a) * .1, math.sin(a) * .17) for a in np.linspace(0, TAU, 40)], .05)
        e.at()
    for q in (45, -45):
        for k in range(-4, 5): r = k * .215; a = math.radians(q); link(math.sin(a) * r, -math.cos(a) * r, q, k % 2 != 0)
    e.dot(0, 0, .3); e.dot(0, 0, .26, 70); e.ring(0, 0, .19, .02); e.line([(0, -.14), (0, .14)], .035); e.line([(-.1, -.05), (.1, -.05)], .03); e.line([(-.12, .06), (.12, .06)], .03)
def whirlwind(e):
    for k in range(9): y = -.86 + .2 * k; r = .84 - .088 * k; x = .07 * math.sin(k * 1.1); e.line([(x + math.cos(a) * r, y + math.sin(a) * r * .2) for a in np.linspace(-.3 + .4 * k, 4.9 + .4 * k, 50)], .05 - .002 * k, 255 if k % 2 == 0 else 190)
    for x, y in ((-.86, .2), (.8, .3), (-.6, .66), (.56, .72)): e.poly([(x - .05, y), (x, y - .06), (x + .06, y), (x, y + .06)], 200, 255, .014)
def feathered(e, x, y, q, s, lift=0, n=6):
    """A wing that grows from (x, y) to the side q."""
    for k in range(n): t = k / (n - 1); a = math.radians(-72 + 86 * t + lift); l = s * (1 - .34 * t); e.brush([(x, y), (x + q * math.cos(a) * l * .55, y + math.sin(a) * l * .62), (x + q * math.cos(a) * l, y + math.sin(a) * l)], .04 * s, .012 * s, .1 * s); e.brush([(x + q * math.cos(a) * l * .3, y + math.sin(a) * l * .34), (x + q * math.cos(a) * l * .94, y + math.sin(a) * l * .94)], 0, 0, .05 * s, 90)
def crane_dive(e):
    for q in (-1, 1): feathered(e, q * .06, .1, q, .98)
    e.poly(curve([(0, -.12), (.15, .1), (.1, .4), (0, .56), (-.1, .4), (-.15, .1), (0, -.12)]), 120, 255, .035); e.brush([(0, .5), (.05, .62), (0, .78)], .06, .04, .05); e.poly([(-.05, .78), (0, .99), (.05, .78)], 255, 255, .012); e.dot(0, .72, .075); e.dot(0, .7, .035, 60)
    for q in (-1, 1): e.brush([(q * .04, -.1), (q * .1, -.5), (q * .06, -.9)], .02, .008, .02)
def soul_chime(e):
    e.line([(0, -.96), (0, -.72)], .035); e.ring(0, -.66, .07, .035); e.poly([*curve([(-.12, -.56), (-.34, -.42), (-.4, 0), (-.5, .3)]), (.5, .3), *curve([(.5, .3), (.4, 0), (.34, -.42), (.12, -.56)])], 95, 255, .045)
    e.line([(-.42, .14), (.42, .14)], .03); e.line([(-.35, -.3), (.35, -.3)], .03); e.spiral(0, -.08, .15, 0, 1.7, 1, .03); e.line([(0, .3), (0, .56)], .03); e.dot(0, .42, .07); e.poly([(-.12, .58), (.12, .58), (.1, .96), (-.1, .96)], 110, 255, .03); [e.line([(-.05, y), (.05, y)], .02) for y in (.68, .77, .86)]
    for q in (-1, 1): [e.arc(0, -.02, r, 90 - q * 90 - 34, 90 - q * 90 + 34, .04 - .008 * k, 255 - 45 * k) for k, r in enumerate((.62, .78, .94))]
def phoenix_flight(e):
    for x, u, v in ((0, 0, .98), (-.08, -.42, .9), (.08, .42, .9)): e.brush([(x, .2), (u * .3, .5), (u, v)], .05, .02, .05); e.dot(u, v - .05, .1); e.dot(u, v - .05, .055, 60); e.dot(u, v - .05, .025)
    for q in (-1, 1): feathered(e, q * .08, .12, q, .96, -6)
    e.poly(curve([(0, -.34), (.14, -.06), (.12, .22), (0, .4), (-.12, .22), (-.14, -.06), (0, -.34)]), 130, 255, .035); e.brush([(0, -.24), (.05, -.42), (.02, -.56)], .07, .06, .07); e.dot(.02, -.6, .11); e.poly([(.1, -.66), (.3, -.58), (.1, -.54)], 255, 255, .012); e.dot(.05, -.62, .026, 0)
    for k in (-1, 0, 1): e.brush([(-.02, -.68), (-.06 + k * .08, -.84), (-.04 + k * .17, -.96)], .02, .012, .025)
def black_tortoise(e):
    pts = curve([(-.6, .0), (-.9, .3), (-.6, .74), (0, .84), (.62, .7), (.9, .26), (.72, -.24), (.34, -.62), (-.06, -.64), (-.16, -.86), (.12, -.94)]); [e.dot(x, y, .035 + .05 * min(1, i / 60)) for i, (x, y) in enumerate(pts)]; [e.dot(x, y, .012, 60) for x, y in pts[20::9]]
    e.dot(.18, -.93, .1); e.dot(.2, -.95, .03, 0); e.brush([(.26, -.92), (.4, -.88), (.48, -.94)], .012, .003, .012)
    e.poly(curve([(-.56, .24), (-.42, -.2), (0, -.4), (.42, -.2), (.56, .24), (.3, .46), (-.3, .46), (-.56, .24)]), 80, 255, .045); e.poly([(math.cos(a) * .2, .04 + math.sin(a) * .2) for a in around(6)], 130, 255, .03); [e.line([(math.cos(a) * .2, .04 + math.sin(a) * .2), (math.cos(a) * .42, .05 + math.sin(a) * .38)], .028) for a in around(6)]
def thunder_drum(e):
    e.ring(0, 0, .74, .06); e.dot(0, 0, .69, 60); e.ring(0, 0, .56, .03); [e.dot(math.cos(a) * .645, math.sin(a) * .645, .036) for a in around(16)]
    e.poly([(.14, -.46), (-.26, .06), (-.02, .06), (-.14, .46), (.28, -.1), (.04, -.1)], 255, 255, .02)
    for a in around(8, -67.5): e.line([(math.cos(a) * .82, math.sin(a) * .82), (math.cos(a + .06) * .88, math.sin(a + .06) * .88), (math.cos(a - .05) * .92, math.sin(a - .05) * .92), (math.cos(a) * .99, math.sin(a) * .99)], .03)
def heaven_palm(e):
    e.at(0, .16, .72, 180); hand(e); e.at(0, .16, .72, 180); e.spiral(0, .33, .2, 0, 2, 1, .045); e.at(); cloud(e, 0, -.72, 1, .04)
    for x in (-.8, .8): [e.brush([(x * k, -.3), (x * k, .5)], 0, 0, .022, 200) for k in (1, .86)]
    e.brush([(-.9, .9), (0, .97), (.9, .9)], 0, 0, .035)
def void_swallow(e):
    for k in range(5): a = k * TAU / 5; e.brush([(math.cos(a + t * 2.2) * (.98 - .62 * t), math.sin(a + t * 2.2) * (.98 - .62 * t)) for t in np.linspace(0, 1, 7)], .004, .05, .055); e.brush([(math.cos(a + .5 + t * 2) * (.86 - .46 * t), math.sin(a + .5 + t * 2) * (.86 - .46 * t)) for t in np.linspace(0, 1, 7)], .004, .02, .02, 170)
    e.dot(0, 0, .37); e.dot(0, 0, .325, 0); e.dot(-.1, -.1, .035, 200)
    for x, y, r in ((.62, -.62, .1), (-.7, .56, .08)): star8(e, x, y, r)
def white_tiger(e):
    for q in (-1, 1): e.poly(curve([(q * .3, -.58), (q * .56, -.84), (q * .72, -.6), (q * .62, -.3)]), 95, 255, .04)
    e.poly(curve([(0, -.66), (.5, -.5), (.7, -.1), (.62, .3), (.36, .66), (0, .8), (-.36, .66), (-.62, .3), (-.7, -.1), (-.5, -.5), (0, -.66)]), 85, 255, .045)
    for y, w in ((-.52, .13), (-.4, .18), (-.27, .13)): e.line([(-w, y), (w, y)], .045)
    e.line([(0, -.54), (0, -.25)], .045)
    for q in (-1, 1): e.poly([(q * .12, .02), (q * .28, -.12), (q * .48, -.12), (q * .32, .06)], 255, 255, .014); e.dot(q * .3, -.045, .045, 0); [e.brush([(q * .68, y), (q * .52, y + .05), (q * .4, y + .1 - k * .03)], .035, .004, .03) for k, y in enumerate((-.06, .14, .32))]; e.brush([(0, .4), (q * .14, .48), (q * .3, .4)], .02, .01, .02); e.poly([(q * .1, .5), (q * .15, .72), (q * .2, .48)], 255, 255, .01); [e.brush([(q * .24, .28 + .06 * k), (q * .9, .22 + .16 * k)], .01, .003, .008, 200) for k in range(2)]; e.brush([(q * .3, -.5), (q * .36, -.36)], .03, .004, .025)
    e.poly([(-.1, .22), (.1, .22), (0, .36)], 255, 255, .02); e.line([(0, .36), (0, .42)], .025)
def azure_dragon(e):
    way = [(math.cos(t) * (.68 - .02 * t), math.sin(t) * (.68 - .02 * t)) for t in np.linspace(-.9, 4.7, 150)]; wide = lambda t: .02 + .1 * min(1, t * 2)
    for i in range(12, 140, 8): a = -.9 + 5.6 * i / 149; r = .68 + wide(i / 149); e.poly([(math.cos(a) * r, math.sin(a) * r), (math.cos(a - .1) * (r + .12), math.sin(a - .1) * (r + .12)), (math.cos(a - .14) * r, math.sin(a - .14) * r)], 170, 255, .014)
    for grow, tone in ((.028, 255), (0, 85)): [e.dot(x, y, wide(i / 149) + grow, tone) for i, (x, y) in enumerate(way)]
    for i in range(16, 146, 9): a = -.9 + 5.6 * i / 149; e.arc(*way[i], .06, math.degrees(a) + 10, math.degrees(a) + 170, .014, 230)
    x, y = way[-1]; e.poly(curve([(x - .06, y - .14), (x + .22, y - .2), (x + .5, y - .04), (x + .5, y + .06), (x + .2, y + .12), (x - .06, y + .13), (x - .06, y - .14)]), 110, 255, .035); e.dot(x + .17, y - .06, .04); e.brush([(x + .04, y - .14), (x - .06, y - .24), (x - .22, y - .25)], .03, .006, .03); e.brush([(x + .48, y), (x + .62, y + .14), (x + .56, y + .32)], .014, .003, .014)
    e.ring(0, .02, .2, .03); e.dot(0, .02, .12); [e.brush([(math.cos(a) * .26, .02 + math.sin(a) * .26), (math.cos(a + .4) * .38, .02 + math.sin(a + .4) * .38)], .024, .003, .016) for a in around(6)]
def mountain_seal(e):
    e.poly([(-.7, .16), (.7, .16), (.7, .84), (-.7, .84)], 75, 255, .05); e.line([(-.7, .3), (.7, .3)], .03); e.poly([(-.5, .0), (.5, .0), (.6, .16), (-.6, .16)], 120, 255, .035)
    e.line([(-.42, .72), (-.42, .42), (.42, .42), (.42, .72)], .045); e.line([(0, .36), (0, .72)], .045); e.line([(-.21, .52), (-.21, .72), (.21, .72), (.21, .52)], .035)
    e.poly([(-.42, 0), (-.2, -.46), (-.1, -.36), (.06, -.9), (.2, -.5), (.28, -.56), (.46, 0)], 95, 255, .04); e.brush([(.06, -.84), (0, -.5), (.08, -.2), (.02, 0)], .02, .005, .02); [e.brush([(q * .84, -.5), (q * .84, .1)], 0, 0, .03, 200) for q in (-1, 1)]; [e.brush([(q * .72, -.7), (q * .72, -.2)], 0, 0, .024, 160) for q in (-1, 1)]
def still_world(e):
    for y in (-.8, .8): e.poly([(-.56, y - .07), (.56, y - .07), (.56, y + .07), (-.56, y + .07)], 160, 255, .03)
    glass = curve([(-.42, -.72), (-.4, -.4), (-.06, -.04), (-.06, .04), (-.4, .4), (-.42, .72)]); e.poly([*glass, *[(-x, -y) for x, y in glass]], 45, 255, .04); e.poly([(-.3, -.36), (.3, -.36), (.03, -.06), (-.03, -.06)], 220, 255, .015); e.poly(curve([(-.36, .7), (-.2, .46), (0, .36), (.2, .46), (.36, .7)]), 220, 255, .015); e.line([(0, -.06), (0, .36)], .02)
    for a in around(12): c, s = math.cos(a), math.sin(a); (abs(c) > .4) and e.line([(c * .82, s * .82), (c * .95, s * .95)], .05 if abs(s) < .1 else .03)
def heaven_severing(e):
    sword(e, .0, .0, 180, .92); cloud(e, -.62, -.42, .5, .06); cloud(e, .62, -.42, .5, .06)
    for q in (-1, 1): e.brush([(q * .1, .9), (q * .3, .3), (q * .86, .02)], 0, 0, .05); e.brush([(q * .3, .94), (q * .46, .52), (q * .92, .3)], 0, 0, .03, 190)
def nine_suns(e):
    def sun(x, y, r, n): e.dot(x, y, r); e.dot(x, y, r * .72, 90); e.dot(x, y, r * .3); [e.poly([(x + math.cos(a - .22) * r * 1.16, y + math.sin(a - .22) * r * 1.16), (x + math.cos(a) * r * 1.62, y + math.sin(a) * r * 1.62), (x + math.cos(a + .22) * r * 1.16, y + math.sin(a + .22) * r * 1.16)], 255, 255, .008) for a in around(n)]
    for a in around(8): sun(math.cos(a) * .72, math.sin(a) * .72, .13, 8)
    sun(0, 0, .28, 12)
def world_turning(e):
    e.poly(curve([(-.8, -.1), (-.5, -.5), (-.2, -.6), (.06, -.94), (.3, -.56), (.56, -.44), (.8, -.1)]) + [(-.8, -.1)], 85, 255, .045); e.line([(-.86, -.08), (.86, -.08)], .06)
    e.poly([(-.36, -.04), (-.1, -.04), (-.13, .12), (-.33, .12)], 130, 255, .025); e.poly([(-.48, .12), (.02, .12), (-.06, .24), (-.4, .24)], 200, 255, .025); e.poly([(-.36, .24), (-.1, .24), (-.23, .46)], 200, 255, .025); e.line([(.36, -.04), (.36, .16)], .05); e.dot(.36, .24, .15); e.dot(.36, .24, .11, 100)
    for q in (0, 180): e.at(0, .02, 1, q); e.arc(0, 0, .95, 12, 62, .045); a = math.radians(62); x, y = math.cos(a) * .95, math.sin(a) * .95; e.poly([(x + .1, y + .08), (x - .16, y + .1), (x + .0, y - .12)], 255, 255, .012)
    e.at(); [e.brush([(x, .56), (x, .92)], 0, 0, .03, 200) for x in (-.24, 0, .24)]
def steam_burst(e):
    e.poly(curve([(-.6, .34), (-.5, .7), (0, .84), (.5, .7), (.6, .34)]) + [(-.6, .34)], 85, 255, .045); e.poly([(-.7, .24), (.7, .24), (.7, .36), (-.7, .36)], 160, 255, .03); [e.line([(q * .4, .76), (q * .46, .96)], .06) for q in (-1, 1)]
    for x, s in ((-.36, 1), (0, -1), (.36, 1)): e.brush([(x, .12), (x + .16 * s, -.12), (x - .12 * s, -.42), (x + .06 * s, -.72)], .03, .01, .07); e.spiral(x + .16 * s, -.8, .13, math.pi if s > 0 else 0, 1.3, -s, .035)
    for x, y in ((-.78, -.1), (.78, -.16), (-.74, -.56), (.76, -.6)): e.ring(x, y, .07, .025)
def molten_blade(e):
    edge = curve([(-.36, .5), (-.2, .0), (.1, -.5), (.62, -.92)]); back = curve([(.62, -.92), (.6, -.4), (.3, .2), (.0, .62)]); e.poly([*edge, *back], 100, 255, .045); e.brush([(.5, -.7), (.3, -.24), (-.04, .3)], .01, .02, .035)
    e.poly([(-.5, .4), (.12, .78), (.06, .88), (-.56, .5)], 255, 255, .02); e.line([(-.24, .7), (-.42, .98)], .1)
    for x, y, s in ((.72, .06, .3), (.5, .44, .22), (-.36, -.32, .28), (-.04, -.72, .22)): flame(e, x, y, s, .1, 120)
def thorn_garden(e):
    for q in (-1, 1):
        way = curve([(q * .1, .94), (q * .7, .56), (q * .66, -.1), (q * .16, -.34), (-q * .3, -.66), (-q * .12, -.94)]); n = len(way)
        e.brush([(q * .1, .94), (q * .7, .56), (q * .66, -.1), (q * .16, -.34), (-q * .3, -.66), (-q * .12, -.94)], .06, .012, .055)
        for i in range(8, n - 6, 12): (x, y), (u, v) = way[i], way[i + 1]; l = math.hypot(u - x, v - y) or 1; k = 1 if i // 12 % 2 else -1; nx, ny = -(v - y) / l * k, (u - x) / l * k; e.poly([(x - (u - x) / l * .05, y - (v - y) / l * .05), (x + nx * .19, y + ny * .19), (x + (u - x) / l * .05, y + (v - y) / l * .05)], 255, 255, .01)
    e.dot(0, .2, .2); e.dot(0, .2, .16, 90); [e.brush([(math.cos(a) * .1, .2 + math.sin(a) * .1), (math.cos(a) * .3, .2 + math.sin(a) * .3)], .05, .02, .055) for a in around(5)]; e.dot(0, .2, .07, 60)
def ancient_roots(e):
    e.brush([(0, .1), (.03, -.3), (0, -.6)], .16, .07, .12)
    for u, v in ((-.9, .8), (-.5, .94), (-.12, .98), (.3, .96), (.66, .9), (.94, .7)): e.brush([(0, 0), (u * .3, .36), (u * .75, v * .66), (u, v)], .1, .008, .07)
    for x, y in ((-.05, -.3), (.05, -.1)): e.brush([(x, y - .2), (x + .02, y + .3)], 0, 0, .014, 60)
    for t, s in ((-78, .5), (-40, .56), (0, .52), (40, .56), (78, .5)): leaf(e, 0, -.42, t, s * .98)
def swallowing_mire(e):
    e.at(0, -.2, .62); hand(e); e.at()
    e.d.polygon([e.p(math.cos(a) * .94, .56 + math.sin(a) * .3) for a in np.linspace(0, TAU, 60)], fill=60)
    for r, t in ((.94, 255), (.7, 220), (.44, 190)): e.line([(math.cos(a) * r, .56 + math.sin(a) * r * .32) for a in np.linspace(0, TAU, 70)], .035, t)
    for x, y, r in ((-.6, .3, .08), (.64, .26, .1), (.5, .02, .05), (-.7, .08, .045)): e.ring(x, y, r, .025)
    for x in (-.14, .06, .2): e.brush([(x, .08), (x, .3)], .02, .035, .02)

# --- What each technique is made of: background, colour of the light, figures in the band of its seal, corners of the star in it ---
LOOKS = {
    "qi_palm": ((22, 66, 88), (134, 236, 250), "trigram", 4), "flash_step": ((30, 58, 78), (190, 238, 250), "cloud", 3), "sword_wave": ((40, 44, 92), (184, 206, 255), "sword", 4), "iron_body": ((66, 62, 58), (240, 222, 176), "stone", 6),
    "dragon_uppercut": ((112, 30, 24), (255, 214, 104), "scale", 5), "needle_rain": ((26, 66, 62), (186, 246, 226), "needle", 7), "petal_blades": ((98, 34, 70), (255, 188, 216), "petal", 5), "lions_roar": ((108, 58, 16), (255, 216, 116), "scale", 4),
    "sword_rain": ((28, 50, 112), (176, 214, 255), "sword", 6), "shadow_step": ((38, 26, 62), (202, 168, 255), "cloud", 3), "blood_palm": ((74, 8, 18), (255, 112, 112), "drop", 5), "mountain_crush": ((82, 60, 40), (244, 206, 140), "stone", 4),
    "spring_rain": ((22, 78, 58), (178, 246, 172), "leaf", 6), "sword_array": ((84, 58, 16), (255, 226, 146), "sword", 8), "star_fall": ((66, 20, 38), (255, 196, 110), "flame", 7), "domain": ((44, 26, 88), (220, 190, 255), "trigram", 8),
    "wildfire": ((90, 32, 14), (255, 176, 84), "flame", 5), "magma_burst": ((68, 26, 22), (255, 148, 78), "stone", 3), "golden_bell": ((92, 68, 16), (255, 226, 126), "petal", 4), "mirror_blades": ((22, 58, 92), (170, 230, 255), "wave", 5), "verdant_tide": ((14, 72, 66), (160, 246, 206), "wave", 6),
    "gale_kick": ((26, 62, 84), (200, 238, 255), "cloud", 3), "stone_spikes": ((74, 58, 42), (238, 208, 156), "stone", 5), "finger_ray": ((20, 56, 96), (160, 224, 255), "needle", 4), "turtle_breath": ((18, 72, 66), (160, 240, 214), "wave", 6),
    "tiger_claws": ((96, 50, 12), (255, 204, 112), "scale", 3), "cloud_hands": ((44, 62, 92), (220, 234, 255), "cloud", 4), "frozen_moon": ((20, 52, 92), (184, 230, 255), "wave", 6), "thousand_fists": ((94, 34, 22), (255, 196, 150), "stone", 8),
    "spirit_chains": ((46, 40, 86), (206, 200, 255), "scale", 4), "whirlwind": ((34, 74, 76), (206, 242, 236), "cloud", 5), "crane_dive": ((52, 58, 78), (240, 244, 255), "petal", 3), "soul_chime": ((60, 34, 88), (222, 192, 255), "petal", 5),
    "phoenix_flight": ((116, 24, 14), (255, 186, 90), "flame", 5), "black_tortoise": ((16, 34, 52), (142, 204, 236), "scale", 6), "thunder_drum": ((64, 54, 12), (252, 240, 130), "trigram", 8), "heaven_palm": ((92, 64, 14), (255, 228, 140), "petal", 8),
    "void_swallow": ((26, 12, 52), (192, 156, 255), "drop", 5), "white_tiger": ((52, 56, 66), (246, 248, 255), "sword", 4), "azure_dragon": ((12, 42, 102), (142, 200, 255), "scale", 7), "mountain_seal": ((20, 70, 48), (174, 240, 200), "stone", 4),
    "still_world": ((36, 58, 86), (212, 240, 255), "trigram", 6), "heaven_severing": ((56, 20, 44), (255, 214, 228), "sword", 3), "nine_suns": ((122, 46, 8), (255, 216, 112), "flame", 9), "world_turning": ((38, 64, 26), (218, 244, 176), "trigram", 4),
    "steam_burst": ((48, 66, 76), (232, 244, 248), "cloud", 5), "molten_blade": ((100, 26, 10), (255, 156, 84), "flame", 4), "thorn_garden": ((28, 60, 30), (210, 234, 180), "needle", 5), "ancient_roots": ((56, 44, 20), (204, 230, 144), "leaf", 7),
    "swallowing_mire": ((58, 42, 26), (220, 190, 140), "drop", 4)}
# The same order as in Technique.java
ORDER = ["qi_palm", "flash_step", "sword_wave", "iron_body", "dragon_uppercut", "needle_rain", "petal_blades", "lions_roar", "sword_rain", "shadow_step", "blood_palm", "mountain_crush", "spring_rain", "sword_array", "star_fall", "domain", "wildfire", "magma_burst", "golden_bell", "mirror_blades", "verdant_tide",
         "gale_kick", "stone_spikes", "finger_ray", "turtle_breath", "tiger_claws", "cloud_hands", "frozen_moon", "thousand_fists", "spirit_chains", "whirlwind", "crane_dive", "soul_chime", "phoenix_flight", "black_tortoise", "thunder_drum", "heaven_palm", "void_swallow", "white_tiger", "azure_dragon", "mountain_seal", "still_world", "heaven_severing", "nine_suns", "world_turning", "steam_burst", "molten_blade", "thorn_garden", "ancient_roots", "swallowing_mire"]
MANUALS = {"breathing_basics": (96, 92, 84), "flowing_river": (36, 84, 128), "blazing_sun": (150, 52, 26), "crimson_battle": (112, 18, 30), "stone_body": (98, 78, 54), "heaven_swallowing": (44, 26, 78),
           "nine_phoenix": (176, 44, 34), "cloud_sword": (62, 120, 156), "formless_shadow": (40, 34, 58), "crimson_moon": (124, 14, 34), "mountain_heart": (86, 84, 88), "hundred_herbs": (38, 104, 66), "nine_heavens": (34, 52, 116)}   # the same order as in Manual.java

_done = {}
def emblem(name):
    if name not in _done: e = E(.91); globals()[name](e); _done[name] = e.img
    return _done[name]

def motif(e, kind, k):
    """One figure of the band, standing upright around (0, 0), about one unit high."""
    if kind == "trigram":
        from particles import TRIGRAMS
        for j, whole in enumerate(TRIGRAMS[k % 8]): [e.line([(u, .5 - .5 * j), (v, .5 - .5 * j)], .2) for u, v in (((-.8, .8),) if whole else ((-.8, -.22), (.22, .8)))]
    elif kind == "sword": sword(e, 0, 0, 0, 1.15)
    elif kind == "needle": e.poly([(0, -1), (.13, -.5), (.06, .7), (-.06, .7), (-.13, -.5)], 200, 255, .08); e.ring(0, .85, .16, .08)
    elif kind == "cloud": e.spiral(-.36, .1, .42, math.pi / 2, 1.3, 1, .13); e.spiral(.4, .16, .36, math.pi / 2, 1.3, -1, .13)
    elif kind == "stone": e.line([(-.95, .6), (-.95, -.6), (.6, -.6), (.6, .25), (-.35, .25), (-.35, -.15), (.15, -.15)], .15); e.line([(.95, -.6), (.95, .6), (-.95, .6)], .15)
    elif kind == "scale": [e.arc(x, .35 + y, .48, 180, 360, .13) for x, y in ((-.5, .2), (.5, .2), (0, -.35))]
    elif kind == "flame": flame(e, 0, .25, .95, .1, 140)
    elif kind == "leaf": leaf(e, 0, .6, 0, 1.4)
    elif kind == "petal": s = curve([(0, .8), (.6, .1), (.45, -.6), (0, -.9)]); e.poly(s + [(-x, y) for x, y in reversed(s)], 120, 255, .11); e.line([(0, .6), (0, -.4)], .08)
    elif kind == "drop": drop(e, 0, 0, .95, 150)
    elif kind == "wave": [e.line([(x, y + .22 * math.sin(x * math.pi)) for x in np.linspace(-1, 1, 24)], .13) for y in (-.5, 0, .5)]

def seal(name):
    """A formation circle of its own: runes outside, what it is made of in the band, the emblem in the middle."""
    from particles import strokes, BIG
    kind, corners = LOOKS[name][2:]; e = E(); seed = ORDER.index(name); at = lambda x, y: ((x + 1) * BIG / 2, (y + 1) * BIG / 2)
    small = Image.new("L", (BIG, BIG)); d = ImageDraw.Draw(small); n = 20
    for k, a in enumerate(around(n)): strokes(d, at, math.cos(a) * .888, math.sin(a) * .888, .052, a + math.pi / 2, 300 + seed * 40 + k)
    e.img.paste(small.resize((N, N), Image.LANCZOS)); e.d = ImageDraw.Draw(e.img)
    for r, w in ((.985, .012), (.955, .005), (.82, .012), (.8, .004), (.6, .012), (.572, .005)): e.ring(0, 0, r, w)
    count = {"trigram": 8, "stone": 10, "cloud": 9, "wave": 10, "scale": 12, "leaf": 12, "sword": 12, "needle": 18, "flame": 12, "petal": 12, "drop": 12}[kind]
    for k, a in enumerate(around(count)): e.at(math.cos(a) * .7, math.sin(a) * .7, .074, math.degrees(a) + 90); motif(e, kind, k)
    e.at()
    if kind in ("trigram", "stone", "cloud", "wave"): [e.dot(math.cos(a) * .7, math.sin(a) * .7, .013) for a in around(count, -90 + 180 / count)]
    star = around(corners); hop = 1 if corners < 5 else 2 if corners < 7 else 3                                                               # a star behind the emblem
    for turn in ((0, math.pi / corners) if corners < 5 else (0,)):
        for k in range(corners): a, b = star[k] + turn, star[(k + hop) % corners] + turn; e.line([(math.cos(a) * .57, math.sin(a) * .57), (math.cos(b) * .57, math.sin(b) * .57)], .009, 170)
        for a in star: e.dot(math.cos(a + turn) * .6, math.sin(a + turn) * .6, .026)
    e.dot(0, 0, .46, 0); e.ring(0, 0, .46, .008); s = int(N * .47); e.img.paste(emblem(name).resize((s, s), Image.LANCZOS), ((N - s) // 2,) * 2)
    return e.img

def light(img, size, glow=.02, strength=1.0):
    """White, as bright as the drawing, with a little light around it."""
    a = np.asarray(img, float) / 255; soft = np.asarray(img.filter(ImageFilter.GaussianBlur(glow * N / 2)), float) / 255
    a = np.maximum(a, np.clip(soft * strength, 0, .8)); a = np.asarray(Image.fromarray((a * 255).astype("uint8")).resize((size, size), Image.LANCZOS))
    out = np.full((size, size, 4), 255, "uint8"); out[..., 3] = a; return Image.fromarray(out, "RGBA")

def mul(c, f): return tuple(max(0, min(255, int(v * f))) for v in c[:3])
def mix(a, b, t): return tuple(int(p + (q - p) * t) for p, q in zip(a, b))

def icon(name, size=64):
    back, glow = LOOKS[name][:2]; k = 512; v = np.linspace(-1, 1, k); x, y = np.meshgrid(v, v); near = np.clip(1.15 - np.hypot(x, y + .15), 0, 1)[..., None]
    rgb = np.array(back) * (.42 + .95 * near); mark = np.asarray(emblem(name).resize((400, 400), Image.LANCZOS), float) / 255; a = np.zeros((k, k)); a[56:456, 56:456] = mark
    halo = np.asarray(Image.fromarray((a * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(26)), float)[..., None] / 255; rgb = rgb + np.array(glow) * halo * .5
    tone = np.array((255, 255, 250)) * (1 - (y[..., None] + 1) / 2) + np.array(glow) * (y[..., None] + 1) / 2; rgb = rgb * (1 - a[..., None]) + tone * a[..., None]
    img = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.full((k, k), 255)]).astype("uint8"), "RGBA"); d = ImageDraw.Draw(img); d.rounded_rectangle((3, 3, k - 4, k - 4), 60, outline=(*mix(glow, back, .35), 255), width=12); d.rounded_rectangle((17, 17, k - 18, k - 18), 48, outline=(*mul(back, .45), 255), width=6)
    m = Image.new("L", (k, k)); ImageDraw.Draw(m).rounded_rectangle((0, 0, k - 1, k - 1), 62, fill=255); img.putalpha(m); return img.resize((size, size), Image.LANCZOS)

# --- Paper ---
PAPER, WOOD, GOLD = (240, 226, 190), (96, 48, 34), (222, 180, 92)

def paper(w, h, seed=1):
    r = np.random.default_rng(seed); out = np.ones((h, w)) * 1.0
    for s, k in ((6, .05), (30, .035), (160, .03)): out += k * (np.asarray(Image.fromarray((r.random((max(2, s * h // w), s)) * 255).astype("uint8")).resize((w, h), Image.BICUBIC), float) / 127.5 - 1)
    return np.clip(np.array(PAPER) * out[..., None], 0, 255)

def crisp(img, size):
    """Scaled down with hard edges and a thin dark outline, like the weapons."""
    src = np.asarray(img, float); al = src[..., 3] / 255; box = lambda c: np.asarray(Image.fromarray(np.clip(c, 0, 255).astype("uint8")).resize((size, size), Image.BOX), float); w = box(al * 255) / 255; out = np.zeros((size, size, 4), "uint8")
    for i in range(3): out[..., i] = np.clip(box(src[..., i] * al) / np.maximum(w, .01), 0, 255)
    solid = w > .42; pad = np.pad(solid, 1); near = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]; out[..., 3] = np.where(solid, 255, 0); out[near & ~solid] = (34, 24, 30, 255); return Image.fromarray(out, "RGBA")

def rod(d, x, y1, y2, r, c):
    for i in range(int(-r), int(r) + 1): d.line((x + i, y1, x + i, y2), fill=(*mul(c, 1.35 - .8 * abs(i / r + .35) ** 1.2), 255))

def scroll_item(name, size=64):
    """Half unrolled between two rollers: silk in the colour of the technique, its emblem in ink, a red stamp."""
    back, glow = LOOKS[name][:2]; k = 1024; img = Image.new("RGBA", (k, k)); d = ImageDraw.Draw(img); silk = mix(back, glow, .34); x1, x2, y1, y2 = 150, 874, 190, 834
    d.rectangle((x1, y1, x2, y2), fill=(*silk, 255)); [d.line((x, y, x + 18, y + 18), fill=(*mul(silk, 1.25), 255), width=7) for x in range(x1 + 20, x2 - 20, 58) for y in (y1 + 26, y2 - 44)]
    sheet = Image.fromarray(paper(x2 - x1, y2 - y1 - 156, ORDER.index(name)).astype("uint8")); img.paste(sheet, (x1, y1 + 78)); d.line((x1, y1 + 78, x2, y1 + 78), fill=(*GOLD, 255), width=14); d.line((x1, y2 - 78, x2, y2 - 78), fill=(*GOLD, 255), width=14)
    s = 500; mark = emblem(name).resize((s, s), Image.LANCZOS).point(lambda v: min(255, int(v * 1.25))); img.paste(Image.new("RGBA", (s, s), (*mul(back, .72), 255)), ((k - s) // 2, (k - s) // 2), mark)
    d.rectangle((708, 636, 776, 704), fill=(196, 34, 36, 255)); d.line((724, 654, 760, 654), fill=(250, 226, 200, 255), width=9); d.line((742, 654, 742, 690), fill=(250, 226, 200, 255), width=9)
    for x, q in ((x1, 1), (x2, -1)):
        shade_ = Image.new("RGBA", (70, y2 - y1), (30, 14, 10, 90)); img.alpha_composite(shade_, (x + 30 if q > 0 else x - 100, y1))
        rod(d, x, y1 - 24, y2 + 24, 62, silk); rod(d, x, y1 - 24, y1 + 4, 66, GOLD); rod(d, x, y2 - 4, y2 + 24, 66, GOLD); rod(d, x, y1 - 100, y1 - 24, 40, WOOD); rod(d, x, y2 + 24, y2 + 100, 40, WOOD); rod(d, x, y1 - 128, y1 - 96, 50, GOLD); rod(d, x, y2 + 96, y2 + 128, 50, GOLD)
    return crisp(img, size)

def book_item(name, size=64):
    """A bound book: thread along the back, a slip with the title, clouds pressed into the cover."""
    c = MANUALS[name]; k = 1024; img = Image.new("RGBA", (k, k)); d = ImageDraw.Draw(img); d.polygon([(214, 150), (850, 150), (850, 930), (214, 930)], fill=(*mul(PAPER, .82), 255)); [d.line((214, y, 850, y), fill=(*mul(PAPER, .62), 255), width=5) for y in range(880, 930, 14)]; [d.line((x, 150, x, 930), fill=(*mul(PAPER, .66), 255), width=5) for x in range(806, 850, 14)]
    y = np.linspace(1.22, .78, 780)[:, None, None]; cover = np.clip(np.array(c) * y, 0, 255).repeat(600, 1).astype("uint8"); img.paste(Image.fromarray(cover), (190, 92)); f = E(); cloud(f, .1, .62, .75, .04); cloud(f, -.2, -.7, .5, .04); mark = f.img.resize((600, 600)).crop((0, 0, 600, 600)); img.paste(Image.new("RGBA", (600, 600), (*mul(mix(c, GOLD, .45), 1.05), 255)), (200, 200), mark.point(lambda v: int(v * .8)))
    d.rectangle((190, 92, 790, 872), outline=(*mul(c, .5), 255), width=12); d.rectangle((190, 92, 262, 872), fill=(*mul(c, .62), 255)); d.line((262, 92, 262, 872), fill=(*GOLD, 255), width=10)
    for t in (150, 320, 482, 644, 814): d.line((190, t, 262, t), fill=(*GOLD, 255), width=16)
    d.rectangle((560, 146, 724, 606), fill=(*GOLD, 255)); d.rectangle((574, 160, 710, 592), fill=(*PAPER, 255)); from particles import strokes; small = Image.new("L", (512, 512)); e = ImageDraw.Draw(small)
    for i in range(3): strokes(e, lambda a, b: ((a + 1) * 256, (b + 1) * 256), 0, -.64 + .64 * i, .27, 0, 900 + list(MANUALS).index(name) * 7 + i)
    mark = small.crop((170, 0, 342, 512)).resize((130, 400), Image.LANCZOS).point(lambda v: min(255, int(v * 1.6))); img.paste(Image.new("RGBA", (130, 400), (34, 26, 34, 255)), (577, 176), mark)
    d.rectangle((606, 622, 678, 694), fill=(196, 34, 36, 255)); return crisp(img, size)

def screens():
    """The large scroll that opens when one is read: the sheet and one roller. Four pixels here are one on the screen."""
    w, h, k = 280, 176, 4; img = Image.fromarray(paper(w * k, h * k, 5).astype("uint8")).convert("RGBA"); d = ImageDraw.Draw(img)
    for y1, y2 in ((0, 13), (h - 13, h)):                                                                                                       # silk above and below, white, coloured by the game
        d.rectangle((0, y1 * k, w * k, y2 * k), fill=(0, 0, 0, 0))
    for y in (13, h - 15): d.rectangle((0, y * k, w * k, (y + 2) * k), fill=(*mul(GOLD, .9), 255)); d.line((0, y * k, w * k, y * k), fill=(*mul(GOLD, 1.2), 255), width=2)
    for y in (18, h - 19): d.line((0, y * k, w * k, y * k), fill=(160, 126, 84, 255), width=2)
    far = Image.new("L", (w * k, h * k)); q = ImageDraw.Draw(far); r = random.Random(4)                                                          # mountains in pale ink
    for base, tall, tone in ((150, 58, 22), (158, 40, 34)):
        pts = [(0, h * k)]; x = 0
        while x < w: pts.append((x * k, (base - tall * (.35 + .65 * r.random()) * (.5 + .5 * abs(math.cos(x / 44)))) * k)); x += r.randrange(7, 16)
        q.polygon([*pts, (w * k, h * k)], fill=tone)
    far = far.filter(ImageFilter.GaussianBlur(5)); q = ImageDraw.Draw(far); q.rectangle((0, 0, w * k, 20 * k), fill=0); q.rectangle((0, (h - 20) * k, w * k, h * k), fill=0); img.alpha_composite(Image.merge("RGBA", [Image.new("L", far.size, v) for v in (70, 66, 80)] + [far]))
    img.save(A + "textures/gui/scroll_sheet.png")
    silk = Image.new("RGBA", (w * k, 13 * k)); d = ImageDraw.Draw(silk); d.rectangle((0, 0, w * k, 13 * k), fill=(214, 214, 214, 255))
    for i in range(0, w + 13, 13):
        x, y = i * k, 6.5 * k; d.line([(x - 26, y), (x, y - 20), (x + 26, y), (x, y + 20), (x - 26, y)], fill=(255, 255, 255, 255), width=3); d.ellipse((x - 5, y - 5, x + 5, y + 5), fill=(255, 255, 255, 255))
    silk.save(A + "textures/gui/scroll_silk.png")
    rw, rh = 18, 204; roll = Image.new("RGBA", (rw * k, rh * k)); d = ImageDraw.Draw(roll); c = rw * k // 2
    rod(d, c, 14 * k, (rh - 14) * k, 28, (176, 172, 176)); [rod(d, c, y * k, (y + 4) * k, 31, GOLD) for y in (13, rh - 17)]; [rod(d, c, a * k, b * k, 18, WOOD) for a, b in ((4, 13), (rh - 13, rh - 4))]; [rod(d, c, a * k, b * k, 24, GOLD) for a, b in ((0, 5), (rh - 5, rh))]
    roll.save(A + "textures/gui/scroll_roller.png")

def cracks(seed=5):
    """The ground breaks open from the middle."""
    e = E(); r = random.Random(seed)
    def split(x, y, a, length, w, deep):
        pts = [(x, y)]
        for _ in range(max(2, int(length / .1))):
            a2 = a + r.uniform(-.6, .6); x += math.cos(a2) * .1; y += math.sin(a2) * .1; pts.append((x, y))
            if deep and r.random() < .42: split(x, y, a + r.choice((-1, 1)) * r.uniform(.5, 1), length * .42, w * .55, deep - 1)
        n = len(pts) - 1; [e.line([p, q], max(.004, w * (1 - i / n)), 255) for i, (p, q) in enumerate(zip(pts, pts[1:]))]
    for a in around(9, 7): split(math.cos(a) * .06, math.sin(a) * .06, a + r.uniform(-.15, .15), .74, .05, 2)
    v = np.linspace(-1, 1, N); x, y = np.meshgrid(v, v); a = np.asarray(e.img, float) * np.clip((1 - np.hypot(x, y)) * 5, 0, 1); return Image.fromarray(a.astype("uint8"))

def run():
    for sub in ("particle", "gui/technique", "item", "gui"): os.makedirs(A + "textures/" + sub, exist_ok=True)
    for i, name in enumerate(ORDER):
        light(seal(name), 256, .012, .8).save(A + f"textures/particle/sigil_{i}.png"); icon(name).save(A + f"textures/gui/technique/{name}.png"); scroll_item(name).save(A + f"textures/item/scroll_{name}.png")
        write_json(A + f"models/item/scroll_{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"endlessheavens:item/scroll_{name}"}})
    for name in MANUALS: book_item(name).save(A + f"textures/item/manual_{name}.png"); write_json(A + f"models/item/manual_{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"endlessheavens:item/manual_{name}"}})
    for item, kind, names in (("technique_scroll", "scroll", ORDER), ("cultivation_manual", "manual", list(MANUALS))):      # the game picks the last picture whose number is reached
        write_json(A + f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"endlessheavens:item/{kind}_{names[0]}"}, "overrides": [{"predicate": {"endlessheavens:kind": i / 100}, "model": f"endlessheavens:item/{kind}_{n}"} for i, n in enumerate(names)]})
        if os.path.exists(A + f"textures/item/{item}.png"): os.remove(A + f"textures/item/{item}.png")
    light(cracks(), 256, .03, 1).save(A + "textures/particle/crack_0.png")
    for look, n in (("sigil", len(ORDER)), ("crack", 1)): write_json(A + f"particles/{look}.json", {"textures": [f"endlessheavens:{look}_{i}" for i in range(n)]})
    screens()

if __name__ == "__main__":   # an overview for checking
    import sys; names = sys.argv[2:] or ORDER; cols = 10; rows = -(-len(names) // cols); out = Image.new("RGBA", (cols * 180, rows * 320), (30, 34, 48, 255))
    for i, name in enumerate(names):
        x, y = i % cols * 180, i // cols * 320; a = icon(name, 176); out.paste(a, (x + 2, y + 2), a); b = scroll_item(name).resize((64, 64), 0); out.paste(b, (x + 2, y + 190), b); c = Image.new("RGBA", (108, 108), (*LOOKS[name][1], 255)); s = light(seal(name), 108); out.paste(c, (x + 70, y + 184), s)
    out.convert("RGB").save(sys.argv[1])
