"""Draws the people of the demo town and gives them the animations of smoke_model.py."""
import json
import pathlib
import random
import sys

from PIL import Image

import smoke_model

FOLK = {
    # name: skin, hair, long hair, top, sleeves, legs, shoes, extra (color)
    "farmer": ("e0ac7e", "5b3a1e", 0, "c9b07a", "c9b07a", "3f5f8f", "4a3322", ("straw", "d9b34a")),
    "baker": ("f0c8a0", "6e4a2a", 0, "e9e4da", "e9e4da", "6b5a4a", "3a2c22", ("apron", "ffffff")),
    "florist": ("f3cfae", "b5502b", 1, "3fa27a", "f1e9d8", "2c6e55", "5a3a26", ("dress", "3fa27a")),
    "smith": ("8a5a3a", "1f1a18", 0, "8c2f2a", "8a5a3a", "3a3a42", "1f1c1a", ("apron", "5a4030")),
    "scholar": ("eec39a", "d8d4cc", 0, "3b4a7a", "3b4a7a", "2b3150", "2a2320", ("beard", "d8d4cc")),
    "traveler": ("c98f62", "2b2019", 0, "10c9a4", "10c9a4", "2a3438", "17191c", ("hood", "0c9c82")),
    "singer": ("f3cfae", "e2b650", 1, "b04a8a", "f3cfae", "7a2f66", "3a2030", ("dress", "b04a8a")),
    "merchant": ("d79f70", "3a2a1c", 0, "c98a2a", "efe6d2", "5a3a24", "2c1f16", ("vest", "7a3b1e")),
    "nurse": ("7a4a2c", "241812", 1, "8fb8dc", "8fb8dc", "5f8bb5", "e8e4dc", ("apron", "f7f7f7")),
    "guard": ("e6b58a", "8a5a2c", 0, "5a6470", "444c56", "39404a", "22262c", ("band", "c8352e")),
}


def rgb(color):
    return tuple(int(color[i:i + 2], 16) for i in (0, 2, 4))


class Skin:
    def __init__(self, seed):
        self.image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.random = random.Random(seed)

    def box(self, x, y, w, h, color, light=1.0, noise=0.05):
        for i in range(x, x + w):
            for j in range(y, y + h):
                # Lighter at the top, a bit uneven, the way hand-made skins are
                k = light * (1.06 - 0.16 * (j - y) / max(1, h - 1)) * (1 + self.random.uniform(-noise, noise))
                self.image.putpixel((i, j), tuple(max(0, min(255, int(c * k))) for c in color) + (255,))

    def part(self, x, y, w, h, d, color, top=0, bottom=None):
        """A box of a part's texture; only the rows from top to bottom when given."""
        bottom = h if bottom is None else bottom
        if top == 0:
            self.box(x + d, y, w, d, color, 1.08)
        if bottom == h:
            self.box(x + d + w, y, w, d, color, 0.75)
        for offset, width, light in ((0, d, 0.9), (d, w, 1.0), (d + w, d, 0.9), (d * 2 + w, w, 0.95)):
            self.box(x + offset, y + d + top, width, bottom - top, color, light)

    def dot(self, x, y, color):
        self.image.putpixel((x, y), tuple(color) + (255,))


def draw(name, look):
    skin_color, hair, long_hair, top, sleeves, legs, shoes = [rgb(v) if isinstance(v, str) else v for v in look[:7]]
    extra, extra_color = look[7][0], rgb(look[7][1])
    s = Skin(name)

    # Head
    s.part(0, 0, 8, 8, 8, skin_color)
    s.box(8, 0, 8, 8, hair)
    for x, w, rows in ((0, 8, 5), (8, 8, 2), (16, 8, 5), (24, 8, 8 if long_hair else 6)):
        s.box(x, 8, w, rows, hair, 0.95)
    s.box(5, 10, 3, 3, skin_color, 0.95)
    s.box(16, 10, 3, 3, skin_color, 0.95)
    for x in (8, 15):
        s.dot(x, 10, hair)
    white, eye = (245, 245, 245), (52, 40, 60)
    for x, color in ((9, white), (10, eye), (13, eye), (14, white)):
        s.dot(x, 12, color)
    for x in (9, 10, 13, 14):
        s.dot(x, 11, tuple(int(c * 0.8) for c in hair))
    shade = tuple(int(c * 0.82) for c in skin_color)
    s.dot(11, 13, shade), s.dot(12, 13, shade)
    for x in (11, 12):
        s.dot(x, 14, (150, 80, 70))

    # Body, arms and legs
    s.part(16, 16, 8, 12, 4, top)
    belt = tuple(int(c * 0.55) for c in legs)
    for x, w in ((16, 24),):
        s.box(x, 30, w, 2, belt)
    for x, y in ((40, 16), (32, 48)):
        s.part(x, y, 4, 12, 4, sleeves, 0, 9)
        s.part(x, y, 4, 12, 4, skin_color, 9, 12)
    for x, y in ((0, 16), (16, 48)):
        s.part(x, y, 4, 12, 4, legs, 0, 9)
        s.part(x, y, 4, 12, 4, shoes, 9, 12)

    # What makes each one different; the second layer sits a little above the first
    if long_hair:
        s.box(56, 8, 8, 8, hair), s.box(32, 8, 5, 8, hair, 0.9), s.box(51, 8, 5, 8, hair, 0.9)
        s.box(40, 0, 8, 8, hair, 1.05), s.box(40, 8, 8, 2, hair)
        s.box(32, 36, 8, 4, hair, 0.9)
    if extra == "straw":
        s.box(40, 0, 8, 8, extra_color, 1.1, 0.12)
        for x in (32, 40, 48, 56):
            s.box(x, 8, 8, 2, extra_color, 1.0, 0.12)
            s.box(x, 10, 8, 1, (150, 50, 40))
        for x in (20, 27):
            s.box(x, 20, 1, 12, (63, 95, 143))
        s.box(20, 25, 8, 7, (63, 95, 143))
    elif extra == "apron":
        s.box(21, 38, 6, 10, extra_color)
        s.box(4, 36, 4, 6, extra_color), s.box(4, 52, 4, 6, extra_color)
        if name in ("baker", "nurse"):
            s.box(40, 0, 8, 8, extra_color)
            for x in (32, 40, 48, 56):
                s.box(x, 8, 8, 2, extra_color, 0.97)
        if name == "nurse":
            for x, y in ((43, 9), (44, 9), (43, 8), (44, 8)):
                s.dot(x, y, (70, 130, 200))
    elif extra == "dress":
        for x, y in ((0, 32), (0, 48)):
            s.part(x, y, 4, 12, 4, extra_color, 0, 8)
        s.box(16, 28, 24, 2, tuple(min(255, int(c * 1.35)) for c in extra_color))
    elif extra == "beard":
        s.box(8, 13, 8, 3, extra_color)
        s.box(11, 14, 2, 1, (150, 80, 70))
        s.box(22, 20, 4, 3, extra_color)
        for y in (24, 27):
            s.box(23, y, 2, 1, (214, 178, 80))
    elif extra == "hood":
        s.box(40, 0, 8, 8, extra_color)
        for x in (32, 48, 56):
            s.box(x, 8, 8, 8, extra_color, 0.95)
        s.box(40, 8, 8, 1, extra_color), s.box(40, 9, 1, 7, extra_color), s.box(47, 9, 1, 7, extra_color)
        s.box(23, 20, 2, 10, (235, 245, 242))
    elif extra == "vest":
        for x, w in ((16, 6), (26, 14)):
            s.box(x, 36, w, 11, extra_color)
        s.box(23, 22, 2, 5, (170, 40, 40))
    elif extra == "band":
        for x in (32, 40, 48, 56):
            s.box(x, 9, 8, 1, extra_color)
        s.box(20, 20, 8, 1, extra_color), s.box(23, 21, 2, 11, extra_color)
        s.box(32, 20, 8, 12, extra_color, 0.95)

    return s.image


def make(source, target):
    for name, look in FOLK.items():
        folder = target / name
        smoke_model.make(source, folder, name, f"assets:models/{target.name}/{name}/{name}.png")
        draw(name, look).save(folder / f"{name}.png")


if __name__ == "__main__":
    make(pathlib.Path(sys.argv[1]) / smoke_model.STEVE, pathlib.Path(sys.argv[2]) / "config/bbs/assets/models/townsfolk")
