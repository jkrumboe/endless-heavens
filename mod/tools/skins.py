"""Draws the skins of the sect people on the normal 64x64 player layout."""
import random
from PIL import Image
from common import A

def skin(name, robe, trim, sash, hair, face=(232, 190, 156), eyes=(40, 30, 40), beard=None, mask=None, seed=1):
    img, r = Image.new("RGBA", (64, 64)), random.Random(seed)
    def put(x, y, c, f=1.0):
        f *= r.uniform(.95, 1.05); img.putpixel((x, y), tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,))
    def box(u, v, w, h, d, paint):
        """Calls paint(face, x, y, width, height) for every pixel of a cube at u, v."""
        for f, fx, fy, fw, fh in (("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d), ("right", u, v + d, d, h), ("front", u + d, v + d, w, h), ("left", u + d + w, v + d, d, h), ("back", u + 2 * d + w, v + d, w, h)):
            for x in range(fw):
                for y in range(fh):
                    c = paint(f, x, y, fw, fh)
                    if c: put(fx + x, fy + y, c, {"back": .92, "left": .97, "right": .97}.get(f, 1))
    def head(f, x, y, w, h):
        if f == "front":
            if y <= 1 or (y == 2 and x in (0, 7)): return hair
            if mask and y >= 5: return mask
            if y == 4: return (250, 250, 250) if x in (1, 6) else eyes if x in (2, 5) else face
            if y == 3 and x in (1, 2, 5, 6): return hair
            if beard and (y == 7 or (y == 6 and x not in (3, 4))): return beard
            if y == 6 and x in (3, 4): return tuple(v * .8 for v in face)
            return face
        if f == "bottom": return beard or face
        return hair if y < 6 or f in ("top", "back") else face
    def hat(f, x, y, w, h):
        if f == "top": return trim if 3 <= x <= 4 and 3 <= y <= 4 else hair if 2 <= x <= 5 and 2 <= y <= 5 else None  # top knot with its pin
        if f == "back": return hair if y < 8 and 1 <= x <= 6 else None
        if f == "front": return trim if y == 2 else (beard if beard and y == 7 and 2 <= x <= 5 else None)
        return trim if y == 2 else None
    dark = tuple(v * .72 for v in robe)
    def body(f, x, y, w, h):
        if y in (7, 8): return sash
        if f == "front" and y < 7:
            if x == 3 + (y > 3) - (y < 1) or x == 4 - (y > 5): return trim
            if y < 3 and 3 <= x <= 4: return (240, 236, 226)
        return robe if (x + y) % 7 else dark
    def jacket(f, x, y, w, h):
        if f == "front" and y > 8: return trim if x in (3, 4) else robe
        if f == "front" and y in (7, 8) and x == 5: return trim
        if y == 0 and f != "front": return trim
        return robe if y > 8 and f in ("back", "left", "right") else None
    def leg(f, x, y, w, h): return (38, 34, 40) if y >= 9 else dark if f != "bottom" else (28, 24, 28)
    def skirt(f, x, y, w, h):
        if f in ("top", "bottom") or y > 9: return None
        return trim if y == 9 else robe if y or f == "back" else robe
    def arm(f, x, y, w, h): return face if y >= 10 or f == "bottom" else robe if (x + y) % 6 else dark
    def sleeve(f, x, y, w, h): return None if f in ("top", "bottom") or y < 4 or y > 9 else trim if y == 9 else robe
    box(0, 0, 8, 8, 8, head); box(32, 0, 8, 8, 8, hat)
    box(16, 16, 8, 12, 4, body); box(16, 32, 8, 12, 4, jacket)
    for u, v in ((0, 16), (16, 48)): box(u, v, 4, 12, 4, leg)
    for u, v in ((0, 32), (0, 48)): box(u, v, 4, 12, 4, skirt)
    for u, v in ((40, 16), (32, 48)): box(u, v, 4, 12, 4, arm)
    for u, v in ((40, 32), (48, 48)): box(u, v, 4, 12, 4, sleeve)
    img.save(A + f"textures/entity/{name}.png")

def run():
    WHITE = (232, 232, 236)
    skin("merchant", (196, 140, 40), (110, 30, 36), (110, 30, 36), (60, 44, 34), beard=(70, 52, 40), seed=9)
    skin("azure_cloud", (196, 222, 242), (62, 116, 184), (62, 116, 184), (34, 28, 34))
    skin("azure_cloud_elder", (236, 242, 248), (66, 128, 200), (214, 176, 84), WHITE, beard=WHITE, seed=2)
    skin("thousand_shadows", (58, 50, 82), (128, 98, 184), (30, 26, 42), (26, 22, 34), mask=(36, 32, 50), eyes=(150, 90, 220), seed=3)
    skin("thousand_shadows_elder", (44, 38, 60), (176, 150, 224), (120, 90, 176), (150, 146, 164), mask=(28, 24, 40), eyes=(190, 120, 250), seed=4)
    skin("iron_mountain", (92, 98, 108), (176, 122, 60), (120, 84, 44), (40, 32, 28), face=(206, 160, 122), beard=(44, 34, 30), seed=7)
    skin("iron_mountain_elder", (60, 64, 74), (214, 168, 84), (150, 102, 48), (170, 166, 162), face=(200, 154, 118), beard=(170, 166, 162), seed=8)
    skin("hundred_herbs", (232, 240, 224), (98, 158, 84), (98, 158, 84), (52, 38, 32), seed=10)
    skin("hundred_herbs_elder", (112, 160, 100), (244, 240, 214), (200, 164, 90), WHITE, beard=WHITE, seed=11)
    skin("nine_heavens", (246, 244, 236), (222, 178, 78), (222, 178, 78), (40, 34, 44), eyes=(120, 90, 30), seed=13)
    skin("nine_heavens_elder", (232, 196, 104), (250, 248, 240), (250, 248, 240), WHITE, beard=WHITE, eyes=(150, 110, 30), seed=14)
    for i, (robe, trim) in enumerate((((230, 230, 234), (120, 124, 140)), ((178, 58, 56), (238, 214, 170)), ((74, 122, 190), (232, 238, 246)), ((82, 150, 84), (236, 240, 214)), ((122, 86, 176), (230, 216, 244)), ((206, 164, 68), (96, 44, 36)))):
        skin(f"disciple_{i}", robe, trim, trim, ((34, 28, 34), (60, 42, 32), (28, 24, 30))[i % 3], seed=20 + i)
    HAIR = ((34, 28, 34), (60, 42, 32), (28, 24, 30), (150, 146, 150), (84, 56, 36))
    for i, (robe, trim, sash) in enumerate((((146, 112, 76), (92, 66, 44), (70, 50, 36)), ((72, 104, 150), (224, 224, 230), (40, 56, 90)), ((184, 58, 62), (240, 206, 130), (110, 30, 40)), ((112, 142, 96), (232, 228, 200), (66, 88, 60)), ((214, 150, 166), (250, 240, 236), (168, 74, 100)),
                                            ((120, 118, 124), (70, 66, 72), (50, 46, 52)), ((222, 214, 196), (120, 90, 60), (150, 60, 48)), ((206, 132, 48), (96, 44, 36), (96, 44, 36)), ((100, 76, 140), (220, 204, 236), (60, 44, 92)), ((66, 132, 134), (226, 238, 230), (40, 78, 84)))):
        skin(f"citizen_{i}", robe, trim, sash, HAIR[i % 5], beard=HAIR[i % 5] if i in (0, 3, 5) else None, seed=40 + i)
    skin("city_guard", (96, 34, 36), (150, 154, 162), (52, 48, 54), (46, 44, 50), beard=(40, 32, 34), seed=60)
    skin("heaven_guard", (236, 230, 212), (222, 178, 78), (222, 178, 78), (196, 160, 80), eyes=(120, 90, 30), seed=61)
    # People of the story
    skin("stranger", (70, 58, 58), (196, 150, 70), (40, 30, 32), (88, 82, 88), eyes=(60, 150, 120), seed=80)
    skin("court_agent", (28, 26, 34), (120, 116, 128), (16, 14, 20), (18, 16, 22), face=(238, 236, 230), eyes=(20, 18, 24), mask=(238, 236, 230), seed=81)
    skin("regent", (14, 12, 20), (210, 206, 220), (60, 50, 90), (226, 224, 232), face=(22, 20, 30), eyes=(236, 232, 255), mask=(14, 12, 20), seed=82)
    skin("young_master", (244, 238, 226), (196, 40, 62), (226, 180, 84), (26, 22, 28), eyes=(90, 40, 40), seed=83)
    skin("house_guard", (124, 26, 44), (226, 180, 84), (40, 28, 32), (30, 26, 28), eyes=(40, 30, 30), seed=84)
    skin("steward", (86, 30, 48), (226, 180, 84), (30, 24, 30), (120, 112, 112), beard=(120, 112, 112), seed=85)
    skin("bandit_chief", (150, 92, 34), (34, 26, 22), (34, 26, 22), (46, 30, 22), face=(204, 150, 110), beard=(46, 30, 22), seed=86)
    skin("storyteller", (96, 108, 126), (214, 206, 186), (60, 66, 80), (206, 204, 208), eyes=(226, 228, 232), beard=(206, 204, 208), seed=87)
    skin("elder", (128, 116, 96), (84, 70, 54), (84, 70, 54), (222, 222, 226), beard=(222, 222, 226), seed=88)
    skin("healer", (206, 222, 206), (74, 128, 96), (74, 128, 96), (44, 34, 34), seed=89)
    skin("pedlar", (142, 104, 62), (74, 104, 96), (52, 40, 30), (70, 50, 36), beard=(70, 50, 36), seed=90)
    skin("herald", (214, 74, 40), (250, 214, 110), (46, 70, 130), (36, 28, 30), seed=91)
    skin("lamplighter", (180, 118, 40), (250, 222, 140), (112, 40, 32), (76, 48, 32), seed=92)
    skin("beggar", (104, 92, 78), (72, 62, 52), (120, 60, 40), (176, 172, 170), beard=(176, 172, 170), face=(214, 170, 134), eyes=(210, 160, 40), seed=93)
    skin("innkeeper", (164, 66, 74), (240, 232, 214), (240, 232, 214), (62, 42, 34), seed=94)
    skin("challenger", (52, 72, 104), (206, 206, 214), (150, 50, 44), (30, 26, 32), seed=95)
    skin("orphan", (138, 118, 88), (96, 78, 56), (150, 70, 50), (52, 38, 30), seed=96)
    skin("fortune_teller", (78, 50, 112), (232, 196, 96), (40, 28, 62), (150, 140, 156), eyes=(140, 90, 200), seed=97)
    skin("monk", (210, 120, 40), (150, 66, 28), (120, 50, 28), (226, 184, 150), seed=62)
    skin("gate_guardian", (44, 42, 54), (224, 176, 70), (224, 176, 70), (34, 32, 42), face=(120, 118, 130), eyes=(255, 214, 80), mask=(70, 68, 82), seed=12)
    skin("crimson_moon", (126, 24, 34), (30, 22, 28), (30, 22, 28), (24, 18, 22), face=(224, 196, 182), eyes=(200, 30, 30), seed=5)
    skin("crimson_moon_elder", (54, 14, 22), (206, 44, 50), (206, 44, 50), (196, 186, 190), face=(214, 190, 182), eyes=(230, 30, 30), beard=(196, 186, 190), seed=6)
    # Those who rule: darker, richer cloth than their elders
    skin("azure_cloud_master", (34, 84, 160), (236, 242, 250), (226, 184, 90), (226, 230, 238), beard=(226, 230, 238), eyes=(60, 130, 210), seed=70)
    skin("thousand_shadows_master", (30, 22, 48), (196, 170, 236), (142, 100, 206), (214, 210, 226), mask=(236, 230, 242), eyes=(206, 120, 255), seed=71)
    skin("crimson_moon_master", (110, 12, 26), (24, 14, 20), (222, 176, 80), (22, 16, 20), face=(226, 206, 198), eyes=(255, 40, 40), seed=72)
    skin("iron_mountain_master", (44, 46, 56), (222, 160, 78), (150, 62, 40), (56, 44, 38), face=(196, 146, 108), beard=(56, 44, 38), seed=73)
    skin("hundred_herbs_master", (244, 246, 232), (92, 154, 86), (226, 130, 160), (76, 54, 44), eyes=(70, 130, 70), seed=74)
    skin("nine_heavens_master", (250, 246, 236), (236, 188, 76), (190, 60, 44), (240, 238, 232), beard=(240, 238, 232), eyes=(210, 150, 30), seed=75)
    skin("city_lord", (150, 28, 30), (240, 194, 84), (240, 194, 84), (34, 28, 34), beard=(34, 28, 34), seed=76)
