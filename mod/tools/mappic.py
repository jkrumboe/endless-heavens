"""Draws every settlement from above, for the maps of the game: ink and colour on old paper, one pixel for every block."""
import os
import numpy as np
from PIL import Image
from scipy import ndimage
from common import A

ROOF = {"gray": (118, 124, 134), "jade": (86, 150, 116), "gold": (222, 172, 78), "azure": (86, 130, 178), "crimson": (164, 72, 66)}
WORDS = [("water", (112, 158, 178)), ("lily_pad", (112, 158, 178)), ("lava", (224, 116, 48)), ("cherry_leaves", (226, 162, 176)), ("mangrove_leaves", (196, 92, 66)), ("nether_wart", (150, 52, 52)), ("dark_oak_leaves", (92, 104, 82)), ("leaves", (122, 152, 92)),
         ("grass", (178, 188, 132)), ("moss", (158, 178, 116)), ("farmland", (168, 138, 96)), ("wheat", (214, 186, 98)), ("carrots", (168, 176, 90)), ("beetroots", (158, 162, 92)), ("potatoes", (164, 176, 92)), ("dirt", (190, 162, 120)), ("podzol", (170, 142, 104)),
         ("sand", (222, 206, 160)), ("gravel", (190, 184, 172)), ("clay", (182, 186, 190)), ("snow", (240, 240, 236)), ("ice", (196, 218, 232)), ("cloud", (240, 240, 244)), ("vermilion", (184, 78, 58)), ("marble", (236, 230, 214)), ("quartz", (236, 230, 214)), ("diorite", (222, 218, 206)),
         ("gilded", (222, 178, 88)), ("gold", (222, 178, 88)), ("purpur", (176, 134, 180)), ("amethyst", (168, 128, 200)), ("obsidian", (70, 60, 88)), ("deepslate", (108, 106, 112)), ("blackstone", (100, 94, 98)), ("dark_oak", (124, 92, 66)), ("mangrove", (142, 78, 62)), ("crimson", (132, 62, 74)),
         ("spruce", (146, 112, 76)), ("planks", (170, 134, 92)), ("_log", (146, 112, 76)), ("wool", (214, 206, 190)), ("flagstone", (206, 198, 178)), ("andesite", (200, 196, 184)), ("brick", (176, 172, 160)), ("stone", (178, 174, 162)), ("tuff", (160, 160, 150)), ("lantern", (238, 196, 110))]
AWNING = {"red": (196, 70, 60), "orange": (224, 142, 72), "yellow": (230, 192, 92), "light_blue": (120, 172, 206), "lime": (146, 180, 100), "white": (228, 220, 204), "purple": (152, 104, 172)}
SKIP = ("rod", "campfire", "banner", "torch", "monument_core", "statue_", "railing", "fence", "ladder", "chain")
cache = {}
def colour(n):
    if n not in cache:
        q = n.split(":")[-1]; c = None
        if "_tile" in q and q.split("_")[0] in ROOF: c = ROOF[q.split("_")[0]]
        elif "awning" in q: c = AWNING[q.split("_awning")[0]]
        else: c = next((v for w, v in WORDS if w in q), (196, 186, 166))
        cache[n] = c
    return cache[n]

def draw(name, s, margin):
    d, w = s.h.shape; top = s.h.astype(float).copy(); pic = np.array([colour(n) for n in s.palette], float)[np.maximum(0, s.m)]
    roof = np.zeros((d, w), bool); best = {}
    for (x, y, z), b in s.blocks.items():
        n = b[0]
        if n == "air" or any(k in n for k in SKIP): continue
        if y > best.get((x, z), -99) and y >= s.h[z, x] - 6: best[x, z] = y; pic[z, x] = colour(n); top[z, x] = max(y, s.h[z, x]); roof[z, x] = "_tile" in n or "awning" in n
    # light from the north-west, and a line of ink wherever something rises
    gz, gx = np.gradient(np.minimum(top, s.h + 14)); light = 1 + np.clip(-(gx + gz) * .07, -.22, .2); pic *= light[..., None]
    up = lambda dz, dx: np.roll(top, (dz, dx), (0, 1)) - top > 2.5
    edge = (up(1, 0) | up(0, 1) | up(-1, 0) | up(0, -1)); pic[edge] *= .62
    paper = np.array((226, 208, 172.)); pic = pic * .84 + paper * .16
    W, Z = w + 2 * margin, d + 2 * margin; out = np.zeros((Z, W, 4)); out[margin:-margin, margin:-margin, :3] = pic; a = np.zeros((Z, W)); a[margin:-margin, margin:-margin] = s.m >= 0
    out[..., 3] = np.clip(ndimage.gaussian_filter(a, 3) * 2 - .9 * (a < 1), 0, 1) * 255
    (_, idx) = ndimage.distance_transform_edt(a < 1, return_indices=True); out[..., :3] = out[idx[0], idx[1], :3]
    img = Image.fromarray(np.clip(out, 0, 255).astype("uint8"), "RGBA"); os.makedirs(A + "textures/map", exist_ok=True)
    flat = img.convert("RGB").quantize(96, dither=Image.Dither.NONE).convert("RGB"); flat.putalpha(img.getchannel("A").point(lambda v: v // 32 * 36 if v < 250 else 255)); flat.save(A + f"textures/map/{name}.png", optimize=True)
