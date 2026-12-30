#!/usr/bin/env python3
"""Aura GX6 v1.0 mock renders — original code-drawn phone frames.
Created by GeniusX6 (Adhip Pandey). These are labelled mock renders of
the real UI layout (not device captures); every shape/text is drawn
here with Pillow + DejaVu Sans (font rendered to pixels, not bundled).
No copied assets, icons or trade dress: app tiles are generic coloured
squares with initials."""
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "screenshots-v1.0")
os.makedirs(OUT, exist_ok=True)
W, H = 720, 1440
BLACK = (7, 10, 18); CARD = (17, 22, 31); CARD2 = (26, 34, 48)
TEXT = (242, 245, 249); SUB = (168, 179, 194); RED = (216, 31, 38)
GREEN = (34, 197, 94); SKY = (56, 189, 248); STROKE = (35, 45, 61)
LIGHT_BG = (247, 248, 250); LIGHT_CARD = (255, 255, 255); LIGHT_TEXT = (17, 24, 39); LIGHT_SUB = (71, 85, 105)

def font(size, bold=False):
    name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    for base in ("/usr/share/fonts/truetype/dejavu/", "/usr/share/fonts/"):
        p = base + name
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()

APPS = [("Phone", SKY), ("Messages", GREEN), ("Camera", (167, 139, 250)), ("Photos", (244, 114, 182)),
        ("Clock", (250, 204, 21)), ("Maps", (45, 212, 191)), ("Mail", (96, 165, 250)), ("Files", (251, 146, 60)),
        ("Music", RED), ("Notes", (163, 230, 53)), ("Bank", (52, 211, 153)), ("Shop", (232, 121, 249))]

def tile(d, x, y, s, label, colour, dark=True, label_colour=None):
    d.rounded_rectangle([x, y, x + s, y + s], radius=int(s * 0.30), fill=colour)
    d.text((x + s / 2, y + s / 2), label[0], font=font(int(s * 0.42), True), fill=(255, 255, 255), anchor="mm")
    d.text((x + s / 2, y + s + 8), label, font=font(24), fill=label_colour or (TEXT if dark else LIGHT_TEXT), anchor="ma")

def frame(title):
    img = Image.new("RGB", (W, H), BLACK)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([6, 6, W - 6, H - 6], radius=48, outline=STROKE, width=4)
    d.text((W / 2, 44), "9:41", font=font(28, True), fill=SUB, anchor="ma")
    d.text((W / 2, H - 52), title, font=font(24), fill=SUB, anchor="ma")
    return img, d

def grid(d, apps, top, dark=True, cols=4):
    cell = (W - 80) // cols
    for i, (label, colour) in enumerate(apps):
        x = 40 + (i % cols) * cell + (cell - 104) // 2
        y = top + (i // cols) * 176
        tile(d, x, y, 104, label, colour, dark)

def home():
    img, d = frame("Aura GX6 — home (mock render)")
    # search bar
    d.rounded_rectangle([36, 84, W - 36, 140], radius=28, fill=CARD, outline=STROKE, width=2)
    d.text((64, 112), "Search apps, contacts, settings…", font=font(25), fill=SUB, anchor="lm")
    # service cards
    for i, (big, small, col) in enumerate([("9:41 AM", "Wed 30 Dec", TEXT), ("86%", "Battery", GREEN), ("GX6", "Widgets", RED)]):
        x = 36 + i * 222
        d.rounded_rectangle([x, 156, x + 206, 282], radius=28, fill=CARD, outline=STROKE, width=2)
        d.text((x + 20, 182), big, font=font(36, True), fill=col)
        d.text((x + 24, 232), small, font=font(23), fill=SUB)
    # large folder tile
    d.rounded_rectangle([40, 292, 372, 560], radius=36, fill=CARD, outline=STROKE, width=2)
    for i, (label, colour) in enumerate(APPS[:6]):
        x = 66 + (i % 3) * 102; y = 318 + (i // 3) * 118
        d.rounded_rectangle([x, y, x + 76, y + 76], radius=23, fill=colour)
        d.text((x + 38, y + 38), label[0], font=font(34, True), fill=(255, 255, 255), anchor="mm")
    d.text((206, 572), "Everyday", font=font(26, True), fill=TEXT, anchor="ma")
    for i, (label, colour) in enumerate(APPS[6:8]):
        tile(d, 430 + i * 160, 330, 104, label, colour)
    grid(d, APPS[8:12], 700)
    # dock
    d.rounded_rectangle([36, 1120, W - 36, 1276], radius=44, fill=CARD, outline=STROKE, width=2)
    for i, (label, colour) in enumerate(APPS[:4]):
        x = 70 + i * 162
        d.rounded_rectangle([x, 1146, x + 104, 1250], radius=31, fill=colour)
        d.text((x + 52, 1198), label[0], font=font(44, True), fill=(255, 255, 255), anchor="mm")
    for i, b in enumerate(["Apps", "Library", "Edit", "Settings"]):
        x = 36 + i * 168
        d.rounded_rectangle([x, 1300, x + 152, 1364], radius=20, fill=CARD2, outline=STROKE, width=2)
        d.text((x + 76, 1332), b, font=font(26), fill=TEXT, anchor="mm")
    img.save(os.path.join(OUT, "01-home-dark.png"))

def drawer():
    img, d = frame("Aura GX6 — app drawer (mock render)")
    d.text((40, 110), "All apps", font=font(52, True), fill=TEXT)
    for i, tab in enumerate(["● All", "Recent", "Frequent", "Groups"]):
        x = 40 + i * 168
        d.rounded_rectangle([x, 286, x + 152, 342], radius=18, fill=CARD2, outline=STROKE, width=2)
        d.text((x + 76, 314), tab, font=font(24), fill=TEXT, anchor="mm")
    d.rounded_rectangle([40, 196, W - 40, 276], radius=24, fill=CARD, outline=STROKE, width=2)
    d.text((72, 218), "Search apps", font=font(32), fill=SUB)
    grid(d, APPS, 380)
    grid(d, [("Weather", SKY), ("Health", GREEN), ("News", (250, 204, 21)), ("Games", RED)], 380 + 528)
    img.save(os.path.join(OUT, "02-drawer-search.png"))

def library():
    img, d = frame("Aura GX6 — app library (mock render)")
    d.text((40, 110), "App library", font=font(52, True), fill=TEXT)
    y = 210
    for cat, apps in [("ESSENTIALS", APPS[:4]), ("SOCIAL & MEDIA", APPS[4:8]), ("MONEY & SHOPPING", APPS[8:12])]:
        d.rounded_rectangle([36, y, W - 36, y + 268], radius=28, fill=CARD, outline=STROKE, width=2)
        d.text((64, y + 24), cat, font=font(26, True), fill=SUB)
        cell = (W - 80) // 4
        for i, (label, colour) in enumerate(apps):
            x = 40 + i * cell + (cell - 92) // 2
            tile(d, x, y + 76, 92, label, colour)
        y += 296
    img.save(os.path.join(OUT, "03-library.png"))

def settings(light=False):
    img = Image.new("RGB", (W, H), LIGHT_BG if light else BLACK)
    d = ImageDraw.Draw(img)
    bg_card = LIGHT_CARD if light else CARD
    tc = LIGHT_TEXT if light else TEXT; sc = LIGHT_SUB if light else SUB
    d.text((40, 110), "Aura GX6 settings", font=font(46, True), fill=tc)
    rows = [("Copy old layout", "›"), ("Home pages", "3"), ("Theme", "Auto"),
            ("Accent colour", "Red"), ("Icon pack", "System"), ("Dock icon size", "48 dp"),
            ("Gestures", "›"), ("Badges", "Dot"), ("Auto backup", "On"),
            ("Set as default home", "›")]
    y = 210
    d.rounded_rectangle([36, y, W - 36, y + len(rows) * 104 + 30], radius=28, fill=bg_card, outline=STROKE if not light else (217, 222, 231), width=2)
    for label, val in rows:
        d.text((68, y + 34), label, font=font(32), fill=tc)
        d.text((W - 68, y + 34), val, font=font(32, True), fill=RED if val == "›" else sc, anchor="ra")
        y += 104
    d.text((W / 2, H - 52), f"Aura GX6 — settings {'light' if light else 'dark'} (mock render)",
           font=font(24), fill=sc, anchor="ma")
    img.save(os.path.join(OUT, "05-settings-light.png" if light else "04-settings-dark.png"))

home(); drawer(); library(); settings(False); settings(True)
print("screenshots in", OUT)
