"""The lettering, the emblem and the banner of the mod. Run by hand: python tools/logo.py. The pictures it makes are checked in,
because it needs a font (Palatino, comes with Windows) and the photos in docs/images."""
import math, os
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont
import particles

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources"); DOCS = os.path.join(HERE, "..", "..", "docs", "images")
FONT = "C:/Windows/Fonts/palab.ttf"
GOLD = [(0, (255, 250, 222)), (.30, (250, 214, 120)), (.52, (214, 150, 52)), (.60, (150, 90, 28)), (.68, (222, 160, 66)), (1, (255, 232, 160))]

def ramp(w, h, stops):
    y = np.linspace(0, 1, h); c = np.stack([np.interp(y, [s[0] for s in stops], [s[1][i] for s in stops]) for i in range(3)], 1)
    return Image.fromarray(np.repeat(c[:, None], w, 1).astype("uint8"), "RGB")

def light(mask, color, strength=1.0):
    im = Image.new("RGBA", mask.size, color + (0,)); im.putalpha(mask.point(lambda v: min(255, int(v * strength)))); return im

def metal(mask, box=None, stops=GOLD, edge=6, glow=(255, 176, 74)):
    """Gives a flat shape the look of cast gold: lit from above, with a dark rim and a warm glow."""
    w, h = mask.size; out = Image.new("RGBA", mask.size); y0, y1 = box or (0, h)
    halo = mask.filter(ImageFilter.GaussianBlur(edge * 5)); out.alpha_composite(light(halo, glow, .55))
    rim = mask.filter(ImageFilter.MaxFilter(edge * 2 + 1)).filter(ImageFilter.GaussianBlur(1.5)); drop = ImageChops.offset(rim, 0, edge).filter(ImageFilter.GaussianBlur(edge))
    out.alpha_composite(light(drop, (8, 3, 16), .8)); out.alpha_composite(light(rim, (38, 14, 26)))
    face = Image.new("RGB", mask.size, stops[-1][1]); face.paste(ramp(w, y1 - y0, stops), (0, y0))
    m = np.asarray(mask.filter(ImageFilter.GaussianBlur(edge * .55)), float) / 255; gy, gx = np.gradient(m)
    shade = np.clip((gy * .9 + gx * .45) * edge * 1.5, -.6, .75)[..., None]
    f = np.asarray(face, float); f = np.where(shade > 0, f + (255 - f) * shade, f * (1 + shade)); gold = Image.fromarray(f.clip(0, 255).astype("uint8"), "RGB").convert("RGBA"); gold.putalpha(mask)
    out.alpha_composite(gold); return out

def words(mask, text, y, size, gap, big=1.32):
    """Small capitals, the first letter of every word larger. Middle of the picture. Returns left and right."""
    d = ImageDraw.Draw(mask); small, large = ImageFont.truetype(FONT, size), ImageFont.truetype(FONT, int(size * big)); parts = []; start = True
    for c in text:
        if c == " ": parts.append((None, size * .42, 0)); start = True; continue
        f = large if start else small; parts.append((f, f.getlength(c) + gap, c)); start = False
    x0 = x = (mask.width - sum(p[1] for p in parts) + gap) / 2
    for f, w, c in parts:
        if f: d.text((x, y), c, font=f, fill=255, anchor="ls")
        x += w
    return x0, x - gap

def eave(mask, cx, y, half, lift, thick):
    """The line of a temple roof: hangs in the middle, both ends turn up."""
    d = ImageDraw.Draw(mask); up, low = [], []
    for i in range(121):
        t = i / 60 - 1; a = abs(t); top = y + 0 - lift * a ** 5 + lift * .12 * (1 - a * a); w = thick * (1 - a ** 3 * .82)
        up.append((cx + t * half, top)); low.append((cx + t * half * (1 - .012 * (1 - a)), top + w))
    d.polygon(up + low[::-1], fill=255)

def diamond(mask, x, y, r): ImageDraw.Draw(mask).polygon([(x, y - r * 1.5), (x + r, y), (x, y + r * 1.5), (x - r, y)], fill=255)

def lettering(two=False):
    """On one line for wide places, on two lines for the page."""
    if two:
        W, H = 1800, 890; m = Image.new("L", (W, H)); a, b = words(m, "Endless", 440, 250, 26); c, e = words(m, "Heavens", 745, 250, 26); lo, hi = min(a, c), max(b, e); eave(m, W / 2, 165, (hi - lo) / 2 + 80, 86, 26); top = 165
        base = 805
    else:
        W, H = 2400, 520; m = Image.new("L", (W, H)); lo, hi = words(m, "Endless Heavens", 360, 230, 18); eave(m, W / 2, 104, (hi - lo) / 2 + 40, 74, 22); top = 104; base = 425
    d = ImageDraw.Draw(m); mid = W / 2
    diamond(m, mid, top - 22, 20)
    for s in (-1, 1):
        d.line([(mid + s * 60, base), (mid + s * (hi - lo) * .40, base)], fill=255, width=6); diamond(m, mid + s * (hi - lo) * .40, base, 11)
    diamond(m, mid, base, 19)
    if not two: return metal(m, (90, H - 60), edge=7)
    up, low = m.copy(), m.copy(); up.paste(0, (0, 480, W, H)); low.paste(0, (0, 0, W, 480)); out = metal(up, (130, 500), edge=7); out.alpha_composite(metal(low, (510, 810), edge=7)); return out

def emblem(n=1024):
    """A sword before a world, in a ring of old characters: readable also when it is as small as a thumb."""
    y, x = np.mgrid[0:n, 0:n] / (n / 2) - 1; r = np.hypot(x, y); t = np.clip((y + 1) / 2, 0, 1)
    sky = np.stack([np.interp(t, (0, .45, .72, .86, 1), c) for c in ((26, 62, 190, 250, 96), (14, 30, 84, 164, 40), (62, 104, 110, 104, 66))], -1)
    rng = np.random.default_rng(5); im = Image.fromarray(sky.clip(0, 255).astype("uint8"), "RGB").convert("RGBA"); d = ImageDraw.Draw(im)
    for _ in range(130): u, v = rng.random(2) * n; q = rng.random() ** 3 * 3.4 + .8; d.ellipse([u - q, v * .62 - q, u + q, v * .62 + q], fill=(255, 246, 230, int(120 + 130 * rng.random())))
    # The world: clouds over a sea, light from the upper left
    R = .56; cx, cy = 0, -.05; u, v = (x - cx) / R, (y - cy) / R; q = np.hypot(u, v); z = np.sqrt(np.clip(1 - q * q, 0, 1))
    k = particles.noise(n, 8, ((4, .3), (9, .3), (20, .22), (44, .18))); cloud = np.clip((k - .5) * 5 + .3, 0, 1)[..., None]
    lit = np.clip(.25 + .95 * (-u * .5 - v * .55 + z * .62), .12, 1.25)[..., None]; dusk = np.array([70, 74, 150]) * np.clip(.75 - lit, 0, 1)
    ball = (np.array([58, 122, 196]) * (1 - cloud) + np.array([236, 244, 255]) * cloud) * lit + dusk + np.array([120, 190, 255]) * (np.clip(q, 0, 1) ** 5)[..., None] * .55
    glow = np.exp(-(np.clip(q - 1, 0, 9) / .16) ** 1.2) * (q > .98) * 165
    im.alpha_composite(light(Image.fromarray(glow.astype("uint8")), (150, 205, 255)))
    a = (np.clip((1 - q) * R * n / 2, 0, 1) * 255).astype("uint8"); im.alpha_composite(Image.fromarray(np.dstack([ball.clip(0, 255).astype("uint8"), a]), "RGBA"))
    # The ring of characters
    keep = particles.BIG; particles.BIG = big = n * 2; m = Image.new("L", (big, big)); e = ImageDraw.Draw(m); P = lambda px, py: (big / 2 + px * big / 2, big / 2 + py * big / 2)
    for rr, w in ((.93, .022), (.70, .013)): e.ellipse([*P(-rr, -rr), *P(rr, rr)], outline=255, width=int(big * w / 2 * 1.4))
    for i in range(12): an = i * math.pi / 6 + math.pi / 12; particles.strokes(e, P, math.cos(an) * .813, math.sin(an) * .813, .082, an + math.pi / 2, 100 + i)
    particles.BIG = keep; ring = m.resize((n, n), Image.LANCZOS); im.alpha_composite(metal(ring, edge=5, glow=(255, 170, 70)))
    # The sword
    s = Image.new("L", (n, n)); e = ImageDraw.Draw(s); P = lambda px, py: (n / 2 + px * n / 2, n / 2 + py * n / 2)
    blade = [(0, .90), (.062, .74), (.074, -.36), (-.074, -.36), (-.062, .74)]
    f = Image.new("RGBA", (n, n)); halo = Image.new("L", (n, n)); ImageDraw.Draw(halo).polygon([P(*p) for p in blade], fill=255); halo = halo.filter(ImageFilter.MaxFilter(9))
    f.alpha_composite(light(halo.filter(ImageFilter.GaussianBlur(38)), (150, 215, 255), 1.5)); f.alpha_composite(light(halo.filter(ImageFilter.MaxFilter(7)), (24, 20, 52)))
    e2 = ImageDraw.Draw(f); e2.polygon([P(*p) for p in blade], fill=(232, 244, 255, 255)); e2.polygon([P(0, .90), P(.062, .74), P(.074, -.36), P(0, -.36)], fill=(140, 178, 222, 255)); e2.line([P(0, -.36), P(0, .84)], fill=(255, 255, 255, 255), width=5)
    im.alpha_composite(f)
    eave(s, n / 2, n * .305, n * .165, n * .05, n * .05); e.rounded_rectangle([*P(-.042, -.80), *P(.042, -.38)], 12, fill=255); e.ellipse([*P(-.072, -.92), *P(.072, -.776)], fill=255)
    im.alpha_composite(metal(s, (int(n * .04), int(n * .37)), edge=5))
    # Rounded corners with a gold edge
    c = Image.new("L", (n, n)); ImageDraw.Draw(c).rounded_rectangle([0, 0, n - 1, n - 1], n // 9, fill=255); frame = Image.new("RGBA", (n, n)); ImageDraw.Draw(frame).rounded_rectangle([7, 7, n - 8, n - 8], n // 9 - 6, outline=(226, 176, 92, 255), width=12)
    im.alpha_composite(frame); im.putalpha(c); return im

def fit(im, w, h, up=.5):
    k = max(w / im.width, h / im.height); im = im.resize((math.ceil(im.width * k), math.ceil(im.height * k)), Image.LANCZOS)
    x, y = (im.width - w) // 2, int((im.height - h) * up); return im.crop((x, y, x + w, y + h))

def save(im, *path):
    p = os.path.join(*path); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p, optimize=True); print(os.path.relpath(p, os.path.join(HERE, "..", "..")), im.size, os.path.getsize(p) // 1024, "KB")

def run():
    one = lettering(); one = one.crop(one.getbbox())
    save(one.resize((1024, round(one.height * 1024 / one.width)), Image.LANCZOS), OUT, "assets/endlessheavens/textures/gui/title/logo.png")
    e = emblem(); save(e.resize((512, 512), Image.LANCZOS), OUT, "endlessheavens_logo.png"); save(e.resize((512, 512), Image.LANCZOS), DOCS, "logo.png")
    two = lettering(True); save(two.crop(two.getbbox()).resize((900, round(900 * two.getbbox()[3] / two.getbbox()[2])), Image.LANCZOS), DOCS, "lettering.png")

    photo = os.path.join(DOCS, "evening_wide.jpg")
    if os.path.exists(photo): banner(Image.open(photo).convert("RGB"), two)

def banner(photo, letters, w=1920, h=720):
    """The lettering over the evening of the Open City."""
    photo = photo.crop((290, 0, photo.width, photo.height)) # the palace in the middle, who rides the sword to the left of the lettering
    im = fit(photo, w, h, .46).convert("RGBA"); y, x = np.mgrid[0:h, 0:w]; mid = .5
    dark = np.clip(1 - np.hypot((x - w * mid) / (w * .34), (y - h * .42) / (h * .62)), 0, 1) ** .8 * 130
    im.alpha_composite(light(Image.fromarray(dark.astype("uint8")), (18, 8, 34))); t = letters.crop(letters.getbbox()); k = h * .66 / t.height; t = t.resize((round(t.width * k), round(t.height * k)), Image.LANCZOS)
    im.alpha_composite(t, (round(w * mid) - t.width // 2, round(h * .07))); p = os.path.join(DOCS, "banner.jpg"); im.convert("RGB").save(p, quality=90); print("banner", os.path.getsize(p) // 1024, "KB")

if __name__ == "__main__": run()
