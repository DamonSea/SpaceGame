#!/usr/bin/env python3
"""Generates the Star Fire app icon from the in-game ship sprite: the ship on a starry space tile.

Writes packaging/starfire.png/.ico/.icns (the Mac and Windows apps) and
Images/app_icon.png (the game window / Dock icon). Needs Pillow.
"""
import os
import random
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
S = 1024
M = 72            # margin around the tile
R = 210           # corner radius

TOP, BOTTOM = (40, 22, 90), (6, 6, 24)   # deep purple to near-black

# --- space tile with a vertical gradient
grad = Image.new('RGBA', (S, S))
gd = ImageDraw.Draw(grad)
for y in range(S):
    t = y / (S - 1)
    gd.line([(0, y), (S, y)], fill=tuple(round(a + (b - a) * t) for a, b in zip(TOP, BOTTOM)) + (255,))

# stars
rnd = random.Random(7)
for _ in range(140):
    x, y = rnd.randrange(S), rnd.randrange(S)
    r = rnd.choice([2, 2, 3, 4])
    b = rnd.randrange(140, 256)
    gd.ellipse([x - r, y - r, x + r, y + r], fill=(b, b, b, 255))

mask = Image.new('L', (S, S), 0)
ImageDraw.Draw(mask).rounded_rectangle([M, M, S - M, S - M], radius=R, fill=255)
img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
img.paste(grad, (0, 0), mask)

# --- the ship, scaled up with hard pixel edges, with a soft glow behind it
ship = Image.open(os.path.join(ROOT, 'Images', 'Asteroid Destroyer.png')).convert('RGBA')
bbox = ship.getbbox()
ship = ship.crop(bbox)
scale = int((S - 2 * M) * 0.62 / max(ship.size))
ship = ship.resize((ship.width * scale, ship.height * scale), Image.NEAREST)
sx, sy = (S - ship.width) // 2, (S - ship.height) // 2 + 20

glow = Image.new('RGBA', (S, S), (0, 0, 0, 0))
glow_shape = Image.new('RGBA', ship.size, (90, 170, 255, 200))
glow.paste(glow_shape, (sx, sy), ship.split()[3])
glow = glow.filter(ImageFilter.GaussianBlur(40))
img = Image.alpha_composite(img, Image.composite(glow, Image.new('RGBA', (S, S)), mask))
img.paste(ship, (sx, sy), ship)

img.save(os.path.join(HERE, 'starfire.png'))
img.save(os.path.join(HERE, 'starfire.ico'), sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
img.save(os.path.join(HERE, 'starfire.icns'))
img.resize((256, 256), Image.LANCZOS).save(os.path.join(ROOT, 'Images', 'app_icon.png'))
print('wrote packaging/starfire.png/.ico/.icns and Images/app_icon.png')
