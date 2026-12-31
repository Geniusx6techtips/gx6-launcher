#!/usr/bin/env python3
"""Aura GX6 v3.0 mock renders — labelled mocks, not device captures.
Original code-drawn frames by GeniusX6 (Adhip Pandey); generic tiles."""
import os
from PIL import Image, ImageDraw, ImageFont
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "screenshots-v3.0"); os.makedirs(OUT, exist_ok=True)
W,H=720,1440
BLACK=(7,10,18); CARD=(17,22,31); CARD2=(26,34,48); TEXT=(242,245,249)
SUB=(168,179,194); RED=(216,31,38); STROKE=(35,45,61)
APPS=[("Phone",(56,189,248)),("Messages",(34,197,94)),("Camera",(167,139,250)),("Photos",(244,114,182)),
("Clock",(250,204,21)),("Maps",(45,212,191)),("Mail",(96,165,250)),("Files",(251,146,60)),
("Music",RED),("Notes",(163,230,53)),("Bank",(52,211,153)),("Shop",(232,121,249))]
def font(size,bold=False):
    n="DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    for b in ("/usr/share/fonts/truetype/dejavu/","/usr/share/fonts/"):
        if os.path.exists(b+n): return ImageFont.truetype(b+n,size)
    return ImageFont.load_default()
def frame(title):
    img=Image.new("RGB",(W,H),BLACK); d=ImageDraw.Draw(img)
    d.rounded_rectangle([6,6,W-6,H-6],radius=48,outline=STROKE,width=4)
    d.text((W/2,H-52),title,font=font(24),fill=SUB,anchor="ma")
    return img,d
def tile(d,x,y,s,label,colour):
    d.rounded_rectangle([x,y,x+s,y+s],radius=int(s*0.30),fill=colour)
    d.text((x+s/2,y+s/2),label[0],font=font(int(s*0.42),True),fill=(255,255,255),anchor="mm")
    d.text((x+s/2,y+s+8),label,font=font(24),fill=TEXT,anchor="ma")
def grid(d,apps,top,cols=4):
    cell=(W-80)//cols
    for i,(label,colour) in enumerate(apps):
        tile(d,40+(i%cols)*cell+(cell-104)//2,top+(i//cols)*176,104,label,colour)
def home_base(title):
    img,d=frame(title)
    d.text((56,90),"9:41",font=font(72,True),fill=TEXT)
    d.text((58,176),"Thu 31 December",font=font(28),fill=SUB)
    d.rounded_rectangle([40,240,W-40,312],radius=36,fill=CARD2)
    d.text((76,276),"Search apps",font=font(28),fill=SUB,anchor="lm")
    grid(d,APPS,380)
    d.text((W/2,1160),"●  ○  ○",font=font(26),fill=SUB,anchor="ma")
    d.rounded_rectangle([40,1220,W-40,1360],radius=44,fill=CARD2)
    for i,(label,colour) in enumerate(APPS[:4]):
        tile(d,70+i*160,1244,96,label,colour)
    return img,d
# 01 home
img,d=home_base("MOCK RENDER — Aura GX6 3.0 home")
d.rounded_rectangle([250,700,470,920],radius=56,outline=RED,width=5)
d.text((360,660),"drop = folder",font=font(26,True),fill=RED,anchor="ma")
img.save(f"{OUT}/01-home.png")
# 02 long-press menu, settings first
img,d=home_base("MOCK RENDER — hold empty space")
d.rounded_rectangle([60,420,W-60,1060],radius=36,fill=CARD,outline=STROKE,width=2)
d.text((100,470),"Aura GX6",font=font(36,True),fill=TEXT)
items=["⚙  Aura GX6 settings — customise everything","Edit home screen","Add a widget",
       "Wallpaper","App library","All apps","Home pages"]
for i,t in enumerate(items):
    y=550+i*72
    if i==0: d.rounded_rectangle([84,y-14,W-84,y+48],radius=18,fill=RED)
    d.text((104,y+16),t,font=font(27,i==0),fill=(255,255,255) if i==0 else TEXT,anchor="lm")
img.save(f"{OUT}/02-hold-for-settings.png")
# 03 settings hub
img,d=frame("MOCK RENDER — settings hub")
d.text((56,80),"Aura GX6 settings",font=font(42,True),fill=TEXT)
d.text((56,140),"Customise everything · free · v3.0.0",font=font(26),fill=SUB)
sections=[("FIND A SETTING","Search settings…  presets Clean/Pro/Compact/Large"),
("DESKTOP","Columns · rows · pages · home page · lock"),
("DOCK","Apps · style · labels · icon size"),
("APP DRAWER","A–Z rail · Suggested · frosted · hidden apps"),
("FOLDERS","Preview · columns · icon size"),
("LOOK & FEEL","Theme · icon shape/pack · colours · wallpaper"),
("GESTURES","Swipe · double-tap · pinch · two-finger"),
("BACKUP & RESTORE","Export · restore · restore points"),
("UPDATES","Check for updates · what's new")]
y=210
for title,sub in sections:
    d.rounded_rectangle([40,y,W-40,y+118],radius=28,fill=CARD,outline=STROKE,width=2)
    d.text((72,y+34),title,font=font(26,True),fill=SUB)
    d.text((72,y+78),sub,font=font(26),fill=TEXT)
    y+=138
img.save(f"{OUT}/03-settings-hub.png")
# 04 drawer
img,d=frame("MOCK RENDER — drawer A–Z rail + Suggested")
d.text((56,80),"All apps",font=font(42,True),fill=TEXT)
d.rounded_rectangle([40,150,W-150,222],radius=24,fill=CARD,outline=STROKE,width=2)
d.text((72,186),"Search…",font=font(28),fill=SUB,anchor="lm")
d.rounded_rectangle([W-130,150,W-40,222],radius=24,fill=CARD2)
d.text((W-85,186),"⚙",font=font(36),fill=TEXT,anchor="mm")
grid(d,APPS,300); grid(d,APPS[:8],860)
for i,ch in enumerate("ABCDEFGHIJKLMNOPQRSTUVWXYZ#"):
    d.text((W-34,300+i*38),ch,font=font(22,True),fill=SUB,anchor="ma")
img.save(f"{OUT}/04-drawer.png")
print("mocks:",sorted(os.listdir(OUT)))
