"""Brings skins and hides to twice the resolution: slanted lines become smooth, cloth gets folds and a weave, fur gets hairs."""
import random, zlib
import numpy as np
from PIL import Image

def double(a, near=46):
    """Scale2x for RGBA arrays: a corner is rounded where both neighbours agree. Holes and edges of the drawing stay where they are."""
    h, w = a.shape[:2]; p = np.pad(a.astype(int), ((1, 1), (1, 1), (0, 0)), "edge"); C, U, D, L, R = p[1:-1, 1:-1], p[:-2, 1:-1], p[2:, 1:-1], p[1:-1, :-2], p[1:-1, 2:]
    same = lambda x, y: (np.abs(x - y).sum(-1) < near) & (x[..., 3] == 255) & (y[..., 3] == 255); out = np.repeat(np.repeat(C, 2, 0), 2, 1)
    solid = C[..., 3] == 255; UL, UR, DL, DR = same(U, L), same(U, R), same(D, L), same(D, R); UD, LR = same(U, D), same(L, R)
    for (y, x), ok, src in (((0, 0), UL, L), ((0, 1), UR, R), ((1, 0), DL, L), ((1, 1), DR, R)): m = ok & ~UD & ~LR & solid; out[y::2, x::2][m] = (src[m] + C[m]) // 2
    return out
def fur(face, seed, kind="fur"):
    """One side of a beast, RGB."""
    a = np.dstack([face, np.full(face.shape[:2], 255)]); out = double(a)[..., :3].astype(float); h, w = out.shape[:2]; r = np.random.default_rng(seed)
    if kind == "fur":                                                  # short hairs that hang down
        k = np.ones((h, w)); n = h * w // 7
        for y, x, l, s in zip(r.integers(0, h, n), r.integers(0, w, n), r.integers(1, 4, n), r.uniform(-.11, .1, n)): k[y:y + l, x] += s
    else: k = 1 + .07 * ((np.arange(h)[:, None] % 2 == 0) - .5) + r.uniform(-.03, .03, (h, w))
    k[0] *= 1.05; k[-1] *= .92; return np.clip(out * k[..., None], 0, 255)
def people(folder):
    """All skins on the layout of the player that still have the old size."""
    n = 0; import glob
    for f in sorted(glob.glob(folder + "*.png")):
        img = Image.open(f).convert("RGBA")
        if img.size != (64, 64): continue
        a = np.asarray(img); out = double(a).astype(float); r = np.random.default_rng(zlib.crc32(f.replace("\\", "/").split("/")[-1].encode())); y, x = np.mgrid[0:128, 0:128]
        fold = 1 + .045 * np.sin(x * 1.05 + .5 * np.sin(y * .22)) + .02 * ((x + y) % 2 - .5) + r.uniform(-.015, .015, (128, 128)); head = (y < 32) & (x < 128); fold = np.where(head, 1 + r.uniform(-.012, .012, (128, 128)), fold)
        out[..., :3] = np.clip(out[..., :3] * fold[..., None], 0, 255); Image.fromarray(out.astype("uint8"), "RGBA").save(f); n += 1
    print(n, "skins made finer")
