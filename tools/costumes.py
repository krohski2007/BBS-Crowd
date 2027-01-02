#!/usr/bin/env python3
"""
Paints the clothes of long ago: the people of a market and a tavern, wizards in the colour of
their side, and those who aren't people at all.

    python3 tools/costumes.py
"""

import os

from fighters import COLORS, HAIRS, LIMBS, SKINS, Skin
from props import ROOT, mix, rgb

FOLDER = os.path.join(ROOT, "textures/costumes")
LINEN = 0xd8ccb0
LEATHER = 0x5a3f2a
GOLD = 0xd9b44a
ARMS = ("right_arm", "left_arm")
LEGS = ("right_leg", "left_leg")


def dark(color, f=0.25): return mix(rgb(color), (18, 12, 10), f)
def light(color, f=0.25): return mix(rgb(color), (255, 246, 225), f)


def limb(s, names, color, top, bottom, layer=0):
    for name in names:
        x, y = LIMBS[name][layer]
        s.part(x, y, 4, 12, 4, color, top, bottom)


def ring(s, names, row, color, layer=0):
    for name in names:
        x, y = LIMBS[name][layer]
        for i in range(16): s.dot(x + i, y + 4 + row, color)


def boots(s, color=LEATHER, top=8):
    limb(s, LEGS, color, top, 12)
    ring(s, LEGS, top, dark(color, 0.35))


def belt(s, color=LEATHER, buckle=GOLD, row=27):
    s.box(16, row, 24, 1, color, rough=0)
    s.dot(23, row, buckle), s.dot(24, row, buckle)


def skirt(s, color, rows=9, hem=None):
    """What hangs down over the legs, on the second layer."""
    for name in LEGS:
        x, y = LIMBS[name][1]
        s.part(x, y, 4, 12, 4, color, 0, rows)
        # Folds
        for i in range(0, 16, 3):
            for j in range(rows): s.dot(x + i, y + 4 + j, color, 0.84)
        if hem: ring(s, (name,), rows - 1, hem, 1)


def apron(s, color, rows=6):
    s.box(21, 36 + 2, 6, 10, color)
    for x in (21, 26): s.dot(x, 37, color, 0.9), s.dot(x, 36, color, 0.9)
    for name in LEGS:
        x, y = LIMBS[name][1]
        s.box(x + 4 + (0 if name == "left_leg" else 1), y + 4, 3, rows, color, 0.97)


def long_hair(s, hair, tail=False):
    s.box(40, 0, 8, 8, hair, 1.05)
    for x in (32, 48): s.box(x, 8, 8, 7, hair, 0.96)
    s.box(56, 8, 8, 8, hair, 0.94)
    s.box(40, 8, 8, 2, hair)
    s.box(40, 10, 1, 3, hair, 0.95), s.box(47, 10, 1, 3, hair, 0.95)
    # Down the back
    s.box(32, 36, 8, 4 if not tail else 1, hair, 0.9)
    if tail: s.box(35, 36, 2, 7, hair, 0.95)


def hood(s, color, deep=False):
    s.box(40, 0, 8, 8, color, 1.05)
    for x in (32, 48, 56): s.box(x, 8, 8, 8, color, 0.95)
    s.box(40, 8, 8, 2 if not deep else 3, color)
    for x in (40, 47): s.box(x, 8, 1, 8, color, 0.88)
    s.box(40, 15, 8, 1, color, 0.9)
    # Around the shoulders
    s.box(20, 32, 8, 4, color, 1.05)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)): s.box(x, 36, w, 3, color, 0.95)
    for i in range(24): s.dot(16 + i, 38, dark(color, 0.3))


def person(seed, hair=None, beard=False):
    s = Skin(seed * 173 + 11)
    skin = s.random.choice(SKINS)
    hair = hair or s.random.choice(HAIRS)
    s.face(skin, hair, beard)
    return s, skin, hair


def peasant(number):
    tunic = (0x7d6a46, 0x66764a, 0x8a5138, 0x4f6678, 0x9a8a5e, 0x6d5570)[number]
    s, skin, hair = person(number + 1, beard=number % 3 == 1)
    s.part(16, 16, 8, 12, 4, tunic, 0, 12)
    limb(s, ARMS, skin, 0, 12)
    limb(s, ARMS, LINEN if number % 2 else tunic, 0, 7 if number % 2 else 10)
    limb(s, LEGS, (0x5d4b38, 0x46423c, 0x6e5a40)[number % 3], 0, 9)
    boots(s, top=9)
    # The collar is laced up, and the hem is over the belt
    s.box(22, 20, 4, 2, skin)
    for y in (22, 24): s.dot(23, y, LINEN), s.dot(24, y + 1, LINEN)
    belt(s, row=28)
    skirt(s, tunic, 3, dark(tunic))
    if number % 3 == 0: s.box(20, 36, 2, 12, dark(0x8a6a44)), s.box(26, 36, 2, 12, dark(0x8a6a44))
    if number == 4: hood(s, 0x5e6b3e)
    if number == 2:
        # A patch
        s.box(21, 25, 2, 2, LINEN, 0.85)
    return s.image


def woman(number):
    dress = (0x7a3f4a, 0x3f6b62, 0xa0742f, 0x54598a)[number]
    s, skin, hair = person(number + 21)
    s.part(16, 16, 8, 12, 4, LINEN, 0, 6)
    s.part(16, 16, 8, 12, 4, dress, 4, 12)
    s.box(21, 20, 6, 2, skin), s.box(22, 22, 4, 1, skin)
    # A bodice
    for y in range(24, 29): s.dot(23 + y % 2, y, LINEN)
    limb(s, ARMS, skin, 0, 12)
    limb(s, ARMS, LINEN, 0, 7)
    ring(s, ARMS, 6, dark(LINEN, 0.2))
    limb(s, LEGS, dress, 0, 11)
    limb(s, LEGS, LEATHER, 11, 12)
    skirt(s, dress, 12, light(dress))
    long_hair(s, hair, number % 2 == 1)
    if number in (0, 2): apron(s, 0xe6dfcd)
    return s.image


def merchant(number):
    robe = (0x8c2f39, 0x2e5f7a, 0x6a4a86)[number]
    trim = (GOLD, 0xe3dcc8, GOLD)[number]
    s, skin, hair = person(number + 41, (0x6b6a68, 0x2b2019, 0x8a5a2c)[number], True)
    s.part(16, 16, 8, 12, 4, robe, 0, 12)
    s.box(23, 20, 2, 12, trim)
    for y in range(21, 32, 3): s.dot(23, y, dark(robe))
    limb(s, ARMS, robe, 0, 11)
    limb(s, ARMS, skin, 11, 12)
    ring(s, ARMS, 9, trim), ring(s, ARMS, 10, trim)
    limb(s, LEGS, dark(robe, 0.5), 0, 12)
    boots(s, 0x33261d, 10)
    skirt(s, robe, 11, trim)
    # A sash, a purse, and fur on the shoulders
    s.box(16, 42, 24, 2, light(robe, 0.35)), s.box(26, 43, 2, 3, LEATHER)
    fur = 0xcfc3ad if number != 1 else 0x6e5a48
    for x, w in ((16, 4), (20, 3), (25, 3), (28, 4), (32, 8)): s.box(x, 36, w, 3, fur, rough=0.25)
    s.box(20, 32, 8, 4, fur, rough=0.25)
    return s.image


def noble(number):
    coat = (0x31486f, 0x7a2f4f, 0x2f6652)[number]
    s, skin, hair = person(number + 61, beard=number == 2)
    s.part(16, 16, 8, 12, 4, coat, 0, 12)
    # Gold all over, and a ruff
    for y in range(22, 32): s.dot(21, y, GOLD), s.dot(26, y, GOLD)
    for y in (23, 25, 27, 29): s.box(23, y, 2, 1, GOLD, rough=0)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)): s.box(x, 36, w, 1, 0xf2efe6)
    s.box(20, 32, 8, 4, 0xf2efe6)
    limb(s, ARMS, coat, 0, 10)
    limb(s, ARMS, 0xf2efe6, 10, 11), limb(s, ARMS, skin, 11, 12)
    limb(s, ARMS, light(coat, 0.18), 0, 4, 1)
    ring(s, ARMS, 3, GOLD, 1)
    limb(s, LEGS, 0xe6dfcf if number != 1 else coat, 0, 7)
    boots(s, 0x2c241e, 6)
    belt(s, 0x2c241e, row=29)
    if number == 1:
        skirt(s, coat, 12, GOLD)
        long_hair(s, hair)
    else:
        # A cape on the back
        s.box(32, 36, 8, 12, light(coat, 0.1), 0.85)
        skirt(s, coat, 4, GOLD)
    return s.image


def guard(number):
    s, skin, hair = person(number + 81, beard=number == 1)
    cloth = (0x6a3a34, 0x3e4f66)[number]
    s.part(16, 16, 8, 12, 4, 0x6d737b, 0, 12, True)
    s.box(20, 20, 8, 12, cloth), s.box(32, 20, 8, 12, cloth, 0.95)
    belt(s, row=28)
    limb(s, ARMS, cloth, 0, 5), limb(s, ARMS, 0x6d737b, 5, 9), limb(s, ARMS, LEATHER, 9, 12)
    limb(s, LEGS, 0x4b4038, 0, 8)
    boots(s, top=7)
    skirt(s, cloth, 4, dark(cloth))
    # A kettle hat
    steel = 0x9aa1aa
    s.box(40, 0, 8, 8, steel, 1.1)
    for x in (32, 40, 48, 56): s.box(x, 8, 8, 2, steel), s.box(x, 10, 8, 1, steel, 1.25)
    return s.image


def monk():
    s, skin, hair = person(97, 0x5b3a1e)
    robe = 0x6b4f33
    s.part(16, 16, 8, 12, 4, robe, 0, 12)
    s.box(16, 28, 24, 1, 0xd8cba6), s.box(25, 29, 1, 3, 0xd8cba6)
    limb(s, ARMS, robe, 0, 11), limb(s, ARMS, skin, 11, 12)
    limb(s, LEGS, robe, 0, 12)
    skirt(s, robe, 12, dark(robe))
    # No hair in the middle
    s.box(10, 2, 4, 4, skin)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)): s.box(x, 36, w, 3, robe, 0.85)
    return s.image


def bard():
    s, skin, hair = person(103, 0xb5502b)
    red, green = 0xa8362f, 0x2f6b4a
    s.part(16, 16, 8, 12, 4, red, 0, 12)
    # Half and half
    s.box(24, 20, 4, 12, green), s.box(28, 20, 4, 12, green, 0.9), s.box(32, 20, 4, 12, green, 0.95)
    belt(s, row=28)
    limb(s, ("right_arm",), green, 0, 11), limb(s, ("left_arm",), red, 0, 11)
    limb(s, ARMS, skin, 11, 12)
    limb(s, ("right_leg",), red, 0, 9), limb(s, ("left_leg",), green, 0, 9)
    boots(s, 0x7a5534, 9)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)): s.box(x, 36, w, 2, GOLD)
    s.box(20, 32, 8, 4, GOLD)
    return s.image


def wizard(color, number):
    c = COLORS[color]
    robe = mix(rgb(c), (26, 22, 40), 0.35) if color not in ("black", "white") else rgb(c)
    trim = GOLD if color not in ("yellow", "white") else 0x6a4a86
    s, skin, hair = person(number * 7 + 121, (0xe4e2dc, 0x8d8a86, 0x2b2019)[number], number != 2)
    s.part(16, 16, 8, 12, 4, robe, 0, 12)
    s.box(23, 20, 2, 12, mix(robe, (0, 0, 0), 0.3))
    for y in range(20, 32): s.dot(22, y, trim), s.dot(25, y, trim)
    limb(s, ARMS, robe, 0, 11), limb(s, ARMS, skin, 11, 12)
    limb(s, LEGS, mix(robe, (0, 0, 0), 0.45), 0, 12)
    skirt(s, robe, 12, trim)
    # Wide sleeves
    limb(s, ARMS, robe, 7, 12, 1)
    ring(s, ARMS, 11, trim, 1), ring(s, ARMS, 10, trim, 1)
    s.box(16, 43, 24, 1, LEATHER), s.box(21, 44, 2, 2, 0x7ec8e0), s.box(26, 44, 1, 2, 0x9be07a)
    # Stars on the robe
    for x, y in ((35, 24), (37, 28), (33, 30)): s.dot(x, y, trim)

    if number != 2:
        # The beard goes down to the chest
        s.box(41, 13, 6, 3, hair, 0.97)
        s.box(21, 36, 6, 4, hair), s.box(22, 40, 4, 2, hair, 0.95), s.box(23, 42, 2, 1, hair, 0.9)
    else: long_hair(s, hair)

    return s.image


def green(number):
    """Goblins: small, with a big nose and hardly anything on."""
    skin = (0x6f9a45, 0x5d8640, 0x86a44c, 0x58794a)[number]
    cloth = (0x6b4a30, 0x54422f, 0x7a3a2c, 0x4a4238)[number]
    s = Skin(number * 191 + 301)
    s.part(0, 0, 8, 8, 8, skin, 0, 8)
    eye = 0xffd23a if number != 2 else 0xff5a3a
    for x in (9, 10, 13, 14): s.dot(x, 11, dark(skin, 0.45)), s.dot(x, 12, eye)
    for x in (10, 13): s.dot(x, 12, 0x1a1208)
    for x in (11, 12): s.dot(x, 13, light(skin, 0.18)), s.dot(x, 14, dark(skin, 0.2))
    for x in range(9, 15): s.dot(x, 15, 0x2a1512)
    s.dot(9, 14, 0xf0ead0), s.dot(14, 14, 0xf0ead0), s.dot(10, 15, 0xf0ead0), s.dot(13, 15, 0xf0ead0)
    s.part(16, 16, 8, 12, 4, skin, 0, 12)
    limb(s, ARMS, skin, 0, 12), limb(s, LEGS, skin, 0, 12)
    # A strap, a loincloth and rags around the wrists
    for i in range(12): s.dot(20 + i * 8 // 12, 20 + i, cloth), s.dot(min(27, 21 + i * 8 // 12), 20 + i, cloth), s.dot(39 - i * 8 // 12, 20 + i, cloth)
    s.part(16, 16, 8, 12, 4, cloth, 9, 12)
    skirt(s, cloth, 4)
    limb(s, ARMS, cloth, 8, 11), ring(s, ARMS, 9, light(cloth))
    if number % 2:
        for x, w in ((16, 4), (28, 4)): s.box(x, 36, w, 3, 0x7c7f86)
        s.box(20, 32, 8, 4, 0x7c7f86), limb(s, ARMS, 0x7c7f86, 0, 3, 1)
    # Warts
    for x, y in ((2, 11), (27, 12), (18, 24), (36, 23)): s.dot(x, y, dark(skin, 0.25))
    return s.image


def orc(number):
    skin = (0x54713f, 0x6b6f4a, 0x4a6650)[number]
    iron = 0x54565c
    s = Skin(number * 211 + 401)
    s.part(0, 0, 8, 8, 8, skin, 0, 8)
    for x in range(9, 15): s.dot(x, 11, dark(skin, 0.5))
    for x in (9, 14): s.dot(x, 12, 0xffe08a)
    for x in (10, 13): s.dot(x, 12, 0x8c1f14)
    s.box(10, 13, 4, 1, dark(skin, 0.18)), s.box(9, 14, 6, 2, dark(skin, 0.35))
    for x in (9, 14): s.dot(x, 13, 0xf0ead0), s.dot(x, 14, 0xf0ead0)
    # Black hair in the middle, or none
    if number != 1: s.box(11, 0, 2, 8, 0x1c1a1a), s.box(27, 8, 2, 6, 0x1c1a1a), s.box(11, 8, 2, 1, 0x1c1a1a), s.box(43, 0, 2, 8, 0x1c1a1a), s.box(59, 8, 2, 7, 0x1c1a1a)
    if number == 1:
        # Painted with blood
        for y in range(9, 16): s.dot(12, y, 0x9a2a20)
    s.part(16, 16, 8, 12, 4, skin, 0, 12)
    limb(s, ARMS, skin, 0, 12)
    # Plates and straps
    s.box(20, 20, 8, 5, iron), s.box(32, 20, 8, 6, iron, 0.9)
    for x in (21, 26): s.dot(x, 21, 0x8a8d94), s.dot(x, 24, 0x8a8d94)
    for i in range(7): s.dot(21 + i, 25 + i % 2, LEATHER)
    belt(s, 0x3a2a1e, 0xbab2a0, 28)
    limb(s, ("right_arm",), iron, 0, 4, 1), ring(s, ("right_arm",), 3, 0x8a8d94, 1)
    for i in range(0, 16, 4): s.dot(44 + i % 16 if 44 + i < 56 else 40 + i, 37, 0xbab2a0)
    limb(s, ARMS, 0x3a2a1e, 8, 11)
    limb(s, LEGS, 0x4a3a2c, 0, 9), boots(s, 0x2c2119, 8)
    skirt(s, 0x5a3a28, 6, 0x8a6a4a)
    return s.image


def skeleton(number):
    bone = (0xd9d4c2, 0xc8c3ae, 0xcfd0c8)[number]
    s = Skin(number * 233 + 501)
    s.part(0, 0, 8, 8, 8, bone, 0, 8)
    for x, w in ((9, 2), (13, 2)): s.box(x, 11, w, 2, 0x15130f, rough=0)
    eye = (0xff6a3a, 0x59e0ff, 0x8dff6a)[number]
    s.dot(10, 12, eye), s.dot(13, 12, eye)
    s.dot(11, 13, 0x2a251c), s.dot(12, 13, 0x2a251c)
    for x in range(9, 15): s.dot(x, 14, bone, 0.95), s.dot(x, 15, 0x2a251c if x % 2 else bone)
    # Ribs
    black = 0x1d1a16
    s.part(16, 16, 8, 12, 4, black, 0, 12)
    for y in range(20, 27, 2):
        for x in range(16, 40): s.dot(x, y, bone, 0.95 if 20 <= x < 28 else 0.8)
    for y in range(20, 32): s.dot(23, y, bone), s.dot(24, y, bone, 0.9), s.dot(35, y, bone), s.dot(36, y, bone, 0.9)
    s.box(20, 30, 8, 2, bone), s.box(32, 30, 8, 2, bone, 0.9), s.box(16, 30, 4, 2, bone, 0.85), s.box(28, 30, 4, 2, bone, 0.85)
    for name in ARMS + LEGS:
        x, y = LIMBS[name][0]
        s.part(x, y, 4, 12, 4, black, 0, 12)
        for f in range(4): s.box(x + f * 4 + 1, y + 4, 2, 12, bone, 0.95 - f % 2 * 0.1)
        s.box(x + 4, y, 8, 4, bone, 0.95)
        for row in (5, 6, 11): s.box(x, y + 4 + row, 16, 1, bone, 0.97)
    if number == 0:
        # What is left of a helmet, and a torn tabard
        rust = 0x8a6a52
        s.box(40, 0, 8, 8, rust)
        for x in (32, 40, 48, 56): s.box(x, 8, 8, 2, rust, 0.95)
        s.dot(44, 9, black), s.dot(36, 8, black)
    elif number == 1:
        hood(s, 0x3a3644, True)
    if number != 2:
        cloth = 0x5a2f2f if number == 0 else 0x3a3644
        for x in range(20, 28):
            for y in range(36, 42 + (x * 7 % 5)): s.dot(x, y, cloth, 1.05 - (x % 3) * 0.08)
        for x in range(32, 40):
            for y in range(36, 44 + (x * 5 % 4)): s.dot(x, y, cloth, 0.95)
    return s.image


if __name__ == "__main__":
    os.makedirs(FOLDER, exist_ok=True)

    def save(name, image): image.save(os.path.join(FOLDER, name + ".png"), optimize=True)

    for i in range(6): save("peasant_%d" % (i + 1), peasant(i))
    for i in range(4): save("woman_%d" % (i + 1), woman(i)), save("goblin_%d" % (i + 1), green(i))
    for i in range(3): save("merchant_%d" % (i + 1), merchant(i)), save("noble_%d" % (i + 1), noble(i)), save("orc_%d" % (i + 1), orc(i)), save("skeleton_%d" % (i + 1), skeleton(i))
    for i in range(2): save("guard_%d" % (i + 1), guard(i))
    save("monk", monk()), save("bard", bard())

    for color in COLORS:
        for i in range(3): save("wizard_%s_%d" % (color, i + 1), wizard(color, i))

    print(len(os.listdir(FOLDER)), "costumes,", sum(os.path.getsize(os.path.join(FOLDER, f)) for f in os.listdir(FOLDER)) // 1024, "KB")
