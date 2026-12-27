"""Puts screenshots on one sheet for a quick look: sheet.py <folder> <out.png> [name filter...]"""
import sys, glob, os
from PIL import Image
files = [f for f in sorted(glob.glob(sys.argv[1] + "/screenshots/*.png")) if len(sys.argv) < 4 or any(k in f for k in sys.argv[3:])]
W = 960
ims = []
for f in files:
    im = Image.open(f).convert("RGB")
    ims.append(im.resize((W, im.height * W // im.width), Image.LANCZOS))
cols = 2 if len(ims) > 1 else 1
h = max(i.height for i in ims)
rows = (len(ims) + cols - 1) // cols
sheet = Image.new("RGB", (W * cols, h * rows))
for n, i in enumerate(ims): sheet.paste(i, (n % cols * W, n // cols * h))
sheet.save(sys.argv[2])
