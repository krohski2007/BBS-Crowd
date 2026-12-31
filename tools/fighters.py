#!/usr/bin/env python3
"""
Paints the clothes of those who fight: knights with a tabard, and gunmen with a vest, both in
the colour of their side.

    python3 tools/fighters.py
"""

import os
import random

from PIL import Image

from props import ROOT, mix, rgb

FOLDER = os.path.join(ROOT, "textures/fighters")
COLORS = {"red": 0xa83229, "blue": 0x2f559c, "green": 0x3d7a4c, "yellow": 0xd2a336, "purple": 0x67458f, "black": 0x35373d, "white": 0xdcd9d0, "teal": 0x1f8f82}
SKINS = (0xf0c8a0, 0xd79f70, 0xa8714a, 0xe6b58a, 0x8a5a3a)
HAIRS = (0x2b2019, 0x5b3a1e, 0x8a5a2c, 0x1f1a18, 0xb5502b)
STEEL = 0x9aa1aa
MAIL = 0x6d737b


class Skin:
    def __init__(self, seed):
        self.image = Image.new("RGBA", (64, 64))
        self.random = random.Random(seed)

    def dot(self, x, y, color, light=1):
        color = tuple(max(0, min(255, round(c * light))) for c in rgb(color))
        self.image.putpixel((x, y), color + (255,))

    def box(self, x, y, w, h, color, light=1.0, rough=0.09):
        for i in range(x, x + w):
            for j in range(y, y + h):
                self.dot(i, j, color, light * (1.06 - 0.16 * (j - y) / max(1, h - 1)) * (1 + (self.random.random() - 0.5) * rough))

    def mail(self, x, y, w, h, color=MAIL, light=1.0):
        """Rings, row after row."""
        for i in range(x, x + w):
            for j in range(y, y + h):
                self.dot(i, j, color, light * (1.14 if (i + j) % 2 else 0.84))

    def part(self, x, y, w, h, d, color, top, bottom, mail=False):
        """The rows from top to bottom of a limb or a body, all around."""
        paint = self.mail if mail else self.box

        if top == 0: paint(x + d, y, w, d, color, 1.08)
        if bottom == h: self.box(x + d + w, y, w, d, color, 0.72)

        paint(x, y + d + top, d, bottom - top, color, 0.9)
        paint(x + d, y + d + top, w, bottom - top, color, 1.0)
        paint(x + d + w, y + d + top, d, bottom - top, color, 0.9)
        paint(x + d * 2 + w, y + d + top, w, bottom - top, color, 0.95)

    def face(self, skin, hair, beard):
        self.part(0, 0, 8, 8, 8, skin, 0, 8)
        self.box(8, 0, 8, 8, hair)
        for x, h in ((0, 5), (8, 2), (16, 5), (24, 6)): self.box(x, 8, 8, h, hair, 0.95)

        eye = self.random.choice((0x34283c, 0x3a5a7a, 0x3f6a45, 0x5a3a22))
        for x in (9, 14): self.dot(x, 12, 0xf5f5f5)
        for x in (10, 13): self.dot(x, 12, eye)
        for x in (9, 10, 13, 14): self.dot(x, 11, hair, 0.8)
        for x in (11, 12):
            self.dot(x, 13, skin, 0.84)
            self.dot(x, 14, skin, 0.7)

        if beard:
            self.box(8, 13, 8, 3, hair, 0.95)
            self.box(11, 14, 2, 1, skin, 0.72)


LIMBS = {"right_arm": ((40, 16), (40, 32)), "left_arm": ((32, 48), (48, 48)), "right_leg": ((0, 16), (0, 32)), "left_leg": ((16, 48), (0, 48))}


def knight(color, number):
    s = Skin(number * 77 + 5)
    c = rgb(COLORS[color])
    trim = 0xd9c58c if color != "yellow" else 0x4a3a2a
    skin, hair = s.random.choice(SKINS), s.random.choice(HAIRS)

    s.face(skin, hair, number == 1)
    s.part(16, 16, 8, 12, 4, MAIL, 0, 12, True)

    # The tabard, with a belt, and a sign on the chest
    s.box(20, 20, 8, 12, c)
    s.box(32, 20, 8, 12, c, 0.95)
    s.box(20, 16, 8, 4, c, 1.1)
    s.box(16, 28, 24, 1, 0x4a3322)
    s.dot(23, 28, 0xd0b060), s.dot(24, 28, 0xd0b060)

    if number == 0:
        s.box(23, 21, 2, 6, trim, rough=0)
        s.box(21, 23, 6, 1, trim, rough=0)
    elif number == 1:
        for i in range(6): s.dot(21 + i, 21 + i, trim), s.dot(21 + i, 22 + i, trim)
    else:
        for x, y in ((23, 21), (24, 21), (22, 22), (25, 22), (22, 23), (25, 23), (23, 24), (24, 24), (23, 25), (24, 25)): s.dot(x, y, trim)

    for name in ("right_arm", "left_arm"):
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, MAIL, 0, 7, True)
        s.part(x, y, 4, 12, 4, 0x5a3f2a, 7, 12)
        # Plates on the shoulders
        x, y = LIMBS[name][1]
        s.part(x, y, 4, 12, 4, STEEL, 0, 3)
        for i in range(16): s.dot(x + i, y + 6, STEEL, 0.62)

    for name in ("right_leg", "left_leg"):
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, 0x4b4038, 0, 6)
        s.part(x, y, 4, 12, 4, STEEL, 6, 12)
        for i in range(16): s.dot(x + i, y + 10, STEEL, 0.66)
        # The tabard hangs down
        x, y = LIMBS[name][1]
        s.box(x + 4, y + 4, 4, 5, c, 0.97)
        s.box(x + 12, y + 4, 4, 5, c, 0.9)
        for i in range(4): s.dot(x + 4 + i, y + 8, c, 0.72), s.dot(x + 12 + i, y + 8, c, 0.68)

    helmet(s, number, c)

    return s.image


def helmet(s, number, c):
    """On the second layer, so that it stands off the head."""
    steel = STEEL if number != 1 else 0x868d97

    s.box(40, 0, 8, 8, steel, 1.08)

    for x in (32, 40, 48, 56): s.box(x, 8, 8, 4 if number != 2 else 3, steel, 0.95)
    for x in range(32, 64): s.dot(x, 11 if number != 2 else 10, steel, 0.66)

    if number == 0:
        # Cheeks and a piece over the nose
        for x in (32, 48, 56): s.box(x, 12, 8, 4, MAIL, 0.9)
        s.box(43, 12, 2, 2, steel, 1.05)
        s.box(40, 12, 1, 4, steel, 0.9), s.box(47, 12, 1, 4, steel, 0.9)
    elif number == 1:
        # All closed, with a slit to look through
        for x in (32, 40, 48, 56): s.box(x, 12, 8, 4, steel, 0.95)
        for x in range(41, 47): s.dot(x, 12, 0x15171a)
        s.box(43, 13, 2, 3, steel, 1.12)
        for x in (41, 46): s.dot(x, 14, 0x2a2d31)
    else:
        # A hood of rings below a cap
        for x in (32, 56, 48): s.box(x, 11, 8, 5, MAIL, 0.9)
        s.box(40, 14, 8, 2, MAIL, 0.9)

    # A stripe in the colour of the side
    s.box(43, 0, 2, 8, c, 1.05)


def gunman(color, number):
    s = Skin(number * 131 + 9)
    c = rgb(COLORS[color])
    cloth = (0x4a4f45, 0x3c4048, 0x5a5142)[number]
    vest = (0x2c2f2b, 0x24262b, 0x3a3428)[number]
    skin, hair = s.random.choice(SKINS), s.random.choice(HAIRS)

    s.face(skin, hair, number == 2)
    s.part(16, 16, 8, 12, 4, cloth, 0, 12)
    s.box(16, 30, 24, 2, 0x25272a)

    # The vest is on the second layer, with pouches and a patch
    s.box(20, 32, 8, 4, vest)
    s.box(20, 36, 8, 9, vest), s.box(32, 36, 8, 9, vest, 0.95), s.box(16, 38, 4, 7, vest, 0.9), s.box(28, 38, 4, 7, vest, 0.9)
    for x in (20, 23, 26):
        s.box(x, 41, 2, 3, vest, 1.45)
        s.dot(x, 41, vest, 1.9), s.dot(x + 1, 41, vest, 1.9)
    s.box(25, 37, 2, 2, c, rough=0)
    s.box(34, 38, 4, 2, c, rough=0)

    for name in ("right_arm", "left_arm"):
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, cloth, 0, 9)
        s.part(x, y, 4, 12, 4, 0x1f2023, 9, 12)
        # A band in the colour of the side
        for i in range(2): s.box(x, y + 6 + i, 16, 1, c, 1 - i * 0.12)

    for name in ("right_leg", "left_leg"):
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, cloth, 0, 9)
        s.part(x, y, 4, 12, 4, 0x26241f, 9, 12)
        s.box(x + 4, y + 8, 4, 2, 0x1c1d1f)

    if number == 0:
        # A helmet with a band
        s.box(40, 0, 8, 8, vest, 1.3)
        for x in (32, 40, 48, 56): s.box(x, 8, 8, 3 if x == 40 else 4, vest, 1.2)
        for x in range(32, 64): s.dot(x, 9, c)
    elif number == 1:
        # A balaclava, and a cap
        for x in (0, 8, 16, 24): s.box(x, 8, 8, 8, 0x1d1f23)
        s.box(8, 0, 8, 8, 0x1d1f23)
        s.box(9, 12, 6, 1, skin)
        for x in (9, 14): s.dot(x, 12, 0xf5f5f5)
        for x in (10, 13): s.dot(x, 12, 0x34283c)
        for x in range(32, 64): s.dot(x, 9, c), s.dot(x, 10, c, 0.82)
    else:
        # A bandana
        s.box(40, 0, 8, 8, c)
        for x in (32, 40, 48, 56): s.box(x, 8, 8, 2, c, 0.95)
        s.box(58, 10, 2, 4, c, 0.85)

    return s.image


def police(number):
    s = Skin(number * 57 + 3)
    navy, dark, badge = 0x2a3a5c, 0x1b2234, 0xd8b64a
    skin, hair = s.random.choice(SKINS), s.random.choice(HAIRS)

    s.face(skin, hair, number == 1)
    s.part(16, 16, 8, 12, 4, navy if number != 2 else 0x7f9cc4, 0, 12)
    s.box(16, 30, 24, 2, 0x17181b)
    s.dot(23, 30, badge), s.dot(24, 30, badge)
    # Buttons, a tie, and a badge
    s.box(23, 20, 2, 7, 0x12151f, rough=0)
    s.dot(26, 22, badge), s.dot(26, 23, badge), s.dot(27, 22, badge)

    if number == 0:
        # A vest that can be seen from far away
        s.box(20, 36, 8, 9, 0x20252f), s.box(32, 36, 8, 9, 0x20252f)
        for x in (20, 32): s.box(x, 40, 8, 2, 0xe6e9ec, rough=0)

    for name in ("right_arm", "left_arm"):
        x, y = LIMBS[name][0]
        long = number != 2
        s.part(x, y, 4, 12, 4, skin, 0, 12)
        s.part(x, y, 4, 12, 4, navy if long else 0x7f9cc4, 0, 10 if long else 5)
        for i in range(4): s.dot(x + (0 if name == "right_arm" else 8) + i, y + 6, badge if i in (1, 2) else 0x5a6a94)

    for name in ("right_leg", "left_leg"):
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, dark, 0, 10)
        s.part(x, y, 4, 12, 4, 0x121316, 10, 12)

    # The cap: flat on top, with a badge and a peak
    s.box(40, 0, 8, 8, navy, 1.1)
    for x in (32, 40, 48, 56): s.box(x, 8, 8, 2, navy), s.box(x, 10, 8, 1, 0x12151f)
    s.dot(43, 9, badge), s.dot(44, 9, badge), s.dot(43, 8, 0xf0d680), s.dot(44, 8, 0xf0d680)
    s.box(41, 11, 6, 1, 0x0e1016)

    return s.image


def thief(number):
    s = Skin(number * 91 + 21)
    cloth = (0x2b2d33, 0x4a3b33, 0x39424a)[number]
    skin, hair = s.random.choice(SKINS), s.random.choice(HAIRS)

    s.face(skin, hair, number == 1)
    s.part(16, 16, 8, 12, 4, cloth, 0, 12)

    if number == 0:
        # Stripes, of course
        for y in range(20, 32, 2):
            for x in range(16, 40): s.dot(x, y, 0xe4e2da)
        for x in range(8, 16): s.dot(x, 11, 0x17181b), s.dot(x, 12, 0x17181b)
        for x in (9, 14): s.dot(x, 12, 0xf5f5f5)
        for x in (10, 13): s.dot(x, 12, 0x34283c)
    else:
        # A hoodie
        s.box(20, 26, 8, 4, cloth, 0.8)
        s.dot(22, 21, 0xd9d6cf), s.dot(25, 21, 0xd9d6cf), s.dot(22, 22, 0xd9d6cf), s.dot(25, 22, 0xd9d6cf)

    for name in ("right_arm", "left_arm"):
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, cloth, 0, 10)
        s.part(x, y, 4, 12, 4, 0x1a1b1f if number != 1 else skin, 10, 12)
        if number == 0:
            for j in range(0, 10, 2):
                for i in range(16): s.dot(x + i, y + 4 + j, 0xe4e2da) if y + 4 + j < y + 16 else None

    for name in ("right_leg", "left_leg"):
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, (0x23262e, 0x35435a, 0x2c2c30)[number], 0, 10)
        s.part(x, y, 4, 12, 4, 0xd9d6cf if number else 0x17181b, 10, 12)

    if number == 0:
        # A beanie
        s.box(40, 0, 8, 8, 0x1d1f24)
        for x in (32, 40, 48, 56): s.box(x, 8, 8, 3, 0x1d1f24)
    else:
        s.box(40, 0, 8, 8, cloth, 1.05)
        for x in (32, 48, 56): s.box(x, 8, 8, 8, cloth, 0.95)
        s.box(40, 8, 8, 2, cloth, 1.0), s.box(40, 8, 1, 8, cloth, 0.9), s.box(47, 8, 1, 8, cloth, 0.9)

    return s.image


if __name__ == "__main__":
    os.makedirs(FOLDER, exist_ok=True)

    for number in range(3):
        police(number).save(os.path.join(FOLDER, "police_%d.png" % (number + 1)), optimize=True)
        thief(number).save(os.path.join(FOLDER, "thief_%d.png" % (number + 1)), optimize=True)

    for color in COLORS:
        for number in range(3):
            knight(color, number).save(os.path.join(FOLDER, "knight_%s_%d.png" % (color, number + 1)), optimize=True)
            gunman(color, number).save(os.path.join(FOLDER, "gunman_%s_%d.png" % (color, number + 1)), optimize=True)

    print(sum(os.path.getsize(os.path.join(FOLDER, f)) for f in os.listdir(FOLDER)) // 1024, "KB")
