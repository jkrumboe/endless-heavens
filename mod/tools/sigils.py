"""One emblem for every technique. The same drawing becomes its icon, its scroll, its own seal and the figure that appears when it is used. Run through gen_assets.py."""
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

# --- What each technique is made of: background, colour of the light, figures in the band of its seal, corners of the star in it ---
LOOKS = {
    "qi_palm": ((22, 66, 88), (134, 236, 250), "trigram", 4), "flash_step": ((30, 58, 78), (190, 238, 250), "cloud", 3), "sword_wave": ((40, 44, 92), (184, 206, 255), "sword", 4), "iron_body": ((66, 62, 58), (240, 222, 176), "stone", 6),
    "dragon_uppercut": ((112, 30, 24), (255, 214, 104), "scale", 5), "needle_rain": ((26, 66, 62), (186, 246, 226), "needle", 7), "petal_blades": ((98, 34, 70), (255, 188, 216), "petal", 5), "lions_roar": ((108, 58, 16), (255, 216, 116), "scale", 4),
    "sword_rain": ((28, 50, 112), (176, 214, 255), "sword", 6), "shadow_step": ((38, 26, 62), (202, 168, 255), "cloud", 3), "blood_palm": ((74, 8, 18), (255, 112, 112), "drop", 5), "mountain_crush": ((82, 60, 40), (244, 206, 140), "stone", 4),
    "spring_rain": ((22, 78, 58), (178, 246, 172), "leaf", 6), "sword_array": ((84, 58, 16), (255, 226, 146), "sword", 8), "star_fall": ((66, 20, 38), (255, 196, 110), "flame", 7), "domain": ((44, 26, 88), (220, 190, 255), "trigram", 8),
    "wildfire": ((90, 32, 14), (255, 176, 84), "flame", 5), "magma_burst": ((68, 26, 22), (255, 148, 78), "stone", 3), "golden_bell": ((92, 68, 16), (255, 226, 126), "petal", 4), "mirror_blades": ((22, 58, 92), (170, 230, 255), "wave", 5), "verdant_tide": ((14, 72, 66), (160, 246, 206), "wave", 6)}
# The same order as in Technique.java
ORDER = ["qi_palm", "flash_step", "sword_wave", "iron_body", "dragon_uppercut", "needle_rain", "petal_blades", "lions_roar", "sword_rain", "shadow_step", "blood_palm", "mountain_crush", "spring_rain", "sword_array", "star_fall", "domain", "wildfire", "magma_burst", "golden_bell", "mirror_blades", "verdant_tide"]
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
        light(seal(name), 256, .012, .8).save(A + f"textures/particle/sigil_{i}.png"); light(emblem(name), 256, .03, .9).save(A + f"textures/particle/figure_{i}.png"); icon(name).save(A + f"textures/gui/technique/{name}.png"); scroll_item(name).save(A + f"textures/item/scroll_{name}.png")
        write_json(A + f"models/item/scroll_{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"endlessheavens:item/scroll_{name}"}})
    for name in MANUALS: book_item(name).save(A + f"textures/item/manual_{name}.png"); write_json(A + f"models/item/manual_{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"endlessheavens:item/manual_{name}"}})
    for item, kind, names in (("technique_scroll", "scroll", ORDER), ("cultivation_manual", "manual", list(MANUALS))):      # the game picks the last picture whose number is reached
        write_json(A + f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"endlessheavens:item/{kind}_{names[0]}"}, "overrides": [{"predicate": {"endlessheavens:kind": i / 100}, "model": f"endlessheavens:item/{kind}_{n}"} for i, n in enumerate(names)]})
        if os.path.exists(A + f"textures/item/{item}.png"): os.remove(A + f"textures/item/{item}.png")
    light(cracks(), 256, .03, 1).save(A + "textures/particle/crack_0.png")
    for look, n in (("sigil", len(ORDER)), ("figure", len(ORDER)), ("crack", 1)): write_json(A + f"particles/{look}.json", {"textures": [f"endlessheavens:{look}_{i}" for i in range(n)]})
    screens()

if __name__ == "__main__":   # an overview for checking
    import sys; run(); out = Image.new("RGBA", (7 * 262, 3 * 262 * 2 + 3 * 134), (30, 34, 48, 255)); d = ImageDraw.Draw(out)
    def lit(path, c, q=256): i = Image.open(path).convert("RGBA").resize((q, q)); return Image.composite(Image.new("RGBA", (q, q), (*c, 255)), Image.new("RGBA", (q, q)), i.getchannel("A"))
    for i, name in enumerate(ORDER):
        x, y = i % 7 * 262, i // 7 * 262; c = LOOKS[name][1]; f = lit(A + f"textures/particle/figure_{i}.png", c); out.paste(f, (x, y), f); s = lit(A + f"textures/particle/sigil_{i}.png", c); out.paste(s, (x, 786 + y), s)
        a = Image.open(A + f"textures/gui/technique/{name}.png"); b = Image.open(A + f"textures/item/scroll_{name}.png").resize((128, 128), 0); out.paste(a, (x, 1572 + i // 7 * 134), a); out.paste(b, (x + 80, 1572 + i // 7 * 134), b)
    out.convert("RGB").save(sys.argv[1])
