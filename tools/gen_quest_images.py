#!/usr/bin/env python3
"""Bilder fürs Steamland-Questbuch (ohne Text, damit sie in jeder Sprache passen).

Ausgabe: src/main/resources/assets/citybuildmenu/textures/quests/*.png
  portrait_<figur>.png          Medaillon mit Pixel-Porträt der Figur
  plaque.png                    Messing-Schild für Abschnitts-Überschriften (Item-Bild kommt darüber)
  wreath.png                    Zahnrad-Kranz hinter dem Kapitel-Abschluss
  ribbon.png                    schmales Schild für beschriftete Zwischenüberschriften
  banner_<szene>.png            Panorama über jedem Kapitel (siehe gen_quest_banners.py)
  card_<figur>.png              breite Karte über dem Text: Figur vor ihrem Arbeitsplatz
  book_bg.png, page_bg.png      Hintergrund-Kacheln für Buch und Quest-Fenster (ftb_quests_theme.txt)
"""
import math
import os
from PIL import Image, ImageDraw, ImageFilter
import gen_quest_banners

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "citybuildmenu", "textures", "quests")

BRASS = (200, 151, 58)
BRASS_LIGHT = (240, 203, 112)
BRASS_DARK = (122, 84, 30)
STEEL = (52, 50, 56)
STEEL_LIGHT = (84, 80, 88)

PORTRAITS = {
    "ada": ([
        "....kkkkkkkk....",
        "....kTTTTTTk....",
        "....kTTTTTTk....",
        "....kbbbbbbk....",
        "..kkkkkkkkkkkk..",
        "...kHssssssHk...",
        "...kHskssksHk...",
        "...kHssssssHk...",
        "...kHssSSssHk...",
        "...kHssmmssHk...",
        "....kHssssHk....",
        "...kkkSSSSkkk...",
        "..kCCCwwwwCCCk..",
        ".kCCCCCwbCCCCCk.",
        ".kCCCCCCbCCCCCk.",
        ".kCCCCCCCCCCCCk.",
    ], {"T": (43, 35, 32), "H": (74, 46, 28), "C": (142, 42, 42), "bg": (92, 52, 30)}),
    "bruno": ([
        "................",
        "....kkkkkkkk....",
        "...kHHHHHHHHk...",
        "...kgggbbgggk...",
        "...kgGgbbgGgk...",
        "...kHssssssHk...",
        "...kHskssksHk...",
        "...kHssssssHk...",
        "...kHssSSssHk...",
        "...kHHmmmmHHk...",
        "....kHHHHHHk....",
        "...kkkSSSSkkk...",
        "..kCCCwwwwCCCk..",
        ".kCCbCCwwCCbCCk.",
        ".kCCbCCCCCCbCCk.",
        ".kCCCCCCCCCCCCk.",
    ], {"H": (196, 98, 45), "C": (58, 90, 140), "bg": (34, 66, 86)}),
    "lotte": ([
        "..........F.....",
        ".....kkkkkFk....",
        "....kPPPPPPk....",
        "..kkkPPPPPPkkk..",
        "..kPPPPPPPPPPk..",
        "...kHssssssHk...",
        "...kHskssksHk...",
        "...kHssssssHk...",
        "..kHHssSSssHHk..",
        "..kHHssmmssHHk..",
        "..kHHHssssHHHk..",
        "..kHHkSSSSkHHk..",
        "..kCCCwwwwCCCk..",
        ".kCCCCCwbCCCCCk.",
        ".kCCCCCCbCCCCCk.",
        ".kCCCCCCCCCCCCk.",
    ], {"P": (138, 79, 174), "F": (240, 230, 200), "H": (230, 195, 90), "C": (92, 47, 117), "bg": (70, 40, 84)}),
    "kalle": ([
        "....kkkkkkkk....",
        "...kWWWWWWWWk...",
        "...kWWWWWWWWk...",
        "....kWWWWWWk....",
        "....kwwwwwwk....",
        "...kHssssssHk...",
        "...kHskssksHk...",
        "...ksPssssPsk...",
        "...kssSSSSssk...",
        "...ksHHmmHHsk...",
        "....kssssssk....",
        "...kkkSSSSkkk...",
        "..kCCCRRRRCCCk..",
        ".kCCCCCRRCCCCCk.",
        ".kCCCWCCCCWCCCk.",
        ".kCCCWCCCCWCCCk.",
    ], {"W": (246, 242, 232), "H": (96, 62, 38), "P": (236, 150, 120), "C": (214, 208, 196), "R": (178, 52, 44), "bg": (96, 74, 40)}),
    "nora": ([
        "................",
        ".....kkkkkk.....",
        "...kkTTTTTTkk...",
        "..kTTTTTTTTTTk..",
        ".kkkkkkkkkkkkkk.",
        "...kHssssssHk...",
        "...kHskssksHk...",
        "...kHssssssHk...",
        "...kHssSSssHk...",
        "...kHssmmssHkH..",
        "....kssssssk.HH.",
        "...kkkSSSSkkkH..",
        "..kCCGGGGGGCCk..",
        ".kCbCCGGGGCCCCk.",
        ".kCCbCCCCCCCCCk.",
        ".kCCCbCCCCCCCCk.",
    ], {"T": (150, 108, 62), "H": (156, 62, 32), "C": (78, 104, 58), "G": (204, 170, 96), "bg": (40, 70, 44)}),
    "gustav": ([
        "................",
        "....kkkkkkkk....",
        "...kBBBbbBBBk...",
        "...kBBBbbBBBk...",
        "..kRRRRRRRRRRk..",
        "..kkkkkkkkkkkk..",
        "...kHskssksHk...",
        "...kHssssssHk...",
        "...kHssSSssHk...",
        "...ksHHHHHHsk...",
        "...kHHHmmHHHk...",
        "...kkkSSSSkkk...",
        "..kBBBwwwwBBBk..",
        ".kBBBBBwwBBBBBk.",
        ".kBBbBBBBBBbBBk.",
        ".kBBbBBBBBBbBBk.",
    ], {"B": (38, 48, 86), "R": (166, 44, 40), "H": (188, 186, 184), "bg": (58, 58, 72)}),
    "kraehe": ([
        "......kkkk......",
        "....kkBBBBkk....",
        "...kBBBBBBBBk...",
        "...kBBhhhhBBk...",
        "..kBBhhhhhhBBk..",
        "..kBhsssssshBk..",
        "..kBhsesseshBk..",
        "..kBhsssssshBk..",
        "..kBhrssssShBk..",
        "..kBBhssmshBBk..",
        "...kBBhsshBBk...",
        "...kBBBSSBBBk...",
        "..kBBBBbbBBBBk..",
        ".kBvBBBBBBBBvBk.",
        ".kBBvBBBBBBvBBk.",
        ".kBBBvBBBBvBBBk.",
    ], {"B": (44, 42, 56), "h": (24, 20, 28), "e": (92, 190, 170), "r": (96, 72, 62), "v": (78, 74, 104), "bg": (74, 80, 104)}),
}
COMMON = {"k": (29, 21, 18), "s": (232, 181, 143), "S": (201, 143, 107), "m": (165, 74, 60), "w": (238, 228, 208),
          "b": BRASS, "g": (111, 183, 201), "G": (216, 243, 247)}


def pixel_portrait(rows, colors):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row)
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            c = colors.get(ch) or COMMON[ch]
            img.putpixel((x, y), c + (255,))
    return img


def gear_ring(size, teeth, r_out, r_in, r_hole, color, light, dark):
    """Zahnrad (Supersampling, danach verkleinert)."""
    S = 4
    big = size * S
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cx = cy = big / 2
    pts = []
    n = teeth * 4
    for i in range(n):
        a = 2 * math.pi * i / n
        r = r_out if (i % 4) in (1, 2) else r_in
        pts.append((cx + math.cos(a) * r * S, cy + math.sin(a) * r * S))
    d.polygon(pts, fill=dark)
    shrink = [(cx + (x - cx) * 0.94, cy + (y - cy) * 0.94) for x, y in pts]
    d.polygon(shrink, fill=color)
    # Glanzlicht oben links
    hl = Image.new("L", (big, big), 0)
    ImageDraw.Draw(hl).ellipse([cx - r_in * S, cy - r_in * S, cx + r_in * S * 0.2, cy + r_in * S * 0.2], fill=90)
    hl = hl.filter(ImageFilter.GaussianBlur(6 * S))
    lay = Image.new("RGBA", (big, big), light + (0,))
    lay.putalpha(hl)
    mask = img.split()[3]
    img = Image.alpha_composite(img, Image.composite(lay, Image.new("RGBA", (big, big), (0, 0, 0, 0)), mask))
    d = ImageDraw.Draw(img)
    if r_hole:
        d.ellipse([cx - (r_hole + 1.2) * S, cy - (r_hole + 1.2) * S, cx + (r_hole + 1.2) * S, cy + (r_hole + 1.2) * S], fill=dark)
        d.ellipse([cx - r_hole * S, cy - r_hole * S, cx + r_hole * S, cy + r_hole * S], fill=(0, 0, 0, 0))
    return img.resize((size, size), Image.LANCZOS)


def medallion(name):
    rows, colors = PORTRAITS[name]
    size = 96
    img = gear_ring(size, 12, 47, 42, 0, BRASS, BRASS_LIGHT, BRASS_DARK)
    d = ImageDraw.Draw(img)
    r = 36
    c = size / 2
    d.ellipse([c - r - 2, c - r - 2, c + r + 2, c + r + 2], fill=BRASS_DARK + (255,))
    bg = colors["bg"]
    d.ellipse([c - r, c - r, c + r, c + r], fill=bg + (255,))
    # leichter Verlauf im Hintergrund
    grad = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    for i in range(r, 0, -2):
        a = int(60 * (1 - i / r))
        gd.ellipse([c - i, c - i - 6, c + i, c + i - 6], fill=(255, 255, 255, a // 6))
    circle = Image.new("L", (size, size), 0)
    ImageDraw.Draw(circle).ellipse([c - r, c - r, c + r, c + r], fill=255)
    grad.putalpha(Image.composite(grad.split()[3], Image.new("L", (size, size), 0), circle))
    img = Image.alpha_composite(img, grad)
    p = pixel_portrait(rows, colors).resize((64, 64), Image.NEAREST)
    # Porträt in den Kreis schneiden (unten rund abgeschnitten)
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    layer.paste(p, (16, 20), p)
    layer.putalpha(Image.composite(layer.split()[3], Image.new("L", (size, size), 0), circle))
    img = Image.alpha_composite(img, layer)
    return img


def plaque():
    size = 64
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([1, 1, size - 2, size - 2], 9, fill=BRASS_DARK + (255,))
    d.rounded_rectangle([3, 3, size - 4, size - 4], 8, fill=BRASS + (255,))
    d.rounded_rectangle([4, 4, size - 6, size - 6], 7, outline=BRASS_LIGHT + (255,), width=1)
    d.rounded_rectangle([8, 8, size - 9, size - 9], 5, fill=STEEL + (255,))
    d.rounded_rectangle([9, 9, size - 10, size - 10], 4, outline=STEEL_LIGHT + (255,), width=1)
    for x, y in ((5.5, 5.5), (size - 7.5, 5.5), (5.5, size - 7.5), (size - 7.5, size - 7.5)):
        d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=BRASS_DARK + (255,))
        d.point((int(x) - 1, int(y) - 1), fill=BRASS_LIGHT + (255,))
    return img


def wreath():
    return gear_ring(128, 16, 63, 56, 44, BRASS, BRASS_LIGHT, BRASS_DARK)


def ribbon():
    """Schmales Messingschild 7:0,9 – die Beschriftung setzt FTB Quests darüber."""
    w, h = 448, 58
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for x0, x1, tip in ((0, 60, 16), (w - 1, w - 61, w - 17)):
        d.polygon([(x0, 14), (x1, 14), (x1, h - 4), (x0, h - 4), (tip, 34)], fill=BRASS_DARK + (255,))
    d.rounded_rectangle([34, 2, w - 35, h - 12], 8, fill=BRASS_DARK + (255,))
    d.rounded_rectangle([36, 4, w - 37, h - 14], 7, fill=BRASS + (255,))
    d.rounded_rectangle([40, 8, w - 41, h - 18], 5, fill=STEEL + (255,), outline=BRASS_LIGHT + (255,))
    return img


# Arbeitsplatz jeder Figur: Szene aus gen_quest_banners und Bildausschnitt (linker Rand)
PLACES = {"ada": ("stadt", 0), "bruno": ("werkstatt", 0), "lotte": ("markt", 0), "kalle": ("felder", 0),
          "nora": ("wildnis", 0), "gustav": ("bahnhof", 0), "kraehe": ("nacht", 0)}
CARD_W, CARD_H = 600, 96  # wird halb so groß angezeigt (300×48)


def card(name, scenes):
    """Figur vor ihrem Arbeitsplatz, nach links abgedunkelt, im schmalen Messingrahmen."""
    scene, _ = PLACES[name]
    src = scenes[scene].convert("RGB")
    # Rahmen der Szene abschneiden, unteren Teil nehmen
    w, h = src.size
    src = src.crop((16, 16, w - 16, h - 16))
    k = CARD_W / src.size[0]
    src = src.resize((CARD_W, round(src.size[1] * k)), Image.NEAREST)
    top = src.size[1] - CARD_H
    img = src.crop((0, top, CARD_W, top + CARD_H)).convert("RGBA")
    shade = Image.new("RGBA", (CARD_W, CARD_H), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shade)
    for x in range(CARD_W):
        a = int(215 * max(0.0, 1 - x / 330)) + 40
        sd.line([(x, 0), (x, CARD_H)], fill=(24, 14, 30, min(255, a)))
    img = Image.alpha_composite(img, shade)
    mask = Image.new("L", (CARD_W, CARD_H), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, CARD_W - 1, CARD_H - 1], 8, fill=255)
    img.putalpha(mask)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, CARD_W - 1, CARD_H - 1], 8, outline=BRASS_DARK + (255,), width=2)
    d.rounded_rectangle([2, 2, CARD_W - 3, CARD_H - 3], 6, outline=BRASS + (255,), width=2)
    med = medallion(name).resize((84, 84), Image.LANCZOS)
    img.alpha_composite(med, (10, 6))
    return img


def tile(base, line, dot, size=64, step=16):
    """Ruhige Kachel wie Konstruktionspapier: feine Linien, kleine Punkte an den Kreuzungen."""
    img = Image.new("RGB", (size, size), base)
    d = ImageDraw.Draw(img)
    for i in range(0, size, step):
        d.line([(i, 0), (i, size)], fill=line)
        d.line([(0, i), (size, i)], fill=line)
    for x in range(0, size, size // 2):
        for y in range(0, size, size // 2):
            d.point([(x, y), ((x + 1) % size, y), (x, (y + 1) % size), ((x - 1) % size, y), (x, (y - 1) % size)], fill=dot)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    scenes = dict(gen_quest_banners.scenes())
    for n in PORTRAITS:
        card(n, scenes).save(os.path.join(OUT, "card_%s.png" % n))
    tile((33, 22, 42), (39, 27, 49), (74, 54, 58)).save(os.path.join(OUT, "book_bg.png"))
    tile((26, 17, 33), (29, 20, 37), (36, 25, 44)).save(os.path.join(OUT, "page_bg.png"))
    for n in PORTRAITS:
        medallion(n).save(os.path.join(OUT, "portrait_%s.png" % n))
    plaque().save(os.path.join(OUT, "plaque.png"))
    wreath().save(os.path.join(OUT, "wreath.png"))
    ribbon().save(os.path.join(OUT, "ribbon.png"))
    for n, img in gen_quest_banners.scenes():
        img.save(os.path.join(OUT, "banner_%s.png" % n))
    print("Bilder geschrieben nach", os.path.normpath(OUT))


if __name__ == "__main__":
    main()
