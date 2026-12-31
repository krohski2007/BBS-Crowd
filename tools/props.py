#!/usr/bin/env python3
"""
Builds the models that come with the addon, and paints their textures: vehicles, weapons, and
things to hide behind.

    python3 tools/props.py

Needs Pillow. 16 units are a block, the front is at -Z and the right side at +X, just like in
BBS's player models. Weapons are held at 0, 0, 0 and point ahead.
"""

import json
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/bbscrowd/assets")
MODELS = os.path.join(ROOT, "models")
TEXTURES = os.path.join(ROOT, "textures/props")

FACES = ("front", "back", "right", "left", "top", "bottom")
LIGHT = {"front": 0.96, "back": 0.94, "right": 0.9, "left": 0.9, "top": 1.06, "bottom": 0.6}


def mix(a, b, f):
    return tuple(x + (y - x) * f for x, y in zip(a, b))


def rgb(color):
    return (color >> 16 & 255, color >> 8 & 255, color & 255) if isinstance(color, int) else color


class Model:
    def __init__(self, name, seed=1):
        self.name = name
        self.bones = {}
        self.random = random.Random(seed)
        self.faces = []

        self.bone("root", (0, 0, 0))

    def bone(self, name, origin, parent=None):
        self.bones[name] = {"origin": list(origin), "cubes": []}

        if parent or name != "root": self.bones[name]["parent"] = parent or "root"

        return name

    def box(self, bone, start, end, paint, rotate=None, pivot=None, skip=()):
        """
        paint is a colour, or a function of (face, u, v, width, height) that returns one, with u
        and v in units from the top left of the face as it's seen from outside.
        """
        size = [b - a for a, b in zip(start, end)]
        cube = {"origin": list(pivot or [a + s / 2 for a, s in zip(start, size)]), "from": list(start), "size": size, "uvs": {}}

        if rotate: cube["rotate"] = list(rotate)

        self.bones[bone]["cubes"].append(cube)

        for face in FACES:
            if face in skip: continue

            w, h = {"front": (0, 1), "back": (0, 1), "right": (2, 1), "left": (2, 1), "top": (0, 2), "bottom": (0, 2)}[face]

            self.faces.append((cube, face, size[w], size[h], paint))

    def write(self, palettes):
        """palettes: {name of the texture: what paint functions get as the palette}"""
        # The big ones first, in rows
        order = sorted(range(len(self.faces)), key=lambda i: -math.ceil(self.faces[i][3]))
        area = sum((math.ceil(f[2]) + 1) * (math.ceil(f[3]) + 1) for f in self.faces)
        width = 16

        while width * width < area * 1.25 or width < max(math.ceil(f[2]) for f in self.faces) + 2: width *= 2

        while True:
            x = y = row = 0
            places = {}

            for i in order:
                _, _, w, h, _ = self.faces[i]
                w, h = max(1, math.ceil(w)), max(1, math.ceil(h))

                if x + w > width: x, y, row = 0, y + row + 1, 0

                places[i] = (x, y)
                x += w + 1
                row = max(row, h)

            if y + row <= width: break

            width *= 2

        height = width

        while height // 2 >= y + row: height //= 2

        for i, (cube, face, w, h, _) in enumerate(self.faces):
            x, y = places[i]
            cube["uvs"][face] = [x, y, x + w, y + h]

        folder = os.path.join(MODELS, self.name)

        os.makedirs(folder, exist_ok=True)

        with open(os.path.join(folder, "model.bbs.json"), "w") as file:
            json.dump({"version": "0.7.2", "model": {"texture": [width, height], "groups": self.bones}, "animations": {}}, file, separators=(",", ":"))

        os.makedirs(TEXTURES, exist_ok=True)

        for name, palette in palettes.items():
            image = Image.new("RGBA", (width, height))
            noise = random.Random(7)

            for i, (cube, face, w, h, paint) in enumerate(self.faces):
                x, y = places[i]
                cw, ch = max(1, math.ceil(w)), max(1, math.ceil(h))

                for v in range(ch):
                    for u in range(cw):
                        color = paint(face, u, v, cw, ch, palette) if callable(paint) else paint
                        plain = isinstance(color, tuple) and len(color) == 4
                        r, g, b = rgb(color[0] if plain else color)
                        k = 1.0 if plain else LIGHT[face] * (1.05 - 0.13 * v / max(1, ch - 1)) * (1 + noise.randint(-2, 2) * 0.014)

                        image.putpixel((x + u, y + v), tuple(max(0, min(255, round(c * k))) for c in (r, g, b)) + (255,))

            image.quantize(200, method=Image.Quantize.FASTOCTREE).save(os.path.join(TEXTURES, name + ".png"), optimize=True)


def glow(color):
    """Not shaded."""
    return (color, 0, 0, 0)


# Vehicles

GLASS = 0x26323c
TYRE = 0x1c1d20
CHROME = 0xb4b9bf
BLACK = 0x26282c

PAINTS = {
    "white": 0xe9e8e4, "black": 0x2a2c31, "silver": 0xaab0b6, "red": 0xb3322c, "blue": 0x33599b, "green": 0x3f7d57, "yellow": 0xe0b03a, "teal": 0x2c9c93, "orange": 0xd57a35,
}


def glass(u, v, w, h, seed=0):
    """Dark, with the sky reflected in stripes."""
    shine = (u + v * 2 + seed) % 19

    return mix(rgb(GLASS), (150, 178, 198), 0.32 if shine < 3 else 0.2 if shine == 5 else 0.08 * (1 - v / max(1, h)))


def wheel(model, name, x, y, z, radius, width, side):
    bone = model.bone(name, (x, y, z))
    out = "right" if side > 0 else "left"

    def paint(face, u, v, w, h, p):
        if face in ("right", "left"):
            du, dv = u + 0.5 - w / 2, v + 0.5 - h / 2
            d = math.hypot(du, dv) / radius

            if face == out and d < 0.62:
                if d < 0.17: return 0x6b7076
                return CHROME if (math.atan2(dv, du) / math.pi * 2.5 + 0.25) % 1 < 0.55 else 0x5b6066
        return TYRE

    r = radius

    for i, (a, b) in enumerate(((1.0, 0.42), (0.42, 1.0), (0.92, 0.7), (0.7, 0.92))):
        # A little less wide each time, or their sides would fight about who is in front
        w = width / 2 - i * 0.07
        model.box(bone, (x - w, y - r * b, z - r * a), (x + w, y + r * b, z + r * a), paint)


def car(name, taxi=False, police=False):
    m = Model(name)
    X, Z = 15, 33

    def body(face, u, v, w, h, p):
        c = rgb(p["body"])

        if face in ("right", "left"):
            z = u if face == "left" else w - 1 - u
            # Doors, a line along the side, and dark arches over the wheels
            if v == h - 1: return mix(c, (20, 20, 22), 0.75)
            if z in (24, 38, 51) and v > 0: return mix(c, (15, 15, 18), 0.45)
            if v == 3 and z in (34, 35, 47, 48): return CHROME
            if v == 5: return mix(c, (255, 255, 255), 0.12)
            if police and 24 <= z <= 51 and v < h - 1: return mix(rgb(0xe9e8e4), (20, 20, 22), 0.4) if z == 38 else 0xe9e8e4
            if taxi and v in (2, 3) and 22 < z < 52 and (z + v) % 2 == 0: return BLACK
            for middle in (12, 53):
                if abs(z - middle) <= 7 and v >= 2 + (abs(z - middle) > 5) : return 0x17181b
        if face == "front":
            if 3 <= v <= 6 and 8 <= u <= w - 9: return BLACK if v % 2 else 0x4a4e54
            if v == h - 1: return BLACK
        if face == "back" and v == h - 1: return BLACK
        if face == "top" and v < 20 and u in (6, w - 7): return mix(c, (0, 0, 0), 0.14)
        return c

    def cabin(face, u, v, w, h, p):
        c = rgb(p["body"])

        if face in ("right", "left"):
            z = u if face == "left" else w - 1 - u
            if v == 0 or v >= h - 1 or z in (0, 1, w - 1, w - 2) or z in (w // 2 - 1, w // 2): return c
            return glass(u, v, w, h)
        if face in ("front", "back"):
            if v == 0 or v == h - 1 or u in (0, w - 1): return c
            return glass(u, v, w, h, 4)
        return c

    def screen(face, u, v, w, h, p):
        if face in ("front", "back") and 0 < u < w - 1 and v < h - 1: return glass(u, v, w, h, 4)
        return p["body"]

    m.box("root", (-X, 4, -Z), (X, 13, Z), body)
    m.box("root", (-X + 1, 13, -Z + 1), (X - 1, 14.5, Z - 1), lambda f, u, v, w, h, p: p["body"])
    m.box("root", (-X + 1.5, 14.4, -9), (X - 1.5, 24, 19), cabin)
    # The windscreen and the rear window lean against the cabin, with steps below them to fill the sides
    for i in range(5):
        y = 14.4 + i * 1.9
        m.box("root", (-X + 1.7, y, -9 - (5 - i) * 1.6 + 1.2), (X - 1.7, y + 1.7, -8.9), lambda f, u, v, w, h, p: p["body"], skip=("back", "bottom"))
        m.box("root", (-X + 1.7, y, 18.9), (X - 1.7, y + 1.7, 19 + (5 - i) * 1.2 - 0.9), lambda f, u, v, w, h, p: p["body"], skip=("front", "bottom"))
    for z, reach, way in ((-9, 8.4, 1), (19, 6.2, -1)):
        length = math.hypot(9.6, reach)
        # Upright at the top edge of the roof, and then it swings out
        m.box("root", (-X + 1.6, 24 - length, z - 0.4), (X - 1.6, 24, z + 0.4), screen, rotate=(way * math.degrees(math.atan2(reach, 9.6)), 0, 0), pivot=(0, 24, z))
    m.box("root", (-X - 0.4, 3.4, -Z - 1), (X + 0.4, 7, -Z + 2), bumper)
    m.box("root", (-X - 0.4, 3.4, Z - 2), (X + 0.4, 7, Z + 1), bumper)
    m.box("root", (-X - 2.4, 14.5, -11), (-X + 1, 17, -9), lambda f, u, v, w, h, p: p["body"])
    m.box("root", (X - 1, 14.5, -11), (X + 2.4, 17, -9), lambda f, u, v, w, h, p: p["body"])
    lights(m, X, Z, 8.5, 11.5, 6)

    if taxi:
        m.box("root", (-6, 24, 0), (6, 27.5, 4), lambda f, u, v, w, h, p: glow(0xffe9a8) if f in ("front", "back") and not (v in (1, 2) and u % 3 == 1) else 0xe8c25a)

    if police:
        # Dark until one of the two bones with the glowing covers is shown
        m.box("root", (-11, 24, 0), (11, 25, 5), 0x26282c)
        m.box("root", (-1.6, 25, 0.4), (1.6, 27.4, 4.6), 0xb4b9bf)
        for x, lamp, dark, bright in ((1.6, "siren_red", 0x7c1a18, 0xff4433), (-10.6, "siren_blue", 0x1c3a7a, 0x4a8dff)):
            m.box("root", (x, 25, 0.5), (x + 9, 27.6, 4.5), dark)
            m.box(m.bone(lamp, (0, 0, 0)), (x - 0.12, 24.9, 0.35), (x + 9.12, 27.8, 4.65), lambda f, u, v, w, h, p, c=bright: glow(c))

    for side in (1, -1):
        s = "r" if side > 0 else "l"
        wheel(m, "wheel_front_" + s, side * (X - 2.2), 5.4, -21, 5.6, 4.6, side)
        wheel(m, "wheel_back_" + s, side * (X - 2.2), 5.4, 20, 5.6, 4.6, side)

    if taxi: m.write({name: {"body": 0xe9b52f}})
    elif police: m.write({name: {"body": 0x22262f}})
    else: m.write({name + "_" + k: {"body": v} for k, v in PAINTS.items() if k != "yellow"})


def bumper(face, u, v, w, h, p):
    if face in ("front", "back"):
        # The number plate
        if abs(u + 0.5 - w / 2) < 4 and v < 3: return 0xe8e6dc if (u + v * 2) % 3 else 0x3a3d44
    return 0x33363b


def lights(m, X, Z, low, high, wide, back=None):
    """Headlights shine all the time, the brake lights are a bone of their own that gets hidden."""
    back = back or (low, high)
    head = m.bone("lights", (0, 0, 0))
    brake = m.bone("brake", (0, 0, 0))

    for side in (1, -1):
        a, b = sorted((side * (X - wide), side * (X - 0.6)))
        m.box(head, (a, low, -Z - 0.5), (b, high, -Z + 1), lambda f, u, v, w, h, p: glow(0xfff4d2) if 0 < u < w - 1 else CHROME)
        m.box("root", (a, back[0], Z - 1), (b, back[1], Z + 0.5), lambda f, u, v, w, h, p: 0x7c1a18 if u % 4 else 0x591211)
        m.box(brake, (a - 0.1, back[0] - 0.1, Z - 1), (b + 0.1, back[1] + 0.1, Z + 0.7), lambda f, u, v, w, h, p: glow(0xff4b38))


def van():
    m = Model("van")
    X, Z = 16.5, 39

    def body(face, u, v, w, h, p):
        c = rgb(p["body"])

        if face in ("right", "left"):
            z = u if face == "left" else w - 1 - u
            if v >= h - 2: return mix(c, (20, 20, 22), 0.75)
            for middle in (13, 62):
                if abs(z - middle) <= 7 and v >= h - 8 + (abs(z - middle) > 5): return 0x17181b
            if 5 <= v <= 13 and 6 <= z <= 22: return glass(u, v, w, h)
            if z in (24, 25, 48) and v > 2: return mix(c, (15, 15, 18), 0.35)
            if v == 17 and z in (21, 22, 27, 28): return CHROME
            if p.get("stripe") and 17 <= v <= 20 and z > 26: return p["stripe"]
        if face == "front":
            if 4 <= v <= 13 and 1 < u < w - 2: return glass(u, v, w, h, 4)
            if 19 <= v <= 22 and 8 <= u <= w - 9: return BLACK if v % 2 else 0x4a4e54
        if face == "back":
            if u in (w // 2 - 1, w // 2): return mix(c, (15, 15, 18), 0.4)
            if 5 <= v <= 12 and (4 < u < w // 2 - 3 or w // 2 + 2 < u < w - 5): return glass(u, v, w, h)
        return c

    m.box("root", (-X, 5, -Z + 9), (X, 33, Z), body)
    m.box("root", (-X, 5, -Z), (X, 17, -Z + 9), lambda f, u, v, w, h, p: (BLACK if v % 2 else 0x4a4e54) if f == "front" and 5 <= v <= 8 and 8 <= u <= w - 9 else p["body"])
    m.box("root", (-X + 1, 17, -Z + 4), (X - 1, 25, -Z + 9), lambda f, u, v, w, h, p: glass(u, v, w, h, 3) if f in ("front", "top") else p["body"])
    m.box("root", (-X - 0.4, 4, -Z - 1), (X + 0.4, 8, -Z + 2), bumper)
    m.box("root", (-X - 0.4, 4, Z - 2), (X + 0.4, 8, Z + 1), bumper)
    m.box("root", (-X - 3, 18, -Z + 8), (-X, 24, -Z + 10), BLACK)
    m.box("root", (X, 18, -Z + 8), (X + 3, 24, -Z + 10), BLACK)
    lights(m, X, Z, 10, 14, 6, (12, 18))

    for side in (1, -1):
        s = "r" if side > 0 else "l"
        wheel(m, "wheel_front_" + s, side * (X - 1.9), 6, -26, 6.2, 5, side)
        wheel(m, "wheel_back_" + s, side * (X - 1.9), 6, 23, 6.2, 5, side)

    m.write({"van_white": {"body": 0xe6e4de, "stripe": 0x2c9c93}, "van_blue": {"body": 0x3b5f96}, "van_red": {"body": 0xa93a30, "stripe": 0xe9e4da}, "van_grey": {"body": 0x8f959c}})


def truck():
    m = Model("truck")
    X, Z = 18, 52

    def cab(face, u, v, w, h, p):
        c = rgb(p["body"])

        if face in ("right", "left"):
            z = u if face == "left" else w - 1 - u
            if v >= h - 2: return BLACK
            if 5 <= v <= 14 and 4 <= z <= 20: return glass(u, v, w, h)
            if z == 22 and v > 2: return mix(c, (15, 15, 18), 0.4)
            if v == 18 and z in (18, 19): return CHROME
            if abs(z - 13) <= 8 and v >= h - 7: return 0x17181b
        if face == "front":
            if 4 <= v <= 14 and 1 < u < w - 2: return glass(u, v, w, h, 4)
            if 18 <= v <= 23 and 7 <= u <= w - 8: return BLACK if v % 2 else 0x50555b
        return c

    def cargo(face, u, v, w, h, p):
        c = rgb(p["cargo"])

        if face in ("right", "left", "top") and u % 9 == 0: return mix(c, (0, 0, 0), 0.12)
        if face in ("right", "left") and p.get("sign") and 9 <= v <= 20 and 14 < u < w - 15: return p["sign"]
        if v == h - 1 or v == 0: return mix(c, (0, 0, 0), 0.25)
        if face == "back" and u in (w // 2 - 1, w // 2): return mix(c, (0, 0, 0), 0.35)
        return c

    m.box("root", (-X, 6, -Z), (X, 36, -Z + 25), cab)
    m.box("root", (-X + 3, 6, -Z + 25), (X - 3, 11, Z), 0x2f3237)
    m.box("root", (-X - 1.5, 11, -Z + 28), (X + 1.5, 47, Z), cargo)
    m.box("root", (-X - 0.4, 4.5, -Z - 1), (X + 0.4, 10, -Z + 2), bumper)
    m.box("root", (-X + 2, 4.5, Z - 2), (X - 2, 8, Z + 0.6), bumper)
    m.box("root", (-X - 3.5, 20, -Z + 2), (-X, 29, -Z + 4), BLACK)
    m.box("root", (X, 20, -Z + 2), (X + 3.5, 29, -Z + 4), BLACK)
    lights(m, X, Z, 11, 15, 6, (8, 10.6))

    for side in (1, -1):
        s = "r" if side > 0 else "l"
        wheel(m, "wheel_front_" + s, side * (X - 2.3), 7.4, -39, 7.6, 5.6, side)
        wheel(m, "wheel_back_" + s, side * (X - 2.3), 7.4, 32, 7.6, 5.6, side)

    m.write({"truck_white": {"body": 0xdfddd6, "cargo": 0xe9e7e0, "sign": 0x2c9c93}, "truck_blue": {"body": 0x33599b, "cargo": 0xcfd4d8}, "truck_red": {"body": 0xa93a30, "cargo": 0xe4dcc8, "sign": 0xd57a35}, "truck_green": {"body": 0x4a7550, "cargo": 0x6f7f63}})


def bus():
    m = Model("bus")
    X, Z = 20, 69

    def body(face, u, v, w, h, p):
        c, band = rgb(p["body"]), p["band"]

        if face in ("right", "left"):
            z = u if face == "left" else w - 1 - u
            if v >= h - 2: return BLACK
            for middle in (25, 107):
                if abs(z - middle) <= 9 and v >= h - 9 + (abs(z - middle) > 7): return 0x17181b
            # Doors on the right side
            if face == "right" and (6 <= z <= 15 or 62 <= z <= 73) and v > 5:
                return BLACK if z in (6, 10, 11, 15, 62, 67, 68, 73) or v == 6 else glass(u, v, w, h)
            if 7 <= v <= 20 and 3 < z < w - 4: return c if z % 17 == 0 else glass(u, v, w, h)
            if 24 <= v <= 28: return band
        if face == "front":
            if 1 <= v <= 4 and 6 < u < w - 7: return glow(0xffb74a) if (u * 7 + v * 3) % 5 < 2 else 0x1a1b1e
            if 6 <= v <= 24 and 1 < u < w - 2: return glass(u, v, w, h, 4)
            if 28 <= v <= 31: return band
        if face == "back":
            if 6 <= v <= 16 and 4 < u < w - 5: return glass(u, v, w, h)
            if 24 <= v <= 28: return band
            if v > 31 and 10 < u < w - 11: return BLACK if v % 2 else 0x3a3d42
        return c

    m.box("root", (-X, 5, -Z), (X, 46, Z), body)
    m.box("root", (-X + 5, 46, -20), (X - 5, 49, 30), lambda f, u, v, w, h, p: mix(rgb(p["body"]), (0, 0, 0), 0.12))
    m.box("root", (-X - 4, 26, -Z - 3), (-X + 1, 36, -Z), BLACK)
    m.box("root", (X - 1, 26, -Z - 3), (X + 4, 36, -Z), BLACK)
    m.box("root", (-X - 0.4, 4, -Z - 1), (X + 0.4, 9, -Z + 2), bumper)
    m.box("root", (-X - 0.4, 4, Z - 2), (X + 0.4, 9, Z + 1), bumper)
    lights(m, X, Z, 10, 14, 7, (12, 20))

    for side in (1, -1):
        s = "r" if side > 0 else "l"
        wheel(m, "wheel_front_" + s, side * (X - 2.5), 7.8, -44, 8, 6, side)
        wheel(m, "wheel_back_" + s, side * (X - 2.5), 7.8, 38, 8, 6, side)

    m.write({"bus_teal": {"body": 0xe6e6e0, "band": 0x2c9c93}, "bus_red": {"body": 0xb23a30, "band": 0xe8e0d0}, "bus_yellow": {"body": 0xe2b13c, "band": 0x2b2d31}})


def bike():
    m = Model("bike")

    def body(face, u, v, w, h, p): return p["body"]

    def big(name, z):
        bone = m.bone(name, (0, 5, z))

        def paint(face, u, v, w, h, p):
            if face in ("right", "left"):
                d = math.hypot(u + 0.5 - w / 2, v + 0.5 - h / 2) / 5
                if d < 0.7: return 0x8d9298 if (u * v) % 3 == 0 or d < 0.25 else 0x2c2e32
            return TYRE

        for i, (a, b) in enumerate(((1.0, 0.42), (0.42, 1.0), (0.92, 0.7), (0.7, 0.92))):
            w = 1.3 - i * 0.06
            m.box(bone, (-w, 5 - 5 * b, z - 5 * a), (w, 5 + 5 * b, z + 5 * a), paint)

    big("wheel_front", -11)
    big("wheel_back", 10)
    # Frame, engine and seat of a small motorbike
    m.box("root", (-2.6, 5, -3), (2.6, 9.5, 5), lambda f, u, v, w, h, p: 0x6c7177 if (u + v) % 3 else 0x44484d)
    m.box("root", (-2.4, 9.5, -5), (2.4, 13, 1), body)
    m.box("root", (-2, 11, 1), (2, 13.2, 12), 0x1f2023)
    m.box("root", (-2.2, 9, 5), (2.2, 11.4, 15), body)
    m.box("root", (-1.8, 9.6, 14.5), (1.8, 11.2, 16), lambda f, u, v, w, h, p: 0x8c1f1c)
    m.box("root", (2.4, 4.5, 2), (4, 6.3, 14), CHROME)
    m.box("root", (-1.7, 10.4, -13), (1.7, 11.4, -6), body)
    for x in (-1.9, 0.9):
        m.box("root", (x, 4.6, -11.6), (x + 1, 16, -10.4), CHROME)
    m.box("root", (-2.6, 11.6, -13), (2.6, 16.6, -9), body)
    m.box("root", (-7, 16, -9.6), (7, 17.2, -8.4), 0x2a2c30)
    m.box("root", (-7.2, 15.8, -9.8), (-4.8, 17.4, -8.2), 0x17181b)
    m.box("root", (4.8, 15.8, -9.8), (7.2, 17.4, -8.2), 0x17181b)
    lamp = m.bone("lights", (0, 0, 0))
    m.box(lamp, (-1.6, 12.6, -13.6), (1.6, 15.4, -12.6), lambda f, u, v, w, h, p: glow(0xfff4d2))
    brake = m.bone("brake", (0, 0, 0))
    m.box(brake, (-1.9, 9.5, 14.6), (1.9, 11.3, 16.2), lambda f, u, v, w, h, p: glow(0xff4b38))
    m.bone("seat", (0, 12.4, 4))
    m.write({"bike_" + k: {"body": PAINTS[k]} for k in ("red", "black", "blue", "white", "teal")})


# Weapons

STEEL = 0xc4cad2
IRON = 0x8e959e
WOOD = 0x7a5534
LEATHER = 0x4f3524
GOLD = 0xc9a24a


def wood(face, u, v, w, h, p):
    return mix(rgb(WOOD), (40, 24, 14), 0.25 if (u * 3 + v) % 5 == 0 else 0)


def blade(face, u, v, w, h, p):
    # Bright edges with a groove along the middle
    if face in ("top", "bottom"): return STEEL
    return mix(rgb(STEEL), (255, 255, 255), 0.35) if v in (0, h - 1) else IRON


def leather(face, u, v, w, h, p):
    return mix(rgb(LEATHER), (20, 12, 8), 0.4 if (u + v) % 3 == 0 else 0)


def weapons():
    m = Model("sword")
    m.box("root", (-0.8, -0.8, -2.6), (0.8, 0.8, 3), leather)
    m.box("root", (-1.2, -1.2, 3), (1.2, 1.2, 5), GOLD)
    m.box("root", (-0.9, -3.6, -4), (0.9, 3.6, -2.6), GOLD)
    m.box("root", (-0.45, -1.5, -22), (0.45, 1.5, -4), blade)
    m.box("root", (-0.45, -0.9, -24), (0.45, 0.9, -22), blade)
    m.write({"sword": {}})

    m = Model("axe")
    m.box("root", (-0.8, -0.8, -20), (0.8, 0.8, 9), wood)
    m.box("root", (-1.2, -1.4, -19), (1.2, 1.4, -14), IRON)
    m.box("root", (-0.7, 1.4, -19.6), (0.7, 5, -13.4), IRON)
    m.box("root", (-0.4, 5, -21), (0.4, 7.4, -12), lambda f, u, v, w, h, p: mix(rgb(STEEL), (255, 255, 255), 0.3))
    m.box("root", (-0.6, -4.4, -17.6), (0.6, -1.4, -15.4), IRON)
    m.write({"axe": {}})

    m = Model("hammer")
    m.box("root", (-0.9, -0.9, -18), (0.9, 0.9, 10), wood)
    m.box("root", (-2.6, -5.5, -22), (2.6, 5.5, -16), lambda f, u, v, w, h, p: (GOLD if f in ("front", "right", "left", "back") and v in (2, h - 3) else IRON))
    m.write({"hammer": {}})

    m = Model("spear")
    m.box("root", (-0.7, -0.7, -26), (0.7, 0.7, 20), wood)
    m.box("root", (-1, -1, -27.5), (1, 1, -25), 0x8c2f2a)
    m.box("root", (-0.4, -1.6, -33), (0.4, 1.6, -27.5), blade)
    m.box("root", (-0.4, -0.8, -35.5), (0.4, 0.8, -33), blade)
    m.write({"spear": {}})

    m = Model("shield")

    def front(face, u, v, w, h, p):
        if face == "left":
            if u in (0, w - 1) or v in (0, h - 1): return IRON
            if abs(u + 0.5 - w / 2) < 1 or abs(v + 0.5 - h * 0.42) < 1: return p["cross"]
            return p["body"]
        if face == "right": return wood(face, u, v, w, h, p)
        return IRON

    # On the outside of the left forearm
    m.box("root", (-1.4, -8, -6), (0, 6, 6), front)
    m.box("root", (-1.3, -11, -4), (-0.1, -8, 4), front)
    m.box("root", (-2.6, -2.6, -1.6), (-1.3, 0.6, 1.6), IRON)
    m.write({"shield_" + k: {"body": v, "cross": c} for k, v, c in (("red", 0x9c2f2a, 0xe2d6b8), ("blue", 0x2f4f8f, 0xdfe3ea), ("green", 0x3b6b46, 0xe0d9a8), ("yellow", 0xc79a35, 0x3a2a20), ("purple", 0x5d3f86, 0xd9cfe6), ("black", 0x33353b, 0xb0372f), ("white", 0xd8d6cf, 0x9c2f2a), ("teal", 0x1f8d80, 0xe6efe9))})

    m = Model("bow")
    for s in (1, -1):
        for a, b, z in ((0, 3, -1), (3, 6, -0.6), (6, 9, 0.4), (9, 11.4, 2)):
            y = sorted((s * a, s * b))
            m.box("root", (-0.7, y[0], z - 0.8), (0.7, y[1], z + 0.8), leather if a == 0 else wood)
        upper = m.bone("string_" + ("up" if s > 0 else "down"), (0, s * 11, 2.4))
        y = sorted((0, s * 11))
        m.box(upper, (-0.15, y[0], 2.25), (0.15, y[1], 2.55), 0xe8e4da)
    arrow = m.bone("arrow", (0, 0, 2.4))
    m.box(arrow, (-0.25, -0.25, -15), (0.25, 0.25, 2.4), wood)
    m.box(arrow, (-0.5, -0.5, -16.6), (0.5, 0.5, -15), IRON)
    m.write({"bow": {}})

    m = Model("arrow")
    m.box("root", (-0.3, -0.3, -6), (0.3, 0.3, 6), wood)
    m.box("root", (-0.7, -0.7, -7.6), (0.7, 0.7, -6), IRON)
    m.box("root", (-1.1, -0.15, 3), (1.1, 0.15, 6), 0xe9e6df)
    m.box("root", (-0.15, -1.1, 3), (0.15, 1.1, 6), 0xe9e6df)
    m.write({"arrow": {}})

    def gun(face, u, v, w, h, p): return 0x2c2f34 if (u + v) % 7 else 0x3b3f45

    m = Model("pistol")
    m.box("root", (-0.8, 0.6, -7), (0.8, 3, 1.6), gun)
    m.box("root", (-0.9, 2, -6.6), (0.9, 3.2, 1.8), 0x50555c)
    m.box("root", (-0.7, -3, -0.8), (0.7, 1, 1.4), 0x1f2124)
    m.box("root", (-0.3, -0.6, -2.6), (0.3, 0.7, -0.8), gun)
    m.write({"pistol": {}})

    m = Model("rifle")
    m.box("root", (-1, 0.6, -10), (1, 3.4, 3), gun)
    m.box("root", (-0.9, 1, -17), (0.9, 3, -10), lambda f, u, v, w, h, p: wood(f, u, v, w, h, p))
    m.box("root", (-0.45, 1.7, -23), (0.45, 2.6, -17), 0x4c5158)
    m.box("root", (-0.6, 1.5, -24.6), (0.6, 2.8, -23), 0x1f2124)
    m.box("root", (-0.8, 0, 3), (0.8, 3, 10), wood)
    m.box("root", (-0.8, -1.6, 7), (0.8, 0.4, 10), wood)
    m.box("root", (-0.7, -3, -0.6), (0.7, 1, 1.4), 0x1f2124)
    m.box("root", (-0.7, -4.6, -6), (0.7, 0.8, -3.4), 0x35393f)
    m.box("root", (-0.4, 3.4, -7), (0.4, 4.6, -1), 0x3f444a)
    m.write({"rifle": {}})


# Things to hide behind

def covers():
    def planks(face, u, v, w, h, p):
        if u in (0, w - 1) or v in (0, h - 1): return 0x5d4026
        if face in ("front", "back", "right", "left") and abs(u - v) < 1.5: return 0x6b4a2c
        return mix(rgb(0x9a7244), (50, 30, 16), 0.3 if v % 4 == 0 else (u * 7 + v * 3) % 5 * 0.03)

    m = Model("crate")
    m.box("root", (-8, 0, -8), (8, 15.5, 8), planks)
    m.write({"crate": {}})

    m = Model("crates")
    m.box("root", (-8.5, 0, -8), (8.5, 15.5, 8), planks)
    m.bone("upper", (0, 15.5, 0))
    m.box("upper", (-7.6, 15.5, -7.2), (7.2, 30.5, 7.6), planks)
    m.write({"crates": {}})

    m = Model("barrel")

    def staves(face, u, v, w, h, p):
        if face in ("top", "bottom"): return 0x6a4a2b if (u + 1) % 4 else 0x54391f
        if v in (2, 3, h - 4, h - 3): return IRON
        return 0x7f5a34 if u % 3 else 0x65452a

    m.box("root", (-7.4, 0, -5), (7.4, 16, 5), staves)
    m.box("root", (-5, 0, -7.4), (5, 16, 7.4), staves)
    m.box("root", (-6.6, 0.1, -6.6), (6.6, 15.9, 6.6), staves)
    m.write({"barrel": {}})

    m = Model("sandbags")

    def sack(face, u, v, w, h, p):
        if v in (0, h - 1) or u in (0, w - 1): return 0x8f7d58
        return 0xb8a479 if (u * 5 + v * 3) % 7 else 0xa59167

    for row, (count, shift) in enumerate(((3, 0), (2, 5), (3, 0))):
        for i in range(count):
            x = -15 + i * 10 + shift
            m.box("root", (x + 0.3, row * 5, -4 - (row == 0)), (x + 9.7, row * 5 + 4.9, 4 + (row == 0)), sack)
    m.write({"sandbags": {}})


# What people carry. Everything stands upright, and is held at 0, 0, 0

FABRICS = {"black": 0x2b2d33, "red": 0xb23a34, "blue": 0x35589a, "teal": 0x1f8f82, "yellow": 0xd9a53a, "white": 0xe3e0d8}


def items():
    m = Model("umbrella")
    m.box("root", (-0.8, -2.6, -0.8), (0.8, 1.4, 0.8), leather)
    m.box("root", (-0.3, 1.4, -0.3), (0.3, 20, 0.3), CHROME)
    top = m.bone("canopy", (0, 18, 0))

    def cloth(face, u, v, w, h, p):
        c = rgb(p["cloth"])
        if face in ("front", "back", "right", "left"): return mix(c, (0, 0, 0), 0.18 if v == h - 1 and h > 1 else 0)
        # Ribs from the middle to the corners
        x, y = abs(u + 0.5 - w / 2), abs(v + 0.5 - h / 2)
        return mix(c, (0, 0, 0), 0.22 if abs(x - y) < 0.8 or x < 0.6 or y < 0.6 else 0)

    for low, high, size in ((14.4, 16.2, 15), (16.2, 17.6, 13), (17.6, 18.8, 10), (18.8, 19.8, 6)):
        # Eight corners instead of four
        m.box(top, (-size, low, -size * 0.55), (size, high, size * 0.55), cloth)
        m.box(top, (-size * 0.55, low + 0.02, -size), (size * 0.55, high - 0.02, size), cloth)
        m.box(top, (-size * 0.8, low + 0.04, -size * 0.8), (size * 0.8, high - 0.04, size * 0.8), cloth)
    m.write({"umbrella_" + k: {"cloth": v} for k, v in FABRICS.items()})

    m = Model("phone")

    def phone(face, u, v, w, h, p):
        if face == "back" and 0 < v < h - 1: return glow(0xbfe3ff if (v * 3) % 4 else 0xf4fbff)
        return p["case"]

    m.box("root", (-1.3, -0.8, -0.3), (1.3, 4.2, 0.3), phone)
    m.write({"phone_black": {"case": 0x23252a}, "phone_white": {"case": 0xe2e4e6}, "phone_red": {"case": 0xb8423a}})

    m = Model("coffee")
    m.box("root", (-1.2, -1.8, -1.2), (1.2, 2.4, 1.2), lambda f, u, v, w, h, p: 0x7a5236 if 1 <= v <= 2 else 0xefebe2)
    m.box("root", (-1.35, 2.4, -1.35), (1.35, 3.1, 1.35), 0x33302e)
    m.write({"coffee": {}})

    def handle(m, wide, high, color):
        m.box("root", (-0.35, -high, -wide), (0.35, 0.4, -wide + 0.8), color)
        m.box("root", (-0.35, -high, wide - 0.8), (0.35, 0.4, wide), color)
        m.box("root", (-0.4, -0.4, -wide), (0.4, 0.5, wide), color)

    m = Model("handbag")
    handle(m, 2.6, 3, lambda f, u, v, w, h, p: mix(rgb(p["cloth"]), (0, 0, 0), 0.35))
    m.box("root", (-1.6, -8.6, -4), (1.6, -2.8, 4), lambda f, u, v, w, h, p: CHROME if f in ("right", "left") and u in (3, 4) and v == 2 else mix(rgb(p["cloth"]), (0, 0, 0), 0.25 if v == 1 or v == h - 1 else 0))
    m.write({"handbag_" + k: {"cloth": v} for k, v in (("brown", 0x7a4c30), ("red", 0xa5352f), ("black", 0x2b2c31), ("teal", 0x24877c))})

    m = Model("shopping")
    handle(m, 2, 2.6, 0xd8d2c4)

    def paper(face, u, v, w, h, p):
        if face in ("right", "left") and abs(u + 0.5 - w / 2) < 2.1 and 3 <= v <= 6: return p["sign"]
        return mix(rgb(p["cloth"]), (0, 0, 0), 0.16 if v == 0 else 0)

    m.box("root", (-2, -11.4, -4), (2, -2.6, 4), paper)
    m.write({"shopping_white": {"cloth": 0xece8de, "sign": 0xb8423a}, "shopping_brown": {"cloth": 0xb48a5c, "sign": 0x5a3a22}, "shopping_teal": {"cloth": 0x2c9c93, "sign": 0xf2efe6}, "shopping_yellow": {"cloth": 0xe0b03a, "sign": 0x2b2d33}})

    m = Model("briefcase")
    m.box("root", (-0.5, -1, -1.8), (0.5, 0.5, 1.8), 0x1d1b1a)
    m.box("root", (-1.3, -8.4, -5.4), (1.3, -1, 5.4), lambda f, u, v, w, h, p: GOLD if f in ("right", "left") and v == 1 and u in (2, 3, w - 4, w - 3) else mix(rgb(p["cloth"]), (0, 0, 0), 0.35 if v == 3 else 0))
    m.write({"briefcase_brown": {"cloth": 0x5e3b25}, "briefcase_black": {"cloth": 0x26272b}})

    m = Model("torch")
    m.box("root", (-0.7, -4, -0.7), (0.7, 6, 0.7), wood)
    m.box("root", (-1, 4.6, -1), (1, 7, 1), 0x3a2a1e)
    fire = m.bone("fire", (0, 7, 0))
    m.box(fire, (-1.3, 6.6, -1.3), (1.3, 9.4, 1.3), lambda f, u, v, w, h, p: glow(0xff9a2e if v else 0xffc34a))
    m.box(fire, (-0.8, 9.4, -0.8), (0.8, 11.4, 0.8), lambda f, u, v, w, h, p: glow(0xffd75e))
    m.write({"torch": {}})

    m = Model("basket")

    def wicker(face, u, v, w, h, p):
        return mix(rgb(0xb08650), (60, 38, 18), 0.4 if (u + v) % 2 else 0.08)

    m.box("root", (-0.5, -5.6, -3.6), (0.5, 0.2, -2.8), wicker)
    m.box("root", (-0.5, -5.6, 2.8), (0.5, 0.2, 3.6), wicker)
    m.box("root", (-0.5, -0.4, -3.6), (0.5, 0.6, 3.6), wicker)
    m.box("root", (-3, -9.6, -4), (3, -5.4, 4), wicker, skip=("top",))
    for x, z, c in ((-1.6, -2, 0xc0392b), (1.3, -1.6, 0xd98c2e), (-1, 1.8, 0x7aa33a), (1.5, 1.6, 0xc0392b)):
        m.box("root", (x - 1.3, -6.8, z - 1.4), (x + 1.3, -4.4, z + 1.4), c)
    m.write({"basket": {}})


# What stands and lies at roads

def signs():
    m = Model("stripe")
    # As long as a block, for the renderer to stretch
    m.box("root", (-4, 0, -8), (4, 0.3, 8), lambda f, u, v, w, h, p: mix(rgb(0xe8e6df), (120, 118, 112), 0.35 if (u * 7 + v * 5) % 11 == 0 else 0), skip=("bottom",))
    m.write({"stripe": {}})

    m = Model("traffic_light")
    metal = lambda f, u, v, w, h, p: 0x3a3f45 if (u + v) % 6 else 0x2f3338
    m.box("root", (-2, 0, -2), (2, 3, 2), 0x2a2d31)
    m.box("root", (-1, 3, -1), (1, 50, 1), metal)
    m.box("root", (-3.4, 40, -3.4), (3.4, 58, 1.6), 0x1d1f23)
    m.box("root", (-4.2, 39, 1.6), (4.2, 59, 2.2), 0x15171a)

    for name, y, dark, bright in (("red", 55, 0x4a1512, 0xff3b30), ("yellow", 49, 0x4a3a12, 0xffc23a), ("green", 43, 0x12401f, 0x3dff7a)):
        m.box("root", (-2, y - 2, -3.7), (2, y + 2, -3.3), dark)
        m.box("root", (-2.5, y + 2, -5.2), (2.5, y + 2.6, -3.3), 0x15171a)
        m.box(m.bone(name, (0, 0, 0)), (-2.05, y - 2.05, -3.9), (2.05, y + 2.05, -3.5), lambda f, u, v, w, h, p, c=bright: glow(c))

    # For people, on both sides
    m.box("root", (-2.6, 27, -1.8), (2.6, 36, 1.8), 0x1d1f23)

    for name, y, dark, bright in (("stop", 33.6, 0x4a1512, 0xff3b30), ("walk", 29.4, 0x12401f, 0x3dff7a)):
        lamp = m.bone(name, (0, 0, 0))
        for x in (-2.9, 2.5):
            m.box("root", (x + 0.05, y - 1.5, -1.3), (x + 0.35, y + 1.5, 1.3), dark)
            m.box(lamp, (x, y - 1.55, -1.35), (x + 0.4, y + 1.55, 1.35), lambda f, u, v, w, h, p, c=bright: glow(c))
    m.write({"traffic_light": {}})

    m = Model("bus_stop")
    m.box("root", (-2.4, 0, -2.4), (2.4, 1.6, 2.4), 0x55595f)
    m.box("root", (-0.8, 1.6, -0.8), (0.8, 42, 0.8), 0x8d9399)

    def board(face, u, v, w, h, p):
        if face in ("top", "bottom", "front", "back"): return 0xdfe3e4
        if u in (0, w - 1) or v in (0, h - 1): return 0xf2f4f4
        # A bus, more or less
        if 3 <= v <= 8 and 2 <= u <= w - 3:
            if v in (4, 5) and u % 2: return 0x1c6f68
            return 0xf2f4f4
        if v == 9 and u in (3, w - 4): return 0xf2f4f4
        return 0x1f8f82

    m.box("root", (-0.6, 30, -7), (0.6, 42, 7), board)
    m.box("root", (-0.5, 22, -4), (0.5, 28.6, 4), lambda f, u, v, w, h, p: 0x6b7076 if f in ("right", "left") and v % 2 and 0 < u < w - 1 else 0xeceae4)
    m.write({"bus_stop": {}})


if __name__ == "__main__":
    items()
    signs()
    car("car")
    car("taxi", True)
    car("police", False, True)
    van()
    truck()
    bus()
    bike()
    weapons()
    covers()

    total = 0

    for folder, _, files in os.walk(ROOT):
        if "models" in folder or "props" in folder: total += sum(os.path.getsize(os.path.join(folder, f)) for f in files)

    print(total // 1024, "KB")
