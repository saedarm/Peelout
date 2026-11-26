#!/usr/bin/env python3
"""Draws the launcher icon (Mango the jaguar on a jungle-green tile)."""
import os
from PIL import Image, ImageDraw
S = 512
im = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
d.rounded_rectangle([0, 0, S - 1, S - 1], 110, fill=(46, 125, 50))
for i, (x, y, r) in enumerate([(60, 420, 140), (470, 80, 120), (450, 470, 110), (40, 60, 90)]):
    d.ellipse([x - r, y - r * 0.5, x + r, y + r * 0.5], fill=(67, 160, 71))
o, dark, cream = (245, 166, 35), (59, 42, 20), (255, 241, 208)
d.polygon([(120, 190), (150, 70), (225, 150)], fill=o); d.polygon([(392, 190), (362, 70), (287, 150)], fill=o)
d.polygon([(140, 170), (155, 105), (200, 150)], fill=(255, 179, 193)); d.polygon([(372, 170), (357, 105), (312, 150)], fill=(255, 179, 193))
d.ellipse([86, 110, 426, 440], fill=o, outline=(26, 15, 37), width=10)
for (x, y) in [(150, 200), (360, 190), (130, 300), (380, 310), (250, 140)]:
    d.ellipse([x - 16, y - 13, x + 16, y + 13], fill=dark)
d.ellipse([176, 300, 336, 420], fill=cream)
for x in (195, 317):
    d.ellipse([x - 42, 215, x + 42, 315], fill="white", outline=(26, 15, 37), width=5)
    d.ellipse([x - 16, 240, x + 22, 300], fill=(17, 17, 17)); d.ellipse([x + 2, 248, x + 14, 262], fill="white")
d.ellipse([232, 318, 280, 350], fill=(42, 26, 16))
d.arc([200, 330, 256, 390], 20, 160, fill=(42, 26, 16), width=6); d.arc([256, 330, 312, 390], 20, 160, fill=(42, 26, 16), width=6)
mask = Image.new("L", (S, S), 0); ImageDraw.Draw(mask).rounded_rectangle([0, 0, S - 1, S - 1], 110, fill=255)
clean = Image.new("RGBA", (S, S), (0, 0, 0, 0)); clean.paste(im, (0, 0), mask); im = clean
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "android", "res", "drawable", "ic_launcher.png")
im.resize((192, 192), Image.LANCZOS).save(out); im.save("/tmp/icon512.png")
print("wrote", out)
