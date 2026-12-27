"""The signs of the great powers, drawn large in a circle of radius 1 around 0,0 (y points up), then scaled down."""
import math
import numpy as np
from PIL import Image, ImageDraw
from weapons import mul, mix, Art
import weapons

N = 1024
class Sign:
    def __init__(self): self.img = Image.new("RGBA", (N, N)); self.d = ImageDraw.Draw(self.img)
    def p(self, x, y): return (N / 2 + x * N / 2, N / 2 - y * N / 2)
    def poly(self, pts, c): self.d.polygon([self.p(*q) for q in pts], fill=(*c, 255))
    def line(self, pts, c, w=.02): self.d.line([self.p(*q) for q in pts], fill=(*c, 255), width=max(1, int(w * N / 2)), joint="curve")
    def disc(self, x, y, r, c): a, b = self.p(x, y); k = r * N / 2; self.d.ellipse((a - k, b - k, a + k, b + k), fill=(*c, 255) if c else (0, 0, 0, 0))
    def ring(self, x, y, r, c, w=.03): a, b = self.p(x, y); k = r * N / 2; self.d.ellipse((a - k, b - k, a + k, b + k), outline=(*c, 255), width=int(w * N / 2))
    def paste(self, img, x, y, size, turn=0):
        img = img.resize((int(size * N / 2),) * 2, Image.LANCZOS).rotate(turn, Image.BICUBIC, expand=True); a, b = self.p(x, y); self.img.alpha_composite(img, (int(a - img.width / 2), int(b - img.height / 2)))
    def frame(self, back, rim, inner=None):
        self.disc(0, 0, .98, mul(rim, .55)); self.disc(0, 0, .95, rim); self.disc(0, 0, .87, mul(rim, .6)); self.disc(0, 0, .845, back)
        for i in range(40): r = .84 - i * .021; self.disc(0, 0, r, mix(back, inner or mul(back, 1.35), (i / 40) ** 1.5))
        for i in range(24):
            a = i * math.pi / 12; self.disc(math.cos(a) * .91, math.sin(a) * .91, .022, mul(rim, 1.25))
        for i in range(8):                                 # small clouds on the rim
            a = i * math.pi / 4 + math.pi / 8; self.disc(math.cos(a) * .91, math.sin(a) * .91, .05, mul(rim, .62)); self.disc(math.cos(a) * .91, math.sin(a) * .91, .034, mul(rim, 1.3))
    def cloud(self, x, y, s, c, flip=1):
        dark = mul(c, .72)
        for col, o in ((dark, -.03), (c, 0)):
            for px, py, r in ((-.5, 0, .2), (-.2, .16, .28), (.15, .1, .26), (.45, -.02, .19)): self.disc(x + px * s * flip, y + (py + o) * s, r * s, col)
            self.poly([(x - .95 * s * flip, y + (-.2 + o) * s), (x - .4 * s * flip, y + (-.02 + o) * s), (x + .6 * s * flip, y + (.02 + o) * s), (x + .85 * s * flip, y + (-.2 + o) * s)], col)
        for px, py, r in ((-.2, .14, .16), (.18, .08, .14)):       # a curl inside
            self.line([(x + (px + math.cos(t * .35) * r * (1 - t / 22)) * s * flip, y + (py + math.sin(t * .35) * r * (1 - t / 22)) * s) for t in range(20)], dark, .045 * s)
    def done(self, size): 
        a = np.asarray(self.img, float); al = np.asarray(self.img.getchannel("A").resize((size, size), Image.BOX), float); out = np.zeros((size, size, 4), "uint8")
        for i in range(3): out[..., i] = np.clip(np.asarray(Image.fromarray((a[..., i] * a[..., 3] / 255).astype("uint8")).resize((size, size), Image.BOX), float) / np.maximum(al, 1) * 255, 0, 255)
        out[..., 3] = np.where(al > 110, 255, 0); return Image.fromarray(out, "RGBA")

def blade(name): a = Art(); weapons.WEAPONS[name](a); o = (weapons.L - weapons.N) // 2; return a.img
GOLD, SILVER = (226, 182, 84), (206, 216, 230)

def azure_cloud(s, frame=True):
    if frame: s.frame((20, 62, 128), GOLD, (96, 170, 236))
    s.cloud(-.3, .3, .42, (178, 214, 246)); s.cloud(.42, .12, .36, (160, 200, 240), -1)
    s.paste(blade("cloud_parting_sword"), 0, .02, 1.6); s.cloud(-.2, -.36, .56, (246, 250, 255)); s.cloud(.38, -.46, .42, (222, 236, 250), -1)

def thousand_shadows(s, frame=True):
    if frame: s.frame((24, 16, 44), (150, 128, 196), (84, 54, 140))
    for i in range(9): a = math.radians(20 + i * 17.5); x, y = math.cos(a), math.sin(a); s.poly([(x * .3 - y * .05, y * .3 + x * .05), (x * .78, y * .78), (x * .3 + y * .05, y * .3 - x * .05)], mix((120, 84, 190), (220, 200, 255), abs(4 - i) / 5))
    mask = (240, 234, 246)                                  # a fox mask
    s.poly([(-.5, .5), (-.2, .28), (.2, .28), (.5, .5), (.46, 0), (.2, -.4), (0, -.62), (-.2, -.4), (-.46, 0)], mul(mask, .7)); s.poly([(-.46, .42), (-.2, .23), (.2, .23), (.46, .42), (.42, 0), (.18, -.38), (0, -.57), (-.18, -.38), (-.42, 0)], mask); s.poly([(0, .23), (.2, .23), (.46, .42), (.42, 0), (.18, -.38), (0, -.57)], mul(mask, .86))
    for q in (-1, 1):
        s.poly([(q * .41, .32), (q * .27, .2), (q * .38, .08)], (150, 60, 160)); s.poly([(q * .34, .06), (q * .1, -.08), (q * .16, -.12), (q * .31, -.02)], (40, 20, 60)); s.poly([(q * .29, .03), (q * .15, -.07), (q * .2, -.08)], (196, 110, 255))
        for k in range(3): s.line([(q * .3, -.14 - k * .06), (q * (.13 + k * .01), -.2 - k * .05)], (170, 60, 130), .02)
    s.poly([(-.05, .2), (0, .08), (.05, .2), (0, .27)], (196, 110, 255)); s.poly([(-.05, -.44), (.05, -.44), (0, -.54)], (40, 20, 60))

def crimson_moon(s, frame=True):
    if frame: s.frame((26, 8, 14), (150, 30, 40), (80, 14, 24))
    for r, c in ((.68, (120, 14, 26)), (.64, (222, 40, 46)), (.58, (244, 74, 62))): s.disc(-.04, .02, r, c)
    for x, y, r in ((-.4, .2, .09), (-.46, -.12, .06), (-.3, -.38, .08), (-.5, .04, .035)): s.disc(x, y, r, (196, 30, 40)); s.disc(x + .015, y - .015, r * .75, (226, 52, 52))
    dark = (34, 10, 18); s.disc(.18, .12, .54, (120, 14, 26)); s.disc(.2, .13, .515, dark if frame else None)
    drop = lambda r, k: [(.2 + math.cos(t) * r * k, -.02 + math.sin(t) * r * k) for t in np.linspace(math.radians(150), math.radians(390), 30)] + [(.2, -.02 + .46 * k)]
    s.poly(drop(.2, 1.0), (120, 10, 24)); s.poly(drop(.2, .85), (232, 40, 48)); s.disc(.13, -.03, .045, (255, 170, 160))
    for a in (200, 232, 265): x, y = math.cos(math.radians(a)), math.sin(math.radians(a)); s.poly([(x * .62 - .05, y * .62 + .05), (x * .62 + .05, y * .62), (x * .62 + .01, y * .62 - .2)], (222, 40, 46))

def iron_mountain(s, frame=True):
    if frame: s.frame((46, 50, 60), (206, 150, 74), (116, 122, 136))
    s.disc(0, .28, .3, (240, 150, 60)); s.disc(0, .28, .25, (255, 200, 100))
    for x, h, w, c in ((-.42, .2, .5, (92, 98, 112)), (.44, .14, .5, (82, 88, 102)), (0, .56, .66, (128, 134, 150))):
        s.poly([(x - w * .72, -.5), (x, h), (x + w * .72, -.5)], c); s.poly([(x, h), (x + w * .72, -.5), (x + .04, -.5), (x + .1, -.1), (x - .03, .1)], mul(c, .66)); k = .24 * w
        s.poly([(x, h), (x - k, h - k * 1.38), (x - k * .4, h - k * 1.1), (x, h - k * 1.6), (x + k * .4, h - k * 1.1), (x + k, h - k * 1.38)], (238, 242, 248))
    s.poly([(-.66, -.5), (.66, -.5), (.5, -.66), (-.5, -.66)], (206, 150, 74)); img = blade("mountain_heart"); s.paste(img, -.02, -.2, 1.15, 32); s.paste(img.transpose(Image.FLIP_LEFT_RIGHT), .02, -.2, 1.15, -32)

def hundred_herbs(s, frame=True):
    if frame: s.frame((26, 76, 50), GOLD, (118, 190, 112))
    for i in range(12):
        a = math.radians(i * 30 + 15); x, y = math.cos(a), math.sin(a); c = (84, 160, 84) if i % 2 else (60, 128, 72)
        leaf = [(t, math.sin(t * math.pi) ** .8 * .1) for t in np.linspace(0, 1, 16)]; pts = [(x * (.3 + .48 * t) - y * w, y * (.3 + .48 * t) + x * w) for t, w in leaf] + [(x * (.3 + .48 * t) + y * w, y * (.3 + .48 * t) - x * w) for t, w in leaf[::-1]]; s.poly(pts, c); s.line([(x * .3, y * .3), (x * .74, y * .74)], mul(c, 1.35), .014)
    for ring, (n, l, w, c) in enumerate(((8, .56, .17, (226, 120, 160)), (8, .42, .14, (246, 170, 196)), (6, .28, .11, (255, 220, 232)))):
        for i in range(n):
            a = math.radians(i * 360 / n + ring * 22.5); x, y = math.cos(a), math.sin(a); leaf = [(t, math.sin(t ** .8 * math.pi) * w) for t in np.linspace(0, 1, 16)]
            for k, col in ((1, mul(c, .72)), (.88, c)): s.poly([(x * l * t * k - y * q * k, y * l * t * k + x * q * k) for t, q in leaf] + [(x * l * t * k + y * q * k, y * l * t * k - x * q * k) for t, q in leaf[::-1]], col)
    s.disc(0, 0, .12, (214, 150, 50)); s.disc(0, 0, .1, (255, 214, 96)); [s.disc(math.cos(i * 1.05) * .06, math.sin(i * 1.05) * .06, .014, (180, 110, 30)) for i in range(6)]

def nine_heavens(s, frame=True):
    if frame: s.frame((250, 240, 214), GOLD, (255, 252, 240))
    for i in range(18):
        a = math.radians(90 + i * 20); x, y = math.cos(a), math.sin(a); big = i % 2 == 0; r, w, c = (.8, .1, (232, 160, 50)) if big else (.62, .05, (250, 206, 110)); s.poly([(x * .34 - y * w, y * .34 + x * w), (x * r, y * r), (x * .34 + y * w, y * .34 - x * w)], c)
        if big: s.poly([(x * .34, y * .34), (x * r, y * r), (x * .34 + y * w, y * .34 - x * w)], mul(c, .8))
    s.disc(0, 0, .42, (190, 120, 36)); s.disc(0, 0, .39, (255, 214, 110)); s.ring(0, 0, .31, (222, 150, 50), .025)
    for i in range(9): a = math.radians(90 + i * 40); s.disc(math.cos(a) * .22, math.sin(a) * .22, .045, (206, 90, 40))
    s.disc(0, 0, .1, (206, 90, 40)); s.disc(-.02, .02, .05, (255, 240, 200))

def city(s, frame=True):
    """A crowned gate: the lord of a city."""
    if frame: s.frame((112, 26, 28), GOLD, (190, 60, 48))
    c = GOLD; s.poly([(-.56, -.5), (.56, -.5), (.5, -.12), (-.5, -.12)], mul(c, .8)); s.poly([(-.5, -.46), (.5, -.46), (.46, -.16), (-.46, -.16)], c); s.poly([(-.14, -.5), (.14, -.5), (.14, -.3), (0, -.2), (-.14, -.3)], (90, 20, 24))
    for y, w in ((-.1, .66), (.18, .5), (.42, .34)): s.poly([(-w - .06, y + .1), (-w, y), (w, y), (w + .06, y + .1), (w * .6, y + .12), (0, y + .2), (-w * .6, y + .12)], mul(c, 1.12)); s.poly([(-w * .7, y - .1), (w * .7, y - .1), (w * .7, y), (-w * .7, y)], mul(c, .66))
    s.disc(0, .7, .05, (255, 240, 200))

def treasure(s, frame=True):
    """A coin with a square hole: treasure pavilions and the Golden Scale."""
    if frame: s.frame((60, 34, 22), GOLD, (130, 78, 36))
    s.disc(0, 0, .64, mul(GOLD, .6)); s.disc(0, 0, .6, GOLD); s.ring(0, 0, .54, mul(GOLD, .72), .03); q = .19; s.poly([(-q, -q), (q, -q), (q, q), (-q, q)], mul(GOLD, .6)); q = .15; s.poly([(-q, -q), (q, -q), (q, q), (-q, q)], (60, 34, 22))
    for a in range(4):
        x, y = math.cos(a * math.pi / 2), math.sin(a * math.pi / 2)
        for k in (-1, 0, 1): s.line([(x * .28 - y * k * .09, y * .28 + x * k * .09), (x * (.46 - abs(k) * .04) - y * k * .09, y * (.46 - abs(k) * .04) + x * k * .09)], mul(GOLD, .5), .035)
        s.line([(x * .36 - y * .13, y * .36 + x * .13), (x * .36 + y * .13, y * .36 - x * .13)], mul(GOLD, .5), .035)

SIGNS = {f.__name__: f for f in (azure_cloud, thousand_shadows, crimson_moon, iron_mountain, hundred_herbs, nine_heavens, city, treasure)}
_cache = {}
def draw(name, size, frame=True):
    if (name, frame) not in _cache: s = Sign(); SIGNS[name](s, frame); _cache[name, frame] = s
    return _cache[name, frame].done(size)

if __name__ == "__main__":
    import sys; out = Image.new("RGBA", (4 * 280, 3 * 280), (92, 98, 112, 255))
    for i, n in enumerate(SIGNS): out.alpha_composite(draw(n, 128).resize((256, 256), Image.NEAREST), (i % 4 * 280 + 12, i // 4 * 280 + 12))
    for i, n in enumerate(list(SIGNS)[:4]): out.alpha_composite(draw(n, 64, False).resize((256, 256), Image.NEAREST), (i % 4 * 280 + 12, 572))
    out.save(sys.argv[1])
