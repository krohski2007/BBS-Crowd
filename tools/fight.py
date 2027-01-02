#!/usr/bin/env python3
"""
The animations of a fight, which person.py puts together with the others.

Here the hands are told where to go instead of what the arms do: "rh" and "lh" are places in front
of the chest, in pixels, with X to its right, Y up and Z to its back. "w" is where the weapon
points, as pitch (90 is up), yaw (to its right) and roll. With "grip" the left hand goes to the
weapon, that far ahead of the right one. The elbows and the wrist follow from that.

Times are ticks, and have to go with those of Weapon.java and FightSimulation.java: a blow that
lands at tick 7 there has to land at tick 7 here.
"""

import math

UPPER = 4.0
LOWER = 6.0
SHOULDER = {"r": (6, 22, 0), "l": (-6, 22, 0)}


def matmul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def apply(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def transpose(m):
    return [[m[j][i] for j in range(3)] for i in range(3)]


def turn(x, y, z):
    """Like BBS does it: about X first, then Y, then Z."""
    x, y, z = map(math.radians, (x, y, z))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)

    return matmul([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]], matmul([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]], [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))


def anim(x, y, z):
    """The rotation behind three numbers of an animation."""
    return turn(-x, -y, z)


def angles(m, last=None):
    """The other way around, as close to the last ones as possible."""
    b = math.asin(max(-1, min(1, -m[2][0])))
    a = math.atan2(m[2][1], m[2][2])
    c = math.atan2(m[1][0], m[0][0])
    out = [-math.degrees(a), -math.degrees(b), math.degrees(c)]

    if last is None: return out

    best = None

    for option in (out, [out[0] + 180, 180 - out[1], out[2] + 180]):
        near = [l + ((v - l + 180) % 360 - 180) for v, l in zip(option, last)]
        off = sum(abs(v - l) for v, l in zip(near, last))

        if best is None or off < best[0]: best = (off, near)

    return best[1]


def sub(a, b): return [x - y for x, y in zip(a, b)]
def add(a, b): return [x + y for x, y in zip(a, b)]


def reach(side, target, body):
    """The arm that puts the hand there: its two angles, the elbow, and where the hand ends up."""
    start = SHOULDER[side]
    pivot = (0, 24, 0)
    shoulder = add(pivot, apply(body, sub(start, pivot)))
    way = apply(transpose(body), sub(target, shoulder))
    far = max(2.6, min(UPPER + LOWER - 0.02, math.sqrt(sum(v * v for v in way))))
    length = max(1e-6, math.sqrt(sum(v * v for v in way)))
    way = [v / length for v in way]
    bend = math.acos(max(-1, min(1, (far * far - UPPER ** 2 - LOWER ** 2) / (2 * UPPER * LOWER))))
    hand = math.atan2(LOWER * math.sin(bend), UPPER + LOWER * math.cos(bend))
    raised = math.acos(max(-1, min(1, -way[1])))
    side_turn = math.atan2(-way[0], -way[2]) if math.hypot(way[0], way[2]) > 0.05 else 0

    return -math.degrees(raised - hand), -math.degrees(side_turn), -math.degrees(bend)


def solve(o, last):
    """Turn a pose of this file into the bones that person.py writes."""
    low = anim(o["lean"], o["hips"], o["sway"])
    body = anim(0, o["twist"] - o["hips"], -o["sway"] * 0.6)
    out = {
        "low_body": (o["lean"], o["hips"], o["sway"]),
        "body": (0, o["twist"] - o["hips"], -o["sway"] * 0.6),
        "head": (o["nod"] - o["lean"], o["turn"] - o["hips"], o["tilt"] - o["sway"]),
        "right_leg": (-o["r_hip"], 0, o["r_leg_out"]), "left_leg": (-o["l_hip"], 0, -o["l_leg_out"]),
        "right_knee": (o["r_knee"], 0, 0), "left_knee": (o["l_knee"], 0, 0),
    }

    x, y, bend = reach("r", o["rh"], body)
    out["right_arm"] = (x, y, o["r_roll"])
    out["right_elbow"] = (bend, 0, 0)

    # What the right hand holds points where it's told to, however the arm is turned
    arm = matmul(matmul(matmul(low, body), anim(*out["right_arm"])), anim(*out["right_elbow"]))
    pitch, yaw, roll = o["w"]
    weapon = turn(pitch, -yaw, 0)
    weapon = matmul(weapon, turn(0, 0, roll))

    if o["held"] > 0:
        wrist = angles(matmul(transpose(arm), weapon), last.get("right_arm_item"))
        out["right_arm_item"] = tuple(wrist)

    left = list(o["lh"])

    if o["grip"] is not None and o["two"] > 0:
        # Along the weapon, seen from the hips
        ahead = apply(matmul(transpose(low), weapon), [0, 0, -o["grip"]])
        hand = add(o["rh"], ahead)
        left = [a + (b - a) * o["two"] for a, b in zip(left, hand)]

    x, y, bend = reach("l", left, body)
    out["left_arm"] = (x, y, -o["l_roll"])
    out["left_elbow"] = (bend, 0, 0)

    if o["bow"] > 0:
        # The bow is in the other hand
        arm = matmul(matmul(matmul(low, body), anim(*out["left_arm"])), anim(*out["left_elbow"]))
        pitch, yaw, roll = o["b"]
        out["left_arm_item"] = tuple(angles(matmul(transpose(arm), matmul(turn(pitch, -yaw, 0), turn(0, 0, roll))), last.get("left_arm_item")))

    out["anchor_low"] = (o["fall"], o["spin"], o["roll"])

    return out


BONES = {
    "low_body": ("anchor_low", (0, 12, 0)), "body": ("low_body", (0, 24, 0)), "head": ("low_body", (0, 24, 0)),
    "right_arm": ("body", (6, 22, 0)), "right_elbow": ("right_arm", (6, 18, 0.1)), "left_arm": ("body", (-6, 22, 0)), "left_elbow": ("left_arm", (-6, 18, 0.1)),
    "right_leg": ("anchor_low", (2, 12, 0)), "right_knee": ("right_leg", (2, 6, -0.1)), "left_leg": ("anchor_low", (-2, 12, 0)), "left_knee": ("left_leg", (-2, 6, -0.1)),
    "anchor_low": (None, (0, 16, 0)),
}
BOXES = {
    "head": ((-4, 24, -4), (4, 32, 4)), "body": ((-4, 12, -2), (4, 24, 2)), "right_arm": ((4, 18, -2), (8, 24, 2)), "right_elbow": ((4, 12, -2), (8, 18, 2)),
    "left_arm": ((-8, 18, -2), (-4, 24, 2)), "left_elbow": ((-8, 12, -2), (-4, 18, 2)), "right_leg": ((0, 6, -2), (4, 12, 2)), "right_knee": ((0, 0, -2), (4, 6, 2)),
    "left_leg": ((-4, 6, -2), (0, 12, 2)), "left_knee": ((-4, 0, -2), (0, 6, 2)),
}


def lowest(rotations, only=None):
    """How far the lowest point of the body is above the ground."""
    done = {}

    def place(name):
        if name in done: return done[name]

        parent, origin = BONES[name]
        m, t = place(parent) if parent else ([[1, 0, 0], [0, 1, 0], [0, 0, 1]], [0, 0, 0])
        r = anim(*rotations.get(name, (0, 0, 0)))
        at = add(apply(m, sub(origin, apply(r, origin))), t)
        done[name] = (matmul(m, r), at)

        return done[name]

    low = 1000

    for name, (a, b) in BOXES.items():
        if only and name not in only: continue

        m, t = place(name)

        for x in (a[0], b[0]):
            for y in (a[1], b[1]):
                for z in (a[2], b[2]):
                    low = min(low, m[1][0] * x + m[1][1] * y + m[1][2] * z + t[1])

    return low


REST = {
    "lean": 0, "sway": 0, "hips": 0, "twist": 0, "nod": 0, "turn": 0, "tilt": 0, "lift": 0,
    "r_hip": 0, "r_knee": 0, "r_leg_out": 2, "l_hip": 0, "l_knee": 0, "l_leg_out": 2,
    "rh": (7, 13, -2), "lh": (-7, 13, -2), "r_roll": 5, "l_roll": 5, "w": (0, 0, 0), "held": 1, "grip": None, "two": 1, "bow": 0, "b": (0, 0, 0),
    # The whole body: "fall" to the front, "spin" to its right, "roll" to its left, "slide" to the back
    "fall": 0, "spin": 0, "roll": 0, "slide": 0, "side": 0,
}


def ease(x, sharp):
    if sharp == "in": return x * x
    if sharp == "out": return 1 - (1 - x) * (1 - x)
    if sharp == "line": return x

    return x * x * (3 - 2 * x)


def blend(a, b, f):
    if a is None or b is None: return b if f > 0.5 else a
    if isinstance(a, tuple): return tuple(x + (y - x) * f for x, y in zip(a, b))

    return a + (b - a) * f


def play(length, base, keys, loop=False, idle=None):
    """
    keys: {tick: {name: value, "ease": how to get there}}. What a key leaves out stays the way it was.
    """
    first = {**REST, **base}
    poses = []
    last = dict(first)

    for tick in sorted(keys):
        change = dict(keys[tick])
        how = change.pop("ease", None)
        last = {**last, **change}
        poses.append((tick, last, how))

    if loop: poses.append((poses[0][0] + length, poses[0][1], None))

    def pose(tick):
        out = dict(poses[-1][1]) if tick >= poses[-1][0] else dict(poses[0][1])

        for (t1, a, _), (t2, b, how) in zip(poses, poses[1:]):
            if t1 <= tick <= t2:
                f = ease((tick - t1) / max(1e-6, t2 - t1), how)
                out = {k: blend(a[k], b[k], f) for k in a}

                break

        if idle: idle(out, tick / length)

        return out

    return length, pose, loop


def breathe(rate=1, much=1.0):
    def idle(o, f):
        s = math.sin(f * math.tau * rate)
        c = math.sin(f * math.tau)

        o["lean"] += s * 0.9 * much
        o["rh"] = add(o["rh"], (0, s * 0.35 * much, c * 0.3 * much))
        o["lh"] = add(o["lh"], (0, s * 0.35 * much, -c * 0.3 * much))
        o["r_knee"] += (1 + s) * 2 * much
        o["l_knee"] += (1 + s) * 2 * much
        o["r_hip"] += (1 + s) * 1 * much
        o["l_hip"] += (1 + s) * 1 * much

    return idle


# Ways to stand

LEGS = {"l_hip": 20, "l_knee": 16, "r_hip": -16, "r_knee": 18, "l_leg_out": 3, "r_leg_out": 6}
FISTS = {**LEGS, "hips": 24, "twist": 24, "lean": 7, "rh": (3.2, 21.5, -5.5), "lh": (-3.5, 22.5, -8.2), "held": 0}
BLADE = {**LEGS, "hips": 14, "twist": 16, "lean": 6, "rh": (7, 17.5, -4.5), "w": (52, -8, 0), "lh": (-3.5, 19.5, -7), "l_roll": 10}
HEAVY = {**LEGS, "hips": 22, "twist": 24, "lean": 7, "rh": (5, 15.5, -5), "w": (48, -22, 0), "grip": 6}
POLE = {**LEGS, "hips": 32, "twist": 34, "lean": 8, "rh": (5.5, 14, -1), "w": (6, -6, 0), "grip": 8}
BOW = {**LEGS, "hips": 20, "twist": 20, "lean": 3, "rh": (6, 14, -3), "lh": (-6.5, 14.5, -4), "held": 0, "bow": 1, "b": (-25, 8, 20)}
PISTOL = {"l_hip": 8, "l_knee": 6, "r_hip": -6, "r_knee": 6, "l_leg_out": 4, "r_leg_out": 4, "lean": 3, "rh": (3, 15, -6), "w": (-48, -14, 0), "lh": (0.6, 14.5, -6)}
RIFLE = {"l_hip": 10, "l_knee": 8, "r_hip": -10, "r_knee": 9, "l_leg_out": 4, "r_leg_out": 5, "hips": 14, "twist": 18, "lean": 4, "rh": (5, 15.5, -3.5), "w": (-32, -34, 0), "grip": 7.5}
PISTOL_AIM = {"l_hip": 10, "l_knee": 8, "r_hip": -8, "r_knee": 8, "l_leg_out": 5, "r_leg_out": 5, "lean": 6, "rh": (1.6, 23, -8.6), "w": (0, 0, 0), "lh": (-0.2, 21.6, -8.2)}
RIFLE_AIM = {"l_hip": 16, "l_knee": 14, "r_hip": -14, "r_knee": 14, "l_leg_out": 5, "r_leg_out": 6, "hips": 26, "twist": 36, "lean": 7, "rh": (3.2, 20.6, -4.4), "w": (0, 0, 0), "grip": 8, "tilt": -6}

# Low behind something: one foot in front, nearly on the ground
DUCK = {"l_hip": 108, "l_knee": 128, "r_hip": 34, "r_knee": 142, "l_leg_out": 8, "r_leg_out": 12, "lean": 38, "nod": 6}

# Whatever they hold, in one hand
SOFT = {"held": 1, "two": 0, "bow": 1, "w": (40, -14, 0), "b": (-20, 8, 20)}

# On the ground. The weapon lies flat, too
ON_BACK = {"fall": -90, "slide": 9, "lean": 0, "hips": 0, "twist": 0, "rh": (12.5, 17, 1.4), "lh": (-13.5, 21, 1.2), "r_hip": 4, "r_knee": 6, "l_hip": 14, "l_knee": 30, "r_leg_out": 10, "l_leg_out": 12, "nod": 0, "turn": 24, "tilt": 8, "sway": 0, "held": 1, "two": 0, "bow": 1, "w": (52, 90, 0), "b": (0, 90, 0)}
ON_FRONT = {"fall": 88, "slide": 5, "lean": 0, "hips": 0, "twist": 0, "rh": (9, 28.5, -1.8), "lh": (-12.5, 17, -1.2), "r_hip": -2, "r_knee": 4, "l_hip": 4, "l_knee": 18, "r_leg_out": 8, "l_leg_out": 14, "nod": -6, "turn": 58, "tilt": 0, "sway": 0, "held": 1, "two": 0, "bow": 1, "w": (58, 90, 0), "b": (0, 90, 0)}
ON_SIDE = {"fall": 0, "spin": -5, "roll": 88, "slide": 0, "side": 6, "lean": 14, "hips": 0, "twist": 0, "rh": (-1, 20.5, -9.4), "lh": (-6, 17, -7), "r_hip": 34, "r_knee": 44, "l_hip": 12, "l_knee": 26, "r_leg_out": 0, "l_leg_out": 0, "nod": 8, "turn": 0, "tilt": 0, "sway": 0, "held": 1, "two": 0, "bow": 1, "w": (28, -62, 0), "b": (0, 0, 0)}


ANIMATIONS = {
    # Fists. Left foot in front, so the right one is the strong one
    "fists_ready": play(24, FISTS, {0: {}, 6: {"sway": 2, "lift": 0.6}, 12: {"rh": (3.6, 22, -5.2), "lh": (-3.2, 23, -8.6), "lift": 0}, 18: {"sway": -2, "lift": 0.6}}, True, breathe(2, 0.7)),
    "fists_attack": play(12, FISTS, {0: {}, 2: {"lh": (-4.5, 21.5, -4.5), "twist": 12, "ease": "out"}, 5: {"lh": (-1.6, 22.6, -14), "twist": 46, "hips": 32, "lean": 12, "l_hip": 28, "ease": "in"}, 6: {}, 9: {"lh": (-3.4, 22, -9), "twist": 28, "hips": 24, "lean": 7}, 12: dict(FISTS)}),
    "fists_attack_2": play(12, FISTS, {0: {}, 2: {"rh": (7.5, 20.5, -1), "twist": 42, "hips": 34, "lean": 4, "ease": "out"}, 5: {"rh": (-0.5, 22.5, -13.4), "lh": (-3.6, 22, -4), "twist": -34, "hips": -8, "lean": 15, "r_hip": -26, "l_hip": 30, "l_knee": 26, "ease": "in"}, 7: {"rh": (-4, 21.5, -10)}, 10: {"rh": (2, 21, -7), "twist": 14, "hips": 16, "lean": 8}, 12: dict(FISTS)}),
    "fists_attack_3": play(12, FISTS, {0: {}, 2.5: {"r_hip": 62, "r_knee": 92, "lean": -5, "twist": 10, "hips": 0, "l_hip": 4, "l_knee": 10, "ease": "out"}, 5: {"r_hip": 92, "r_knee": 6, "lean": -20, "hips": -16, "twist": 0, "rh": (6, 18, -1), "lh": (-4, 22, -6), "ease": "in"}, 6.5: {}, 9: {"r_hip": 40, "r_knee": 70, "lean": -2}, 12: dict(FISTS)}),
    "fists_attack_4": play(12, FISTS, {0: {}, 2.5: {"rh": (6.5, 13.5, -3), "twist": 40, "lean": 16, "l_knee": 34, "l_hip": 30, "r_knee": 34, "ease": "out"}, 5: {"rh": (1.5, 27, -9.4), "twist": -20, "hips": 0, "lean": -5, "l_knee": 8, "l_hip": 12, "r_knee": 10, "lift": 0.8, "ease": "in"}, 7: {"lift": 0}, 12: dict(FISTS)}),
    "fists_block": play(14, FISTS, {0: {}, 4: {"rh": (2, 25, -6.4), "lh": (-2, 25.4, -6.8), "lean": 10, "nod": 10, "twist": 6, "l_knee": 26, "ease": "out"}, 6: {"rh": (2.4, 24.4, -4.6), "lh": (-2.4, 24.8, -4.8), "lean": -6, "ease": "out"}, 10: {"lean": 6}, 14: dict(FISTS)}),

    # A sword, and a shield on the left arm
    "blade_ready": play(40, BLADE, {0: {}, 14: {"w": (58, -14, 0), "rh": (7.2, 18, -4)}, 28: {"w": (47, -4, 0), "sway": 1.5}}, True, breathe(2, 0.8)),
    "blade_attack": play(16, BLADE, {0: {}, 4: {"rh": (8.5, 27, 1.5), "w": (118, 24, -20), "twist": 44, "hips": 24, "lean": -3, "ease": "out"}, 7: {"rh": (0, 19.5, -10.5), "w": (-6, -30, -30), "twist": -26, "hips": -4, "lean": 16, "r_hip": -24, "l_hip": 32, "l_knee": 28, "lh": (-7.5, 18, -3), "ease": "in"}, 9: {"rh": (-4.5, 14.5, -7), "w": (-46, -62, -40), "twist": -38, "ease": "out"}, 12: {}, 16: dict(BLADE)}),
    "blade_attack_2": play(16, BLADE, {0: {}, 4: {"rh": (-4, 21.5, -7), "w": (22, -112, 80), "twist": -32, "hips": -6, "lean": 5, "ease": "out"}, 7: {"rh": (6.4, 21.5, -10), "w": (4, 4, 86), "twist": 24, "hips": 12, "lean": 11, "l_hip": 30, "l_knee": 26, "ease": "in"}, 9: {"rh": (10.6, 21, -4), "w": (2, 78, 88), "twist": 48, "hips": 28, "ease": "out"}, 12: {}, 16: dict(BLADE)}),
    "blade_attack_3": play(16, BLADE, {0: {}, 4: {"rh": (8, 18, 2.5), "w": (4, 0, 0), "twist": 50, "hips": 30, "lean": 2, "l_hip": 14, "ease": "out"}, 7: {"rh": (2, 21.5, -13), "w": (2, -2, 0), "twist": -30, "hips": -6, "lean": 18, "l_hip": 40, "l_knee": 36, "r_hip": -30, "lh": (-9, 18, 0), "ease": "in"}, 9: {}, 12: {"rh": (6, 19, -6), "twist": 10, "lean": 8}, 16: dict(BLADE)}),
    "blade_block": play(14, BLADE, {0: {}, 4: {"lh": (0.5, 23, -8.4), "twist": 34, "hips": 24, "lean": 10, "nod": 6, "l_knee": 30, "l_hip": 28, "rh": (8, 16, -1), "ease": "out"}, 6: {"lh": (0, 22.4, -6.2), "lean": -5, "ease": "out"}, 10: {"lean": 5}, 14: dict(BLADE)}),

    # An axe or a hammer in both hands
    "heavy_ready": play(44, HEAVY, {0: {}, 15: {"w": (54, -14, 0), "rh": (5.4, 16, -4.4)}, 30: {"w": (44, -28, 0), "sway": 1.5}}, True, breathe(2, 0.8)),
    "heavy_attack": play(22, HEAVY, {0: {}, 6: {"rh": (2.5, 27.5, 0), "w": (142, 8, 0), "grip": 5, "twist": 10, "hips": 6, "lean": -11, "l_hip": 8, "ease": "out"}, 7: {}, 10: {"rh": (0.5, 17, -10), "w": (-14, -4, 0), "twist": -6, "hips": 0, "lean": 28, "l_hip": 36, "l_knee": 34, "r_hip": -22, "ease": "in"}, 12: {"rh": (0.5, 13.5, -8.4), "w": (-40, -4, 0), "lean": 33, "ease": "out"}, 16: {}, 22: dict(HEAVY)}),
    "heavy_attack_2": play(22, HEAVY, {0: {}, 6: {"rh": (7.6, 20, 1), "w": (30, 118, -70), "twist": 60, "hips": 40, "lean": 2, "ease": "out"}, 7: {}, 10: {"rh": (0.5, 18.5, -9.6), "w": (0, -8, -84), "twist": -12, "hips": 0, "lean": 14, "l_hip": 30, "l_knee": 28, "r_hip": -22, "ease": "in"}, 12.5: {"rh": (-6, 18, -5.5), "w": (6, -96, -88), "twist": -52, "hips": -22, "ease": "out"}, 16: {}, 22: dict(HEAVY)}),
    "heavy_block": play(14, HEAVY, {0: {}, 4: {"rh": (5.5, 25, -7), "w": (4, -84, 0), "grip": 9, "twist": 4, "hips": 4, "lean": 8, "l_knee": 30, "l_hip": 28, "nod": 8, "ease": "out"}, 6: {"rh": (5.5, 23.5, -5), "lean": -5, "ease": "out"}, 10: {"lean": 5}, 14: dict(HEAVY)}),

    # A spear
    "pole_ready": play(40, POLE, {0: {}, 14: {"w": (10, -2, 0), "rh": (5.8, 14.4, 0)}, 28: {"w": (3, -10, 0)}}, True, breathe(2, 0.8)),
    "pole_attack": play(16, POLE, {0: {}, 4: {"rh": (6.8, 15.5, 5), "w": (3, -2, 0), "twist": 58, "hips": 40, "lean": 1, "l_hip": 12, "ease": "out"}, 7: {"rh": (3.5, 18.5, -7), "w": (0, -2, 0), "grip": 5, "twist": 8, "hips": 10, "lean": 19, "l_hip": 42, "l_knee": 38, "r_hip": -30, "ease": "in"}, 8.5: {}, 12: {"rh": (5, 15, -1), "grip": 8, "twist": 30, "hips": 26, "lean": 10, "l_hip": 26, "l_knee": 22}, 16: dict(POLE)}),
    "pole_attack_2": play(16, POLE, {0: {}, 4: {"rh": (6.5, 21, 3.5), "w": (22, -4, 0), "twist": 56, "hips": 38, "lean": -4, "ease": "out"}, 7: {"rh": (3.4, 21.5, -7), "w": (-20, -3, 0), "grip": 5, "twist": 6, "hips": 8, "lean": 18, "l_hip": 38, "l_knee": 34, "r_hip": -26, "ease": "in"}, 8.5: {}, 12: {"rh": (5, 16, -1), "w": (0, -4, 0), "grip": 8, "twist": 30, "hips": 26, "lean": 9}, 16: dict(POLE)}),
    "pole_block": play(14, POLE, {0: {}, 4: {"rh": (6, 18.5, -7), "w": (68, -70, 0), "grip": 8, "twist": 8, "hips": 8, "lean": 8, "l_knee": 30, "l_hip": 28, "ease": "out"}, 6: {"rh": (6, 18, -5), "lean": -5, "ease": "out"}, 10: {"lean": 6}, 14: dict(POLE)}),

    # A bow
    "bow_ready": play(44, BOW, {0: {}, 22: {"b": (-20, 4, 16), "twist": 24}}, True, breathe(2, 0.8)),
    "bow_shoot": play(26, BOW, {0: {}, 5: {"rh": (5.5, 24, 1), "lh": (-6, 17, -6), "b": (6, 0, 0), "twist": 40, "hips": 40, "ease": "out"}, 9: {"lh": (-5.5, 24, -10), "rh": (-4, 23.4, -8.6), "b": (8, 0, 0), "twist": 62, "hips": 48, "lean": 2, "tilt": -4}, 15: {"rh": (4, 24, 3), "twist": 72}, 18: {"rh": (4.4, 24, 3.4)}, 19: {"rh": (7.5, 24.5, 6), "ease": "out"}, 22: {}, 26: dict(BOW)}),

    # Guns
    "pistol_ready": play(44, PISTOL, {0: {}, 22: {"w": (-44, -10, 0), "sway": 1}}, True, breathe(2, 0.8)),
    "pistol_aim": play(40, PISTOL_AIM, {0: {}, 20: {"rh": (1.7, 23.2, -8.5)}}, True, breathe(1, 0.4)),
    "pistol_fire": play(6, PISTOL_AIM, {0: {"rh": (1.6, 24.2, -6.8), "lh": (-0.2, 22.8, -6.6), "w": (18, 0, 0), "lean": 3}, 2: {"rh": (1.6, 23.6, -7.8), "lh": (-0.2, 22.2, -7.5), "w": (8, 0, 0), "ease": "out"}, 6: dict(PISTOL_AIM)}),
    "pistol_crouch": play(44, {**DUCK, "rh": (3, 19.5, -6), "w": (58, 0, 0), "lh": (0.8, 18.6, -6)}, {0: {}, 14: {"turn": 24, "sway": 2}, 20: {}, 32: {"turn": -20, "sway": -1}, 38: {}}, True, breathe(2, 0.4)),
    "rifle_ready": play(44, RIFLE, {0: {}, 22: {"w": (-28, -30, 0), "sway": 1}}, True, breathe(2, 0.8)),
    "rifle_aim": play(40, RIFLE_AIM, {0: {}, 20: {"rh": (3.3, 20.8, -4.3)}}, True, breathe(1, 0.4)),
    "rifle_fire": play(3, RIFLE_AIM, {0: {"rh": (3.2, 20.8, -3.2), "w": (2.6, 0, 0), "lean": 5.4}, 1: {"rh": (3.2, 20.7, -3.7), "w": (1.6, 0.6, 0)}, 2: {"rh": (3.2, 20.6, -4.2), "w": (0.4, 0, 0), "lean": 7}}, True),
    "rifle_crouch": play(44, {**DUCK, "hips": 8, "twist": 12, "rh": (4.4, 17.5, -4.5), "w": (52, -30, 0), "grip": 7}, {0: {}, 14: {"turn": 24, "sway": 2}, 20: {}, 32: {"turn": -20, "sway": -1}, 38: {}}, True, breathe(2, 0.4)),
    "crouch": play(44, {**DUCK, **SOFT, "rh": (3.6, 17, -7), "lh": (-4, 17.5, -7)}, {0: {}, 14: {"turn": 24}, 20: {}, 32: {"turn": -20}, 38: {}}, True, breathe(2, 0.4)),

    # Whatever they hold
    "dodge": play(14, {**LEGS, **SOFT, "hips": 14, "twist": 16, "lean": 6, "rh": (6, 17, -5), "lh": (-5, 19, -6)}, {0: {}, 3: {"lean": -26, "nod": 14, "l_hip": 34, "l_knee": 14, "r_hip": 8, "r_knee": 44, "rh": (9, 18, -3), "lh": (-9, 20, -4), "lift": 1.6, "ease": "out"}, 7: {"lean": -22, "lift": 0}, 14: {"lean": 6, "nod": 0, **LEGS, "rh": (6, 17, -5), "lh": (-5, 19, -6)}}),
    "dodge_2": play(14, {**LEGS, **SOFT, "hips": 14, "twist": 16, "lean": 6, "rh": (6, 17, -5), "lh": (-5, 19, -6)}, {0: {}, 3: {"lean": 34, "sway": 16, "nod": -12, "l_hip": 62, "l_knee": 70, "r_hip": 28, "r_knee": 72, "rh": (7, 18, -6), "lh": (-6, 20, -6), "ease": "out"}, 8: {"sway": 20}, 14: {"lean": 6, "sway": 0, "nod": 0, **LEGS, "rh": (6, 17, -5), "lh": (-5, 19, -6)}}),
    "hurt": play(12, {**LEGS, **SOFT, "hips": 8, "twist": 10, "lean": 4, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {0: {}, 2: {"lean": -17, "sway": -8, "twist": -30, "nod": -16, "tilt": -10, "rh": (10, 20, -1), "lh": (-10, 18, 1), "l_hip": 26, "l_knee": 10, "r_hip": -6, "r_knee": 26, "ease": "out"}, 5: {"lean": 12, "sway": -3, "nod": 12, "twist": -6}, 12: {**LEGS, "lean": 5, "sway": 0, "nod": 0, "tilt": 0, "twist": 10, "rh": (6, 17, -5), "lh": (-5.5, 18.5, -5.5)}}),
    "fall": play(24, {**LEGS, **SOFT, "lean": 0, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {0: {}, 3: {"lean": -20, "nod": 12, "rh": (8, 24, -7), "lh": (-8, 25, -7), "fall": -12, "slide": 2, "r_hip": 8, "l_hip": 24, "ease": "out"}, 9: {"fall": -76, "slide": 8, "lean": -4, "r_hip": 34, "r_knee": 40, "l_hip": 46, "l_knee": 48, "rh": (11, 25, -5), "lh": (-11, 25, -5), "nod": 16, "ease": "in"}, 11.5: {**ON_BACK, "r_hip": 16, "l_hip": 26, "nod": 10, "ease": "in"}, 14: {"r_hip": 9, "l_hip": 20, "lift": 0.7}, 17: {**ON_BACK, "lift": 0}, 24: {}}),
    "fall_2": play(24, {**LEGS, **SOFT, "lean": 0, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {0: {}, 3: {"lean": 22, "nod": 18, "rh": (2, 16, -6), "lh": (-2, 16.5, -6), "l_hip": 30, "l_knee": 40, "r_hip": 0, "r_knee": 34, "ease": "out"}, 8: {"l_hip": 32, "l_knee": 104, "r_hip": 8, "r_knee": 92, "lean": 16, "fall": 6}, 11: {}, 17: {**ON_FRONT, "l_knee": 40, "r_knee": 30, "ease": "in"}, 20: {**ON_FRONT}, 24: {}}),
    "fall_3": play(24, {**LEGS, **SOFT, "lean": 0, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {0: {}, 3: {"lean": -8, "sway": 14, "twist": -40, "tilt": 12, "rh": (9, 23, -4), "lh": (-9, 17, 0), "ease": "out"}, 7: {"spin": 14, "roll": 30, "side": 1, "sway": 6, "r_hip": 20, "l_hip": 20, "l_knee": 50, "r_knee": 30}, 12.5: {**ON_SIDE, "ease": "in"}, 15: {"lift": 0.5}, 18: {**ON_SIDE, "lift": 0}, 24: {}}),
    "rise": play(24, {**ON_BACK}, {0: {}, 7: {"fall": -50, "lean": 34, "r_hip": 58, "r_knee": 88, "l_hip": 44, "l_knee": 50, "rh": (9, 13, 3), "lh": (-8, 16, -5), "turn": 0, "tilt": 0, "nod": 4, "slide": 6, "w": (60, 40, 0), "b": (0, 30, 0)}, 14: {"fall": -8, "lean": 40, "r_hip": 92, "r_knee": 118, "l_hip": 44, "l_knee": 112, "rh": (6, 14, -8), "lh": (-6, 15, -8), "slide": 1}, 24: {**LEGS, "fall": 0, "slide": 0, "lean": 6, "nod": 0, "rh": (6, 17, -5), "lh": (-5, 19, -6), "hips": 14, "twist": 16, "w": (40, -14, 0), "b": (-20, 8, 20)}}),
    "rise_2": play(24, {**ON_FRONT}, {0: {}, 7: {"fall": 58, "lean": -10, "rh": (6, 26, -8), "lh": (-6, 26, -8), "r_hip": 50, "r_knee": 80, "l_hip": 14, "l_knee": 40, "turn": 0, "nod": -10, "slide": 4, "w": (70, 40, 0), "b": (0, 30, 0)}, 14: {"fall": 12, "lean": 30, "r_hip": 88, "r_knee": 100, "l_hip": 10, "l_knee": 96, "rh": (5, 15, -8), "lh": (-6, 15, -7), "slide": 1, "nod": 0}, 24: {**LEGS, "fall": 0, "slide": 0, "lean": 6, "rh": (6, 17, -5), "lh": (-5, 19, -6), "hips": 14, "twist": 16, "w": (40, -14, 0), "b": (-20, 8, 20)}}),
    "rise_3": play(24, {**ON_SIDE}, {0: {}, 7: {"spin": 4, "roll": 46, "side": 3, "lean": 30, "r_hip": 60, "r_knee": 90, "l_hip": 40, "l_knee": 60, "lh": (-9, 13, 0), "rh": (4, 16, -7), "slide": 3, "w": (60, 0, 0), "b": (0, 0, 0)}, 14: {"spin": 6, "roll": 6, "side": 0, "lean": 38, "r_hip": 90, "r_knee": 112, "l_hip": 34, "l_knee": 108}, 24: {**LEGS, "fall": 0, "spin": 0, "roll": 0, "side": 0, "slide": 0, "lean": 6, "nod": 0, "rh": (6, 17, -5), "lh": (-5, 19, -6), "hips": 14, "twist": 16, "w": (40, -14, 0), "b": (-20, 8, 20)}}),
    "cheer": play(28, {"l_leg_out": 6, "r_leg_out": 6, "rh": (8, 30, -2.5), "w": (84, 0, 0), "held": 1, "lh": (-7, 15, -4), "lean": -5, "nod": -10, "bow": 1, "b": (-20, 8, 20)}, {0: {}, 7: {"rh": (8, 25.5, -6), "w": (66, 0, 0), "lean": 2, "r_knee": 16, "l_knee": 16, "r_hip": 8, "l_hip": 8, "ease": "in"}, 14: {"rh": (8, 30, -2.5), "w": (84, 0, 0), "lean": -5, "r_knee": 0, "l_knee": 0, "r_hip": 0, "l_hip": 0, "lift": 1.4, "ease": "out"}, 21: {"rh": (8, 25.5, -6), "w": (66, 0, 0), "lean": 2, "r_knee": 16, "l_knee": 16, "r_hip": 8, "l_hip": 8, "lift": 0, "ease": "in"}}, True),
    "cheer_2": play(28, {"l_leg_out": 6, "r_leg_out": 6, "rh": (9, 30, -2), "lh": (-9, 30, -2), "w": (88, 14, 0), "lean": -7, "nod": -12, "bow": 1, "b": (0, 0, 0)}, {0: {}, 7: {"rh": (8, 27, -5), "lh": (-8, 27, -5), "lean": 0}, 14: {"rh": (9, 30, -2), "lh": (-9, 30, -2), "lean": -7, "lift": 1.6, "ease": "out"}, 21: {"rh": (8, 27, -5), "lh": (-8, 27, -5), "lean": 0, "lift": 0, "ease": "in"}}, True),

    # Sitting on a motorbike
    "ride": play(40, {**SOFT, "held": 0, "bow": 0, "r_hip": 72, "l_hip": 72, "r_knee": 74, "l_knee": 74, "r_leg_out": 10, "l_leg_out": 10, "lean": 16, "rh": (6, 19, -9.5), "lh": (-6, 19, -9.5)}, {0: {}, 20: {"lean": 17}}, True, None),
}

# Moving with a weapon: the legs come from person.py
CARRY = {
    "fists_step": {**FISTS, "hips": 12, "twist": 14}, "blade_step": {**BLADE, "hips": 4, "twist": 6}, "heavy_step": {**HEAVY, "hips": 8, "twist": 12}, "pole_step": {**POLE, "hips": 12, "twist": 22},
    "bow_step": {**BOW, "hips": 6, "twist": 8}, "pistol_step": {**PISTOL_AIM, "rh": (1.8, 21, -8.4), "lh": (0, 19.8, -8), "w": (-6, 0, 0)}, "rifle_step": {**RIFLE_AIM, "hips": 8, "twist": 24, "w": (-8, -6, 0)},
    "fists_charge": {**FISTS, "hips": 0, "twist": 0, "lean": 15, "rh": (6, 17.5, -5.5), "lh": (-6, 17.5, -5.5)}, "blade_charge": {**BLADE, "hips": 0, "twist": 12, "lean": 14, "rh": (9, 25.5, -1), "w": (104, 16, 0), "lh": (-4.5, 20, -7.5)},
    "heavy_charge": {**HEAVY, "hips": 0, "twist": 12, "lean": 14, "rh": (4.5, 21, -4), "w": (112, 26, 0), "grip": 4}, "pole_charge": {**POLE, "hips": 4, "twist": 22, "lean": 14, "rh": (6, 17, 0), "w": (6, -4, 0)},
    "bow_charge": {**BOW, "hips": 0, "twist": 0, "lean": 13, "rh": (6.5, 17.5, -4.5), "lh": (-7, 16.5, -4), "b": (10, 0, 10)}, "pistol_charge": {**PISTOL, "hips": 0, "twist": 0, "lean": 17, "rh": (5.5, 19, -6), "w": (62, 0, 0), "lh": (-6, 17, -5)},
    "rifle_charge": {**RIFLE, "hips": 0, "twist": 8, "lean": 17, "rh": (5, 17, -4), "w": (30, -44, 0), "grip": 7},
}


def carry(name, gait):
    """The arms and the chest of a pose on the legs of somebody who walks or runs."""
    import brawl
    import tales

    length, legs = gait
    base = {**REST, **(CARRY.get(name) or brawl.CARRY.get(name) or tales.CARRY[name])}

    def pose(tick):
        o = legs(tick / 20)
        f = math.cos(tick / 20 / length * math.tau)
        g = math.cos(tick / 20 / length * math.tau * 2)
        out = {**base, "lift": o["lift"]}

        for key in ("r_hip", "r_knee", "l_hip", "l_knee"): out[key] = o[key]

        out["r_leg_out"] = out["l_leg_out"] = 2
        out["sway"] = o["sway"]
        out["hips"] = base["hips"] + o["hips"]
        out["twist"] = base["twist"] + o["twist"] * 0.7
        out["rh"] = tuple(add(base["rh"], (0, g * 0.5, -f * 0.8)))
        out["lh"] = tuple(add(base["lh"], (0, g * 0.5, f * 0.8)))
        out["w"] = (base["w"][0] + g * 3, base["w"][1], base["w"][2])

        return out

    return length * 20, pose, True


def build(walk, run):
    """All of them, as {name: (length in ticks, bones(tick), loop)}."""
    import brawl
    import tales

    animations = {**ANIMATIONS, **brawl.ANIMATIONS, **tales.ANIMATIONS}

    for name in {**CARRY, **brawl.CARRY, **tales.CARRY}: animations[name] = carry(name, run if name.endswith("charge") else walk)

    out = {}

    for name, (length, pose, loop) in animations.items():
        out[name] = (length, frames(name, length, pose), loop)

    return out


def frames(name, length, pose):
    count = max(3, round(length * (1 if length > 30 else 2)))
    result = []
    last = {}

    for i in range(count + 1):
        tick = length * i / count
        o = pose(tick)
        rotations = solve(o, last)
        last = rotations
        # Feet or whatever else is lowest stay on the ground, apart from jumps
        up = -lowest(rotations) + o["lift"]
        entry = {bone: {"rotate": values} for bone, values in rotations.items()}
        entry["anchor_low"]["translate"] = (o["side"], up, o["slide"])
        result.append((tick / 20, entry))

    return result
