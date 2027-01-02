#!/usr/bin/env python3
"""
Writes the animations of the people BBS Crowd dresses in random skins:

    python3 tools/person.py

The way angles work in BBS's animations (the same as in Blockbench): negative X swings an arm or a
leg forward and bends an elbow, positive X bends a knee and leans the body forward. To keep that out
of the poses below, they are written with words like "raise" and "bend", see limbs().

An animation called "talk_2" is another take on "talk": every NPC picks one of them.
"""

import json
import math
import os

import fight

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
FILE = os.path.join(ROOT, "src/main/resources/assets/bbscrowd/assets/animations/person.json")

TAU = math.pi * 2
LIMBS = ("r_raise", "r_out", "r_in", "r_bend", "r_fold", "l_raise", "l_out", "l_in", "l_bend", "l_fold")
REST = {
    # Arms: raise is forward, out is away from the body, in turns the elbow so that the forearm
    # goes across the chest, bend is the elbow, fold bends the elbow sideways towards the body
    "r_raise": 0, "r_out": 4, "r_in": 0, "r_bend": 9, "r_fold": 0,
    "l_raise": 0, "l_out": 4, "l_in": 0, "l_bend": 9, "l_fold": 0,
    # Legs: hip is forward, knee is back, out is away from the other leg
    "r_hip": 0, "r_knee": 0, "r_leg_out": 1, "l_hip": 0, "l_knee": 0, "l_leg_out": 1,
    # Lean is forward, twist is to its right, tilt is to its left
    "lean": 0, "sway": 0, "hips": 0, "twist": 0, "nod": 0, "turn": 0, "tilt": 0, "lift": 0,
}


def bump(p, middle, width):
    d = (p - middle + 0.5) % 1 - 0.5

    return math.exp(-(d / width) ** 2)


def smooth(keys, t, length):
    """Go through [time, value] pairs around the loop, slowing down at every one of them."""
    keys = sorted(keys)

    for i, (time, value) in enumerate(keys):
        next_time, next_value = keys[i + 1] if i + 1 < len(keys) else (keys[0][0] + length, keys[0][1])
        at = t if t >= keys[0][0] else t + length

        if time <= at <= next_time:
            x = (at - time) / max(1e-6, next_time - time)

            return value + (next_value - value) * x * x * x * (x * (x * 6 - 15) + 10)

    return keys[0][1]


def gesture(length, keys, base=None, alive=1.0):
    """
    Poses at certain times: {time: {name: value}}. What a pose leaves out stays where the pose
    before had it, and breathing goes on top.
    """
    base = {**REST, **(base or {})}
    times = sorted(keys)
    poses, last = [], dict(base)

    for time in times:
        last = {**last, **{k: base[k] if v is None else v for k, v in keys[time].items()}}
        poses.append((time, last))

    def pose(t):
        out = {k: smooth([(time, p[k]) for time, p in poses], t, length) if poses else base[k] for k in base}
        breath = math.sin(t / length * TAU * max(1, round(length / 3.4)))
        shift = math.sin(t / length * TAU)

        out["r_out"] += breath * 1.2 * alive
        out["l_out"] += breath * 1.2 * alive
        out["lean"] += breath * 0.6 * alive
        out["sway"] += shift * 1.1 * alive
        out["twist"] += shift * 1.5 * alive

        return out

    return length, pose


def gait(length, hip, knee, arms, elbow, lean, middle=2.0, stance=8.0, late=0.72, wide=0.12, hop=0.0, twist=5.0, cycles=1, keys=None, base=None, over=None):
    """
    Walking and running. The right heel comes down at 0, the left one halfway through; `keys` are
    poses that the arms make on the way, `over` how much of the arms' swing those take away.
    """
    whole = length * cycles
    base = {**REST, **(base or {})}
    _, extra = gesture(whole, keys or {}, base, 0)

    def pose(t):
        p = (t / length) % 1
        out = extra(t)
        mute = {"r": 1.0, "l": 1.0, **(over or {})}

        for side, at in (("r", p), ("l", (p + 0.5) % 1)):
            other = (at + 0.5) % 1
            swing = math.cos(TAU * (other - 0.03)) * mute[side]

            out[side + "_hip"] = middle + hip * math.cos(TAU * at)
            out[side + "_knee"] = 3 + stance * bump(at, 0.14, 0.1) + knee * bump(at, late, wide)
            out[side + "_raise"] += arms * swing
            out[side + "_bend"] += elbow * 0.5 * swing

        out["lean"] += lean + math.cos(TAU * p * 2) * 0.8
        out["hips"] += -twist * 0.6 * math.cos(TAU * p)
        out["twist"] += twist * 1.4 * math.cos(TAU * p)
        out["sway"] += 1.2 * math.sin(TAU * p)
        out["lift"] = hop * (0.5 - 0.5 * math.cos(TAU * (p * 2 - 0.12)))

        return out

    return whole, pose


def foot(hip, knee):
    """How far the lowest corner of the foot is below the hips."""
    hip, knee = math.radians(hip), math.radians(knee)
    lowest = 0

    for z in (-2, 2):
        # Forward is negative; the shin hangs off the thigh and bends back
        y = -6 * math.cos(hip)
        a = hip - knee
        y += -6 * math.cos(a) - z * math.sin(a)
        lowest = min(lowest, y)

    return -lowest


def bones(o):
    ground = max(foot(o["r_hip"], o["r_knee"]), foot(o["l_hip"], o["l_knee"]))

    return {
        "anchor_low": {"translate": (0, ground - 12 + o["lift"], 0)},
        "low_body": {"rotate": (o["lean"], o["hips"], o["sway"])},
        "body": {"rotate": (0, o["twist"] - o["hips"], -o["sway"] * 0.6)},
        "right_arm": {"rotate": (-o["r_raise"], -o["r_in"], o["r_out"])},
        "left_arm": {"rotate": (-o["l_raise"], o["l_in"], -o["l_out"])},
        "right_elbow": {"rotate": (-o["r_bend"], 0, -o["r_fold"])},
        "left_elbow": {"rotate": (-o["l_bend"], 0, o["l_fold"])},
        "right_leg": {"rotate": (-o["r_hip"], 0, o["r_leg_out"])},
        "left_leg": {"rotate": (-o["l_hip"], 0, -o["l_leg_out"])},
        "right_knee": {"rotate": (o["r_knee"], 0, 0)},
        "left_knee": {"rotate": (o["l_knee"], 0, 0)},
        # The rest of where it looks is up to the NPC, see write()
        "head": {"rotate": (o["nod"] - o["lean"], o["turn"] - o["hips"], o["tilt"] - o["sway"])},
    }


def mirror(animation):
    length, pose = animation

    def flipped(t):
        o = pose(t)
        out = {}

        for k, v in o.items():
            if k.startswith("r_"): out["l_" + k[2:]] = v
            elif k.startswith("l_"): out["r_" + k[2:]] = v
            elif k in ("sway", "hips", "twist", "turn", "tilt"): out[k] = -v
            else: out[k] = v

        return out

    return length, flipped


# Arms that stay where they are

CROSSED = {"r_raise": 36, "r_in": 52, "r_bend": 72, "r_out": 2, "l_raise": 28, "l_in": 50, "l_bend": 66, "l_out": 2}
ON_HIP = {"l_raise": -8, "l_out": 38, "l_bend": 14, "l_fold": 78}
ON_HIPS = {**ON_HIP, "r_raise": -8, "r_out": 38, "r_bend": 14, "r_fold": 78}
POCKETS = {"r_raise": -10, "r_bend": 26, "r_out": 7, "r_fold": 8, "l_raise": -10, "l_bend": 26, "l_out": 7, "l_fold": 8}
CHIN = {"r_raise": 48, "r_in": 30, "r_bend": 112, "r_out": 0, "l_raise": 30, "l_in": 50, "l_bend": 66, "l_out": 2}
RELAXED = {"r_leg_out": 2, "l_leg_out": 2, "r_raise": 1, "l_raise": 1, "r_bend": 10, "l_bend": 10}

ANIMATIONS = {
    "idle": gesture(6.8, {0: {}, 2.4: {"twist": 2}, 5: {"twist": -2}}, RELAXED),
    "idle_2": gesture(6.8, {0: {}, 3: {"tilt": 3}}, {**RELAXED, **CROSSED, "lean": -2}),
    "idle_3": gesture(6.8, {0: {}, 3.4: {"twist": 4}}, {**RELAXED, **ON_HIP}),
    "idle_4": gesture(6.8, {0: {}, 3.4: {"twist": -3}}, {**RELAXED, **POCKETS, "lean": -1}),

    "walk": gait(0.8, 29, 48, 21, 14, 2.5, base={"r_bend": 16, "l_bend": 16}),
    "walk_2": gait(0.8, 28, 46, 5, 4, 1.5, base=POCKETS),
    "walk_3": gait(0.8, 30, 50, 25, 26, 4, base={"r_bend": 34, "l_bend": 34, "r_out": 6, "l_out": 6}),
    "walk_4": gait(0.8, 28, 46, 19, 12, 2, base={"r_bend": 14, "l_raise": -10, "l_bend": 28, "l_out": 7, "l_fold": 8}, over={"l": 0.2}),

    "run": gait(0.5, 44, 88, 44, 16, 11, middle=13, stance=26, late=0.68, wide=0.16, hop=2.2, twist=7, base={"r_bend": 84, "l_bend": 84, "r_out": 6, "l_out": 6, "r_in": 10, "l_in": 10}),
    "run_2": gait(0.5, 41, 78, 36, 24, 8, middle=11, stance=24, late=0.68, wide=0.16, hop=1.8, twist=9, base={"r_bend": 62, "l_bend": 62, "r_out": 12, "l_out": 12}),

    # Both hands explain something
    "talk": gesture(6.4, {
        0: {},
        0.6: {"r_raise": 34, "r_bend": 66, "r_in": 4, "l_raise": 28, "l_bend": 62, "l_in": 4, "nod": 3},
        1.1: {"r_raise": 40, "r_in": -16, "l_raise": 34, "l_in": -14, "nod": -2},
        1.6: {"r_raise": 32, "r_in": 12, "l_raise": 26, "l_in": 12, "nod": 4},
        2.2: {"r_raise": 42, "r_in": -18, "r_bend": 58, "l_in": 2, "twist": 5, "tilt": 3},
        2.9: {"r_raise": 14, "r_bend": 26, "r_in": 0, "l_raise": 8, "l_bend": 20, "l_in": 0, "twist": 0, "tilt": 0, "nod": 0},
        3.8: {"r_raise": 4, "r_bend": 12, "l_raise": 30, "l_bend": 70, "l_in": -8, "twist": -4},
        4.4: {"l_raise": 38, "l_bend": 54, "l_in": 10, "nod": 4},
        5.2: {"l_raise": 6, "l_bend": 14, "l_in": 0, "nod": 0, "twist": 0},
    }, RELAXED),
    # One hand counts it off while the other one rests on the hip
    "talk_2": gesture(6.4, {
        0: {},
        0.7: {"r_raise": 38, "r_bend": 88, "r_in": 10, "nod": 2, "tilt": -3},
        1.05: {"r_bend": 68, "nod": 5}, 1.4: {"r_bend": 90, "nod": 1},
        1.75: {"r_bend": 68, "nod": 5}, 2.1: {"r_bend": 90, "nod": 0},
        2.8: {"r_raise": 26, "r_bend": 54, "r_in": -24, "tilt": 4, "twist": 5},
        3.7: {"r_raise": 6, "r_bend": 16, "r_in": 0, "tilt": 0, "twist": 0},
        5.2: {"twist": -3},
    }, {**RELAXED, **ON_HIP}),
    # Listens with crossed arms, then shrugs
    "talk_3": gesture(7.2, {
        0: CROSSED, 0.8: {"nod": 5}, 1.2: {"nod": 0}, 1.6: {"nod": 5}, 2.1: {"nod": 0}, 3: {"tilt": 4}, 3.8: CROSSED,
        4.5: {"r_raise": 14, "r_in": -34, "r_bend": 84, "r_out": 12, "l_raise": 14, "l_in": -34, "l_bend": 84, "l_out": 12, "tilt": 9, "nod": -3},
        5.4: {"r_out": 16, "l_out": 16, "tilt": 6},
        6.4: {**CROSSED, "tilt": 0, "nod": 0},
    }, RELAXED),
    # Points somewhere and tells about it
    "talk_4": gesture(6.4, {
        0: {},
        0.7: {"r_raise": 72, "r_bend": 14, "r_in": -34, "r_out": 6, "twist": 8, "lean": 2},
        1.5: {"r_raise": 76, "r_in": -40, "nod": -2},
        2.1: {"r_raise": 34, "r_bend": 70, "r_in": 6, "twist": 0, "nod": 4, "lean": 1},
        2.7: {"r_raise": 28, "r_bend": 48, "r_in": -14, "l_raise": 24, "l_bend": 56, "l_in": -12, "nod": 0},
        3.3: {"r_in": 8, "l_in": 8, "nod": 4},
        4.1: {"r_raise": 4, "r_bend": 14, "r_in": 0, "l_raise": 3, "l_bend": 13, "l_in": 0, "lean": 0, "nod": 0},
        5.2: {"tilt": 3},
    }, RELAXED),

    "walk_talk": gait(0.8, 28, 45, 17, 12, 2, cycles=6, over={"r": 0.25}, base={"r_bend": 16, "l_bend": 16}, keys={
        0: {},
        0.7: {"r_raise": 34, "r_bend": 72, "r_in": 6}, 1.2: {"r_raise": 40, "r_bend": 56, "r_in": -20}, 1.7: {"r_raise": 32, "r_bend": 74, "r_in": 8},
        2.3: {"r_raise": 38, "r_bend": 54, "r_in": -16}, 3.1: {"r_raise": 6, "r_bend": 18, "r_in": 0},
    }),

    "watch": gesture(6.8, {0: {}, 2.4: {"twist": 2, "tilt": 2}, 5: {"twist": -2, "tilt": -1}}, RELAXED),
    "watch_2": gesture(6.8, {0: {}, 3: {"tilt": 4}}, {**RELAXED, **CROSSED, "lean": -2}),
    "watch_3": gesture(6.8, {0: {}, 3: {"r_bend": 116, "tilt": 3, "nod": 2}}, {**RELAXED, **CHIN}),
    "watch_4": gesture(6.8, {0: {}, 3.4: {"twist": 4}}, {**RELAXED, **ON_HIPS}),

    # Claps
    "react": gesture(3.2, {
        0: {"r_raise": 6, "l_raise": 6},
        **{round(0.4 + i * 0.32, 2): {"r_raise": 46, "r_bend": 58, "r_in": 4, "l_raise": 46, "l_bend": 58, "l_in": 4} for i in range(7)},
        **{round(0.56 + i * 0.32, 2): {"r_in": 34, "l_in": 34} for i in range(6)},
        2.8: {"r_raise": 6, "r_bend": 12, "r_in": 0, "l_raise": 6, "l_bend": 12, "l_in": 0},
    }, RELAXED),
    # Both arms go up
    "react_2": gesture(3.2, {
        0: {},
        0.35: {"r_raise": 20, "r_bend": 90, "l_raise": 20, "l_bend": 90, "r_hip": 16, "r_knee": 30, "l_hip": 16, "l_knee": 30, "lean": 6},
        0.65: {"r_raise": 168, "r_bend": 14, "r_out": 16, "l_raise": 168, "l_bend": 14, "l_out": 16, "r_hip": 0, "r_knee": 0, "l_hip": 0, "l_knee": 0, "lean": -5, "nod": -8, "lift": 2.6},
        0.95: {"r_bend": 44, "l_bend": 44, "lift": 0, "lean": 0}, 1.25: {"r_bend": 12, "l_bend": 12}, 1.55: {"r_bend": 44, "l_bend": 44}, 1.85: {"r_bend": 12, "l_bend": 12},
        2.7: {"r_raise": 8, "r_bend": 14, "r_out": 4, "l_raise": 8, "l_bend": 14, "l_out": 4, "nod": 0},
    }, RELAXED),
    # What was that?
    "react_3": gesture(3.2, {
        0: {},
        0.5: {"r_raise": 14, "r_in": -36, "r_bend": 86, "r_out": 14, "l_raise": 14, "l_in": -36, "l_bend": 86, "l_out": 14, "tilt": 9, "nod": -4},
        1.2: {"r_out": 18, "l_out": 18, "tilt": 6}, 1.8: {"r_out": 13, "l_out": 13, "tilt": 9},
        2.6: {"r_raise": 4, "r_in": 0, "r_bend": 12, "r_out": 4, "l_raise": 4, "l_in": 0, "l_bend": 12, "l_out": 4, "tilt": 0, "nod": 0},
    }, RELAXED),
    # Look at that!
    "react_4": gesture(3.2, {
        0: {},
        0.45: {"r_raise": 84, "r_bend": 6, "r_in": 4, "r_out": 2, "lean": 5, "twist": -7},
        0.8: {"r_raise": 76, "r_bend": 14}, 1.15: {"r_raise": 86, "r_bend": 4}, 1.8: {"r_raise": 82},
        2.6: {"r_raise": 4, "r_bend": 12, "r_in": 0, "r_out": 4, "lean": 0, "twist": 0},
    }, RELAXED),
    # Can't believe it, hand on the head
    "react_5": gesture(3.6, {
        0: {},
        0.55: {"r_raise": 122, "r_bend": 112, "r_in": 34, "r_out": 12, "lean": -4, "nod": 3},
        1.3: {"tilt": -4, "nod": 5, "turn": 5}, 1.9: {"turn": -5}, 2.4: {"turn": 0},
        3: {"r_raise": 4, "r_bend": 12, "r_in": 0, "r_out": 4, "lean": 0, "nod": 0, "tilt": 0},
    }, RELAXED),

    # Waves its arms about
    "panic": gait(0.46, 46, 88, 14, 40, 9, middle=13, stance=26, late=0.68, wide=0.16, hop=2.4, twist=10, base={"r_raise": 152, "l_raise": 152, "r_bend": 32, "l_bend": 32, "r_out": 16, "l_out": 16}),
    # Covers its head
    "panic_2": gait(0.46, 44, 84, 5, 6, 17, middle=15, stance=30, late=0.68, wide=0.16, hop=1.6, twist=7, base={"r_raise": 118, "l_raise": 118, "r_bend": 112, "l_bend": 112, "r_in": 26, "l_in": 26, "r_out": 12, "l_out": 12, "nod": 10}),
    # Just runs, as fast as it can
    "panic_3": gait(0.46, 47, 92, 48, 18, 13, middle=14, stance=26, late=0.68, wide=0.16, hop=2.6, twist=9, base={"r_bend": 80, "l_bend": 80, "r_out": 10, "l_out": 10}),
}

ANIMATIONS["walk_talk_2"] = mirror(ANIMATIONS["walk_talk"])
ANIMATIONS["react_6"] = mirror(ANIMATIONS["react_4"])


def pack(length, frames, head=True):
    """Frames as BBS wants them. The head follows where they look, unless they're being knocked over."""
    groups = {}

    for bone in frames[0][1]:
        for channel in frames[0][1][bone]:
            keys = []

            for t, f in frames:
                x, y, z = (round(v, 1 if channel == "rotate" else 2) + 0.0 for v in f[bone][channel])

                if head and bone == "head":
                    x, y = "query.head_pitch + %s" % x, "query.head_yaw + %s" % y
                elif head and bone == "body":
                    y = "query.head_yaw * 0.2 + %s" % y

                keys.append([round(t, 4), "linear", x, y, z])

            if channel == "rotate" and not (head and bone in ("head", "body")) and all(k[2:] == [0, 0, 0] for k in keys): continue
            if len({json.dumps(k[2:]) for k in keys}) == 1: keys = keys[:1]

            groups.setdefault(bone, {})[channel] = keys

    return {"duration": round(length, 4), "groups": groups}


def looks(name):
    """Of those in tales.py, the ones that go on and on."""
    import tales

    return name in tales.ANIMATIONS and tales.ANIMATIONS[name][2] and name != "frozen"


def write():
    out = {}

    for name, (length, pose) in sorted(ANIMATIONS.items()):
        fast = name.split("_")[0] in ("walk", "run", "panic")
        # What BBS puts between two keyframes is a straight line, so there have to be enough of them
        count = max(4, round(length * (22 if fast else 11)))
        frames = [(length * i / count, bones(pose(length * i / count % length))) for i in range(count + 1)]
        out[name] = pack(length, frames)

    for name, (length, frames, _) in fight.build(ANIMATIONS["walk"], ANIMATIONS["run"]).items():
        out[name] = pack(length / 20, frames, name.split("_")[-1] in ("ready", "step", "charge", "aim", "crouch", "ride") or name.startswith("cheer") or name.split("_")[0] in ("argue", "scared", "surrender", "guard", "escort", "led") or looks(name))

    with open(FILE, "w") as file:
        json.dump(out, file, separators=(",", ":"))

    print(len(out), "animations,", os.path.getsize(FILE) // 1024, "KB")


if __name__ == "__main__":
    write()
