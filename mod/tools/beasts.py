"""Shapes and textures of the spirit beasts. The game reads the same shapes (see BeastModel)."""
import math, random, zlib
from PIL import Image
import numpy as np
from common import A, write_json
import finer

def clamp(v): return max(0, min(255, int(v)))
def mix(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

class Beast:
    def __init__(self, name, size, paint):
        self.name, self.size, self.paint, self.parts = name, size, paint, []
        self.img = Image.new("RGBA", (size[0] * 2, size[1] * 2))      # two pixels of the picture on one of the shape
        self.x = self.y = self.row = 0
        self.rng = random.Random(zlib.crc32(name.encode()))

    def part(self, name, pivot, *cubes, rot=(0, 0, 0)):
        """Each cube is (x, y, z, width, height, depth, kind). The kind tells paint() what it is."""
        out = []
        for x, y, z, w, h, d, kind in cubes:
            tw, th = 2 * (w + d), h + d
            if self.x + tw > self.size[0]: self.x, self.y, self.row = 0, self.y + self.row, 0
            u, v = self.x, self.y
            assert v + th <= self.size[1], self.name + ": texture is full"
            self.x += tw; self.row = max(self.row, th)
            for face, fx, fy, fw, fh in (("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d), ("right", u, v + d, d, h), ("front", u + d, v + d, w, h), ("left", u + d + w, v + d, d, h), ("back", u + 2 * d + w, v + d, w, h)):
                img = np.zeros((fh, fw, 3))
                for px in range(fw):
                    for py in range(fh):
                        c = self.paint(kind, face, px, py, fw, fh, self.rng)
                        shade = {"top": 1.05, "bottom": .8, "front": 1, "back": .92, "left": .96, "right": .96}[face] * (1 - .12 * (py / max(1, fh - 1)) * (face not in ("top", "bottom"))) + self.rng.uniform(-.02, .02)
                        img[py, px] = [clamp(k * shade) for k in c[:3]]
                hard = kind in ("plate", "horn", "tusk", "shell", "scale", "beak", "claw", "gold", "star", "crystal"); fine = finer.fur(img, zlib.crc32(f"{self.name}{len(self.parts)}{face}{px}{u}{v}".encode()), "hard" if hard else "fur"); self.img.paste(Image.fromarray(fine.astype("uint8")), (fx * 2, fy * 2))
            out.append([u, v, x, y, z, w, h, d])
        self.parts.append({"name": name, "pivot": pivot, "rotation": [round(math.radians(r), 4) for r in rot], "cubes": out})

    def save(self):
        write_json(A + f"beast_models/{self.name}.json", {"texture": self.size, "parts": self.parts})
        self.img.save(A + f"textures/entity/{self.name}.png")

    def legs(self, x, y, front, back, w, h, d, low="leg"):
        for n, sx, z in (("front_left", x, front), ("front_right", -x, front), ("back_left", x, back), ("back_right", -x, back)):
            self.part("leg_" + n, [sx, y, z], (-w / 2, 0, -d / 2, w, h, d, "leg"))

def eyes(face, px, py, w, h, row, color, white=(250, 250, 250), dark=(24, 22, 30)):
    """Two eyes on the front of a head, or None."""
    if face != "front" or py not in (row, row + 1): return None
    for inner, sign in ((w // 2 - 2, 1), (w - w // 2 + 1, -1)):
        if px == inner: return dark if py == row else color
        if px == inner - sign: return color if py == row else dark
    return None

def fox():
    W, O, C, D = (246, 240, 230), (232, 122, 62), (92, 214, 232), (60, 44, 52)
    def paint(k, f, x, y, w, h, r):
        if k == "head": return eyes(f, x, y, w, h, 2, C) or (O if f == "front" and y == 0 and w // 2 - 1 <= x <= w // 2 else W if f != "top" else mix(W, O, .55 if (x + y) % 3 == 0 else .1))
        if k == "snout": return D if f == "front" and y == 0 and x == 1 else W
        if k == "ear": return D if y == 0 else mix(W, O, .8) if f == "front" else W
        if k == "leg": return D if y >= h - 2 else W
        if k == "tail": t = (y if f in ("top", "bottom") else x if f == "right" else w - 1 - x) / max(1, (h if f in ("top", "bottom") else w) - 1); return mix(W, O, .15) if t > .4 else mix(O, C, .7 if t < .2 else .0) if f in ("top", "bottom", "left", "right") else C if f == "back" else W
        return mix(W, O, .75) if f == "top" and abs(x - w / 2 + .5) < 1.2 else W
    b = Beast("spirit_fox", [64, 128], paint)
    b.part("body", [0, 15.5, 0], (-3, -3, -6, 6, 6, 12, "body"), (-3.5, -3.5, -6.5, 7, 6, 4, "body"))
    b.part("head", [0, 12.5, -6], (-4, -4, -5, 8, 6, 6, "head"), (-1.5, -.5, -8, 3, 2, 3, "snout"), (-4, -7, -2, 3, 3, 1, "ear"), (1, -7, -2, 3, 3, 1, "ear"))
    b.legs(2, 18, -4, 5, 2, 6, 2)
    order = [(0, 20)] + [(s * a, p) for a, p in ((22, 32), (42, 24), (30, 58), (58, 44)) for s in (1, -1)]
    for i, (yaw, up) in enumerate(order): b.part(f"tail{i}", [0, 13.5, 5.5], (-1.5, -1.5, 0, 3, 3, 11, "tail"), rot=(up, yaw, 0))
    return b

def tiger():
    P, S, C, R = (222, 230, 234), (44, 54, 68), (96, 226, 214), (188, 120, 128)
    def stripe(a, x, y): return (a + int(1.6 * math.sin(y * 1.1 + x * .2))) % 5 == 0
    def paint(k, f, x, y, w, h, r):
        if k == "head":
            e = eyes(f, x, y, w, h, 3, C)
            if e: return e
            if f == "front" and ((x == w // 2 and y <= 2) or (y in (0, 2) and abs(x - w // 2) <= 1)): return S  # the mark of the king
            return S if f in ("left", "right", "top") and stripe(x if f != "top" else y, y, x) else P
        if k == "snout": return R if f == "front" and y == 0 and 1 <= x <= w - 2 else (250, 250, 250)
        if k == "ear": return S if y == 0 else P
        if k == "leg": return S if y in (1, 4) and f != "front" else (250, 250, 250) if y >= h - 2 else P
        if k == "tail": return S if (y if f in ("top", "bottom") else x) % 4 < 1 or f == "back" else P
        if f == "bottom": return (250, 250, 250)
        return S if (stripe(x, y, y) if f in ("left", "right") else stripe(y, x, x)) and not (f in ("left", "right") and y > h - 2) else P
    b = Beast("mist_tiger", [128, 64], paint)
    b.part("body", [0, 11, 0], (-5, -4.5, -10, 10, 9, 20, "body"))
    b.part("head", [0, 8.5, -10], (-4.5, -5, -6, 9, 8, 7, "head"), (-2.5, -.5, -9, 5, 3, 3, "snout"), (-5, -7, -3, 3, 3, 1, "ear"), (2, -7, -3, 3, 3, 1, "ear"))
    b.legs(3, 15, -7, 7.5, 4, 9, 4)
    b.part("tail0", [0, 8, 9.5], (-1, -1, 0, 2, 2, 13, "tail"), rot=(-28, 0, 0))
    return b

def boar():
    B, M, I, D, T = (104, 78, 62), (66, 48, 42), (150, 160, 170), (92, 102, 114), (236, 226, 200)
    def paint(k, f, x, y, w, h, r):
        if k == "plate": return mix(I, D, .8 if x in (0, w - 1) or y in (0, h - 1) else .1 if (x + y) % 4 else .45)
        if k == "tusk": return T
        if k == "head": return eyes(f, x, y, w, h, 2, (240, 150, 40), dark=(20, 14, 14)) or (I if f == "top" and y > 2 else mix(B, M, r.random() * .6))
        if k == "snout": return (150, 96, 96) if f == "front" and not (y == 1 and x in (1, w - 2)) else (40, 26, 26) if f == "front" else mix(B, M, .4)
        if k == "ear": return M
        if k == "leg": return D if y >= h - 2 else M
        if k == "tail": return M
        return mix(B, M, r.random() * .7 + (.3 if f == "bottom" else 0))
    b = Beast("ironback_boar", [128, 96], paint)
    b.part("body", [0, 12, 0], (-6, -6, -9, 12, 11, 18, "body"), (-6.5, -7.5, -8, 13, 4, 5, "plate"), (-6.5, -7, -2.5, 13, 4, 5, "plate"), (-6.5, -6.6, 3, 13, 4, 5, "plate"))
    b.part("head", [0, 11.5, -9], (-4.5, -4, -7, 9, 8, 7, "head"), (-2.5, 0, -10, 5, 4, 3, "snout"), (2.6, -1, -10.5, 1, 4, 1, "tusk"), (-3.6, -1, -10.5, 1, 4, 1, "tusk"), (-5.5, -6, -3, 3, 3, 1, "ear"), (2.5, -6, -3, 3, 3, 1, "ear"))
    b.legs(3.6, 17, -6, 6, 4, 7, 4)
    b.part("tail0", [0, 9, 9], (-1, 0, 0, 2, 5, 1, "tail"), rot=(14, 0, 0))
    return b

def qilin():
    J, L, G, M, D = (58, 150, 134), (120, 208, 186), (240, 204, 104), (238, 120, 72), (34, 78, 84)
    def paint(k, f, x, y, w, h, r):
        if k == "horn": return mix(G, (255, 250, 220), y / max(1, h - 1) * .4)
        if k == "mane": return mix(M, G, .7 if (x * 3 + y) % 4 == 0 else r.random() * .3)
        if k == "head": return eyes(f, x, y, w, h, 1, G, dark=(20, 30, 40)) or (G if f == "top" and abs(x - w / 2 + .5) < 1 else mix(J, L, .3))
        if k == "snout": return D if f == "front" and y == 1 and x in (0, w - 1) else mix(J, L, .7)
        if k == "ear": return J
        if k == "leg": return G if y == h - 3 else D if y >= h - 2 else mix(J, L, .25 if (x + y) % 2 else .5)
        if k == "tail": return mix(M, G, (y if f in ("top", "bottom") else 0) / 14)
        if f == "bottom": return mix(L, G, .6)
        scale = (x + (y // 2 % 2) * 2) % 4 == 0 or y % 2 == 0 and (x + (y // 2 % 2) * 2) % 4 == 1   # overlapping scales
        return mix(J, D, .45) if scale else mix(J, L, .15 + .4 * r.random())
    b = Beast("qilin", [128, 96], paint)
    b.part("body", [0, 8, 0], (-4, -5, -8, 8, 9, 16, "body"), (-1, -7, -8, 2, 2, 15, "mane"))
    b.part("neck", [0, 5.5, -6], (-2, -9, -2.5, 4, 11, 5, "body"), (-1, -10, 2, 2, 11, 2, "mane"), rot=(22, 0, 0))
    b.part("head", [0, -2, -9], (-2.5, -4, -5, 5, 5, 7, "head"), (-2, -2, -9, 4, 3, 4, "snout"), (-3.5, -9, -1, 1, 6, 1, "horn"), (2.5, -9, -1, 1, 6, 1, "horn"),
           (-4.5, -11, 0, 1, 4, 1, "horn"), (3.5, -11, 0, 1, 4, 1, "horn"), (-3.5, -7, -3, 1, 1, 2, "horn"), (2.5, -7, -3, 1, 1, 2, "horn"), (-4, -4, 0, 2, 2, 1, "ear"), (2, -4, 0, 2, 2, 1, "ear"), (-1, 1, -8, 2, 3, 1, "mane"))
    b.legs(2.4, 12, -5.5, 6, 3, 12, 3)
    b.part("tail0", [0, 4, 7.5], (-1.5, -1.5, 0, 3, 3, 12, "tail"), rot=(-42, 0, 0))
    return b

def run():
    for make in (fox, tiger, boar, qilin): make().save()
