"""The six great families: their signs, their clothes, their banners, and the altar of their ancestors. Texts are in clan_texts.py, their manors in estates.py."""
import math, random
from PIL import Image, ImageDraw
from weapons import mul, mix
import emblems
from emblems import GOLD, SILVER, blade

IDS = ("shen", "du", "guan", "ye", "jin", "lu")
# cloth, second cloth, metal, jewel: as in regalia.py. The banners use the same colours.
LOOKS = {"shen": ((232, 240, 228), (72, 146, 104), (214, 178, 92), (240, 130, 160)), "du": ((52, 34, 74), (132, 84, 186), (170, 160, 190), (140, 240, 120)),
         "guan": ((112, 58, 32), (52, 46, 48), (226, 140, 62), (255, 180, 70)), "ye": ((206, 220, 236), (60, 84, 120), (206, 216, 230), (150, 214, 255)),
         "jin": ((196, 142, 38), (120, 28, 34), (250, 208, 96), (255, 90, 80)), "lu": ((38, 58, 118), (226, 222, 206), (204, 186, 132), (120, 180, 255))}

# --- Signs ---
def shen(s, frame=True):
    """A gourd between nine needles."""
    if frame: s.frame((34, 96, 70), GOLD, (150, 214, 160))
    for i in range(9):
        a = math.radians(18 + i * 18); x, y = math.cos(a), math.sin(a); s.line([(x * .3, y * .3 - .2), (x * .84, y * .84 - .2)], SILVER, .022); s.disc(x * .84, y * .84 - .2, .034, (244, 214, 120))
    c = (238, 176, 82); s.disc(0, -.3, .36, mul(c, .6)); s.disc(0, -.3, .335, c); s.disc(0, .1, .24, mul(c, .6)); s.disc(0, .1, .215, mul(c, 1.06)); s.poly([(-.13, -.1), (.13, -.1), (.13, .02), (-.13, .02)], c)
    s.disc(-.12, -.2, .08, (255, 224, 150)); s.disc(-.08, .17, .05, (255, 230, 170)); s.poly([(-.05, .28), (.05, .28), (.1, .46), (.0, .44)], (116, 80, 44)); s.line([(-.23, -.06), (.23, -.06)], (196, 44, 52), .06); s.line([(.16, -.06), (.32, -.3)], (196, 44, 52), .04); s.line([(.16, -.06), (.22, -.36)], (196, 44, 52), .04)

def du(s, frame=True):
    """A snake that has rolled itself up around a drop."""
    if frame: s.frame((32, 18, 50), (150, 128, 190), (104, 58, 150))
    pts = [(math.cos(t) * (.2 + t * .036) , math.sin(t) * (.2 + t * .036) - .06) for t in [q * .06 for q in range(18, 210)]]
    for k, (x, y) in enumerate(pts): w = .025 + .075 * min(1, k / 50); s.disc(x, y, w + .02, (26, 48, 30))
    for k, (x, y) in enumerate(pts): w = .025 + .075 * min(1, k / 50); s.disc(x, y, w, (104, 196, 84) if k // 5 % 2 else (74, 156, 70))
    x, y = pts[-1]; s.poly([(x - .14, y + .1), (x + .02, y + .19), (x + .2, y + .06), (x + .2, y - .06), (x + .02, y - .15), (x - .14, y - .1)], (26, 48, 30)); s.poly([(x - .12, y + .08), (x + .02, y + .15), (x + .17, y + .04), (x + .17, y - .04), (x + .02, y - .11), (x - .12, y - .08)], (122, 214, 92))
    s.disc(x + .05, y + .06, .03, (255, 220, 70)); s.line([(x + .17, y), (x + .3, y - .02), (x + .36, y + .04)], (232, 60, 80), .022); s.line([(x + .3, y - .02), (x + .37, y - .07)], (232, 60, 80), .022)
    s.poly([(0, .16), (.09, -.04), (.07, -.13), (0, -.17), (-.07, -.13), (-.09, -.04)], (190, 120, 255)); s.disc(-.025, -.07, .025, (240, 220, 255))

def guan(s, frame=True):
    """A hammer over an anvil, and what flies when they meet."""
    if frame: s.frame((66, 32, 20), (222, 140, 64), (160, 78, 36))
    for i in range(11): a = math.radians(i * 18); x, y = math.cos(a), math.sin(a); r = .84 if i % 2 else .66; s.poly([(x * .2 - y * .05, y * .2 + x * .05 - .1), (x * r, y * r - .1), (x * .2 + y * .05, y * .2 - x * .05 - .1)], (255, 206, 96) if i % 2 else (244, 140, 52))
    iron = (86, 92, 106); s.poly([(-.62, -.12), (.44, -.12), (.44, -.3), (.2, -.34), (.18, -.5), (.4, -.6), (.4, -.68), (-.4, -.68), (-.4, -.6), (-.18, -.5), (-.2, -.34), (-.4, -.3)], mul(iron, .55)); s.poly([(-.58, -.14), (.41, -.14), (.41, -.2), (-.46, -.2)], mul(iron, 1.7)); s.poly([(-.46, -.2), (.41, -.2), (.41, -.28), (.16, -.33), (.14, -.52), (.34, -.61), (-.34, -.61), (-.14, -.52), (-.16, -.33), (-.36, -.28)], iron)
    s.paste(blade("mountain_heart"), .02, .26, 1.1, 34)

def ye(s, frame=True):
    """A leaf whose veins are swords."""
    if frame: s.frame((42, 62, 92), SILVER, (150, 180, 214))
    side = [(0, .8), (.2, .6), (.38, .3), (.42, .02), (.32, -.28), (.12, -.5), (0, -.58)]
    s.poly([(x * 1.08, y * 1.04) for x, y in side] + [(-x * 1.08, y * 1.04) for x, y in side[::-1]], (36, 84, 78)); s.poly(side + [(0, .8)], (96, 176, 144)); s.poly([(-x, y) for x, y in side] + [(0, .8)], (128, 206, 168))
    for q in (-1, 1):
        for y, l in ((-.24, .26), (-.02, .31), (.2, .26), (.4, .17)): s.poly([(0, y - .03), (q * l, y + l * .72), (0, y + .05)], (232, 244, 250))
    s.poly([(-.05, -.5), (-.05, .6), (0, .74), (.05, .6), (.05, -.5)], (214, 226, 240)); s.poly([(0, -.5), (0, .74), (.05, .6), (.05, -.5)], (150, 170, 196)); s.poly([(-.2, -.5), (.2, -.5), (.16, -.58), (-.16, -.58)], GOLD); s.poly([(-.035, -.58), (.035, -.58), (.035, -.78), (-.035, -.78)], (70, 48, 44)); s.disc(0, -.8, .05, GOLD)

def jin(s, frame=True):
    """A shoe of gold on a wave of coins."""
    if frame: s.frame((110, 24, 30), GOLD, (196, 62, 52))
    for x, y in ((-.44, -.44), (0, -.5), (.44, -.44), (-.22, -.28), (.22, -.28)): s.disc(x, y, .22, mul(GOLD, .5)); s.disc(x, y, .2, mul(GOLD, .92)); s.ring(x, y, .17, mul(GOLD, .7), .02); s.poly([(x - .06, y - .06), (x + .06, y - .06), (x + .06, y + .06), (x - .06, y + .06)], (110, 24, 30))
    g = (252, 208, 88); s.poly([(-.66, .42), (-.4, .2), (.4, .2), (.66, .42), (.5, -.06), (.26, -.2), (-.26, -.2), (-.5, -.06)], mul(g, .55)); s.poly([(-.6, .36), (-.38, .16), (.38, .16), (.6, .36), (.46, -.04), (.24, -.16), (-.24, -.16), (-.46, -.04)], g); s.poly([(-.38, .16), (.38, .16), (.24, .04), (-.24, .04)], mul(g, .74))
    s.disc(0, .24, .22, mul(g, .6)); s.disc(0, .24, .195, mul(g, 1.08)); s.disc(-.06, .3, .06, (255, 246, 206))
    for a in range(0, 360, 45): x, y = math.cos(math.radians(a)), math.sin(math.radians(a)); s.poly([(x * .02 - y * .015 - .4, y * .02 + x * .015 + .6), (x * .11 - .4, y * .11 + .6), (x * .02 + y * .015 - .4, y * .02 - x * .015 + .6)], (255, 246, 206))

def lu(s, frame=True):
    """A brush in the middle of eight signs."""
    if frame: s.frame((20, 32, 76), (206, 188, 134), (72, 106, 186))
    paper = (238, 230, 204)
    for i in range(8):
        a = math.radians(i * 45 + 22.5); x, y = math.cos(a), math.sin(a)
        for k in range(3):
            r = .52 + k * .1; w = .15; p = [(x * r - y * t, y * r + x * t) for t in (-w, -.03, .03, w)]
            if i >> k & 1: s.line(p[:2], paper, .045); s.line(p[2:], paper, .045)
            else: s.line([p[0], p[3]], paper, .045)
    s.disc(0, 0, .42, (206, 188, 134)); s.disc(0, 0, .39, (238, 230, 204)); s.line([(-.26, -.12), (-.1, -.24), (.06, -.2), (.2, -.26)], (24, 28, 50), .05)
    s.poly([(.34, .5), (.42, .44), (-.02, -.04), (-.09, .03)], (150, 44, 44)); s.poly([(-.02, -.04), (-.09, .03), (-.13, 0), (-.06, -.08)], GOLD); s.poly([(-.13, 0), (-.06, -.08), (-.1, -.15), (-.2, -.22), (-.17, -.08)], (24, 28, 50))

NAMES = {"shen": ("Emblem of House Shen", "Emblem des Hauses Shen"), "du": ("Emblem of House Du", "Emblem des Hauses Du"), "guan": ("Emblem of House Guan", "Emblem des Hauses Guan"),
         "ye": ("Emblem of House Ye", "Emblem des Hauses Ye"), "jin": ("Emblem of House Jin", "Emblem des Hauses Jin"), "lu": ("Emblem of House Lu", "Emblem des Hauses Lu")}
emblems.SIGNS.update({f.__name__: f for f in (shen, du, guan, ye, jin, lu)})

# --- Clothes ---
def skins():
    from skins import skin, woman
    BLACK, BROWN, GRAY, WHITE = (36, 28, 34), (74, 48, 36), (158, 154, 160), (226, 226, 230)
    # the people, their steward, whoever leads them, and whoever will
    skin("shen_clan", (214, 228, 212), (72, 146, 104), (72, 146, 104), BLACK, seed=300); woman("shen_clan_woman", (224, 238, 224), (72, 146, 104), (72, 146, 104), BLACK, "knot", flower=(240, 130, 160), seed=301)
    skin("shen_steward", (92, 138, 108), (232, 240, 228), (52, 88, 66), GRAY, beard=GRAY, seed=302); skin("shen_patriarch", (244, 248, 238), (72, 146, 104), (214, 178, 92), WHITE, beard=WHITE, eyes=(60, 130, 90), seed=303)
    woman("shen_heir_woman", (244, 250, 244), (60, 150, 104), (214, 178, 92), BLACK, "long", eyes=(50, 130, 90), flower=(240, 130, 160), seed=304)
    skin("du_clan", (62, 42, 86), (132, 84, 186), (30, 22, 40), BLACK, eyes=(96, 150, 70), seed=310); woman("du_clan_woman", (74, 48, 104), (150, 110, 200), (30, 22, 40), BLACK, "bun", eyes=(96, 150, 70), flower=(140, 220, 110), seed=311)
    skin("du_steward", (44, 34, 58), (108, 156, 82), (108, 156, 82), GRAY, eyes=(96, 150, 70), beard=GRAY, face=(214, 186, 160), seed=312); skin("du_patriarch", (34, 22, 50), (150, 104, 210), (120, 190, 90), (196, 190, 206), beard=(196, 190, 206), eyes=(120, 200, 80), face=(214, 190, 170), seed=313)
    skin("du_heir", (86, 50, 132), (140, 226, 110), (30, 22, 40), (30, 24, 40), eyes=(110, 200, 80), face=(238, 212, 192), seed=314)
    skin("guan_clan", (132, 74, 44), (58, 50, 50), (58, 50, 50), BROWN, face=(214, 164, 126), seed=320); woman("guan_clan_woman", (158, 90, 52), (58, 50, 50), (58, 50, 50), BROWN, "bun", face=(228, 184, 150), flower=(255, 180, 70), seed=321)
    skin("guan_steward", (74, 60, 56), (226, 140, 62), (120, 62, 34), GRAY, beard=GRAY, face=(208, 160, 122), seed=322); skin("guan_patriarch", (92, 40, 26), (240, 160, 72), (40, 34, 36), (70, 54, 46), beard=(70, 54, 46), face=(202, 150, 112), seed=323)
    skin("guan_heir", (176, 78, 36), (250, 196, 96), (52, 44, 46), BROWN, face=(222, 172, 132), eyes=(110, 60, 30), seed=324)
    skin("ye_clan", (188, 202, 220), (60, 84, 120), (60, 84, 120), BLACK, seed=330); woman("ye_clan_woman", (204, 216, 232), (60, 84, 120), (60, 84, 120), BLACK, "long", flower=(150, 214, 255), seed=331)
    skin("ye_steward", (86, 104, 130), (222, 230, 240), (44, 58, 84), GRAY, seed=332); skin("ye_patriarch", (232, 238, 246), (48, 70, 106), (150, 170, 196), WHITE, beard=WHITE, eyes=(70, 110, 160), seed=333)
    skin("ye_heir", (240, 244, 250), (44, 72, 116), (30, 40, 62), (22, 22, 30), eyes=(60, 100, 160), face=(240, 208, 180), seed=334)
    skin("jin_clan", (188, 132, 40), (120, 28, 34), (120, 28, 34), BLACK, seed=340); woman("jin_clan_woman", (206, 152, 58), (130, 32, 38), (130, 32, 38), BLACK, "twins", flower=(255, 90, 80), seed=341)
    skin("jin_steward", (118, 30, 36), (244, 200, 92), (244, 200, 92), (64, 48, 38), beard=(64, 48, 38), seed=342); skin("jin_patriarch", (222, 168, 54), (140, 26, 32), (140, 26, 32), GRAY, beard=GRAY, face=(238, 196, 160), seed=343)
    woman("jin_heir_woman", (240, 196, 84), (168, 30, 40), (168, 30, 40), (40, 26, 30), "bun", eyes=(120, 60, 30), flower=(255, 80, 80), seed=344)
    skin("lu_clan", (52, 74, 138), (226, 222, 206), (226, 222, 206), BLACK, seed=350); woman("lu_clan_woman", (68, 92, 160), (232, 228, 212), (232, 228, 212), BLACK, "knot", flower=(120, 180, 255), seed=351)
    skin("lu_steward", (208, 204, 188), (38, 58, 118), (38, 58, 118), GRAY, beard=GRAY, seed=352); skin("lu_patriarch", (28, 42, 92), (218, 200, 146), (218, 200, 146), WHITE, beard=WHITE, eyes=(90, 130, 220), seed=353)
    skin("lu_heir", (64, 96, 186), (240, 234, 214), (24, 34, 72), (28, 26, 36), eyes=(80, 130, 230), seed=354)
    # the keepers of the frozen palace and the smiths of the fallen star
    woman("moon_keeper_woman", (196, 220, 246), (240, 248, 255), (120, 160, 216), (226, 234, 246), "long", face=(226, 230, 240), eyes=(90, 150, 240), flower=(190, 226, 255), seed=360)
    skin("star_smith", (52, 34, 36), (255, 150, 50), (150, 52, 26), (36, 26, 28), face=(150, 92, 70), eyes=(255, 190, 80), beard=(36, 26, 28), seed=361)

# --- Banners, the altar, and the stones of the secret realms ---
def blocks():
    from common import A
    from furniture import put, big
    from deco import box, el, model, states, named, tex, B, M, AXE, PICK, write_json
    K = 4
    for i, n in enumerate(IDS):                                      # sixteen wide and thirty-two high
        cloth, second, metal, jewel = LOOKS[n]; img = Image.new("RGBA", (16 * K, 32 * K)); r = random.Random(i)
        for x in range(16 * K):
            for y in range(32 * K):
                u, v = x / K, y / K; low = 29.5 - abs(u - 8) * .55 + 1.1 * math.sin(u * 2.4)
                if v > low or u < 1 or u > 15: continue
                e = min(u - 1, 15 - u, low - v); fold = .93 + .09 * math.sin(u * 1.25 + v * .07) + r.uniform(-.02, .02); c = metal if .9 < e < 1.25 else second if e < 1.25 else cloth
                if v > 21 and e > 1.6 and abs((v - 21) % 2.6 - 1.3 + .5 * math.sin(u * 1.9)) < .28: c = mix(cloth, second, .55)
                img.putpixel((x, y), tuple(max(0, min(255, int(q * fold))) for q in c) + (255,))
        e = emblems.draw(n, 128).resize((11 * K, 11 * K), Image.LANCZOS); e.putalpha(e.getchannel("A").point(lambda q: 255 if q > 120 else 0)); img.paste(e, (int(2.5 * K), 6 * K), e)
        img.save(A + f"textures/block/clan_banner_{n}.png")
        for top in (True, False):
            uv = [0, 0, 16, 8] if top else [0, 8, 16, 16]; back = [16, uv[1], 0, uv[3]]
            parts = [el((0, 0, 15), (16, 16, 15.3), {"north": {"texture": "#c", "uv": uv}, "south": {"texture": "#c", "uv": back}})]
            if top: parts += [box((-.6, 14.6, 14.2), (16.6, 15.8, 15.8), "#w"), box((-1.4, 14.3, 14), (-.4, 16, 16), "#g"), box((16.4, 14.3, 14), (17.4, 16, 16), "#g")]
            model(f"clan_banner_{n}_{'top' if top else 'low'}", {"c": f"clan_banner_{n}", "w": "wood_red", "g": "gilding", "particle": "#c"}, parts, parent="minecraft:block/block", render="cutout")
    states("clan_banner", {f"facing={f},clan={i},top={str(t).lower()}": {"model": B + f"clan_banner_{n}_{'top' if t else 'low'}", **({"y": y} if y else {})} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for i, n in enumerate(IDS) for t in (True, False)})
    named("clan_banner", "Family Banner", "Familienbanner", AXE); write_json(A + "models/item/clan_banner.json", {"parent": B + "clan_banner_shen_top", "display": {"gui": {"rotation": [0, 180, 0], "scale": [.9, .9, .9]}}})
    # rows of small boards with names on them
    img = Image.new("RGBA", (64, 64), (46, 24, 20, 255)); d = ImageDraw.Draw(img); r = random.Random(4); d.rectangle((3, 3, 60, 60), outline=(222, 176, 80, 255), width=3); d.rectangle((9, 9, 54, 54), fill=(66, 32, 26, 255))
    for y in range(13, 50, 6): d.line((32 - r.randrange(4, 9), y, 32 + r.randrange(4, 9), y), fill=(240, 200, 104, 255), width=2); d.line((32 + r.randrange(-5, 5), y - 3, 32 + r.randrange(-5, 5), y + 3), fill=(240, 200, 104, 255), width=2)
    img.save(A + "textures/block/ancestor_tablet.png")
    def tablet(x, y, z, w=2.6, h=5): return [box((x, y, z), (x + w, y + .7, z + 1.8), "#g"), el((x + .3, y + .7, z + .5), (x + w - .3, y + h, z + 1.3), {"north": {"texture": "#t", "uv": [0, 0, 16, 16]}, **{f: {"texture": "#w", "uv": [0, 0, 1, 5]} for f in ("south", "east", "west", "up")}}), box((x + .8, y + h, z + .6), (x + w - .8, y + h + .6, z + 1.2), "#g")]
    parts = [box((0, 0, 1), (16, 1.4, 16), "#c"), box((1, 1.4, 2), (15, 6, 15.4), "#w"), box((0, 6, 0), (16, 7.4, 16), "#c"), box((.6, 7.4, 8.4), (15.4, 9.4, 16), "#w"), box((1.2, 9.4, 11.8), (14.8, 11.6, 16), "#w")]
    for i in range(5): parts += tablet(.9 + i * 2.9, 7.4, 6.2, h=4)
    for i in range(4): parts += tablet(2.2 + i * 3, 9.4, 9.6, h=4.6)
    parts += tablet(5.8, 11.6, 13, 4.4, 6.6)
    parts += [box((6.6, 7.4, 1.6), (9.4, 9.2, 4.4), "#g"), *[box((x, 9.2, z), (x + .3, 12.4, z + .3), "#e", shade=False) for x, z in ((7.2, 2.6), (7.9, 3.4), (8.5, 2.4))], *[box((x, 7.4, 2), (x + 1.2, 11, 3.2), "#s") for x in (1.4, 13.4)], *[box((x + .4, 11, 2.4), (x + .8, 12.4, 2.8), "#x", shade=False) for x in (1.4, 13.4)]]
    put("ancestor_tablets", "Ancestor Tablets", "Ahnentafeln", parts, {"w": "wood_black", "c": "carved_red", "g": "gilding", "t": "ancestor_tablet", "e": "ember", "s": "silk_red", "x": "flame"})
    # a stone with a hollow for one hand, and light in its lines
    for k, (n, c, en, de) in enumerate((("strength", (255, 122, 90), "Trial Stone of Strength", "Prüfungsstein der Stärke"), ("heart", (159, 208, 255), "Trial Stone of the Heart", "Prüfungsstein des Herzens"), ("body", (255, 214, 92), "Trial Stone of the Body", "Prüfungsstein des Körpers"))):
        img = Image.new("RGBA", (32, 48)); d = ImageDraw.Draw(img); r = random.Random(20 + k)
        for x in range(32):
            for y in range(48): q = r.uniform(.88, 1.08) * (1.15 if x < 2 or y < 2 else .72 if x > 29 or y > 45 else 1); img.putpixel((x, y), tuple(int(v * q) for v in (62, 60, 78)) + (255,))
        hot = tuple(c) + (255,); pale = mul(mix(c, (255, 255, 255), .5), 1); pale = tuple(int(v) for v in pale) + (255,)
        d.ellipse((6, 6, 25, 25), outline=hot, width=2)
        if k == 0: d.line((10, 21, 21, 10), fill=pale, width=2); d.line((10, 10, 21, 21), fill=pale, width=2); d.line((9, 18, 13, 22), fill=hot, width=2); d.line((22, 18, 18, 22), fill=hot, width=2)
        elif k == 1: d.arc((10, 9, 16, 15), 170, 360, fill=pale, width=2); d.arc((15, 9, 21, 15), 180, 370, fill=pale, width=2); d.line((10, 13, 15, 21), fill=pale, width=2); d.line((21, 13, 16, 21), fill=pale, width=2)
        else: d.polygon(((17, 8), (11, 17), (15, 17), (13, 24), (21, 14), (16, 14)), fill=pale)
        for y in (30, 34, 38, 42): a = r.randrange(6, 12); d.line((a, y, 31 - a, y), fill=hot if y % 8 else pale, width=2)
        img.save(A + f"textures/block/trial_stone_{n}.png"); Image.new("RGBA", (16, 16), pale).save(A + f"textures/block/trial_light_{n}.png")
        face = {f: {"texture": "#f", "uv": [0, 0, 16, 16]} for f in ("north", "south", "east", "west")}
        put(f"trial_stone_{n}", en, de, [box((1, 0, 1), (15, 2, 15), "#s"), box((2, 2, 2), (14, 3, 14), "#g"), el((3, 3, 4), (13, 18, 12), {**face, "up": {"texture": "#s", "uv": [3, 4, 13, 12]}}), box((2.4, 18, 3.4), (13.6, 19.4, 12.6), "#g"), box((6.4, 19.4, 6.4), (9.6, 21, 9.6), "#s"), box((6.8, 22, 6.8), (9.2, 24.4, 9.2), "#l", shade=False)],
            {"f": f"trial_stone_{n}", "s": "stone_gray", "g": "gilding", "l": f"trial_light_{n}"}, PICK)
    img = Image.new("RGBA", (64, 64), (236, 230, 214, 255)); d = ImageDraw.Draw(img); r = random.Random(9)
    for x in range(64):
        for y in range(64): q = r.uniform(.95, 1.03); img.putpixel((x, y), tuple(int(v * q) for v in (228, 224, 214)) + (255,))
    for q, c in ((2, (214, 172, 84)), (10, (240, 200, 110)), (20, (214, 172, 84))): d.ellipse((q, q, 63 - q, 63 - q), outline=(*c, 255), width=3)
    for a in range(0, 360, 45): x, y = math.cos(math.radians(a)), math.sin(math.radians(a)); d.line((32 + x * 13, 32 + y * 13, 32 + x * 27, 32 + y * 27), fill=(240, 200, 110, 255), width=3)
    d.ellipse((24, 24, 39, 39), fill=(255, 236, 170, 255)); img.save(A + "textures/block/realm_heart.png"); Image.new("RGBA", (16, 16), (255, 238, 178, 255)).save(A + "textures/block/realm_light.png")
    top = {"up": {"texture": "#t", "uv": [0, 0, 16, 16]}, **{f: {"texture": "#m", "uv": [0, 0, 16, 2]} for f in ("north", "south", "east", "west", "down")}}
    petals = [el((6.6, 13.6, .6), (9.4, 14.6, 5), {f: {"texture": "#g", "uv": [0, 0, 3, 4]} for f in ("north", "south", "east", "west", "up", "down")}, {"origin": [8, 14, 8], "axis": "y", "angle": a}) for a in (-45, -22.5, 0, 22.5, 45)] + [el((6.6, 13.6, 11), (9.4, 14.6, 15.4), {f: {"texture": "#g", "uv": [0, 0, 3, 4]} for f in ("north", "south", "east", "west", "up", "down")}, {"origin": [8, 14, 8], "axis": "y", "angle": a}) for a in (-45, -22.5, 0, 22.5, 45)]
    put("realm_heart", "Heart of the Realm", "Herz des Reiches", [box((0, 0, 0), (16, 3, 16), "#m"), box((2, 3, 2), (14, 10, 14), "#m"), box((1.4, 5.4, 1.4), (14.6, 7, 14.6), "#g"), el((0, 10, 0), (16, 13.6, 16), top), *petals, box((6, 15, 6), (10, 19, 10), "#l", shade=False), box((5, 16, 7), (11, 18, 9), "#l", shade=False), box((7, 16, 5), (9, 18, 11), "#l", shade=False)], {"m": "white_marble", "g": "gilding", "t": "realm_heart", "l": "realm_light"}, PICK)

def items(item):
    """What lies in the hearts of the realms."""
    from city import sheet, P, small
    img, d = sheet(32, 32); jade = (196, 232, 226, 255)              # a flask of light
    d.ellipse(P((6, 11), (26, 30)), fill=(70, 104, 150, 255)); d.ellipse(P((7.2, 12.2), (24.8, 28.8)), fill=(150, 196, 240, 255)); d.pieslice(P((7.2, 12.2), (24.8, 28.8)), 0, 180, fill=(226, 242, 255, 255)); d.ellipse(P((7.2, 18.4), (24.8, 22.6)), fill=(250, 253, 255, 255))
    d.rectangle(P((13, 6), (19, 13)), fill=(70, 104, 150, 255)); d.rectangle(P((14, 6), (18, 13)), fill=jade); d.rectangle(P((11.6, 3.4), (20.4, 6.6)), fill=(214, 176, 90, 255)); d.rectangle(P((12.4, 4), (19.6, 5)), fill=(250, 226, 150, 255)); d.ellipse(P((17, 20), (21, 24)), fill=(180, 212, 246, 255)); d.arc(P((9, 14), (23, 27)), 170, 250, fill=(255, 255, 255, 255), width=9)
    item("moon_dew", small(img, 32))
    img, d = sheet(32, 32); r = random.Random(6)                     # a glowing kernel in a black shell
    d.polygon(P((5, 18), (9, 8), (17, 3), (26, 8), (28, 18), (22, 27), (12, 29)), fill=(30, 22, 28, 255)); d.polygon(P((7, 17), (11, 9), (17, 5), (24, 9), (26, 17), (21, 25), (13, 26)), fill=(74, 48, 50, 255))
    d.polygon(P((10, 17), (13, 10), (18, 8), (23, 12), (23, 18), (19, 23), (13, 22)), fill=(232, 92, 26, 255)); d.polygon(P((12, 16), (15, 11), (19, 10), (21, 14), (20, 19), (15, 21)), fill=(255, 184, 60, 255)); d.polygon(P((15, 15), (17, 12), (19.4, 14), (18, 18)), fill=(255, 250, 214, 255))
    for a, b in (((7, 17), (13, 18)), ((17, 5), (17, 9)), ((26, 17), (22, 17)), ((13, 26), (15, 21)), ((24, 9), (20, 12))): d.line(P(a, b), fill=(255, 150, 40, 255), width=6)
    item("star_marrow", small(img, 32))

if __name__ == "__main__":
    import sys; out = Image.new("RGBA", (6 * 200, 200), (92, 98, 112, 255))
    for i, n in enumerate(IDS): out.alpha_composite(emblems.draw(n, 128).resize((192, 192), Image.NEAREST), (i * 200 + 4, 4))
    out.save(sys.argv[1])
