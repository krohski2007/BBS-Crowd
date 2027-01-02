#!/usr/bin/env python3
"""
Builds the models of long ago, the same way props.py does: hats, stalls and tables, horses with
what they pull, monsters, and what is left of a battle.

    python3 tools/fantasy.py
"""

import math

from fighters import COLORS
from props import CHROME, GOLD, IRON, Model, STEEL, WOOD, blade, glow, leather, mix, rgb, wood

NIGHT = (18, 12, 10)
SUN = (255, 246, 225)


def dark(color, f=0.25): return mix(rgb(color), NIGHT, f)
def light(color, f=0.25): return mix(rgb(color), SUN, f)
def flat(color): return lambda f, u, v, w, h, p: color
def key(name, shade=0.0): return lambda f, u, v, w, h, p: mix(rgb(p[name]), NIGHT, shade)


def planks(color=0x8a6239, every=4, along="u"):
    def paint(face, u, v, w, h, p):
        at = v if along == "v" else u
        c = mix(rgb(color), NIGHT, 0.42 if at % every == 0 and max(w, h) > 3 else ((u * 7 + v * 13) % 6) * 0.03)
        return c
    return paint


def log(face, u, v, w, h, p):
    if w == h: return 0xb58a58 if math.hypot(u + 0.5 - w / 2, v + 0.5 - h / 2) < w * 0.33 else 0x8a6239
    return mix(rgb(0x5d4329), NIGHT, 0.3 if (u + v * 2) % 5 == 0 else 0)


def rough(color, much=0.16, seed=3):
    """Stone, hide, or whatever isn't smooth."""
    def paint(face, u, v, w, h, p):
        c = rgb(p[color]) if isinstance(color, str) else rgb(color)
        k = ((u * 31 + v * 17 + seed * 7 + u * v) % 11) / 10
        return mix(c, NIGHT if k > 0.5 else SUN, abs(k - 0.5) * much)
    return paint


# What people wear on their heads. 0, 0, 0 is the neck

def hats():
    m = Model("wizard_hat")
    cloth = lambda f, u, v, w, h, p: mix(rgb(p["cloth"]), NIGHT, 0.14 if (u + v) % 5 == 0 else 0)
    m.box("root", (-8, 7.2, -8), (8, 8, 8), cloth)
    m.box("root", (-6.5, 7.1, -9), (6.5, 7.9, 9), cloth), m.box("root", (-9, 7.1, -6.5), (9, 7.9, 6.5), cloth)
    m.box("root", (-4.8, 8, -4.8), (4.8, 10, 4.8), lambda f, u, v, w, h, p: GOLD if f == "front" and 3 <= u <= 5 else p["trim"])
    m.box("root", (-4.4, 10, -4.4), (4.4, 12.5, 4.4), cloth)
    m.box("root", (-3.3, 12.5, -3), (3.3, 15.5, 3.6), cloth)
    m.box("root", (-2.2, 15.5, -1.4), (2.2, 18, 3.4), cloth)
    m.box("root", (-1.4, 17.4, 0.6), (1.4, 19.4, 4.6), cloth)
    m.box("root", (-0.8, 18, 3.8), (0.8, 19.3, 6.6), cloth)
    m.write({"wizard_hat_" + k: {"cloth": mix(rgb(v), (26, 22, 40), 0.35) if k not in ("white", "black") else rgb(v), "trim": 0x4a3322 if k != "black" else 0x6a4a86} for k, v in COLORS.items()})

    m = Model("straw_hat")
    straw = lambda f, u, v, w, h, p: mix(rgb(0xd9b765), NIGHT, 0.24 if (u + v) % 2 else 0.04)
    m.box("root", (-7.5, 7, -7.5), (7.5, 7.7, 7.5), straw)
    m.box("root", (-6, 6.95, -8.5), (6, 7.65, 8.5), straw), m.box("root", (-8.5, 6.95, -6), (8.5, 7.65, 6), straw)
    m.box("root", (-4.7, 7.7, -4.7), (4.7, 8.7, 4.7), 0x8a3a30)
    m.box("root", (-4.5, 8.7, -4.5), (4.5, 10.6, 4.5), straw)
    m.write({"straw_hat": {}})

    m = Model("cap")
    m.box("root", (-5, 7.2, -5), (5, 9.8, 5), key("cloth"))
    m.box("root", (-5.4, 6.8, -5.4), (5.4, 7.8, 5.4), key("cloth", 0.3))
    m.box("root", (-6, 8.6, -3), (4, 10.2, 5.4), key("cloth", 0.08))
    m.box("root", (4.6, 8, -1), (5.2, 13, 0.6), lambda f, u, v, w, h, p: p["feather"], rotate=(28, 0, 14), pivot=(5, 8, 0))
    m.box("root", (4.7, 12.4, -0.6), (5.1, 15.5, 0.9), lambda f, u, v, w, h, p: p["feather"], rotate=(28, 0, 14), pivot=(5, 8, 0))
    m.write({"cap_green": {"cloth": 0x3f6b45, "feather": 0xc8453a}, "cap_blue": {"cloth": 0x35507f, "feather": 0xf0ead8}, "cap_red": {"cloth": 0x8f2f34, "feather": 0xe0b94a}})

    m = Model("crown")
    gold = lambda f, u, v, w, h, p: 0xc03a3a if f in ("front", "back") and v == 1 and u == w // 2 else 0xf0cf6a if (u + v) % 4 == 0 else GOLD
    for a, b in (((-5, 7, -5), (5, 9.6, -4.2)), ((-5, 7, 4.2), (5, 9.6, 5)), ((-5, 7, -4.2), (-4.2, 9.6, 4.2)), ((4.2, 7, -4.2), (5, 9.6, 4.2))): m.box("root", a, b, gold)
    for x in (-4.9, -0.9, 3.1):
        for z in (-5, 4.2): m.box("root", (x, 9.6, z), (x + 1.8, 11.4, z + 0.8), gold)
    for z in (-2.9, 1.1):
        for x in (-5, 4.2): m.box("root", (x, 9.6, z), (x + 0.8, 11, z + 1.8), gold)
    m.write({"crown": {}})

    m = Model("horns")
    bone = lambda f, u, v, w, h, p: mix(rgb(0xe2d8bd), (90, 66, 40), 0.3 if (u + v) % 3 == 0 else 0)
    m.box("root", (-4.9, 5.6, -4.9), (4.9, 9, 4.9), lambda f, u, v, w, h, p: IRON if (u + v) % 7 else 0x6a7078)
    m.box("root", (-5.2, 5, -5.2), (5.2, 6, 5.2), 0x6a4a2c)
    m.box("root", (-0.8, 3.4, -5.3), (0.8, 9.3, -4.6), 0x6f757e)
    for s in (-1, 1):
        for a, b, y, z in ((4.8, 7.4, 6.2, 2.6), (7, 9, 7, 2.1), (8.2, 9.6, 8.8, 1.6), (8.4, 9.4, 10.4, 1.1)):
            m.box("root", (min(s * a, s * b), y, -z / 2), (max(s * a, s * b), y + 2.4, z / 2), bone)
    m.write({"horns": {}})

    m = Model("goblin_ears")
    skin = key("skin")
    for s in (-1, 1):
        for a, b, y, h in ((4, 6.4, 2.6, 3.4), (6.4, 8.8, 3.6, 2.6), (8.8, 10.8, 4.8, 1.6), (10.8, 12, 5.6, 0.9)):
            m.box("root", (min(s * a, s * b), y, -0.6 + a * 0.12), (max(s * a, s * b), y + h, 0.5 + a * 0.12), lambda f, u, v, w, h, p: mix(rgb(p["skin"]), (150, 60, 60), 0.35) if f == "front" and 0 < v < h - 1 else p["skin"])
    m.box("root", (-1, 1.6, -6.6), (1, 3.6, -4), skin), m.box("root", (-1.3, 1.2, -7.2), (1.3, 2.9, -5.6), key("skin", 0.08))
    m.write({"goblin_ears_%d" % (i + 1): {"skin": c} for i, c in enumerate((0x6f9a45, 0x5d8640, 0x86a44c, 0x58794a))})


# What they hold

def things():
    m = Model("tankard")
    m.box("root", (-1.7, -2, -1.7), (1.7, 2.4, 1.7), lambda f, u, v, w, h, p: 0xf7f1dc if f == "top" else IRON if v in (1, h - 1) else 0x7f5a34 if u % 2 else 0x65452a)
    m.box("root", (-1.5, 2.3, -1.5), (1.5, 3.1, 1.5), 0xf7f1dc)
    m.box("root", (-0.4, -1.2, 1.7), (0.4, -0.4, 3.2), IRON), m.box("root", (-0.4, 1, 1.7), (0.4, 1.8, 3.2), IRON), m.box("root", (-0.4, -1.2, 2.6), (0.4, 1.8, 3.4), IRON)
    m.write({"tankard": {}})

    m = Model("bottle")
    m.box("root", (-1.3, -3.4, -1.3), (1.3, 1.4, 1.3), lambda f, u, v, w, h, p: p["label"] if 1 <= v <= 2 and f not in ("top", "bottom") else p["glass"])
    m.box("root", (-0.6, 1.4, -0.6), (0.6, 4.2, 0.6), key("glass", 0.15))
    m.box("root", (-0.75, 3.6, -0.75), (0.75, 4.5, 0.75), 0xb08a5a)
    m.write({"bottle_green": {"glass": 0x3f7a4c, "label": 0xe8dfc4}, "bottle_brown": {"glass": 0x6e4424, "label": 0xd8b45a}})

    m = Model("tray")
    # On the palm, with four mugs that come and go
    plate = lambda f, u, v, w, h, p: 0x8a6239 if f in ("top", "bottom") and (u % 4 or True) and not (u in (0, w - 1) or v in (0, h - 1)) else 0x5d3d20
    m.box("root", (-7, 1.2, -5), (7, 2.1, 5), plate), m.box("root", (-5, 1.15, -7), (5, 2.05, 7), plate), m.box("root", (-6, 1.25, -6), (6, 2.15, 6), plate)
    for i, (x, z) in enumerate(((-3, -3), (3, -3), (-3, 3), (3, 3))):
        b = m.bone("mug_%d" % (i + 1), (x, 2.1, z))
        m.box(b, (x - 1.5, 2.1, z - 1.5), (x + 1.5, 5.9, z + 1.5), lambda f, u, v, w, h, p: 0xf7f1dc if f == "top" else IRON if v in (1, h - 1) else 0x7f5a34 if u % 2 else 0x65452a)
        m.box(b, (x - 1.3, 5.8, z - 1.3), (x + 1.3, 6.5, z + 1.3), 0xf7f1dc)
    m.write({"tray": {}})

    m = Model("rag")
    m.box("root", (-2.6, -1.4, -2.4), (2.6, -0.6, 2.2), lambda f, u, v, w, h, p: 0xd8d2c4 if (u + v) % 3 else 0xb8b0a0)
    m.write({"rag": {}})

    m = Model("parcel")
    m.box("root", (-3, -2.4, -4.4), (3, 2.4, 1.6), lambda f, u, v, w, h, p: 0x6a4a2c if u == w // 2 or f == "top" and v == h // 2 else mix(rgb(0xc9a777), NIGHT, (u * 7 + v * 5) % 4 * 0.04))
    m.box("root", (-1, 2.4, -2.4), (1, 3.2, -0.4), 0x6a4a2c)
    m.write({"parcel": {}})

    m = Model("lute")
    # Along X: the neck goes to the left of whoever plays it
    body = lambda f, u, v, w, h, p: 0x2a1a10 if f == "front" and 3 <= u <= 5 and 3 <= v <= 5 else 0xd9a860 if f == "front" else 0x7a4a24
    m.box("root", (-1, -4, -2.6), (8, 4, 0), body), m.box("root", (0, -4.8, -2.4), (7, 4.8, -0.2), body), m.box("root", (-2, -3, -2.5), (9, 3, -0.1), body)
    m.box("root", (-14, -0.9, -2.8), (-1, 0.9, -1.4), 0x3a2418), m.box("root", (-17.6, -1.3, -2.6), (-14, 1.3, -1), 0x5a3a20, rotate=(0, -24, 0))
    m.box("root", (-14, -0.3, -2.95), (7, 0.3, -2.7), 0xf0e8d0)
    m.write({"lute": {}})

    m = Model("stool")
    m.box("root", (-4, 6.6, -4), (4, 8, 4), planks(0x8f673c, 3))
    for x in (-3.4, 2.2):
        for z in (-3.4, 2.2): m.box("root", (x, 0, z), (x + 1.2, 6.6, z + 1.2), wood)
    m.box("root", (-3, 2.6, -0.5), (3, 3.5, 0.5), wood)
    m.write({"stool": {}})

    m = Model("staff")
    m.box("root", (-0.7, -0.7, -19), (0.7, 0.7, 17), wood)
    m.box("root", (-1, -1, -3), (1, 1, 3), leather)
    for x, y in ((-2, 0), (2, 0), (0, -2), (0, 2)): m.box("root", (x - 0.5, y - 0.5, -24), (x + 0.5, y + 0.5, -19), wood)
    m.box("root", (-1.8, -1.8, -20), (1.8, 1.8, -18.6), GOLD)
    gem = m.bone("crystal", (0, 0, -23.4))
    m.box(gem, (-1.3, -1.3, -25), (1.3, 1.3, -21.4), lambda f, u, v, w, h, p: glow(light(p["gem"], 0.55) if (u + v) % 3 == 0 else rgb(p["gem"])))
    m.box(gem, (-0.7, -0.7, -26.4), (0.7, 0.7, -20.4), lambda f, u, v, w, h, p: glow(light(p["gem"], 0.4)))
    m.write({"staff_" + k: {"gem": {"red": 0xff5a3a, "blue": 0x4aa8ff, "green": 0x58e07a, "yellow": 0xffd24a, "purple": 0xb26aff, "black": 0xff3a5a, "white": 0xd8f4ff, "teal": 0x3ae0cc}[k]} for k in COLORS})

    m = Model("club")
    m.box("root", (-0.9, -0.9, -6), (0.9, 0.9, 10), wood)
    m.box("root", (-1.5, -1.5, -14), (1.5, 1.5, -6), log)
    m.box("root", (-2.3, -2.3, -24), (2.3, 2.3, -14), log)
    m.box("root", (-1.1, -1.1, 6), (1.1, 1.1, 9), leather)
    for x, y, z in ((2.3, 0, -17), (-3.7, 0, -20), (0, 2.3, -21), (0, -3.7, -16), (2.3, 1, -22), (-3.7, -1, -15.6)):
        m.box("root", (x if x else -0.5, y - (0.5 if x else 0), z - 0.5), (x + 1.4 if x else 0.5, y + (0.5 if x else 1.4), z + 0.5), STEEL)
    m.box("root", (-2.5, -2.5, -19.6), (2.5, 2.5, -18.4), IRON)
    m.write({"club": {}})


# Where people sell, eat and drink

def places():
    m = Model("stall")
    front = lambda f, u, v, w, h, p: mix(rgb(p["cloth"] if (u // 4) % 2 else 0xece4d0), NIGHT, 0.3 if v == h - 1 else 0.05 * (v % 3)) if f in ("front", "right", "left") else planks()(f, u, v, w, h, p)
    # A counter, which the one who sells stands behind
    m.box("root", (-22, 13, -7), (22, 15, 7), planks(0x9a7244, 5, "v"))
    m.box("root", (-21, 2, -6), (21, 13, -5), front)
    m.box("root", (-21, 2, -5), (-20, 13, 5), front), m.box("root", (20, 2, -5), (21, 13, 5), front)
    for x in (-22.5, 20.5):
        m.box("root", (x, 0, -8), (x + 2, 39, -6), wood), m.box("root", (x, 0, 18), (x + 2, 44, 20), wood)
    m.box("root", (-20.5, 20, 18.4), (20.5, 21.4, 19.6), wood), m.box("root", (-20.5, 20, 15), (20.5, 21, 19), planks())
    # The roof goes down to the front, with a fringe
    def awning(face, u, v, w, h, p):
        stripe = (u // 5) % 2
        return mix(rgb(p["cloth"] if stripe else 0xece4d0), NIGHT, 0.16 if (u % 5) == 0 else 0)
    m.box("root", (-25, 38.4, -14), (25, 39.4, 22), awning, rotate=(-9, 0, 0), pivot=(0, 39, -12))
    for i in range(10):
        m.box("root", (-25 + i * 5 + 0.2, 34.6 - (i % 2) * 0.8, -14), (-20 + i * 5 - 0.2, 39, -13.4), lambda f, u, v, w, h, p, s=i % 2: mix(rgb(p["cloth"] if not s else 0xece4d0), NIGHT, 0.1))

    def box_of(bone, x, z, w, d, color, things):
        m.box(bone, (x, 15, z), (x + w, 17.6, z + d), planks(0xa77c4a, 3), skip=("bottom",))
        m.box(bone, (x + 0.6, 17.2, z + 0.6), (x + w - 0.6, 17.9, z + d - 0.6), dark(color, 0.45))
        for i, (a, b) in enumerate(things): m.box(bone, (x + a, 17.2, z + b), (x + a + 2.6, 19.6 + i % 2 * 0.5, z + b + 2.6), lambda f, u, v, w, h, p, c=color: light(c, 0.3) if f == "top" and (u, v) == (0, 0) else c)

    spots = ((1, 1), (4.2, 1.2), (7.2, 0.8), (1.2, 4.4), (4.4, 4.6), (7.4, 4.2), (2.6, 7.4), (6, 7.6))
    fruit = m.bone("goods_fruit", (0, 0, 0))
    for x, c in ((-20.5, 0xc23a2e), (-9.8, 0xe08a2e), (0.9, 0x7fae3c), (11, 0x8c3f78)): box_of(fruit, x, -5.5, 10.2, 10.8, c, spots)
    bread = m.bone("goods_bread", (0, 0, 0))
    crust = lambda f, u, v, w, h, p: 0xe3b36a if f == "top" and u % 3 == 1 else 0xb97a3a
    for i in range(12):
        x, z = -19 + i % 6 * 6.6, -5 + i // 6 * 5.4
        m.box(bread, (x, 15, z), (x + (5.4 if i % 2 else 4), 17.4, z + (2.6 if i % 2 else 4)), crust)
    for i in range(4): m.box(bread, (-14 + i * 8, 17.4, -3.4), (-10 + i * 8, 19.4, 0.4), crust)
    m.box(bread, (12, 15, 0), (18, 18.4, 6), lambda f, u, v, w, h, p: 0xf2d27a if f != "top" else 0xe8c05a)
    fish = m.bone("goods_fish", (0, 0, 0))
    m.box(fish, (-20.5, 15, -6), (20.5, 16, 6), lambda f, u, v, w, h, p: mix((200, 226, 236), (120, 160, 180), (u * 7 + v * 5) % 4 * 0.2))
    for i in range(14):
        x, z = -19 + i % 7 * 5.6, -4.8 + i // 7 * 5.2
        c = (0x8fa3ae, 0xc98a6a, 0x6f8a94)[i % 3]
        m.box(fish, (x, 16, z), (x + 1.8, 17.3, z + 4.4), lambda f, u, v, w, h, p, c=c: 0x1a1a1a if f == "top" and v == 0 and u == 0 else light(c, 0.3) if v % 2 else c)
        m.box(fish, (x + 0.2, 16.1, z + 4.4), (x + 1.6, 16.8, z + 5.6), dark(c))
    cloth = m.bone("goods_cloth", (0, 0, 0))
    for i, c in enumerate((0x9c2f3a, 0x2f5f8a, 0xd0a03a, 0x3f7a55, 0x6a4a86, 0xd8cfb8, 0xb5602f)):
        m.box(cloth, (-20 + i * 5.8, 15, -5), (-15.2 + i * 5.8, 18.2 + i % 3, 5.4), lambda f, u, v, w, h, p, c=c: dark(c) if v % 2 and f != "top" else c)
    for i, c in enumerate((0x9c2f3a, 0x2f5f8a, 0xd0a03a)): m.box(cloth, (-18 + i * 13, 24, 18), (-10 + i * 13, 43, 18.5), lambda f, u, v, w, h, p, c=c: light(c) if v % 6 == 2 or u % 4 == 1 and v % 6 == 4 else c)
    pots = m.bone("goods_pots", (0, 0, 0))
    for i in range(9):
        x, z, r, h = -18 + i % 5 * 8.6 + (i // 5) * 4, -3.4 + i // 5 * 6.4, (2.6, 2, 3)[i % 3], (6, 4, 7.4)[i % 3]
        c = (0xb5653a, 0x8a4a2e, 0x5f7f86)[i % 3]
        m.box(pots, (x - r, 15, z - r), (x + r, 15 + h * 0.7, z + r), lambda f, u, v, w, hh, p, c=c: light(c, 0.35) if v == 1 else c)
        m.box(pots, (x - r * 0.6, 15 + h * 0.7, z - r * 0.6), (x + r * 0.6, 15 + h, z + r * 0.6), dark(c, 0.15))
    arms = m.bone("goods_arms", (0, 0, 0))
    for i in range(5):
        x = -17 + i * 8
        m.box(arms, (x - 0.9, 15, -5.5), (x + 0.9, 15.7, 2.5), blade), m.box(arms, (x - 2, 15, 2.5), (x + 2, 16, 3.4), GOLD), m.box(arms, (x - 0.6, 15, 3.4), (x + 0.6, 16, 6.4), leather)
    for i in range(3):
        x = -15 + i * 15
        m.box(arms, (x - 4, 25, 17.4), (x + 4, 35, 18.2), lambda f, u, v, w, h, p, c=(0x9c2f2a, 0x2f4f8f, 0x3b6b46)[i]: IRON if u in (0, w - 1) or v in (0, h - 1) else 0xe2d6b8 if u == w // 2 or v == h // 2 else c)
    potions = m.bone("goods_potions", (0, 0, 0))
    for i in range(12):
        x, z = -18.5 + i % 6 * 7, -3 + i // 6 * 5.4
        c = (0xd0405a, 0x4a9ae0, 0x6ad06a, 0xb06ae0, 0xe0b040)[i * 3 % 5]
        m.box(potions, (x - 1.5, 15, z - 1.5), (x + 1.5, 18, z + 1.5), lambda f, u, v, w, h, p, c=c: glow(light(c, 0.35) if (u, v) == (0, 0) else c))
        m.box(potions, (x - 0.6, 18, z - 0.6), (x + 0.6, 19.8, z + 0.6), 0xcfe4ea), m.box(potions, (x - 0.7, 19.6, z - 0.7), (x + 0.7, 20.6, z + 0.7), 0x9a7244)
    m.write({"stall_red": {"cloth": 0xb0382f}, "stall_blue": {"cloth": 0x34619a}, "stall_green": {"cloth": 0x3f7f4e}, "stall_yellow": {"cloth": 0xd39a2f}, "stall_purple": {"cloth": 0x6f4a8f}})

    def mug(x, y, z):
        m.box("root", (x - 1.2, y, z - 1.2), (x + 1.2, y + 3, z + 1.2), lambda f, u, v, w, h, p: 0xf7f1dc if f == "top" else 0x7f5a34 if u % 2 else 0x65452a)

    def candle(x, y, z):
        m.box("root", (x - 1.1, y, z - 1.1), (x + 1.1, y + 0.6, z + 1.1), IRON), m.box("root", (x - 0.5, y + 0.6, z - 0.5), (x + 0.5, y + 3, z + 0.5), 0xf0e6cc)
        m.box(m.bones and ("fire" if "fire" in m.bones else m.bone("fire", (x, y + 3, z))), (x - 0.35, y + 3, z - 0.35), (x + 0.35, y + 4.4, z + 0.35), flat(glow(0xffd070)))

    def plate(x, y, z, food):
        m.box("root", (x - 2.2, y, z - 2.2), (x + 2.2, y + 0.5, z + 2.2), 0xc9b48a)
        m.box("root", (x - 1.3, y + 0.5, z - 0.9), (x + 1.3, y + 1.9, z + 0.9), food)

    m = Model("table")
    m.box("root", (-20, 12, -8), (20, 13.6, 8), planks(0x8a6239, 4, "v"))
    for x in (-17, 14): m.box("root", (x, 0, -6), (x + 3, 12, -3), wood), m.box("root", (x, 0, 3), (x + 3, 12, 6), wood), m.box("root", (x + 0.6, 3, -3), (x + 2.4, 5, 3), wood)
    m.box("root", (-14, 3.2, -0.9), (14, 4.8, 0.9), wood)
    for z in (-16, 11):
        m.box("root", (-20, 5, z), (20, 6.2, z + 5), planks(0x9a7244, 5, "v"))
        for x in (-16, 13): m.box("root", (x, 0, z + 0.8), (x + 2.4, 5, z + 4.2), wood)
    for x, z in ((-14, -5), (-1, -4.6), (12, -5), (-11, 5), (2, 4.6), (14, 5)): mug(x, 13.6, z)
    plate(-7.5, 13.6, -0.5, 0xb5703a), plate(8, 13.6, 0.5, 0xc8503a), candle(0.4, 13.6, 0)
    m.write({"table": {}})

    m = Model("barrel_table")

    def staves(face, u, v, w, h, p):
        if face in ("top", "bottom"): return 0x6a4a2b if (u + 1) % 4 else 0x54391f
        return IRON if v in (2, h - 3) else 0x7f5a34 if u % 3 else 0x65452a

    m.box("root", (-6.4, 0, -4.4), (6.4, 15, 4.4), staves), m.box("root", (-4.4, 0, -6.4), (4.4, 15, 6.4), staves), m.box("root", (-5.7, 0.1, -5.7), (5.7, 14.9, 5.7), staves)
    m.box("root", (-8.4, 15, -6), (8.4, 16.2, 6), planks(0x9a7244, 4)), m.box("root", (-6, 15.02, -8.4), (6, 16.22, 8.4), planks(0x9a7244, 4))
    mug(-4.5, 16.2, -3), mug(4, 16.2, -4), mug(2, 16.2, 5), candle(-1, 16.2, 1)
    m.write({"barrel_table": {}})

    m = Model("bar")
    m.box("root", (-27, 15, -6), (27, 17, 5), planks(0x7a5230, 6, "v"))
    m.box("root", (-26, 0, -4), (26, 15, 3), lambda f, u, v, w, h, p: 0x4a301c if u % 8 == 0 or v in (1, h - 2) else mix(rgb(0x6b4628), NIGHT, (u * 7 + v * 3) % 5 * 0.03))
    for x in (-24, 12, 19): mug(x, 17, -3)
    # Barrels lie on a rack behind the keeper, and bottles stand on top
    m.box("root", (-26, 0, 20), (26, 5, 30), wood)
    for x in (-25, -8, 9):
        face = lambda f, u, v, w, h, p: (0x5d4026 if f in ("front", "back") and math.hypot(u + 0.5 - w / 2, v + 0.5 - h / 2) > w * 0.42 else 0x8a6239 if u % 3 else 0x6b4628) if f in ("front", "back") else IRON if (u if f in ("right", "left") else v) in (2, 9) else 0x7f5a34
        m.box("root", (x + 2, 5, 19), (x + 14, 19, 31), face), m.box("root", (x + 1, 7, 19.2), (x + 15, 17, 30.8), face)
        m.box("root", (x + 7.3, 7, 16.6), (x + 8.7, 8.4, 19), 0xb98a3a)
    m.box("root", (-26, 20, 24), (26, 21.4, 31), planks())
    for i in range(11):
        c = (0x3f7a4c, 0x6e4424, 0x8a2f3a, 0x35607a)[i * 3 % 4]
        m.box("root", (-24 + i * 4.6, 21.4, 26), (-22 + i * 4.6, 25.4, 28), c), m.box("root", (-23.4 + i * 4.6, 25.4, 26.6), (-22.6 + i * 4.6, 27.6, 27.4), dark(c))
    candle(-6, 17, -2)
    m.write({"bar": {}})

    m = Model("campfire")
    for i in range(8):
        a = i * math.tau / 8
        x, z = math.cos(a) * 7.4, math.sin(a) * 7.4
        m.box("root", (x - 1.8, 0, z - 1.8), (x + 1.8, 2.4 + i % 2 * 0.6, z + 1.8), rough(0x85858a), rotate=(0, i * 23, 0))
    for i, turn in enumerate((20, 80, 140)): m.box("root", (-6, 1 + i * 0.9, -1.1), (6, 3 + i * 0.9, 1.1), log, rotate=(0, turn, 0), pivot=(0, 1, 0))
    m.box("root", (-4, 0.1, -4), (4, 0.7, 4), lambda f, u, v, w, h, p: glow(0xff6a2a) if (u * 5 + v * 3) % 4 == 0 else 0x2a211c)
    for i in range(4):
        # Logs to sit on
        a = i * 90 + 45
        m.box("root", (-14, 0, 21), (14, 6, 27), log, rotate=(0, a, 0), pivot=(0, 0, 0))
    m.write({"campfire": {}})


# Horses, and what they pull

def horse():
    m = Model("horse")
    coat = lambda f, u, v, w, h, p: mix(rgb(p["coat"]), NIGHT, 0.14 * v / max(1, h) + ((u * 7 + v * 11) % 5) * 0.02)
    belly = lambda f, u, v, w, h, p: mix(rgb(p["coat"]), rgb(p["spots"]) if p.get("patch") and (u // 4 + v // 4 * 3) % 3 == 0 else NIGHT, 0.9 if p.get("patch") and (u // 4 + v // 4 * 3) % 3 == 0 else 0.1 * v / max(1, h))
    mane = key("mane")
    body = m.bone("body", (0, 19, 0))
    m.box(body, (-5, 14, -11), (5, 24, 1), belly), m.box(body, (-4.7, 14.6, 1), (4.7, 24, 12), belly)
    neck = m.bone("neck", (0, 21, -9), body)
    m.box(neck, (-2.6, 19, -14.5), (2.6, 33, -7.5), coat, rotate=(-26, 0, 0), pivot=(0, 20, -9))
    m.box(neck, (-0.9, 20, -8.4), (0.9, 34, -6), mane, rotate=(-26, 0, 0), pivot=(0, 20, -9))
    head = m.bone("head", (0, 32, -16), neck)
    m.box(head, (-3, 30, -19.5), (3, 36, -13), lambda f, u, v, w, h, p: 0x17120e if f in ("right", "left") and v == 2 and (u == 2) else coat(f, u, v, w, h, p))
    m.box(head, (-2.3, 30, -25.5), (2.3, 34, -19.5), lambda f, u, v, w, h, p: p["nose"] if f == "front" or (u if f in ("right",) else w - 1 - u) < 2 and f in ("right", "left") else p["blaze"] if f == "top" else coat(f, u, v, w, h, p))
    for x in (-2.6, 1): m.box(head, (x, 36, -15), (x + 1.6, 38.6, -14), coat)
    m.box(head, (-0.8, 34.5, -17), (0.8, 37.3, -13.4), mane)
    # A bridle
    m.box(head, (-2.5, 31.4, -23), (2.5, 32.4, -22.2), 0x3a2a1e, skip=()), m.box(head, (-3.15, 30, -18), (3.15, 36.1, -17.2), 0x3a2a1e)
    tail = m.bone("tail", (0, 23, 12), body)
    m.box(tail, (-1.3, 12, 11.4), (1.3, 23.6, 14), mane), m.box(tail, (-1, 8.6, 11.8), (1, 12, 13.6), mane)

    for name, x, z in (("front_right", 2.9, -8.4), ("front_left", -2.9, -8.4), ("back_right", 2.9, 9), ("back_left", -2.9, 9)):
        back = name.startswith("back")
        upper = m.bone("leg_" + name, (x, 15, z), body)
        m.box(upper, (x - 2, 7.6, z - (2.6 if back else 2)), (x + 2, 17, z + (2.6 if back else 2)), coat)
        lower = m.bone("shin_" + name, (x, 8, z), upper)
        m.box(lower, (x - 1.5, 2, z - 1.5), (x + 1.5, 8.4, z + 1.5), lambda f, u, v, w, h, p: p["socks"] if v > 2 else coat(f, u, v, w, h, p))
        m.box(lower, (x - 1.9, 0, z - 2.1), (x + 1.9, 2.2, z + 1.8), 0x2a2420)

    saddle = m.bone("saddle", (0, 24, 0), body)
    m.box(saddle, (-5.3, 18, -4), (5.3, 24.5, 4.6), lambda f, u, v, w, h, p: GOLD if v == h - 1 and f != "top" else p["blanket"])
    m.box(saddle, (-3.4, 24.4, -3.4), (3.4, 25.6, 4), leather), m.box(saddle, (-3, 25.4, 3), (3, 27.4, 4.4), leather), m.box(saddle, (-1, 25.4, -4), (1, 27.6, -2.6), leather)
    for s in (-5.9, 5.2): m.box(saddle, (s, 13, -1), (s + 0.7, 18.4, 0), leather), m.box(saddle, (s - 0.5, 12, -1.6), (s + 1.2, 13, 0.8), IRON)
    war = m.bone("barding", (0, 24, 0), body)
    cloth = lambda f, u, v, w, h, p: GOLD if v == h - 1 and f != "top" else mix(rgb(p["blanket"] if (u // 5) % 2 else p["second"]), NIGHT, 0.05 * (u % 3))
    m.box(war, (-5.7, 10, -12), (5.7, 24.7, -4.2), cloth, skip=("bottom",)), m.box(war, (-5.5, 10, 4.7), (5.5, 24.7, 12.8), cloth, skip=("bottom",))
    mask = m.bone("mask", (0, 32, -16), head)
    m.box(mask, (-3.3, 33, -20), (3.3, 36.4, -15.4), lambda f, u, v, w, h, p: STEEL if (u + v) % 5 else IRON), m.box(mask, (-2, 33.6, -25.8), (2, 34.6, -20), STEEL), m.box(mask, (-0.5, 35, -20.6), (0.5, 39.6, -19.6), GOLD)
    harness = m.bone("harness", (0, 22, 0), body)
    m.box(harness, (-5.5, 14, -9), (5.5, 24.6, -7.4), leather), m.box(harness, (-5.4, 18, -7.4), (-4.9, 19.4, 12), leather), m.box(harness, (4.9, 18, -7.4), (5.4, 19.4, 12), leather)
    m.bone("seat", (0, 25.4, 0.4), body)

    coats = {
        "brown": {"coat": 0x7a4a2a, "mane": 0x2a1c14, "nose": 0x3a2418, "blaze": 0x7a4a2a, "socks": 0x2f2018, "spots": 0},
        "chestnut": {"coat": 0xa0592c, "mane": 0xc98a4a, "nose": 0x6a3a20, "blaze": 0xf0e8da, "socks": 0xf0e8da, "spots": 0},
        "black": {"coat": 0x2c2a2e, "mane": 0x17161a, "nose": 0x1a181b, "blaze": 0xe8e4dc, "socks": 0x232125, "spots": 0},
        "white": {"coat": 0xe2ddd2, "mane": 0xc4bcae, "nose": 0x9a8a84, "blaze": 0xe2ddd2, "socks": 0xcfc8ba, "spots": 0},
        "grey": {"coat": 0x8f9096, "mane": 0x4a4b52, "nose": 0x4f4c50, "blaze": 0xc8c8cc, "socks": 0x55555c, "spots": 0},
        "pinto": {"coat": 0xe6dfd2, "mane": 0x3a281c, "nose": 0x6a5048, "blaze": 0xe6dfd2, "socks": 0xe6dfd2, "spots": 0x7a4628, "patch": True},
    }
    plain = {"blanket": 0x7a3a34, "second": 0xd8ccb0}
    out = {"horse_" + k: {**v, **plain} for k, v in coats.items()}
    for i, (k, v) in enumerate(COLORS.items()): out["horse_war_" + k] = {**coats[("brown", "grey", "chestnut", "black", "white", "black", "white", "grey")[i]], "blanket": v, "second": 0xe2d6b8 if k != "white" else 0x8a2f2a}
    out["horse_bones"] = {"coat": 0xcfc8b2, "mane": 0x2a2a34, "nose": 0x8a8470, "blaze": 0xe0dac6, "socks": 0xb8b19a, "spots": 0x2a2620, "patch": True, "blanket": 0x3a3644, "second": 0x5a2f2f}
    m.write(out)


def big_wheel(m, name, x, z, r):
    bone = m.bone(name, (x, r, z))

    def rim(f, u, v, w, h, p): return 0x4a4d52 if f in ("top", "bottom", "front", "back") else 0x6b4628

    for i in range(8):
        a = i * 45
        m.box(bone, (x - 0.8, r * 2 - 1.8, z - r * 0.42), (x + 0.8, r * 2, z + r * 0.42), rim, rotate=(a, 0, 0), pivot=(x, r, z))
        if i < 4: m.box(bone, (x - 0.5, 1, z - 0.6), (x + 0.5, r * 2 - 1, z + 0.6), wood, rotate=(a, 0, 0), pivot=(x, r, z))
    m.box(bone, (x - 1.6, r - 1.6, z - 1.6), (x + 1.6, r + 1.6, z + 1.6), IRON)


def carts():
    m = Model("cart")
    for s, n in ((-1, "left"), (1, "right")): big_wheel(m, "wheel_" + n, s * 13.4, 4, 9)
    m.box("root", (-12, 8, 3), (12, 10, 5), IRON)
    m.box("root", (-11, 11, -15), (11, 12.6, 20), planks(0x8a6239, 4))
    for s in (-11, 10): m.box("root", (s, 12.6, -11), (s + 1, 20, 20), planks(0x7a5534, 4, "v"))
    m.box("root", (-10, 12.6, 19), (10, 19, 20), planks(0x7a5534, 4, "v")), m.box("root", (-10, 12.6, -11), (10, 17, -10), planks(0x7a5534, 4, "v"))
    for x in (-11.5, 10.5):
        for z in (-11.4, 4, 19.4): m.box("root", (x, 11, z - 0.6), (x + 1.4, 21.6, z + 0.9), wood)
    m.box("root", (-10.6, 16.6, -15), (10.6, 18, -10.6), planks())
    for s in (-8, 7): m.box("root", (s, 11, -49), (s + 1, 12.4, -14), wood)
    hay = m.bone("load_hay", (0, 0, 0))
    straw = lambda f, u, v, w, h, p: mix(rgb(0xd8b04a), (110, 76, 24), ((u * 5 + v * 7) % 5) * 0.13)
    m.box(hay, (-10, 12.6, -9), (10, 21, 19), straw), m.box(hay, (-8.6, 21, -7.4), (8.6, 25, 17), straw), m.box(hay, (-6, 25, -4), (6, 27.6, 13), straw)
    sacks = m.bone("load_sacks", (0, 0, 0))
    for i in range(7):
        x, z, y = (-9.4, 0.4)[i % 2] + (i // 6) * 4.6, -8.4 + (i // 2) * 8.8 - (i // 6) * 18, 12.6 + (i // 6) * 7
        m.box(sacks, (x, y, z), (x + 8.8, y + 7, z + 8), lambda f, u, v, w, h, p: 0x8f7d58 if v in (0, h - 1) else 0xc2ae82 if (u * 5 + v * 3) % 7 else 0xa59167)
    kegs = m.bone("load_barrels", (0, 0, 0))
    for x, z in ((-9.6, -8), (0.6, -8), (-9.6, 3), (0.6, 3)):
        st = lambda f, u, v, w, h, p: 0x6a4a2b if f in ("top", "bottom") else IRON if v in (2, h - 3) else 0x7f5a34 if u % 3 else 0x65452a
        m.box(kegs, (x, 12.6, z + 1.6), (x + 9, 25, z + 8), st), m.box(kegs, (x + 1.4, 12.6, z), (x + 7.6, 25, z + 9.6), st)
    m.bone("seat", (0, 18, -12.6)), m.bone("horse", (0, 0, -36))
    m.write({"cart": {}})

    m = Model("carriage")
    for s, n in ((-1, "left"), (1, "right")): big_wheel(m, "wheel_back_" + n, s * 13.6, 17, 9), big_wheel(m, "wheel_front_" + n, s * 13.2, -15, 7)
    m.box("root", (-12, 8, 16), (12, 10, 18), IRON), m.box("root", (-12, 6, -16), (12, 8, -14), IRON), m.box("root", (-2, 9, -18), (2, 11.4, 20), wood)

    def cabin(face, u, v, w, h, p):
        if face in ("top", "bottom"): return dark(p["body"], 0.3)
        if u in (0, w - 1) or v in (0, h - 1): return GOLD
        if face in ("right", "left"):
            a = abs(u + 0.5 - w / 2)
            if a < 5.4:
                # A door with a window
                if a > 4.4 or v in (1, h - 2): return GOLD
                if 3 <= v <= 9: return 0xffdf9a if (u + v) % 5 else 0xfff2cc
                if 13 <= v <= 16 and a < 1.6: return GOLD
                return light(p["body"], 0.08)
            if 3 <= v <= 9 and 7 < a < 11: return 0xffdf9a
        elif 3 <= v <= 9 and abs(u + 0.5 - w / 2) < 6: return 0xffdf9a
        return p["body"]

    m.box("root", (-10.5, 12, -9), (10.5, 34, 16), cabin)
    m.box("root", (-11.6, 34, -10.4), (11.6, 35.6, 17.4), lambda f, u, v, w, h, p: GOLD if f != "top" else dark(p["body"], 0.45)), m.box("root", (-8, 35.6, -7), (8, 37, 14), key("body", 0.5))
    for x in (-9.6, 8.4):
        for z in (-9, 14.6): m.box("root", (x, 35.6, z), (x + 1.2, 38.4, z + 1.2), GOLD)
    m.box("root", (-8, 14, -18), (8, 20, -10), key("body", 0.3)), m.box("root", (-8, 20, -16), (8, 21.4, -9.4), 0x6a2f2a)
    m.box("root", (-8, 11, 16), (8, 20, 21), leather)
    m.box("root", (-0.8, 9.4, -56), (0.8, 10.8, -18), wood), m.box("root", (-12, 9.6, -28), (12, 11, -26.6), wood)
    lamp = m.bone("lights", (0, 0, 0))
    for x in (-12.6, 10.4):
        m.box("root", (x - 0.2, 21, -10.6), (x + 2.4, 21.8, -8), 0x2a2420), m.box("root", (x - 0.2, 25, -10.6), (x + 2.4, 26.2, -8), 0x2a2420)
        m.box(lamp, (x + 0.1, 21.8, -10.3), (x + 2.1, 25, -8.3), flat(glow(0xffd98a)))
    m.bone("seat", (0, 21.4, -13.4)), m.bone("horse", (0, 0, -44))
    m.write({"carriage_red": {"body": 0x7f2a2c}, "carriage_blue": {"body": 0x2b4470}, "carriage_black": {"body": 0x2a2830}, "carriage_white": {"body": 0xd8d2c4}})


# Monsters. They have the bones of a person, at the same places, so that they move like one

def rig(name):
    m = Model(name)
    m.bones = {}
    for bone, parent, at in (
        ("anchor", None, (0, 16, 0)), ("anchor_low", "anchor", (0, 16, 0)), ("low_body", "anchor_low", (0, 12, 0)), ("body", "low_body", (0, 24, 0)), ("torso", "body", (0, 24, 0)), ("torso_lower", "torso", (0, 18, 0)),
        ("head", "low_body", (0, 24, 0)), ("jaw", "head", (0, 25, -3)),
        ("right_arm", "body", (6, 22, 0)), ("right_elbow", "right_arm", (6, 18, 0.1)), ("right_arm_item", "right_elbow", (6, 12, -1)),
        ("left_arm", "body", (-6, 22, 0)), ("left_elbow", "left_arm", (-6, 18, 0.1)), ("left_arm_item", "left_elbow", (-6, 12, 0)),
        ("right_leg", "anchor_low", (2, 12, 0)), ("right_knee", "right_leg", (2, 6, -0.1)), ("left_leg", "anchor_low", (-2, 12, 0)), ("left_knee", "left_leg", (-2, 6, -0.1)),
    ):
        m.bones[bone] = {"origin": list(at), "cubes": []}
        if parent: m.bones[bone]["parent"] = parent
    return m


def monsters():
    m = rig("ogre")
    skin = rough("skin", 0.3)
    hide = rough("hide", 0.5, 5)
    bone = lambda f, u, v, w, h, p: mix(rgb(0xe2d8bd), (90, 66, 40), 0.3 if (u + v) % 3 == 0 else 0)
    belly = lambda f, u, v, w, h, p: light(p["skin"], 0.16) if f == "front" and 1 < u < w - 2 else skin(f, u, v, w, h, p)
    m.box("torso", (-6, 17, -3.6), (6, 25, 4), skin), m.box("torso", (-4.6, 22.6, 1.4), (4.6, 27, 5.6), skin)
    m.box("torso", (-6.4, 12.8, -5.2), (6.4, 19.6, 3.8), belly)
    m.box("torso", (-6.8, 11.4, -4.6), (6.8, 13.6, 4.2), leather), m.box("torso", (-1.6, 11, -5.2), (1.6, 14, -4.4), bone)
    # Hide hangs down in front and in the back
    m.box("torso_lower", (-4, 7.6, -4.6), (4, 12.4, -4), hide), m.box("torso_lower", (-5, 7, 3.6), (5, 12.4, 4.2), hide)
    # Skulls and straps
    m.box("torso", (-6.2, 19, -3.8), (6.2, 20.6, 4.2), leather, rotate=(0, 0, 32), pivot=(0, 20, 0))
    m.box("head", (-3.6, 22.6, -6), (3.6, 29.6, 1.6), lambda f, u, v, w, h, p: (glow(0xffc83a) if v == 2 and u in (1, 5) else dark(p["skin"], 0.5) if v == 1 and u in (0, 1, 2, 4, 5, 6) else skin(f, u, v, w, h, p)) if f == "front" else skin(f, u, v, w, h, p))
    m.box("head", (-1.1, 24.8, -7.2), (1.1, 26.6, -5.8), lambda f, u, v, w, h, p: light(p["skin"], 0.1))
    m.box("jaw", (-3.9, 21.4, -7), (3.9, 24.2, -1), lambda f, u, v, w, h, p: 0x2a1512 if f == "top" else dark(p["skin"], 0.08))
    for x in (-3.4, 2.2): m.box("jaw", (x, 23.6, -7.2), (x + 1.2, 26.4, -6.2), bone)
    for s in (-1, 1):
        for a, b, y, t in ((3.4, 6, 27, 1.8), (5.4, 7, 28, 1.5), (6, 7, 29.6, 1.1)): m.box("head", (min(s * a, s * b), y, -2.4 - t / 2), (max(s * a, s * b), y + 2, -2.4 + t / 2), bone)
        m.box("head", (min(s * 3.6, s * 5.4), 24.6, -1.6), (max(s * 3.6, s * 5.4), 26.4, -0.6), skin)
    for side, s in (("right", 1), ("left", -1)):
        m.box(side + "_arm", (s * 6.9 - 3.3, 16.8, -3.2), (s * 6.9 + 3.3, 25, 3.2), skin)
        m.box(side + "_elbow", (s * 6.9 - 2.9, 10.6, -3), (s * 6.9 + 2.9, 18, 2.8), skin), m.box(side + "_elbow", (s * 6.9 - 3.3, 12, -3.4), (s * 6.9 + 3.3, 15.2, 3.2), leather)
        m.box(side + "_elbow", (s * 6.6 - 2.6, 8.8, -3), (s * 6.6 + 2.6, 11, 2.4), lambda f, u, v, w, h, p: dark(p["skin"], 0.18))
        m.box(side + "_leg", (s * 3.4 - 3, 5.4, -3), (s * 3.4 + 3, 13, 3.2), skin)
        m.box(side + "_knee", (s * 3.4 - 2.7, 1, -2.8), (s * 3.4 + 2.7, 6.6, 2.8), skin), m.box(side + "_knee", (s * 3.4 - 3, 0, -4.4), (s * 3.4 + 3, 2, 3), lambda f, u, v, w, h, p: 0xd8cfb0 if f == "front" and u % 2 else dark(p["skin"], 0.2))
    m.box("right_arm", (3.4, 22, -4), (11, 26.4, 4), lambda f, u, v, w, h, p: IRON if (u + v) % 6 else 0x5d636b)
    for x, z in ((5, -1), (8.4, -1), (6.8, 1.4)): m.box("right_arm", (x, 26.4, z), (x + 1.2, 29, z + 1.2), STEEL)
    m.write({"ogre": {"skin": 0x6f8a58, "hide": 0x6a4a30}, "ogre_grey": {"skin": 0x7d8790, "hide": 0x4a4038}, "ogre_red": {"skin": 0x9a4f3c, "hide": 0x2f2622}})

    m = rig("golem")
    stone = rough("stone", 0.42)

    def cracked(face, u, v, w, h, p):
        if (u * 3 + v * 5 + u * v) % 17 == 0 or abs(u - w * 0.4 - (v % 3)) < 0.6 and v % 4 != 3 and w > 5: return glow(p["core"])
        return stone(face, u, v, w, h, p)

    moss = lambda f, u, v, w, h, p: mix(rgb(0x5f7f3a), (40, 60, 24), ((u * 5 + v * 3) % 4) * 0.16)
    m.box("torso", (-7.4, 16.6, -4.4), (7.4, 26, 4.6), cracked), m.box("torso", (-4.8, 12, -3.4), (4.8, 17, 3.4), stone), m.box("torso", (-5.6, 11, -3.8), (5.6, 13, 3.8), stone)
    m.box("torso", (-7.6, 25, -2), (-1, 26.6, 4.8), moss), m.box("torso", (2, 25.4, -4.6), (7.6, 26.4, 1), moss)
    m.box("torso", (-2, 19, -5), (2, 23, -4.2), lambda f, u, v, w, h, p: glow(light(p["core"], 0.35)))
    m.box("head", (-3.2, 24.6, -5), (3.2, 30.4, 1.8), lambda f, u, v, w, h, p: glow(p["core"]) if f == "front" and v == 2 and u in (1, 2, 4, 5) else 0x1c1a18 if f == "front" and v == 4 and 1 < u < 5 else stone(f, u, v, w, h, p))
    m.box("head", (-3.6, 28.4, -5.4), (3.6, 29.8, -3.6), stone), m.box("head", (-2.6, 30.4, -3), (1.4, 31.4, 1), moss)
    for side, s in (("right", 1), ("left", -1)):
        m.box(side + "_arm", (s * 8.4 - 3.8, 17, -4), (s * 8.4 + 3.8, 26.6, 4), stone), m.box(side + "_arm", (s * 8.4 - 2.6, 26.6, -2.4), (s * 8.4 + 2.2, 28, 2.4), stone)
        m.box(side + "_elbow", (s * 8 - 2.6, 12.6, -2.8), (s * 8 + 2.6, 18, 2.8), cracked), m.box(side + "_elbow", (s * 8 - 3.8, 6.6, -4), (s * 8 + 3.8, 13.4, 4), stone)
        m.box(side + "_leg", (s * 3.6 - 2.6, 5.6, -2.8), (s * 3.6 + 2.6, 12.4, 2.8), stone), m.box(side + "_knee", (s * 3.6 - 3.4, 0, -3.8), (s * 3.6 + 3.4, 6.4, 3.4), stone)
    m.write({"golem": {"stone": 0x8a8c8e, "core": 0x4ad8ff}, "golem_sand": {"stone": 0xb59a6a, "core": 0xffb03a}, "golem_dark": {"stone": 0x4a4650, "core": 0xff4a3a}})


# After the battle

def ruins():
    m = Model("banner")
    m.box("root", (-0.8, -6, -0.8), (0.8, 52, 0.8), wood), m.box("root", (-0.6, 49, -8), (0.6, 50.2, 8), wood), m.box("root", (-1.2, 52, -1.2), (1.2, 54.6, 1.2), GOLD)
    cloth = m.bone("cloth", (0, 49.6, 0))

    def rag(face, u, v, w, h, p):
        if v < 2: return GOLD
        if abs(u + 0.5 - w / 2) < 1.4 and 5 < v < 18 or 9 < v < 12 and abs(u + 0.5 - w / 2) < 4: return p["sign"]
        return mix(rgb(p["cloth"]), NIGHT, 0.1 + 0.4 * v / h * ((u * 3 + v) % 4 == 0))

    # Strips of different lengths: it's torn
    for i, long in enumerate((27, 31, 22, 29, 17, 25, 30)):
        m.box(cloth, (0.9, 49 - long, -7.7 + i * 2.2), (1.3, 49, -5.5 + i * 2.2), lambda f, u, v, w, h, p, i=i: rag(f, i * 2 + u, v, 14, 30, p))
    m.write({"banner_" + k: {"cloth": v, "sign": 0xe2d6b8 if k != "white" else 0x9c2f2a} for k, v in COLORS.items()})

    m = Model("wreck")
    # Half a cart, burnt
    burnt = lambda f, u, v, w, h, p: 0xff7a2a if (u * 7 + v * 5) % 23 == 0 else mix((44, 34, 28), (90, 66, 44), ((u * 3 + v * 7) % 5) * 0.16)
    m.box("root", (-10, 2, -12), (10, 3.6, 10), burnt, rotate=(10, 0, 16))
    m.box("root", (-10, 3, -12), (-9, 11, 6), burnt, rotate=(10, 0, 16), pivot=(0, 3, -1)), m.box("root", (9, 3, -12), (10, 8, 0), burnt, rotate=(10, 0, 16), pivot=(0, 3, -1))
    m.box("root", (-7, 3, -28), (-6, 4.2, -10), burnt, rotate=(-8, 8, 0)), m.box("root", (4, 1, -22), (5, 2.2, -8), burnt, rotate=(4, -14, 0))
    for i in range(6): m.box("root", (13, 1 + 0, 6), (14.4, 15 if i % 2 else 13, 7.6), burnt, rotate=(i * 30, 0, 0), pivot=(13.7, 7.6, 6.8))
    m.write({"wreck": {}})

    m = Model("embers")
    for i in range(5): m.box("root", (-7, 0.4 + i * 0.7, -1), (6, 2.2 + i * 0.7, 1), lambda f, u, v, w, h, p: glow(0xff6a2a) if (u * 5 + v * 3) % 6 == 0 else 0x241d19, rotate=(0, i * 37, 0), pivot=(0, 0, 0))
    m.box("root", (-6, 0, -6), (6, 0.5, 6), lambda f, u, v, w, h, p: glow(0xff5a20) if (u * 7 + v * 3) % 9 == 0 else 0x1c1714)
    m.write({"embers": {}})


if __name__ == "__main__":
    hats()
    things()
    places()
    horse()
    carts()
    monsters()
    ruins()
