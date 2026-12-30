#!/usr/bin/env python3
"""Aura GX6 icon — original geometric artwork drawn with code.
Created by GeniusX6 (Adhip Pandey). No copied logos, shapes or emoji.
GX family style: gx-black tile, slate edge, diagonal corner cut in the
app accent (sky), red '6' chip drawn from arcs (no font in artwork).
Symbol: an original 2x2 home-grid of rounded tiles above a dock bar —
generic launcher geometry, drawn from scratch for Aura GX6.
Provenance: this script is the source; re-running it regenerates every
density byte-for-byte from the shapes below."""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SS = 2
S = 1024 * SS
BLACK = (7, 10, 18, 255)
WHITE = (242, 245, 249, 255)
RED = (232, 38, 45, 255)
SKY = (56, 189, 248, 255)
GREEN = (34, 197, 94, 255)
SLATE = (51, 65, 85, 255)
CARD = (26, 34, 48, 255)

def sc(v): return v * SS
def box(x0, y0, x1, y1): return [sc(x0), sc(y0), sc(x1), sc(y1)]
def pts(p): return [(sc(x), sc(y)) for x, y in p]
def blend(c, a):
    return tuple(int(BLACK[i] * (1 - a) + c[i] * a) for i in range(3)) + (255,)

def chip(d):
    cx, cy, r = 822, 822, 108
    d.ellipse(box(cx - r, cy - r, cx + r, cy + r), fill=RED)
    d.ellipse(box(cx - r, cy - r, cx + r, cy + r), outline=BLACK, width=sc(10))
    d.ellipse(box(cx - 42, cy - 8, cx + 42, cy + 76), outline=WHITE, width=sc(30))
    d.arc(box(cx - 58, cy - 92, cx + 46, cy + 30), start=95, end=300, fill=WHITE, width=sc(30))

def symbol(d):
    # 2x2 home grid of original rounded tiles, one sky, one green dot.
    tiles = [(210, 190), (540, 190), (210, 520), (540, 520)]
    colours = [SKY, CARD, CARD, CARD]
    for (x, y), c in zip(tiles, colours):
        d.rounded_rectangle(box(x, y, x + 270, y + 270), radius=sc(72),
                            fill=c, outline=SLATE, width=sc(8))
    # simple original glyphs inside tiles: circle, bars, triangle
    d.ellipse(box(600, 250, 750, 400), outline=WHITE, width=sc(34))
    for i in range(3):
        yy = 590 + i * 62
        d.line(pts([(275, yy), (415, yy)]), fill=WHITE, width=sc(34))
    d.polygon(pts([(615, 600), (615, 720), (720, 660)]), fill=GREEN)
    # dock bar
    d.rounded_rectangle(box(190, 860, 700, 940), radius=sc(40), fill=CARD, outline=SLATE, width=sc(8))
    for i, c in enumerate([SKY, WHITE, GREEN]):
        cx = 290 + i * 150
        d.ellipse(box(cx - 26, 874, cx + 26, 926), fill=c)

def make(tile=True, round_=False, foreground=False):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if foreground:
        layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        symbol(ld); chip(ld)
        layer = layer.resize((int(S * 0.72), int(S * 0.72)), Image.LANCZOS)
        img.alpha_composite(layer, (int(S * 0.14), int(S * 0.14)))
        return img
    if tile:
        if round_:
            d.ellipse(box(8, 8, 1016, 1016), fill=BLACK, outline=SLATE, width=sc(10))
        else:
            d.rounded_rectangle(box(8, 8, 1016, 1016), radius=sc(225), fill=BLACK, outline=SLATE, width=sc(10))
        tri = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        ImageDraw.Draw(tri).polygon(pts([(660, 1016), (1016, 660), (1016, 1016)]), fill=blend(SKY, 0.30))
        mask = Image.new("L", (S, S), 0)
        md = ImageDraw.Draw(mask)
        if round_:
            md.ellipse(box(8, 8, 1016, 1016), fill=255)
        else:
            md.rounded_rectangle(box(8, 8, 1016, 1016), radius=sc(225), fill=255)
        img.alpha_composite(Image.composite(tri, Image.new('RGBA', (S, S), (0, 0, 0, 0)), mask))
        d = ImageDraw.Draw(img)
    symbol(d); chip(d)
    return img

def save(img, path, size):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.resize((size, size), Image.LANCZOS).save(path)
    print(path, size)

full = make(); rnd = make(round_=True); fg = make(foreground=True)
bg = Image.new("RGBA", (S, S), BLACK)
ImageDraw.Draw(bg).polygon(pts([(660, 1024), (1024, 660), (1024, 1024)]), fill=blend(SKY, 0.30))

dens = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for name, px in dens.items():
    base = os.path.join(ROOT, "app/src/main/res", f"mipmap-{name}")
    save(full, os.path.join(base, "ic_launcher.png"), px)
    save(rnd, os.path.join(base, "ic_launcher_round.png"), px)
    save(fg, os.path.join(base, "ic_launcher_foreground.png"), int(px * 108 / 48))
    save(bg, os.path.join(base, "ic_launcher_background.png"), int(px * 108 / 48))
save(full, os.path.join(ROOT, "icon-512.png"), 512)
save(full, os.path.join(ROOT, "fdroid-metadata/com.geniusx6.gx6launcher/en-US/images/icon.png"), 512)
print("done")
