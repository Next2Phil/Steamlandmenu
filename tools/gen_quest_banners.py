"""Panoramabilder über den Quest-Kapiteln: Pixelbilder 192×48, vierfach vergrößert, im Messingrahmen."""
import math
import random
from PIL import Image, ImageDraw

W, H, SCALE = 192, 48, 4
INK = (29, 21, 18)
BRASS, BRASS_L, BRASS_D = (200, 151, 58), (240, 203, 112), (122, 84, 30)
GLOW = (255, 214, 120)

DAY = [(104, 160, 190), (150, 190, 200), (214, 214, 184), (244, 222, 160)]
DUSK = [(52, 42, 78), (120, 62, 92), (206, 104, 74), (246, 178, 96)]
DAWN = [(74, 96, 134), (142, 134, 158), (226, 166, 140), (250, 214, 150)]
NIGHT = [(12, 14, 34), (22, 26, 56), (36, 42, 78), (58, 64, 100)]
SMOG = [(66, 62, 74), (112, 94, 92), (170, 130, 98), (216, 172, 112)]


class Scene:
    def __init__(self, sky, seed):
        self.r = random.Random(seed)
        self.img = Image.new("RGB", (W, H))
        self.d = ImageDraw.Draw(self.img)
        px = self.img.load()
        n = len(sky)
        for y in range(H):
            t = y / (H - 1) * (n - 1)
            i = min(n - 2, int(t))
            f = t - i
            for x in range(W):  # grobes Punktraster statt weicher Verläufe
                k = i + (1 if f > ((x + 2 * y) % 4 + 0.5) / 4 else 0)
                a, b = sky[k], sky[min(n - 1, k + 1)]
                px[x, y] = tuple(int(a[c] * 0.75 + b[c] * 0.25) for c in range(3))

    def box(self, x, y, w, h, c):
        self.d.rectangle([x, y, x + w - 1, y + h - 1], fill=c)

    def dot(self, x, y, c):
        if 0 <= x < W and 0 <= y < H:
            self.img.putpixel((int(x), int(y)), c)

    def disc(self, x, y, r, c):
        self.d.ellipse([x - r, y - r, x + r, y + r], fill=c)

    def stars(self, n=60):
        for _ in range(n):
            self.dot(self.r.randrange(W), self.r.randrange(28), self.r.choice([(230, 230, 250), (150, 156, 200)]))

    def moon(self, x, y, r=6):
        for px in range(x - r, x + r + 1):
            for py in range(y - r, y + r + 1):
                if (px - x) ** 2 + (py - y) ** 2 <= r * r and (px - x - r // 2) ** 2 + (py - y + r // 3) ** 2 > (r - 1) ** 2:
                    self.dot(px, py, (236, 232, 210))

    def cloud(self, x, y, c, w=18):
        self.box(x, y, w, 2, c)
        self.box(x + 3, y - 2, w - 8, 2, c)
        self.box(x + 6, y - 3, w // 3, 1, c)

    def hills(self, base, amp, c, step=0.05, phase=0.0):
        for x in range(W):
            y = base + math.sin(x * step + phase) * amp + math.sin(x * step * 2.7 + phase * 2) * amp * 0.4
            self.d.line([x, int(y), x, H], fill=c)

    def peaks(self, base, c, snow=None, n=9, lo=8, hi=20):
        x = -10
        while x < W + 10:
            h = self.r.randint(lo, hi)
            w = h + self.r.randint(4, 10)
            for i in range(h):
                half = int(w * (i / h))
                self.box(x + w - half, base - h + i, half * 2 + 1, 1, snow if snow and i < h // 4 else c)
            x += w + self.r.randint(2, W // n)

    def ground(self, y, top, body):
        self.box(0, y, W, H - y, body)
        self.box(0, y, W, 1, top)
        for _ in range(60):
            self.dot(self.r.randrange(W), self.r.randrange(y + 1, H), tuple(max(0, v - 14) for v in body))

    def tree(self, x, y, leaf=(62, 96, 52), h=9):
        self.box(x - 1, y - h // 2, 2, h // 2, (74, 48, 30))
        self.box(x - 4, y - h, 8, h // 2 + 1, leaf)
        self.box(x - 3, y - h - 2, 6, 2, leaf)
        self.box(x - 3, y - h - 1, 3, 2, tuple(min(255, v + 22) for v in leaf))

    def pine(self, x, y, c=(34, 62, 50), h=14):
        for i in range(h - 2):
            half = (i % 4) + i // 4
            self.box(x - half, y - h + i, half * 2 + 1, 1, c)
        self.box(x, y - 2, 1, 2, (60, 40, 28))

    def house(self, x, y, w, h, wall, roof, lit=True, door=True):
        self.box(x, y - h, w, h, wall)
        self.box(x, y - h, 1, h, tuple(max(0, v - 24) for v in wall))
        for i in range(w // 3 + 1):
            self.box(x - 1 + i, y - h - 1 - i, w + 2 - 2 * i, 1, roof)
        for wx in range(x + 2, x + w - 2, 5):
            for wy in range(y - h + 2, y - 5, 6):
                self.box(wx, wy, 2, 3, GLOW if lit and self.r.random() < 0.7 else (54, 60, 74))
        if door:
            self.box(x + w // 2 - 1, y - 4, 3, 4, INK)

    def chimney(self, x, y, h, w=4, c=(108, 62, 50), smoke=(150, 142, 142)):
        self.box(x, y - h, w, h, c)
        self.box(x - 1, y - h, w + 2, 2, tuple(max(0, v - 30) for v in c))
        for i in range(5):
            self.disc(x + 3 + i * 5, y - h - 4 - i * 2, 2 + i // 2, smoke)

    def gear(self, x, y, r, c=BRASS, hub=True):
        for i in range(8):
            a = math.pi * i / 4
            self.disc(x + math.cos(a) * r, y + math.sin(a) * r, max(1, r // 4), c)
        self.disc(x, y, r - 1, c)
        self.disc(x, y, max(1, r - 3), tuple(max(0, v - 40) for v in c))
        if hub:
            self.disc(x, y, max(1, r // 4), INK)

    def lamp(self, x, y, h=12):
        self.box(x, y - h, 1, h, INK)
        self.box(x - 1, y - h - 2, 3, 3, GLOW)

    def tower(self, x, y, h=34):
        """Uhrturm mit Zifferblatt."""
        self.box(x, y - h, 14, h, (128, 92, 70))
        self.box(x + 11, y - h, 3, h, (102, 72, 56))
        for i in range(8):
            self.box(x - 1 + i, y - h - 1 - i, 16 - 2 * i, 1, (58, 84, 88))
        self.disc(x + 6.5, y - h + 8, 5, BRASS_D)
        self.disc(x + 6.5, y - h + 8, 4, (244, 236, 208))
        self.d.line([x + 6, y - h + 8, x + 6, y - h + 5], fill=INK)
        self.d.line([x + 6, y - h + 8, x + 9, y - h + 8], fill=INK)
        self.box(x + 5, y - 7, 4, 7, INK)

    def loco(self, x, y):
        self.box(x, y - 10, 9, 8, (142, 42, 42))
        self.box(x - 1, y - 12, 11, 2, INK)
        self.box(x + 2, y - 9, 4, 3, GLOW)
        self.box(x + 9, y - 8, 15, 6, (44, 48, 58))
        self.box(x + 9, y - 6, 15, 1, BRASS)
        self.box(x + 19, y - 13, 3, 5, INK)
        for i in range(5):
            self.disc(x + 18 - i * 6, y - 16 - i * 2, 2 + i // 2, (226, 222, 216))
        for wx in (x + 3, x + 11, x + 16, x + 21):
            self.disc(wx, y - 1, 2, BRASS_D)
            self.dot(wx, y - 1, BRASS_L)

    def wagon(self, x, y, c):
        self.box(x, y - 8, 16, 6, c)
        self.box(x, y - 9, 16, 1, INK)
        for i in range(3):
            self.box(x + 2 + i * 5, y - 7, 3, 2, GLOW)
        self.disc(x + 3, y - 1, 2, INK)
        self.disc(x + 12, y - 1, 2, INK)
        self.box(x + 16, y - 3, 2, 1, INK)

    def rails(self, y):
        self.box(0, y, W, 1, (150, 150, 158))
        for x in range(0, W, 4):
            self.box(x, y + 1, 2, 1, (84, 58, 40))

    def airship(self, x, y, c=(158, 70, 52)):
        self.d.ellipse([x, y, x + 34, y + 11], fill=c)
        self.d.ellipse([x + 3, y + 1, x + 28, y + 5], fill=tuple(min(255, v + 26) for v in c))
        self.box(x + 16, y, 1, 11, BRASS_D)
        self.box(x + 11, y + 13, 12, 3, (92, 62, 40))
        self.box(x + 12, y + 11, 1, 2, INK)
        self.box(x + 21, y + 11, 1, 2, INK)
        self.box(x - 2, y + 3, 4, 5, BRASS_D)

    def stall(self, x, y, c):
        self.box(x, y - 5, 18, 5, (112, 76, 48))
        for i in range(6):
            self.box(x - 1 + i * 3 + (i > 5), y - 13, 3, 4, c if i % 2 else (240, 232, 214))
        self.box(x, y - 9, 1, 4, INK)
        self.box(x + 16, y - 9, 1, 4, INK)
        for i in range(5):
            self.box(x + 2 + i * 3, y - 7, 2, 2, self.r.choice([(206, 74, 56), (232, 180, 70), (112, 156, 74), BRASS]))

    def person(self, x, y, c, hat=INK):
        self.box(x, y - 4, 3, 4, c)
        self.box(x, y - 7, 3, 3, (232, 181, 143))
        self.box(x, y - 8, 3, 1, hat)

    def finish(self):
        img = self.img.resize((W * SCALE, H * SCALE), Image.NEAREST).convert("RGBA")
        w, h = img.size
        out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        mask = Image.new("L", (w, h), 0)
        ImageDraw.Draw(mask).rounded_rectangle([6, 6, w - 7, h - 7], 10, fill=255)
        d = ImageDraw.Draw(out)
        d.rounded_rectangle([0, 0, w - 1, h - 1], 16, fill=BRASS_D + (255,))
        d.rounded_rectangle([2, 2, w - 3, h - 3], 14, fill=BRASS + (255,))
        out.paste(img, (0, 0), mask)
        d.rounded_rectangle([6, 6, w - 7, h - 7], 10, outline=BRASS_D + (255,), width=2)
        for x, y in ((11, 11), (w - 12, 11), (11, h - 12), (w - 12, h - 12)):
            d.ellipse([x - 6, y - 6, x + 6, y + 6], fill=BRASS_D + (255,))
            d.ellipse([x - 5, y - 5, x + 4, y + 4], fill=BRASS_L + (255,))
        return out


WALLS = [(176, 128, 88), (150, 98, 74), (198, 168, 122), (128, 92, 80)]
ROOFS = [(98, 44, 40), (58, 84, 88), (74, 52, 44)]


def row(s, y, x0, x1, lo=10, hi=20):
    x = x0
    while x < x1:
        w = s.r.randint(11, 18)
        s.house(x, y, w, s.r.randint(lo, hi), s.r.choice(WALLS), s.r.choice(ROOFS))
        x += w + s.r.randint(1, 4)


def ankunft():
    s = Scene(DAWN, 1)
    s.disc(140, 30, 9, (255, 236, 180))
    s.hills(32, 3, (128, 126, 140))
    s.hills(37, 2, (86, 104, 88), 0.08, 2)
    row(s, 41, 116, 190, 8, 17)
    s.tower(150, 41, 28)
    s.ground(41, (128, 142, 72), (92, 74, 48))
    s.airship(40, 6)
    s.box(20, 24, 3, 17, (92, 62, 40)); s.box(12, 25, 22, 7, (132, 92, 56)); s.box(14, 27, 18, 1, BRASS_L); s.box(14, 29, 12, 1, BRASS_L)
    s.person(52, 41, (58, 90, 140)); s.person(60, 41, (142, 42, 42), BRASS)
    s.tree(82, 41); s.tree(98, 41, h=11)
    return s


def zuhause():
    s = Scene(DUSK, 2)
    s.hills(30, 3, (86, 56, 84)); s.hills(36, 2, (62, 62, 62), 0.07, 1)
    s.ground(40, (112, 128, 66), (78, 60, 44))
    s.house(76, 40, 30, 15, WALLS[0], ROOFS[0]); s.chimney(98, 26, 9, 3)
    for x in list(range(40, 74, 4)) + list(range(110, 150, 4)):
        s.box(x, 35, 1, 5, (140, 100, 64))
    s.box(40, 37, 33, 1, (140, 100, 64)); s.box(110, 37, 38, 1, (140, 100, 64))
    s.lamp(70, 40); s.tree(28, 40, h=13); s.tree(164, 40, h=12); s.pine(178, 40)
    s.person(112, 40, (138, 79, 174))
    return s


def werkstatt():
    s = Scene([(46, 36, 32), (62, 46, 38), (82, 58, 44), (98, 70, 50)], 3)
    for x in range(0, W, 12):
        s.box(x, 0, 1, H, (52, 38, 32))
    for i, (x, y, r) in enumerate([(30, 18, 13), (52, 28, 9), (66, 15, 7), (150, 16, 11), (168, 28, 8), (132, 25, 7)]):
        s.gear(x, y, r, [BRASS, (160, 112, 76), (150, 152, 160)][i % 3])
    s.box(80, 4, 36, 18, (76, 84, 110)); s.box(97, 4, 2, 18, INK); s.box(80, 12, 36, 1, INK); s.disc(107, 8, 2, (236, 232, 210))
    s.box(70, 32, 58, 3, (132, 92, 56)); s.box(74, 35, 3, 8, (92, 62, 40)); s.box(120, 35, 3, 8, (92, 62, 40))
    s.box(82, 27, 8, 5, (90, 94, 106)); s.box(84, 25, 10, 2, (120, 124, 136)); s.box(104, 29, 3, 3, BRASS); s.box(111, 26, 2, 6, (142, 42, 42))
    s.ground(42, (112, 84, 62), (70, 50, 40))
    s.person(98, 42, (58, 90, 140), BRASS); s.lamp(20, 42, 8); s.lamp(184, 42, 8)
    return s


def stadt():
    s = Scene(DUSK, 4)
    for x in range(0, W, 9):
        h = s.r.randint(8, 24); s.box(x, 38 - h, 8, h, (92, 56, 80))
    s.chimney(60, 41, 32); row(s, 41, 2, 82, 12, 24); s.tower(88, 41, 31); row(s, 41, 106, 188, 12, 24)
    s.ground(41, (138, 122, 110), (88, 78, 78))
    for x in (30, 84, 104, 156):
        s.lamp(x, 41, 10)
    s.airship(128, 2, (92, 47, 117))
    return s


def bahnhof():
    s = Scene(DAY, 5)
    s.cloud(20, 9, (240, 240, 232)); s.cloud(150, 12, (240, 240, 232), 24)
    s.peaks(36, (118, 132, 140), (236, 238, 240)); s.hills(36, 2, (106, 132, 82))
    s.house(134, 41, 34, 14, WALLS[1], ROOFS[1]); s.box(128, 28, 46, 2, (74, 52, 44)); s.box(130, 30, 1, 11, INK); s.box(171, 30, 1, 11, INK)
    s.disc(151, 22, 3, (244, 236, 208)); s.ground(42, (122, 112, 96), (88, 80, 70)); s.rails(42)
    s.wagon(30, 42, (58, 90, 140)); s.wagon(48, 42, (92, 110, 62)); s.wagon(66, 42, (138, 92, 56)); s.loco(84, 42)
    s.person(140, 41, (38, 48, 86), (166, 44, 40)); s.pine(8, 41); s.pine(184, 41, h=12)
    return s


def uhrturm():
    s = Scene(NIGHT, 6)
    s.stars(); s.moon(40, 11, 7)
    for x in range(0, W, 10):
        h = s.r.randint(6, 16); s.box(x, 40 - h, 9, h, (28, 30, 52))
        if s.r.random() < 0.5:
            s.box(x + 3, 40 - h + 3, 2, 2, (196, 154, 84))
    s.tower(90, 41, 32)
    # Krähe auf dem Dach und Silhouette mit Zahnrad
    s.box(103, 6, 4, 2, INK); s.box(106, 5, 2, 2, INK); s.dot(108, 6, BRASS)
    s.box(133, 32, 5, 9, (92, 88, 120)); s.box(134, 28, 4, 4, (92, 88, 120)); s.box(136, 29, 2, 2, (232, 181, 143)); s.gear(142, 34, 5)
    s.ground(41, (56, 58, 78), (34, 34, 50)); s.lamp(70, 41); s.lamp(160, 41)
    return s


def felder():
    s = Scene(DAY, 7)
    s.disc(30, 10, 5, (255, 240, 180)); s.cloud(90, 8, (244, 244, 236)); s.hills(29, 3, (136, 160, 104)); s.hills(34, 2, (118, 146, 78), 0.06, 1)
    s.ground(38, (214, 178, 78), (190, 148, 58))
    for x in range(0, W, 3):
        s.box(x, 36 + (x // 3) % 2, 1, 5, (232, 198, 98))
    for x in range(1, W, 6):
        s.box(x, 43, 3, 5, (112, 146, 62)); s.dot(x + 1, 43, (224, 122, 48))
    s.box(142, 16, 10, 22, (206, 190, 164)); s.box(141, 14, 12, 3, ROOFS[0])
    for a in (0.4, 1.97, 3.54, 5.11):
        s.d.line([147, 18, 147 + math.cos(a) * 14, 18 + math.sin(a) * 14], fill=(92, 62, 40), width=2)
    s.house(48, 38, 22, 11, WALLS[1], ROOFS[0]); s.tree(84, 38); s.person(108, 41, (142, 42, 42), (214, 178, 78))
    return s


def fabrik():
    s = Scene(SMOG, 8)
    for x in range(0, W, 14):
        h = s.r.randint(8, 18); s.box(x, 40 - h, 12, h, (104, 84, 80))
    for x in (24, 40, 122, 170):
        s.chimney(x, 34, 20, 5)
    for x in range(56, 116, 12):
        s.d.polygon([(x, 30), (x, 21), (x + 11, 30)], fill=(94, 70, 62)); s.box(x + 1, 24, 2, 5, GLOW)
    s.box(12, 30, 168, 12, (120, 80, 62))
    for x in range(16, 176, 8):
        s.box(x, 33, 4, 4, GLOW if s.r.random() < 0.7 else (64, 60, 66))
    s.d.rounded_rectangle([132, 20, 160, 34], 5, fill=(176, 116, 78)); s.box(144, 20, 2, 14, BRASS_D); s.gear(146, 27, 5)
    s.ground(42, (118, 100, 86), (78, 66, 62)); s.lamp(8, 42)
    return s


def bank():
    s = Scene(DAY, 9)
    s.cloud(14, 10, (244, 244, 236)); s.cloud(158, 7, (244, 244, 236)); row(s, 41, 0, 52, 10, 18); row(s, 41, 142, 190, 10, 18)
    s.d.polygon([(58, 16), (96, 4), (134, 16)], fill=(214, 204, 182)); s.box(58, 16, 77, 3, (188, 176, 152)); s.box(62, 19, 69, 20, (158, 146, 126))
    for x in range(64, 130, 10):
        s.box(x, 19, 4, 20, (230, 222, 202)); s.box(x + 3, 19, 1, 20, (188, 176, 152))
    s.gear(96, 12, 4); s.box(90, 27, 12, 12, (74, 52, 44)); s.box(95, 27, 1, 12, BRASS); s.box(56, 39, 81, 3, (204, 194, 170))
    s.ground(42, (150, 140, 124), (112, 104, 94)); s.person(80, 42, (92, 47, 117), (92, 47, 117)); s.person(110, 42, (43, 35, 32))
    return s


def markt():
    s = Scene(DAWN, 10)
    row(s, 38, 0, 190, 12, 22); s.ground(41, (170, 146, 116), (124, 104, 84))
    for x, c in ((8, (166, 44, 40)), (40, (58, 90, 140)), (74, (138, 79, 174)), (110, (78, 122, 62)), (146, (206, 122, 48))):
        s.stall(x, 42, c)
    for x, c in ((31, (92, 47, 117)), (63, (142, 42, 42)), (97, (58, 90, 140)), (134, (43, 35, 32)), (172, (78, 104, 58))):
        s.person(x, 44, c)
    s.lamp(100, 42, 16)
    return s


def fest():
    s = Scene(NIGHT, 11)
    s.stars(40)
    for x, y, c in ((40, 11, (240, 120, 90)), (96, 8, (250, 214, 110)), (150, 12, (120, 200, 220))):
        for i in range(12):
            a = math.pi * i / 6
            for r in (4, 6, 8):
                s.dot(x + math.cos(a) * r, y + math.sin(a) * r * 0.9, c)
    row(s, 41, 0, 190, 8, 16)
    for x in range(W):
        y = 25 + int(3 * math.sin(math.pi * (x % 32) / 32))
        s.dot(x, y, INK)
        if x % 5 == 0:
            s.box(x, y + 1, 2, 2, [(206, 74, 56), (232, 180, 70), (92, 170, 190), (138, 79, 174)][(x // 5) % 4])
    s.ground(41, (110, 92, 90), (72, 60, 66))
    for i in range(16):
        s.person(14 + i * 11 + s.r.randint(-2, 2), 44, s.r.choice([(142, 42, 42), (58, 90, 140), (138, 79, 174), (78, 122, 62), BRASS]))
    return s


def wildnis():
    s = Scene(DAY, 12)
    s.cloud(130, 7, (244, 244, 236)); s.peaks(38, (112, 124, 136), (238, 240, 242), 7, 14, 28); s.hills(37, 2, (74, 106, 70)); s.ground(42, (92, 120, 62), (78, 66, 48))
    for x in range(4, 190, 9):
        if not 80 < x < 118:
            s.pine(x + s.r.randint(-2, 2), 42, s.r.choice([(34, 62, 50), (44, 78, 56)]), s.r.randint(11, 18))
    s.d.polygon([(88, 42), (97, 31), (106, 42)], fill=(190, 148, 92)); s.d.polygon([(95, 42), (97, 35), (99, 42)], fill=INK)
    s.box(112, 40, 4, 2, (92, 62, 40)); s.box(113, 37, 2, 3, (250, 160, 60)); s.dot(113, 36, GLOW); s.person(82, 42, (166, 72, 48), (150, 108, 62))
    return s


def arena():
    s = Scene(DUSK, 13)
    s.box(20, 14, 152, 26, (142, 112, 92)); s.box(20, 13, 152, 2, (176, 144, 114)); s.box(20, 26, 152, 2, (112, 86, 72))
    for x in range(26, 168, 10):
        for y in (17, 29):
            s.box(x, y + 1, 6, 8, (58, 40, 40)); s.box(x + 1, y, 4, 1, (58, 40, 40))
    for x in range(24, 172, 24):
        s.box(x, 4, 1, 10, INK); s.d.polygon([(x + 1, 4), (x + 8, 6), (x + 1, 9)], fill=(166, 44, 40))
    s.ground(39, (206, 170, 112), (180, 142, 92))
    s.person(82, 43, (150, 152, 160), (150, 152, 160)); s.box(86, 38, 1, 5, (220, 224, 230)); s.person(108, 43, (72, 112, 66), (60, 92, 56)); s.box(105, 40, 3, 1, (72, 112, 66))
    return s


def nacht():
    s = Scene(NIGHT, 14)
    s.stars(70); s.moon(152, 11, 7)
    for x in range(0, W, 13):
        h = s.r.randint(12, 28); s.box(x, 42 - h, 12, h, (24, 24, 42)); s.box(x, 42 - h, 12, 1, (52, 54, 82))
        for wy in range(42 - h + 3, 38, 6):
            if s.r.random() < 0.3:
                s.box(x + s.r.choice([2, 7]), wy, 2, 3, (196, 154, 84))
    s.ground(41, (56, 58, 78), (32, 32, 48))
    for x in (40, 96, 150):
        s.lamp(x, 41, 13)
        for i in range(8):
            s.dot(x - 4 + i, 42, (120, 104, 70))
    s.box(104, 33, 5, 9, (92, 88, 120)); s.box(103, 30, 7, 1, (70, 66, 92)); s.box(104, 28, 5, 2, (70, 66, 92)); s.box(105, 31, 3, 2, (232, 181, 143))
    s.box(62, 9, 3, 1, (92, 88, 120)); s.box(66, 9, 3, 1, (92, 88, 120)); s.box(64, 10, 3, 1, (92, 88, 120))
    return s


def scenes():
    for f in (ankunft, zuhause, werkstatt, stadt, bahnhof, uhrturm, felder, fabrik, bank, markt, fest, wildnis, arena, nacht):
        yield f.__name__, f().finish()
