"""Textures, models and recipes of the building blocks (block/DecoBlocks.java). Run through gen_assets.py."""
import math, random
from PIL import Image
from common import A, D, MC, write_json
import facade as F
M = "endlessheavens:"
B = M + "block/"
R = random.Random(11)

ROOFS = {"gray": (92, 102, 116), "jade": (44, 128, 92), "gold": (222, 164, 48), "azure": (46, 100, 164), "crimson": (128, 38, 42)}
ROOF_NAMES = {"gray": ("Gray", "Graue"), "jade": ("Jade", "Jadegrüne"), "gold": ("Golden", "Goldene"), "azure": ("Azure", "Azurblaue"), "crimson": ("Crimson", "Purpurrote")}
WOOD, GOLD, RED = (84, 38, 30), (232, 184, 84), (166, 40, 32)

def tex(name, f, noise=.04, size=16):
    """f(x, y) gives a colour or None, or it is a finished surface from facade.py."""
    if not callable(f): return F.save(name, F.done(*f) if isinstance(f, tuple) else F.done(f))
    img = Image.new("RGBA", (size, size))
    for x in range(size):
        for y in range(size):
            c = f(x, y)
            if c is None: continue
            k = R.uniform(1 - noise, 1 + noise)
            img.putpixel((x, y), tuple(max(0, min(255, int(v * k))) for v in c[:3]) + ((c[3] if len(c) > 3 else 255),))
    img.save(A + f"textures/block/{name}.png")

def mul(c, k): return tuple(v * k for v in c)
def mix(a, b, t): return tuple(p + (q - p) * t for p, q in zip(a, b))

# --- Models ------------------------------------------------------------------------------------
def el(a, b, faces, rot=None, shade=True):
    e = {"from": list(a), "to": list(b), "faces": {f: (t if isinstance(t, dict) else {"texture": t}) for f, t in faces.items()}}
    if rot: e["rotation"] = rot
    if not shade: e["shade"] = False
    return e
ALL = ("north", "south", "east", "west", "up", "down")
def box(a, b, t, skip=(), **kw):
    """A cuboid whose texture always stays inside the picture, wherever it stands."""
    w, h, d = (min(16, b[i] - a[i]) for i in range(3))
    size = {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}
    def uv(f):
        s, q = size[f]; u, v = max(0, min(16 - s, a[2] if f in ("east", "west") else a[0])), max(0, min(16 - q, 16 - b[1] if f not in ("up", "down") else a[2]))
        return [round(u, 2), round(v, 2), round(u + s, 2), round(v + q, 2)]
    return el(a, b, {f: {"texture": t, "uv": uv(f)} for f in ALL if f not in skip}, **kw)
def model(name, textures, elements=None, parent=None, render=None, ao=True):
    m = {}
    if parent: m["parent"] = parent
    if render: m["render_type"] = "minecraft:" + render
    if not ao: m["ambientocclusion"] = False
    m["textures"] = {k: (v if ":" in v or v.startswith("#") else B + v) for k, v in textures.items()}
    if elements is not None: m["elements"] = elements
    write_json(A + f"models/block/{name}.json", m)
def states(name, variants): write_json(A + f"blockstates/{name}.json", {"variants": variants})
def item(name, parent=None): write_json(A + f"models/item/{name}.json", {"parent": parent or B + name})
def drops(name, slab=False, door=False):
    e = {"type": "minecraft:item", "name": M + name}
    if slab: e["functions"] = [{"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property", "block": M + name, "properties": {"type": "double"}}]}]
    if door: e["conditions"] = [{"condition": "minecraft:block_state_property", "block": M + name, "properties": {"half": "lower"}}]
    write_json(D + f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

NAMES, PICK, AXE = {}, [], []
def named(name, en, de, tool=PICK, **kw):
    NAMES[name] = (en, de); drops(name, **kw)
    if tool is not None: tool.append(M + name)

def cube(name, en, de, f, tool=PICK, noise=.04, top=None):
    tex(name, f, noise)
    if top: tex(name + "_top", top, noise); model(name, {"side": name, "end": name + "_top"}, parent="minecraft:block/cube_column")
    else: model(name, {"all": name}, parent="minecraft:block/cube_all")
    states(name, {"": {"model": B + name}}); item(name); named(name, en, de, tool)

def turned(name, base=0):
    """Models look north."""
    states(name, {f"facing={f}": {"model": B + name, **({"y": y} if y else {})} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))})

def stairs_state(name, top_name=None):
    """The same turns as vanilla stairs. top_name: an own model set for half=top instead of an upside-down one."""
    v, order = {}, {"east": 0, "south": 90, "west": 180, "north": 270}
    for f, y0 in order.items():
        for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
            kind = shape.split("_")[0]; suffix = "" if kind == "straight" else "_" + kind
            for half in ("bottom", "top"):
                flip = half == "top" and not top_name
                y = y0 + (270 if shape.endswith("left") and not flip else 90 if shape.endswith("right") and flip else 0)
                e = {"model": B + (top_name if half == "top" and top_name else name) + suffix}
                if flip: e["x"] = 180
                if y % 360: e["y"] = y % 360
                v[f"facing={f},half={half},shape={shape}"] = e
    states(name, v)

def plain_stairs(name, full):
    t = {"bottom": full, "top": full, "side": full}
    for s, p in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")): model(name + s, t, parent="minecraft:block/" + p)
    stairs_state(name); item(name)
def slab(name, full, side=None):
    t = {"bottom": full, "top": full, "side": side or full}
    model(name, t, parent="minecraft:block/slab"); model(name + "_top", t, parent="minecraft:block/slab_top")
    states(name, {"type=bottom": {"model": B + name}, "type=top": {"model": B + name + "_top"}, "type=double": {"model": B + full}}); item(name)

def windows():
    """Wooden lattice with a breath of oiled silk behind it. A full block shows it on all sides; between walls it is a thin panel."""
    n, W2 = 32, (108, 48, 34)
    def lattice(x, y):
        """Nested frames joined by short bars. It fits together with its neighbours above and beside it."""
        d = min(x, y, n - 1 - x, n - 1 - y); mid = x in (15, 16) or y in (15, 16)
        bar = d in (6, 7) or mid and d < 6 or 11 <= x <= 20 and 11 <= y <= 20 and not (13 <= x <= 18 and 13 <= y <= 18) or mid and 8 <= d <= 11
        if d < 2: return mul(W2, 1.15 if d == 0 else .9)
        return mul(W2, 1.2 if (d == 6 or x == 15 or y == 15) else .92) if bar else None
    tex("window_lattice", lattice, .05, n); tex("window_frame", F.planks(W2, 2, "frame"))
    before = R.getstate(); tex("window_silk_lit", lambda x, y: (255, 214 - 3 * abs(8 - y), 120 - 4 * abs(8 - x), 205), .01, 16); R.setstate(before)   # all other pictures stay as they are
    tex("window_silk", lambda x, y: (255, 232, 176, 58 + 10 * ((x + y) % 2)), .01, 16); tex("window_glass", lambda x, y: (206, 226, 232, 34 + (26 if 5 < (x + y) % 17 < 8 else 0)), .01, 16)
    f = lambda a, b: box(a, b, "#f"); pic = lambda a, b, faces, t="#l": el(a, b, {q: {"texture": t, "uv": [0, 0, 16, 16]} for q in faces})
    panel = [f((0, 0, 5.5), (16, 1.2, 10.5)), f((0, 14.8, 5.5), (16, 16, 10.5)), f((0, 1.2, 5.5), (1.2, 14.8, 10.5)), f((14.8, 1.2, 5.5), (16, 14.8, 10.5)), pic((0, 0, 7.2), (16, 16, 7.2), ("north", "south")), pic((0, 0, 8.8), (16, 16, 8.8), ("north", "south"))]
    shell = [pic((0, 0, 0), (16, 16, 16), ("north", "south", "east", "west"))] + [pic((.8, 0, .8), (15.2, 16, 15.2), ("north", "south", "east", "west"))] + [el((0, y, 0), (16, y + 1.2, 16), {q: {"texture": "#f", "uv": [0, 0, 16, 16] if q in ("up", "down") else [0, 0, 16, 1.2]} for q in ALL}) for y in (0, 14.8)]
    for name, en, de, silk in (("lattice_window", "Lattice Window", "Gitterfenster", "window_silk"), ("dark_lattice_window", "Open Lattice Window", "Offenes Gitterfenster", "window_glass")):
        t = {"f": B + "window_frame", "l": B + "window_lattice", "s": B + silk, "particle": B + "window_frame"}
        for kind, wood, sheet in (("", shell, [pic((1, 1, 1), (15, 15, 15), ("north", "south", "east", "west"), "#s")]), ("_panel", panel, [pic((1, 1, 8), (15, 15, 8), ("north", "south"), "#s")])):
            write_json(A + f"models/block/{name}{kind}.json", {"parent": "minecraft:block/block", "loader": "neoforge:composite", "textures": t, "children": {"wood": {"parent": "minecraft:block/block", "render_type": "minecraft:cutout_mipped", "textures": t, "elements": wood}, "silk": {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": t, "elements": sheet}}})
        if silk == "window_silk":                                   # somebody is at home: the silk shines by itself
            for kind, wood, sheet in (("", shell, pic((1, 1, 1), (15, 15, 15), ("north", "south", "east", "west"), "#s")), ("_panel", panel, pic((1, 1, 8), (15, 15, 8), ("north", "south"), "#s"))):
                u = dict(t, s=B + "window_silk_lit"); sheet = dict(sheet, neoforge_data={"block_light": 15, "sky_light": 15, "ambient_occlusion": False})
                write_json(A + f"models/block/{name}_lit{kind}.json", {"parent": "minecraft:block/block", "loader": "neoforge:composite", "textures": u, "children": {"wood": {"parent": "minecraft:block/block", "render_type": "minecraft:cutout_mipped", "textures": u, "elements": wood}, "silk": {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": u, "elements": [sheet]}}})
        lit = lambda on: name + ("_lit" if on and silk == "window_silk" else "")
        states(name, {f"axis={a},lit={str(on).lower()}": dict({"model": B + lit(on) + ("" if a == "y" else "_panel")}, **({"y": 90} if a == "z" else {})) for a in "xyz" for on in (False, True)}); item(name, B + name + "_panel"); named(name, en, de, AXE)

# --- Roofs -------------------------------------------------------------------------------------
def roofs():
    keep, turn = F.masks(), lambda img: img.transpose(1, 0, 2)
    half = lambda img, m: (img, keep[m] * 255); across = lambda img, m: (turn(img), keep[m].T * 255)       # x: slope that rises to the east, z: slope that rises to the south
    under, wall = F.rafters(), F.planks(WOOD, 4, "gable", "y", .4); tex("rafters", under)
    for m in ("outer", "inner"): tex(f"rafters_{m}_x", half(under, m)); tex(f"rafters_{m}_z", across(under, m))
    for m in ("gable", "gable_low", "gable_high"): tex(m, half(wall, m))
    for name, c in ROOFS.items():
        n, f = name + "_tile", F.tiles(c, name)
        tex(n + "_slope", f); tex(n + "_ends", F.ends(c, name)); tex(n + "_ridge", F.ridge(c, name))
        for m in ("outer", "inner"): tex(f"{n}_{m}_x", half(f, m)); tex(f"{n}_{m}_z", across(f, m))
        cube(n + "s", *(f"{p} Roof Tiles" if i == 0 else f"{p} Dachziegel" for i, p in enumerate(ROOF_NAMES[name])), f)
        T = {"particle": n + "_slope", "slope": n + "_slope", "under": "rafters", "lip": n + "_ends", "ridge": n + "_ridge", "ox": n + "_outer_x", "oz": n + "_outer_z", "ix": n + "_inner_x", "iz": n + "_inner_z",
             "uox": "rafters_outer_x", "uoz": "rafters_outer_z", "uix": "rafters_inner_x", "uiz": "rafters_inner_z"}
        def plane(axis, angle, mid, up, down):
            rot = {"origin": [8, mid, 8], "axis": axis, "angle": angle, "rescale": True}
            return el((0, mid - 1.2, 0), (16, mid, 16), {"up": {"texture": up, "uv": [0, 0, 16, 16]}, "down": {"texture": down, "uv": [0, 16, 16, 0]}}, rot)
        def slope(kind, angle, mid):
            if kind == "straight": return [plane("z", angle, mid, "#slope", "#under")]
            a = kind[0]
            return [plane("z", angle, mid, f"#{a}x", f"#u{a}x"), plane("x", -angle, mid, f"#{a}z", f"#u{a}z")]
        def sides(g): return [el((0, 0, 0), (16, 16, 16), {"south": {"texture": g, "uv": [0, 0, 16, 16], "cullface": "south"}, "north": {"texture": g, "uv": [16, 0, 0, 16], "cullface": "north"}})]
        def rafter(angle, mid):       # a strong beam under the tiles that runs from the wall to the edge
            return [el((.8, mid - 5.2, 5.5), (16, mid - 1.1, 10.5), box((.8, 3, 5.5), (16, 7.1, 10.5), "#wood", ("up",))["faces"], {"origin": [8, mid, 8], "axis": "z", "angle": angle, "rescale": True})]
        def corner(lo, rise): return [box((i * 4 + 1, max(-3.5, lo + rise * i / 4 - 5.4), i * 4 + 1), (i * 4 + 6, lo + rise * i / 4 - .6, i * 4 + 6), "#wood") for i in range(4)]
        def hip(lo, rise): return [box((i * 4, lo + rise * i / 4 - 1, i * 4), (i * 4 + 4, lo + rise * (i + 1) / 4 + 1.6, i * 4 + 4), "#ridge", ("down",)) for i in range(4)]
        for part, angle, mid, lo, rise, g in (("_stairs", 45, 8, 0, 16, "gable"), ("_eaves", 22.5, 4.7, 1.4, 6.6, "gable_low"), ("_eaves_high", 22.5, 11.6, 8.3, 6.6, "gable_high")):
            t = dict(T, gable=g, wood="vermilion_wood"); lip = part == "_eaves"
            model(n + part, t, slope("straight", angle, mid) + sides("#gable") + rafter(angle, mid) + ([box((0, 0, 0), (1.6, 3.2, 16), "#lip")] if lip else []), parent="minecraft:block/block", render="cutout", ao=False)
            model(n + part + "_inner", t, slope("inner", angle, mid) + ([box((0, 0, 0), (1.6, 3.2, 1.6), "#lip")] if lip else []), parent="minecraft:block/block", render="cutout", ao=False)
            horn = [box((0, 0, 0), (1.6, 3.2, 16), "#lip"), box((1.6, 0, 0), (16, 3.2, 1.6), "#lip")] + [box((-p, y, -p), (-p + s, y + s, -p + s), "#ridge") for p, y, s in ((3, 1.2, 4.6), (6, 3, 4.2), (8.5, 5.4, 3.6), (10.2, 8.2, 3), (11, 11, 2.2))] if lip else []
            model(n + part + "_outer", t, slope("outer", angle, mid) + corner(lo, rise) + hip(lo, rise) + horn, parent="minecraft:block/block", render="cutout", ao=False)
        p, q = ROOF_NAMES[name]
        stairs_state(n + "_stairs"); item(n + "_stairs"); named(n + "_stairs", f"{p} Tile Roof", f"{q} Dachschräge")
        stairs_state(n + "_eaves", n + "_eaves_high"); item(n + "_eaves"); named(n + "_eaves", f"{p} Tile Eaves", f"{q} Dachtraufe")
        slab(n + "_slab", n + "s", n + "_ends"); named(n + "_slab", f"{p} Tile Slab", f"{q} Ziegelstufe", slab=True)
        r = {"particle": n + "_slope", "ridge": n + "_ridge", "lip": n + "_ends", "gold": "gilding"}
        model(n + "_ridge", r, [box((0, 0, 4), (16, 5, 12), "#ridge"), box((0, 5, 5), (16, 8, 11), "#ridge"), box((0, 8, 6), (16, 9.5, 10), "#ridge")], parent="minecraft:block/block")
        turned(n + "_ridge"); item(n + "_ridge"); named(n + "_ridge", f"{p} Roof Ridge", f"{q} Firstziegel")
        # a fish-dragon that bites the ridge and curls its tail upwards; it looks outwards (north)
        model(n + "_ridge_end", r, [box((4, 0, 2), (12, 6, 16), "#ridge"), box((4.5, 6, 1), (11.5, 11, 9), "#ridge"), box((5, 11, 2), (11, 15, 7), "#ridge"), box((5.5, 15, 4), (10.5, 19, 9), "#ridge"), box((6, 18, 7), (10, 21, 12), "#ridge"), box((6.5, 16.5, 11), (9.5, 19, 14), "#ridge"),
                                     box((5, 2, -1), (11, 5, 2), "#lip"), box((3.6, 7, 2.5), (12.4, 9, 4.5), "#gold")], parent="minecraft:block/block")
        turned(n + "_ridge_end"); item(n + "_ridge_end"); named(n + "_ridge_end", f"{p} Ridge Dragon", f"{q[:-1]}r Firstdrache")

# --- Walls, wood and stone ---------------------------------------------------------------------
def others():
    tex("gilding", F.gold())
    def pillar(name, en, de, side, end):
        tex(name, side); tex(name + "_top", end); t = {"side": name, "end": name + "_top"}
        model(name, t, parent="minecraft:block/cube_column"); model(name + "_horizontal", t, parent="minecraft:block/cube_column_horizontal")
        states(name, {"axis=y": {"model": B + name}, "axis=z": {"model": B + name + "_horizontal", "x": 90}, "axis=x": {"model": B + name + "_horizontal", "x": 90, "y": 90}}); item(name); named(name, en, de, AXE)
    pillar("vermilion_pillar", "Vermilion Pillar", "Zinnoberrote Säule", F.pillar(RED, "red", .14), F.pillar_end(RED, "red"))
    pillar("lacquer_pillar", "Black Lacquer Pillar", "Schwarze Lacksäule", F.pillar((56, 47, 54), "black", .5), F.pillar_end((56, 47, 54), "black"))
    pillar("gilded_pillar", "Dragon Pillar", "Drachensäule", F.coil(), F.pillar_end(GOLD, "coil"))
    cube("painted_beam", "Painted Beam", "Bemalter Balken", F.beam(), AXE)
    windows()
    cube("white_plaster", "White Plaster", "Weißer Putz", F.plaster((238, 230, 214), "white")); cube("timbered_plaster", "Timbered Plaster", "Fachwerkputz", F.timbered())
    cube("vermilion_wall", "Vermilion Wall", "Zinnoberrote Mauer", F.plaster((172, 54, 42), "wall", .09)); cube("city_bricks", "City Bricks", "Stadtmauerziegel", F.bricks())
    cube("white_marble", "White Marble", "Weißer Marmor", F.marble()); cube("carved_marble", "Carved Marble", "Gemeißelter Marmor", F.carved((236, 236, 232), "marble"))
    cube("flagstones", "Flagstones", "Steinplatten", F.flagstones()); cube("carved_flagstones", "Carved Flagstones", "Gemeißelte Steinplatten", F.carved((144, 140, 133), "flag"))
    for n, full, w, en, de in (("city_brick", "city_bricks", "city_brick_wall", "City Brick", "Stadtmauerziegel"), ("white_marble", "white_marble", "marble_balustrade", "White Marble", "Marmor")):
        plain_stairs(n + "_stairs", full); named(n + "_stairs", en + " Stairs", de + "treppe"); slab(n + "_slab", full); named(n + "_slab", en + " Slab", de + "stufe", slab=True)
        for s, p in (("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")): model(w + s, {"wall": full}, parent="minecraft:block/" + p)
        if w == "marble_balustrade":       # a carved railing with a knob on every post
            model(w + "_post", {"t": full, "particle": full}, [box((5, 0, 5), (11, 13, 11), "#t"), box((4.5, 13, 4.5), (11.5, 14, 11.5), "#t"), box((6, 14, 6), (10, 19, 10), "#t")], parent="minecraft:block/block")
            rail = [box((6, 0, 0), (10, 3, 8), "#t"), box((6.5, 10, 0), (9.5, 13, 8), "#t"), box((7, 3, 0), (9, 7, 8), "#t"), box((7, 7, 2.5), (9, 10, 5.5), "#t")]
            model(w + "_side", {"t": full, "particle": full}, rail, parent="minecraft:block/block"); model(w + "_side_tall", {"t": full, "particle": full}, rail, parent="minecraft:block/block")
        parts = [{"when": {"up": "true"}, "apply": {"model": B + w + "_post"}}]
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            for k, s in (("low", "_side"), ("tall", "_side_tall")): parts.append({"when": {f: k}, "apply": {"model": B + w + s, "uvlock": True, **({"y": y} if y else {})}})
        write_json(A + f"blockstates/{w}.json", {"multipart": parts}); item(w, B + w + "_inventory"); named(w, *(("City Brick Wall", "Stadtmauerziegelmauer") if n == "city_brick" else ("Marble Balustrade", "Marmorbalustrade")))
    # railing
    tex("vermilion_wood", F.planks([v * 1.06 for v in RED], 3, "wood")); w = "vermilion_railing"
    for s, p in (("_post", "fence_post"), ("_side", "fence_side"), ("_inventory", "fence_inventory")): model(w + s, {"texture": "vermilion_wood"}, parent="minecraft:block/" + p)
    write_json(A + f"blockstates/{w}.json", {"multipart": [{"apply": {"model": B + w + "_post"}}] + [{"when": {f: "true"}, "apply": {"model": B + w + "_side", "uvlock": True, **({"y": y} if y else {})}} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
    item(w, B + w + "_inventory"); named(w, "Vermilion Railing", "Zinnoberrotes Geländer", AXE)
    # door with golden studs
    d = "palace_door"; tex(d + "_top", F.door(True)); tex(d + "_bottom", F.door(False)); v = {}
    for half, h in (("lower", "bottom"), ("upper", "top")):
        for hinge in ("left", "right"):
            for o in ("", "_open"): model(f"{d}_{h}_{hinge}{o}", {"top": d + "_top", "bottom": d + "_bottom"}, parent=f"minecraft:block/door_{h}_{hinge}{o}", render="cutout")
            for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                v[f"facing={f},half={half},hinge={hinge},open=false"] = {"model": f"{B}{d}_{h}_{hinge}", **({"y": y} if y else {})}
                yy = (y + (90 if hinge == "left" else 270)) % 360
                v[f"facing={f},half={half},hinge={hinge},open=true"] = {"model": f"{B}{d}_{h}_{hinge}_open", **({"y": yy} if yy else {})}
    states(d, v); img = Image.new("RGBA", (64, 64)); [img.paste(F.done(F.door(h)), (16, y)) for h, y in ((True, 0), (False, 32))]
    img.save(A + f"textures/item/{d}.png"); write_json(A + f"models/item/{d}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + d}}); named(d, "Palace Door", "Palasttür", AXE, door=True)
    # brackets under the eaves (dougong)
    model("bracket_set", {"particle": "vermilion_wood", "a": "vermilion_wood", "b": "painted_beam", "g": "gilding"}, [box((4, 0, 8), (12, 5, 16), "#a"), box((1, 5, 7), (15, 9, 16), "#b"), box((4.5, 5, 2), (11.5, 9.5, 16), "#a"), box((0, 11, 5), (16, 14.5, 16), "#b"),
        box((4.5, 10.5, -2), (11.5, 14.8, 16), "#a"), box((1, 9, 8), (5, 11, 14), "#a"), box((11, 9, 8), (15, 11, 14), "#a"), box((5, 9.5, 3), (11, 10.5, 9), "#a"), box((5.5, 11.5, -2.6), (10.5, 13.8, -2), "#g"), box((0, 14.5, 1), (16, 16, 16), "#a")], parent="minecraft:block/block")
    turned("bracket_set"); item("bracket_set"); named("bracket_set", "Roof Brackets", "Dachkonsolen", AXE)
    # lanterns
    for n, c, en, de in (("paper_lantern", (226, 52, 36), "Paper Lantern", "Papierlaterne"), ("palace_lantern", (250, 190, 84), "Palace Lantern", "Palastlaterne")):
        tex(n, F.lantern(c, n))
        def body(y0): return [box((3, y0 + 2, 3), (13, y0 + 10, 13), "#p", shade=False), box((4, y0 + 1, 4), (12, y0 + 11, 12), "#p", shade=False), box((5, y0, 5), (11, y0 + 1, 11), "#g"), box((5, y0 + 11, 5), (11, y0 + 12, 11), "#g")]
        t = {"particle": n, "p": n, "g": "gilding"}
        model(n, t, body(0), parent="minecraft:block/block"); model(n + "_hanging", t, body(3) + [box((7, 15, 7), (9, 16, 9), "#g"), box((7, -1.5, 7), (9, 3, 9), "#g")], parent="minecraft:block/block")
        states(n, {"hanging=false": {"model": B + n}, "hanging=true": {"model": B + n + "_hanging"}}); item(n); named(n, en, de, None)
    # statues and small things
    tex("statue", F.rock((158, 156, 150), "statue", .16))
    model("stone_lion", {"particle": "statue", "s": "statue", "c": "carved_flagstones"}, [box((2, 0, 1), (14, 3, 15), "#c"), box((4, 3, 6), (12, 9, 14), "#s"), box((4, 3, 3), (6.5, 9, 6), "#s"), box((9.5, 3, 3), (12, 9, 6), "#s"), box((4.5, 8, 4), (11.5, 11, 11), "#s"), box((3, 10, 2.5), (13, 17, 9.5), "#s"),
        box((5, 11, .5), (11, 14, 2.5), "#s"), box((3.5, 16.5, 5), (5.5, 18.5, 7), "#s"), box((10.5, 16.5, 5), (12.5, 18.5, 7), "#s"), box((6.5, 6, 14), (9.5, 12, 15.5), "#s"), box((2.4, 11, 5), (3, 15, 10), "#c"), box((13, 11, 5), (13.6, 15, 10), "#c")], parent="minecraft:block/block")
    turned("stone_lion"); item("stone_lion"); named("stone_lion", "Stone Lion", "Steinlöwe")
    tex("bronze", F.bronze()); tex("ash", lambda x, y: (250, 120, 50) if (x * 5 + y * 3) % 13 == 0 else (96, 90, 88), .08)
    model("incense_burner", {"particle": "bronze", "b": "bronze", "a": "ash", "r": "vermilion_wood"}, [box((2, 0, 2), (5, 5, 5), "#b"), box((11, 0, 2), (14, 5, 5), "#b"), box((2, 0, 11), (5, 5, 14), "#b"), box((11, 0, 11), (14, 5, 14), "#b"), box((2, 4, 2), (14, 11, 14), "#b"), box((1, 11, 1), (15, 13, 15), "#b", ("up",)),
        el((1, 11, 1), (15, 13, 15), {"up": {"texture": "#a", "uv": [1, 1, 15, 15]}}), box((0, 9, 6), (2, 16, 10), "#b"), box((14, 9, 6), (16, 16, 10), "#b"), box((5, 13, 7), (5.6, 19, 7.6), "#r"), box((8, 13, 9), (8.6, 20, 9.6), "#r"), box((10.4, 13, 6), (11, 18, 6.6), "#r")], parent="minecraft:block/block")
    turned("incense_burner"); item("incense_burner"); named("incense_burner", "Incense Burner", "Räuchergefäß")
    marks = {(3, 5), (3, 6), (3, 7), (3, 8), (2, 6), (4, 6), (5, 10), (2, 9), (4, 9), (7, 4), (8, 4), (6, 6), (7, 6), (8, 6), (9, 6), (7, 8), (8, 8), (7, 9), (8, 10), (6, 10), (9, 10), (11, 5), (12, 5), (13, 5), (12, 6), (12, 7), (11, 8), (13, 8), (12, 9), (11, 10), (13, 10)}
    tex("hall_plaque", F.plaque(marks))
    model("hall_plaque", {"particle": "hall_plaque", "f": "hall_plaque", "g": "gilding"}, [el((0, 2, 13), (16, 14, 16), {"north": {"texture": "#f", "uv": [0, 2, 16, 14]}, **{f: {"texture": "#g"} for f in ("up", "down", "east", "west", "south")}})], parent="minecraft:block/block")
    turned("hall_plaque"); item("hall_plaque"); named("hall_plaque", "Hall Plaque", "Hallentafel", AXE)
    tex("jar", F.jar()); tex("jar_cloth", F.cloth(RED, "jar"))
    def jar(x, z, s, h): return [box((x, 0, z), (x + s, h, z + s), "#j"), box((x + 1, h, z + 1), (x + s - 1, h + 1.6, z + s - 1), "#c")]
    model("wine_jars", {"particle": "jar", "j": "jar", "c": "jar_cloth"}, jar(1, 2, 7, 10) + jar(9, 7, 6, 8) + jar(3, 10, 5, 6), parent="minecraft:block/block"); turned("wine_jars"); item("wine_jars"); named("wine_jars", "Wine Jars", "Weinkrüge")
    tex("cloud", lambda x, y: (246, 249, 255, 150), .01); model("cloud", {"all": "cloud"}, parent="minecraft:block/cube_all", render="translucent"); states("cloud", {"": {"model": B + "cloud"}}); item("cloud"); named("cloud", "Cloud", "Wolke", None)

def recipes():
    def shaped(out, n, rows, **key):
        write_json(D + f"recipe/{out}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": rows, "key": {k: ({"tag": v[1:]} if v[0] == "#" else {"item": v if ":" in v else "minecraft:" + v}) for k, v in key.items()}, "result": {"id": M + out, "count": n}})
    def cut(src, out, n=1): write_json(D + f"recipe/{out}_from_cutting.json", {"type": "minecraft:stonecutting", "ingredient": {"item": M + src}, "result": {"id": M + out, "count": n}})
    dye = {"gray": "gray_dye", "jade": "green_dye", "gold": "yellow_dye", "azure": "blue_dye", "crimson": "red_dye"}
    for c in ROOFS:
        n = c + "_tile"; shaped(n + "s", 16, ["bbb", "bdb", "bbb"], b="brick", d=dye[c])
        for part, k in (("_stairs", 1), ("_eaves", 1), ("_slab", 2), ("_ridge", 2), ("_ridge_end", 1)): cut(n + "s", n + part, k)
    shaped("vermilion_pillar", 4, ["l", "d", "l"], l="#minecraft:logs", d="red_dye"); shaped("lacquer_pillar", 4, ["l", "d", "l"], l="#minecraft:logs", d="black_dye"); shaped("gilded_pillar", 4, ["p", "g", "p"], p=M + "vermilion_pillar", g="gold_ingot")
    shaped("painted_beam", 8, ["ppp", "bgy", "ppp"], p="#minecraft:planks", b="blue_dye", g="green_dye", y="yellow_dye"); shaped("bracket_set", 4, ["ppp", " p ", " p "], p=M + "vermilion_pillar")
    shaped("dark_lattice_window", 4, ["sps", "ppp", "sps"], s="stick", p="paper"); shaped("lattice_window", 4, [" w ", "wtw", " w "], w=M + "dark_lattice_window", t="torch")
    shaped("vermilion_railing", 6, ["psp", "psp"], p=M + "vermilion_pillar", s="stick"); shaped("palace_door", 3, ["pp", "pg", "pp"], p=M + "vermilion_pillar", g="gold_ingot")
    shaped("white_plaster", 8, ["ccc", "csc", "ccc"], c="clay_ball", s="bone_meal"); shaped("timbered_plaster", 8, ["ppp", "pwp", "ppp"], p=M + "white_plaster", w="#minecraft:logs"); shaped("vermilion_wall", 8, ["ppp", "pdp", "ppp"], p=M + "white_plaster", d="red_dye")
    shaped("city_bricks", 8, ["ccc", "cgc", "ccc"], c="stone_bricks", g="gravel"); shaped("white_marble", 8, ["ccc", "cqc", "ccc"], c="calcite", q="quartz"); shaped("flagstones", 8, ["sss", "sgs", "sss"], s="stone", g="gravel")
    for s, o, n in (("city_bricks", "city_brick_stairs", 1), ("city_bricks", "city_brick_slab", 2), ("city_bricks", "city_brick_wall", 1), ("white_marble", "white_marble_stairs", 1), ("white_marble", "white_marble_slab", 2), ("white_marble", "marble_balustrade", 1), ("white_marble", "carved_marble", 1), ("flagstones", "carved_flagstones", 1)): cut(s, o, n)
    shaped("paper_lantern", 4, ["ppp", "ptp", "ppp"], p="paper", t="torch"); shaped("palace_lantern", 1, ["g", "l", "g"], l=M + "paper_lantern", g="gold_nugget")
    shaped("stone_lion", 1, [" s ", "sss", "s s"], s="stone"); shaped("incense_burner", 1, ["c c", "ccc", "c c"], c="copper_ingot"); shaped("hall_plaque", 1, ["ggg", "pbp", "ggg"], g="gold_nugget", p="#minecraft:planks", b="blue_dye")
    shaped("wine_jars", 2, ["b b", "bpb", "bbb"], b="brick", p="potion"); shaped("cloud", 8, ["www", "wfw", "www"], w="white_wool", f="feather")

def run(add):
    import seals   # draws its names from here
    import furniture, market
    roofs(); others(); recipes(); furniture.run(); market.run(); seals.run()
    add("block.endlessheavens.", NAMES); add("itemGroup.endlessheavens.", {"building": ("Endless Heavens: Building", "Endless Heavens: Bauen")})
    write_json(MC + "tags/block/mineable/axe.json", {"values": [*AXE, M + "notice_board"]})
    write_json(MC + "tags/block/walls.json", {"values": [M + "city_brick_wall", M + "marble_balustrade"]}); write_json(MC + "tags/block/wooden_fences.json", {"values": [M + "vermilion_railing"]}); write_json(MC + "tags/block/wooden_doors.json", {"values": [M + "palace_door"]})
    write_json(MC + "tags/block/stairs.json", {"values": [M + n for n in NAMES if n.endswith(("_stairs", "_eaves"))]}); write_json(MC + "tags/block/slabs.json", {"values": [M + n for n in NAMES if n.endswith("_slab")]})
    return PICK
