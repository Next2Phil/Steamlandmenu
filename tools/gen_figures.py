#!/usr/bin/env python3
"""Aussehen der Stadtfiguren Ada, Bruno und Lotte (64 × 64, Aufteilung wie bei Spieler-Skins).

Aufruf: python3 tools/gen_figures.py src/main/resources/assets/citybuildmenu/textures/entity"""
import random
import sys

from PIL import Image

BRASS, BRASS_L, BRASS_D = (200, 151, 58), (240, 203, 112), (138, 98, 36)
GLASS, WHITE, BLACK = (126, 196, 206), (238, 232, 220), (30, 26, 28)

# Teil → (x, y, Breite, Höhe, Tiefe) in der Textur; "+" = zweite Schicht
PARTS = {"head": (0, 0, 8, 8, 8), "head+": (32, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "body+": (16, 32, 8, 12, 4), "rarm": (40, 16, 4, 12, 4), "rarm+": (40, 32, 4, 12, 4),
         "larm": (32, 48, 4, 12, 4), "larm+": (48, 48, 4, 12, 4), "rleg": (0, 16, 4, 12, 4), "rleg+": (0, 32, 4, 12, 4), "lleg": (16, 48, 4, 12, 4), "lleg+": (0, 48, 4, 12, 4)}


def mul(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


class Skin:
    def __init__(self, seed):
        self.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.rnd = random.Random(seed)

    def face(self, part, side):
        x, y, w, h, d = PARTS[part]
        return {"top": (x + d, y, w, d), "bottom": (x + d + w, y, w, d), "right": (x, y + d, d, h), "front": (x + d, y + d, w, h),
                "left": (x + d + w, y + d, d, h), "back": (x + 2 * d + w, y + d, w, h)}[side]

    def px(self, part, side, u, v, c, noise=0.05):
        x, y, w, h = self.face(part, side)
        if 0 <= u < w and 0 <= v < h:
            f = 1 + self.rnd.uniform(-noise, noise)
            self.im.putpixel((x + u, y + v), mul(c, f) + (255,))

    def fill(self, part, c, sides=("top", "bottom", "right", "front", "left", "back"), rows=None, noise=0.05):
        """Fläche mit leichter Körnung, nach unten und an den Kanten dunkler."""
        for s in sides:
            _, _, w, h = self.face(part, s)
            for v in range(h):
                if rows and s not in ("top", "bottom") and not rows[0] <= v < rows[1]:
                    continue
                if rows and (s == "top" and rows[0] > 0 or s == "bottom" and rows[1] < h and rows[1] < 12):
                    continue
                for u in range(w):
                    f = 1.06 - 0.16 * v / max(1, h - 1) if s not in ("top", "bottom") else (1.1 if s == "top" else 0.75)
                    if s in ("right", "left", "back"):
                        f *= 0.93
                    if w > 3 and u in (0, w - 1):
                        f *= 0.94
                    self.px(part, s, u, v, mul(c, f), noise)

    def pat(self, part, side, rows, pal, ox=0, oy=0):
        for v, row in enumerate(rows):
            for u, ch in enumerate(row):
                if ch != ".":
                    self.px(part, side, u + ox, v + oy, pal[ch], 0.02)

    def limbs(self, sleeve, hand, legs, boots, boot_rows=4, cuff=None):
        for a in ("rarm", "larm"):
            self.fill(a, sleeve)
            self.fill(a, hand, rows=(10, 12))
            x, y, w, h = self.face(a, "bottom")
            for i in range(w * h):
                self.im.putpixel((x + i % w, y + i // w), mul(hand, 0.85) + (255,))
            if cuff:
                self.fill(a + "+", cuff, sides=("right", "front", "left", "back"), rows=(8, 10))
        for b in ("rleg", "lleg"):
            self.fill(b, legs)
            self.fill(b, boots, sides=("right", "front", "left", "back", "bottom"), rows=(12 - boot_rows, 12))


def ada():
    s = Skin(1)
    skin, hair, coat, gold = (222, 178, 146), (92, 58, 36), (126, 38, 44), BRASS
    s.fill("head", skin)
    s.fill("head", hair, sides=("top", "back", "right", "left"))
    s.fill("head", hair, sides=("front",), rows=(0, 2))
    p = {"h": hair, "H": mul(hair, 1.25), "w": WHITE, "e": (58, 92, 74), "b": mul(hair, 0.8), "l": (178, 84, 78), "s": mul(skin, 0.88), "g": BRASS, "G": GLASS, "r": (232, 158, 134)}
    s.pat("head", "front", ["hhHHhhhh", "hhhhHhhh", "h......h", "h.bb.bbh", "h.we.ewh", "hr.ss.rh", "...ll...", "........"], p)
    for side in ("right", "left"):  # Haare rahmen das Gesicht, das Ohr bleibt frei
        s.pat("head", side, ["........", "........", "........", "........", "...sss..", "...sss..", "........", "........"], {"s": skin})
    # Zylinder mit Messingband und Zahnrad auf der zweiten Schicht, dazu ein Monokel
    s.fill("head+", (44, 36, 40), sides=("top",))
    s.fill("head+", (44, 36, 40), sides=("front", "right", "left", "back"), rows=(0, 2))
    for side in ("front", "right", "left", "back"):
        s.pat("head+", side, ["", "gggggggg"], {"g": gold})
    s.pat("head+", "front", ["...GG...", "gggGGggg", "........", "....ggg.", "....gGg.", "....ggg."], {"g": gold, "G": BRASS_L})
    s.fill("body", coat)
    s.pat("body", "front", ["rr.ww.rr", "rrrwwrrr", ".rrwwrr.", "..rwwr..", "..gwwg..", "..gwwg..", "..gwwg..", "..gwwg..", "ddddgddd", "...gg...", "...rr...", "...rr..."],
          {"r": mul(coat, 0.75), "w": WHITE, "g": BRASS_L, "d": (60, 36, 26)})
    for side in ("right", "left", "back"):
        s.pat("body", side, [""] * 8 + ["dddddddd"], {"d": (60, 36, 26)})
    # Amtskette
    s.pat("body+", "front", ["g......g", ".g....g.", "..g..g..", "...gg...", "...GG...", "...gg..."], {"g": gold, "G": BRASS_L})
    s.limbs(coat, skin, (58, 44, 50), (48, 32, 26), 5, gold)
    s.fill("rleg+", mul(coat, 0.9), sides=("right", "front", "left", "back"), rows=(0, 4))
    s.fill("lleg+", mul(coat, 0.9), sides=("right", "front", "left", "back"), rows=(0, 4))
    return s


def bruno():
    s = Skin(2)
    skin, hair, shirt, apron = (208, 158, 122), (150, 78, 38), (120, 116, 108), (110, 72, 42)
    s.fill("head", skin)
    s.fill("head", hair, sides=("top", "back"))
    s.fill("head", hair, sides=("right", "left"), rows=(0, 4))
    p = {"h": hair, "H": mul(hair, 1.2), "w": WHITE, "e": (72, 96, 128), "b": mul(hair, 0.8), "m": (150, 84, 74), "s": mul(skin, 0.86), "k": (92, 78, 70)}
    s.pat("head", "front", ["hhhHhhhh", "h......h", "........", ".bb..bb.", ".we..ew.", "..k.ss..", "hhHhhHhh", "hhhmmhhh"], p)
    for side in ("right", "left"):
        s.pat("head", side, [""] * 6 + ["...hhhhh" if side == "right" else "hhhhh...", "..hhhhhh" if side == "right" else "hhhhhh.."], {"h": hair})
    # Vollbart steht vor, Schutzbrille auf der Stirn
    s.pat("head+", "front", ["", "bbbbbbbb", "gGgbbgGg", ".g....g.", "", "", ".h.hh.h.", "hHhhhhHh"], {"b": (60, 42, 30), "g": BRASS, "G": GLASS, "h": hair, "H": mul(hair, 1.2)})
    for side in ("right", "left", "back"):
        s.pat("head+", side, ["", "bbbbbbbb", "bbbbbbbb"], {"b": (60, 42, 30)})
    s.pat("head+", "bottom", ["", "", "", "", "", ".hhhhhh.", "hhhhhhhh", "hhhhhhhh"], {"h": mul(hair, 0.8)})
    s.fill("body", shirt)
    s.pat("body", "front", ["a.ssss.a", "a..ss..a", "a......a", "aaaaaaaa", "aAaaaaAa", "aaaaaaaa", "aappppaa", "aappppaa", "aabbbbaa", "aaaaaaaa", "aaaaaaaa", "aaaaaaaa"],
          {"a": apron, "A": BRASS, "s": skin, "p": mul(apron, 0.75), "b": mul(apron, 1.2)})
    s.pat("body", "back", ["a......a", ".a....a.", "..a..a..", "...aa...", "..a..a..", ".a....a.", "a......a", "aaaaaaaa"], {"a": apron})
    for side in ("right", "left"):
        s.pat("body", side, [""] * 7 + ["aaaa"] * 5, {"a": mul(apron, 0.9)})
    s.pat("body+", "front", [""] * 5 + ["....g...", "...gGg..", "....g..."], {"g": (150, 152, 158), "G": (200, 202, 208)})
    s.limbs(shirt, skin, (70, 74, 88), (44, 34, 30), 4)
    for a in ("rarm", "larm"):  # hochgekrempelte Ärmel, dicke Handschuhe
        s.fill(a, skin, rows=(5, 9), sides=("right", "front", "left", "back"))
        s.fill(a + "+", mul(shirt, 1.12), sides=("right", "front", "left", "back"), rows=(4, 6))
        s.fill(a + "+", (92, 58, 34), sides=("right", "front", "left", "back", "bottom"), rows=(9, 12))
    for b in ("rleg+", "lleg+"):
        s.fill(b, apron, sides=("front",), rows=(0, 5))
    return s


def lotte():
    s = Skin(3)
    skin, hair, dress, vest = (240, 200, 172), (196, 92, 44), (48, 112, 92), (84, 56, 40)
    s.fill("head", skin)
    s.fill("head", hair, sides=("top", "back", "right", "left"))
    p = {"h": hair, "H": mul(hair, 1.2), "w": WHITE, "e": (52, 128, 84), "b": mul(hair, 0.75), "l": (206, 92, 88), "s": mul(skin, 0.9), "r": (240, 164, 144), "f": (220, 160, 124)}
    s.pat("head", "front", ["hHhhhhHh", "hhHhhhhh", "hh....hh", "h.bb.bbh", "h.we.ewh", "hrfssfrh", "h..ll..h", "h......h"], p)
    # Locken und ein flacher Hut mit Feder
    for side in ("right", "left", "back"):
        s.pat("head+", side, ["", "", "", "h.h.h.h.", ".h.h.h.h", "h.h.h.h.", ".h.h.h.h", "h.h.h.h."], {"h": mul(hair, 1.1)})
    s.fill("head+", vest, sides=("top",))
    for side in ("front", "right", "left", "back"):
        s.pat("head+", side, ["vvvvvvvv", "gggggggg"], {"v": vest, "g": dress})
    s.pat("head+", "left", ["..ffF...", ".fFf...."], {"f": (226, 204, 120), "F": (250, 236, 176)})
    s.fill("body", dress)
    s.pat("body", "front", ["v.wssw.v", "v.wwww.v", "vv.ww.vv", "vvv..vvv", "vvgvvgvv", "vvvvvvvv", "vvgvvgvv", "vvvvvvvv", "bbbbGbbb", "", "", ""], {"v": vest, "w": WHITE, "s": skin, "g": BRASS, "b": (54, 36, 28), "G": BRASS_L})
    for side in ("right", "left", "back"):
        s.pat("body", side, ["vvvvvvvv"] * 8 + ["bbbbbbbb"], {"v": mul(vest, 0.92), "b": (54, 36, 28)})
    # Geldbeutel am Gürtel, Kette mit Münze
    s.pat("body+", "front", [".g....g.", "..g..g..", "...GG...", "", "", "", "", "", "", ".ppp....", ".pGp....", ".ppp...."], {"g": BRASS, "G": BRASS_L, "p": (138, 92, 52)})
    s.limbs(WHITE, skin, dress, (78, 48, 34), 3, vest)
    for b in ("rleg+", "lleg+"):
        s.fill(b, mul(dress, 1.08), sides=("right", "front", "left", "back"), rows=(0, 8))
    return s


def main(folder):
    for name, make in (("ada", ada), ("bruno", bruno), ("lotte", lotte)):
        make().im.save(f"{folder}/{name}.png")


if __name__ == "__main__":
    main(sys.argv[1])
