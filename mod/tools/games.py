"""The pictures of the board games' screen (client/screen/BoardScreen.java)."""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from common import A
import wonders

G = A + "textures/gui/board/"
JADE, RED = ((250, 255, 246), (150, 186, 162), (40, 66, 54)), ((214, 72, 62), (112, 20, 28), (40, 6, 12))

def shaded(mask, light, dark, edge):
    """Fills a white-on-black shape like something turned from stone, lit from the upper left."""
    n = mask.size[0]; m = np.asarray(mask, float) / 255
    soft = np.asarray(mask.filter(ImageFilter.GaussianBlur(n / 14)), float) / 255; gy, gx = np.gradient(soft); lit = np.clip(.5 + (gx + gy) * n / 9, 0, 1)
    y, x = np.mgrid[0:n, 0:n] / n; lit = np.clip(lit * .75 + .32 * (1 - (x * .8 + y * .4)), 0, 1)[..., None]
    c = np.array(dark) * (1 - lit) + np.array(light) * lit
    rim = np.asarray(mask.filter(ImageFilter.MaxFilter(2 * (n // 44) + 1)).filter(ImageFilter.GaussianBlur(n / 160)), float) / 255
    out = np.zeros((n, n, 4)); out[..., :3] = c * m[..., None] + np.array(edge) * (1 - m[..., None]); out[..., 3] = rim * 255
    return Image.fromarray(out.astype("uint8"), "RGBA")

def shape(name, n):
    im = Image.new("L", (n, n)); d = ImageDraw.Draw(im); s = n / 32
    P = lambda *p: d.polygon([(x * s, y * s) for x, y in p], fill=255)
    R = lambda a, b, c, e, r=0: d.rounded_rectangle((a * s, b * s, c * s, e * s), r * s, fill=255)
    O = lambda x, y, r: d.ellipse(((x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s), fill=255)
    if name == "stone": O(16, 16, 13.4); return im
    R(7, 26, 25, 29.4, 1); R(9, 23.4, 23, 26.6, .8)
    if name == "pawn": P((11, 24), (14, 15), (18, 15), (21, 24)); R(11.4, 13.6, 20.6, 16, 1); O(16, 10, 4.4)
    if name == "rook": P((10.4, 24), (11.6, 12), (20.4, 12), (21.6, 24)); R(8.6, 8, 23.4, 12.6); [R(x, 4.6, x + 3.4, 9) for x in (8.6, 14.3, 20)]
    if name == "bishop": P((10.6, 24), (14, 16), (18, 16), (21.4, 24)); R(11, 14.6, 21, 16.8, 1); P((16, 3.6), (20.8, 10), (19.6, 15), (12.4, 15), (11.2, 10)); O(16, 3.6, 1.5); d.line((17.4 * s, 6.4 * s, 14.6 * s, 11 * s), fill=0, width=int(1.3 * s))
    if name == "queen": P((10, 24), (12.6, 15), (19.4, 15), (22, 24)); P((11.6, 16.4), (6.8, 7.4), (11.6, 11), (12.4, 5), (15, 10.4), (16, 3.8), (17, 10.4), (19.6, 5), (20.4, 11), (25.2, 7.4), (20.4, 16.4)); [O(x, y, 1.4) for x, y in ((6.8, 7), (12.3, 4.8), (16, 3.6), (19.7, 4.8), (25.2, 7))]
    if name == "king": P((10, 24), (12.6, 15), (19.4, 15), (22, 24)); P((12.6, 16.2), (9.4, 9), (16, 11), (22.6, 9), (19.4, 16.2)); O(16, 10.4, 3); R(15, 2, 17, 9); R(13, 3.8, 19, 5.8)
    if name == "knight": P((10.4, 24), (12, 18.4), (15.6, 14.4), (10.4, 16.2), (7.8, 18), (6.2, 15.4), (9.6, 9.4), (13, 6), (13.6, 2.8), (16.2, 5.4), (20.6, 8), (23, 14), (22.4, 24)); d.ellipse((12.2 * s, 8.6 * s, 14 * s, 10.4 * s), fill=0)
    return im

def run():
    os.makedirs(G, exist_ok=True); n, out = 512, 64
    def put(name, im): im.resize((out, out), Image.LANCZOS).save(G + name + ".png")
    put("black", shaded(shape("stone", n), (126, 122, 140), (14, 12, 18), (6, 4, 8))); put("white", shaded(shape("stone", n), (255, 255, 250), (196, 190, 176), (112, 100, 86)))
    for p in ("pawn", "rook", "bishop", "queen", "king", "knight"):
        for c, colors in (("jade", JADE), ("red", RED)): put(f"{p}_{c}", shaded(shape(p, n), *colors))
    # The boards of the tables, as fine as a screen allows
    k = 8; wood = wonders.ground(256, (206, 156, 88), (236, 194, 124), 81, 60).resize((1024, 1024), Image.BICUBIC); d = ImageDraw.Draw(wood); ink = (60, 38, 24, 255)
    for i in range(9): q = (12 + 13 * i) * k; d.line((12 * k, q, 116 * k, q), fill=ink, width=5 if i in (0, 8) else 3); d.line((q, 12 * k, q, 116 * k), fill=ink, width=5 if i in (0, 8) else 3)
    for x, y in ((2, 2), (6, 2), (4, 4), (2, 6), (6, 6)): a, b = (12 + 13 * x) * k, (12 + 13 * y) * k; d.ellipse((a - 10, b - 10, a + 10, b + 10), fill=ink)
    wood.convert("RGBA").resize((512, 512), Image.LANCZOS).save(G + "go.png")
    im = wonders.ground(256, (66, 32, 26), (104, 54, 38), 82, 40).resize((1024, 1024), Image.BICUBIC).convert("RGBA"); d = ImageDraw.Draw(im); d.rectangle((52, 52, 971, 971), outline=(226, 180, 92, 255), width=7)
    L, K = (wonders.ground(256, *c, 40).resize((1024, 1024), Image.BICUBIC).convert("RGBA") for c in (((224, 200, 152), (242, 224, 184), 83), ((120, 70, 50), (152, 92, 66), 84)))
    for x in range(8):
        for y in range(8): q = (64 + 112 * x, 64 + 112 * y, 176 + 112 * x, 176 + 112 * y); im.paste((L if (x + y) % 2 == 0 else K).crop(q), q[:2])
    im.resize((512, 512), Image.LANCZOS).save(G + "chess.png")
