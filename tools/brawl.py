#!/usr/bin/env python3
"""
What happens in a brawl between the blows, and when it's over: people who argue, shove, grab each
other by the collar, throw and hold each other, and give up. fight.py explains how poses work.

Those that belong together are as long as each other, and what happens to one of them happens at the
same tick to the other one: see Brawl.java.
"""

from fight import FISTS, LEGS, ON_BACK, ON_FRONT, REST, add, breathe, play

FREE = {"held": 0, "bow": 0, "grip": None}
STAND = {**FREE, "l_leg_out": 4, "r_leg_out": 4, "rh": (7, 13.5, -3), "lh": (-7, 13.5, -3)}
WIDE = {**FREE, "l_leg_out": 7, "r_leg_out": 7, "l_knee": 8, "r_knee": 8, "l_hip": 4, "r_hip": 4}
KNEEL = {**FREE, "r_hip": 6, "r_knee": 96, "l_hip": 2, "l_knee": 92, "l_leg_out": 6, "r_leg_out": 6}
SIT = {**FREE, "r_hip": 78, "l_hip": 84, "r_knee": 66, "l_knee": 76, "l_leg_out": 9, "r_leg_out": 9}

# Behind the head, and behind the back
NAPE = {"rh": (5, 27.5, 3.6), "lh": (-5, 27.5, 3.6), "r_roll": 34, "l_roll": 34}
BACK = {"rh": (2.4, 13.2, 4.6), "lh": (-2.4, 13.2, 4.6), "r_roll": 12, "l_roll": 12}

# Both hands on the collar of the one in front
COLLAR = {**FREE, "l_hip": 24, "l_knee": 20, "r_hip": -16, "r_knee": 16, "hips": 6, "twist": 10, "lean": 8, "rh": (3, 21.5, -11), "lh": (-2.6, 21.8, -11.4)}
CAUGHT = {**FREE, "l_hip": 8, "l_knee": 22, "r_hip": -10, "r_knee": 26, "lean": -7, "nod": -4, "rh": (3.4, 20.5, -8.6), "lh": (-3.4, 20.8, -8.4)}

PINNED = {**FREE, "lean": -5, "rh": (10, 16.5, 4.4), "lh": (-10, 16.5, 4.4), "r_roll": 20, "l_roll": 20, "l_hip": 14, "l_knee": 18, "r_hip": 4, "r_knee": 18, "l_leg_out": 6, "r_leg_out": 6}
AROUND = {**WIDE, "lean": -6, "rh": (6.6, 18.4, -8.6), "lh": (-6.6, 18.4, -8.6), "l_hip": 18, "l_knee": 18, "r_hip": -10, "r_knee": 18}

MEEK = {**FREE, "l_hip": 14, "l_knee": 24, "r_hip": 4, "r_knee": 24, "lean": -6, "nod": 2, "rh": (6, 22.5, -7.6), "lh": (-6, 22, -7.8)}


def shiver(rate, much):
    """Not breathing, but shaking."""
    import math

    def idle(o, f):
        s = math.sin(f * math.tau * rate)

        o["rh"] = add(o["rh"], (s * 0.25 * much, 0, 0))
        o["lh"] = add(o["lh"], (s * 0.25 * much, 0, 0))
        o["sway"] += s * 0.5 * much
        o["tilt"] += s * 0.6 * much

    return idle


ANIMATIONS = {
    # Before it starts: "What did you say?"
    "argue": play(64, STAND, {
        0: {"lean": 5}, 6: {"rh": (3.5, 20.5, -10.5), "lean": 10, "nod": 4, "twist": -12, "ease": "out"}, 10: {"rh": (3.5, 22.5, -9)}, 14: {"rh": (3.5, 20, -11)}, 18: {"rh": (3.5, 22.5, -9)}, 22: {"rh": (3.5, 20.3, -11)},
        30: {"rh": (9, 17, -6), "lh": (-9.5, 17.5, -6), "lean": -3, "nod": -8, "twist": 0, "tilt": 6, "ease": "out"}, 42: {"rh": (9.5, 18, -5.5), "lh": (-10, 18.5, -5.5), "tilt": -4}, 50: {"rh": (7, 13.5, -3), "lh": (-7, 13.5, -3), "lean": 9, "nod": 2, "tilt": 0}, 64: {"lean": 5},
    }, True, breathe(3, 0.6)),
    # "Come on, then!"
    "argue_2": play(56, WIDE, {
        0: {"rh": (11, 16, -3), "lh": (-11, 16, -3), "lean": -8, "nod": -10}, 8: {"rh": (13, 19.5, -2), "lh": (-13, 19.5, -2), "lean": -11, "ease": "out"}, 14: {"rh": (11, 16.5, -3), "lh": (-11, 16.5, -3)}, 20: {"rh": (13, 20, -2), "lh": (-13, 20, -2), "ease": "out"},
        30: {"rh": (4, 19, -4), "lh": (-9, 14, -2), "lean": 6, "nod": 4, "twist": 14}, 36: {"rh": (2, 19.8, -3.4)}, 40: {"rh": (3, 18.6, -5)}, 56: {"rh": (11, 16, -3), "lh": (-11, 16, -3), "lean": -8, "nod": -10, "twist": 0},
    }, True, breathe(2, 0.8)),
    # Shakes a fist, and shakes the head
    "argue_3": play(60, STAND, {
        0: {"rh": (5.5, 22, -7), "lean": 6}, 4: {"rh": (5.5, 25, -7), "turn": 10}, 8: {"rh": (5.5, 22, -8), "turn": -10}, 12: {"rh": (5.5, 25, -7), "turn": 8}, 16: {"rh": (5.5, 22, -8), "turn": -6}, 24: {"turn": 0, "lean": 11, "rh": (6, 17, -8), "lh": (-4, 20, -10)},
        30: {"lh": (-4, 22, -9)}, 36: {"lh": (-4, 19.5, -10.5)}, 46: {"lh": (-7, 14, -3), "rh": (7, 14, -3), "lean": 2, "nod": -5}, 60: {"rh": (5.5, 22, -7), "lh": (-7, 13.5, -3), "lean": 6, "nod": 0},
    }, True, breathe(3, 0.5)),

    # More ways to hit: a hook with the left into the ribs, and a knee
    "fists_attack_5": play(12, FISTS, {0: {}, 2: {"lh": (-8.5, 18, -4), "twist": 2, "hips": 12, "lean": 10, "l_knee": 30, "ease": "out"}, 5: {"lh": (0.5, 18, -11), "rh": (3.4, 23, -5), "twist": 54, "hips": 36, "lean": 15, "ease": "in"}, 7: {"lh": (2.5, 18.4, -8.6)}, 12: dict(FISTS)}),
    "fists_attack_6": play(12, FISTS, {0: {}, 2.5: {"rh": (4, 24, -9), "lh": (-4, 24, -9.6), "hips": 0, "twist": 0, "lean": 4, "ease": "out"}, 5: {"rh": (4, 17.5, -6.5), "lh": (-4, 17.5, -7), "r_hip": 98, "r_knee": 104, "lean": 14, "l_hip": 6, "l_knee": 8, "lift": 0.6, "ease": "in"}, 6.5: {"lift": 0}, 12: dict(FISTS)}),

    # With both hands against the chest
    "shove": play(16, STAND, {0: {**LEGS, "rh": (4.5, 19, -5), "lh": (-4.5, 19, -5), "lean": 4}, 3: {"rh": (5, 19.5, -2.6), "lh": (-5, 19.5, -2.6), "lean": -5, "l_hip": 12, "ease": "out"}, 6: {"rh": (4, 21, -13), "lh": (-4, 21, -13), "lean": 21, "l_hip": 40, "l_knee": 34, "r_hip": -30, "r_knee": 10, "nod": -6, "ease": "in"}, 9: {}, 16: {**LEGS, "rh": (5.5, 18, -6), "lh": (-5, 19, -7), "lean": 6, "nod": 0}}),
    # Backwards, with the arms going round
    "stumble": play(24, {**LEGS, **FREE, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {
        0: {}, 2: {"lean": -16, "nod": 12, "rh": (6, 21, -9.5), "lh": (-6, 21, -9.5), "l_hip": 34, "l_knee": 12, "r_hip": -10, "r_knee": 24, "ease": "out"}, 6: {"lean": -20, "rh": (12, 25, -2), "lh": (-12, 18, 1), "l_hip": -22, "l_knee": 26, "r_hip": 30, "r_knee": 16, "sway": 6},
        10: {"lean": -14, "rh": (12, 16, 3), "lh": (-12, 26, -3), "l_hip": 28, "l_knee": 14, "r_hip": -20, "r_knee": 30, "sway": -6}, 14: {"lean": -4, "rh": (11, 22, -3), "lh": (-11, 17, -1), "l_hip": -8, "l_knee": 24, "r_hip": 22, "r_knee": 28, "sway": 3}, 24: {**LEGS, "lean": 6, "nod": 0, "sway": 0, "rh": (6, 17, -5), "lh": (-5.5, 18.5, -5.5)},
    }),
    # Nearly down, with one hand on the ground
    "stumble_2": play(24, {**LEGS, **FREE, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {
        0: {}, 2: {"lean": -14, "nod": 10, "twist": -26, "rh": (6, 21, -9.5), "lh": (-6, 21, -9.5), "l_hip": 30, "r_hip": -8, "r_knee": 24, "ease": "out"}, 6: {"lean": 6, "hips": -40, "twist": -60, "r_hip": 40, "r_knee": 50, "l_hip": -16, "l_knee": 40, "rh": (10, 13, -5), "lh": (-9, 20, 2)},
        11: {"lean": 42, "hips": -46, "twist": -56, "r_hip": 84, "r_knee": 98, "l_hip": 6, "l_knee": 74, "rh": (6, 9, -12), "lh": (-8, 17, 3), "nod": -14}, 15: {}, 24: {**LEGS, "lean": 6, "hips": 8, "nod": 0, "twist": 10, "rh": (6, 17, -5), "lh": (-5.5, 18.5, -5.5)},
    }),

    # Into the stomach, and around with a hook
    "hurt_2": play(12, {**LEGS, **FREE, "hips": 8, "twist": 10, "lean": 4, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {0: {}, 2: {"lean": 38, "nod": 16, "rh": (1.5, 14.5, -5.5), "lh": (-1.5, 15, -5.5), "l_hip": 40, "l_knee": 46, "r_hip": 16, "r_knee": 40, "slide": 1, "ease": "out"}, 7: {"lean": 30}, 12: {**LEGS, "lean": 10, "nod": 4, "slide": 0, "rh": (4, 16, -5), "lh": (-4, 17, -5.5)}}),
    "hurt_3": play(12, {**LEGS, **FREE, "hips": 8, "twist": 10, "lean": 4, "rh": (6.5, 17, -4), "lh": (-6, 18, -5)}, {0: {}, 2: {"lean": 6, "sway": 14, "twist": 58, "hips": 34, "turn": 54, "tilt": 14, "nod": 8, "rh": (9, 17, 2), "lh": (-7, 21, -6), "r_knee": 34, "l_hip": 30, "ease": "out"}, 6: {"sway": 8, "twist": 44, "turn": 30}, 12: {**LEGS, "lean": 5, "sway": 0, "hips": 8, "nod": 0, "tilt": 0, "turn": 0, "twist": 10, "rh": (6, 17, -5), "lh": (-5.5, 18.5, -5.5)}}),

    # By the collar: pulls, and hits at ticks 16, 26 and 36
    "grab": play(44, {**STAND}, {
        0: {**LEGS, "rh": (5, 18, -6), "lh": (-5, 18, -6), "lean": 5}, 5: {**COLLAR, "lean": 14, "ease": "in"}, 8: {**COLLAR, "lh": (-2.4, 22, -8.6), "rh": (2.6, 21.6, -8.6), "lean": -2, "ease": "out"}, 13: {"rh": (8.5, 23, 1), "twist": 46, "hips": 22, "lean": 0, "ease": "out"},
        16: {"rh": (0.5, 24.6, -10.6), "twist": -16, "hips": -4, "lean": 10, "ease": "in"}, 18: {"rh": (-1.5, 23, -9)}, 23: {"rh": (8.5, 23.5, 1), "twist": 46, "hips": 22, "lean": 0, "ease": "out"}, 26: {"rh": (0.5, 24.6, -10.6), "twist": -16, "hips": -4, "lean": 10, "ease": "in"}, 28: {"rh": (-1.5, 23, -9)},
        32.5: {"rh": (9, 22, 2), "twist": 52, "hips": 26, "lean": -2, "ease": "out"}, 36: {"rh": (0, 25.4, -12), "lh": (-4, 21, -8), "twist": -30, "hips": -10, "lean": 16, "ease": "in"}, 39: {}, 44: {**LEGS, "hips": 14, "twist": 14, "rh": (5, 18, -6), "lh": (-5, 19, -6), "lean": 6},
    }),
    "grabbed": play(44, {**STAND}, {
        0: {**LEGS, "rh": (6, 17, -5), "lh": (-6, 18, -5), "lean": 4}, 4: {}, 6: {**CAUGHT, "lean": -12, "nod": 10, "ease": "out"}, 9: {**CAUGHT, "lean": 5, "nod": -8, "ease": "out"}, 12: {**CAUGHT}, 15.5: {"turn": 6},
        17.5: {"nod": -20, "turn": 30, "tilt": 12, "lean": -14, "ease": "out"}, 22: {**CAUGHT, "nod": 6, "turn": 8, "tilt": 6}, 25.5: {}, 27.5: {"nod": -20, "turn": 34, "tilt": 12, "lean": -14, "ease": "out"}, 32: {"rh": (6, 16, -4), "lh": (-6, 16, -4), "nod": 14, "turn": 8, "tilt": 8, "lean": -4, "r_knee": 40, "l_knee": 36}, 35.5: {},
        37.5: {"nod": -26, "turn": 36, "tilt": 14, "lean": -24, "twist": 26, "rh": (10, 20, -2), "lh": (-10, 19, 0), "l_hip": 28, "r_hip": -8, "ease": "out"}, 44: {**LEGS, "lean": -4, "nod": 4, "turn": 6, "tilt": 4, "twist": 10, "rh": (7, 16, -3), "lh": (-6.5, 17, -4)},
    }),

    # Over the hip: turns the back in, and pulls. From tick 8 to 18 the other one flies past, 1.8 blocks, and from
    # tick 15 on this one turns around by 150 degrees, which is up to Brawl.java, too
    "throw": play(28, {**STAND}, {
        0: {**LEGS, "rh": (5, 18, -6), "lh": (-5, 18, -6), "lean": 5}, 4: {**COLLAR, "ease": "in"}, 9: {"hips": 80, "twist": 100, "lean": 20, "rh": (5, 20, -8), "lh": (-6, 21, -6), "l_hip": 34, "l_knee": 40, "r_hip": 34, "r_knee": 46, "l_leg_out": 8, "r_leg_out": 8, "ease": "out"},
        15: {"hips": 130, "twist": 160, "lean": 48, "rh": (4, 14, -10), "lh": (-6, 13, -9), "l_knee": 44, "r_knee": 34, "nod": -10, "ease": "in"}, 19: {"hips": 91, "twist": 112, "rh": (5, 12, -9), "lh": (-6, 12, -8), "ease": "line"}, 28: {**LEGS, "l_leg_out": 5, "r_leg_out": 5, "hips": 0, "twist": 0, "ease": "line", "lean": 10, "nod": 6, "rh": (7, 15, -4), "lh": (-7, 15, -4)},
    }),
    "thrown": play(28, {**STAND}, {
        0: {**LEGS, "rh": (6, 17, -5), "lh": (-6, 18, -5), "lean": 4}, 4: {"lean": -8, "nod": 6}, 8: {"lean": 16, "rh": (4, 21, -9), "lh": (-4, 21, -9), "l_hip": 0, "r_hip": 0, "lift": 1, "ease": "out"}, 13: {"fall": 80, "lean": 26, "lift": 13, "slide": 6, "l_hip": 30, "r_hip": 44, "l_knee": 40, "r_knee": 30, "rh": (8, 22, -8), "lh": (-8, 23, -8)},
        18: {**ON_BACK, "fall": 270, "slide": 9, "r_hip": 34, "l_hip": 46, "r_knee": 30, "l_knee": 40, "nod": 14, "ease": "in"}, 20.5: {"lift": 1.4, "r_hip": 20, "l_hip": 30, "ease": "out"}, 23: {**ON_BACK, "fall": 270, "slide": 9, "lift": 0, "ease": "in"}, 28: {},
    }),

    # From behind, and the one who can't get away
    "hold": play(32, AROUND, {0: {}, 8: {"sway": 5, "twist": 8, "lean": -9}, 16: {"sway": 0, "twist": 0, "lean": -5}, 24: {"sway": -5, "twist": -8, "lean": -9}}, True, breathe(2, 0.8)),
    "held": play(32, PINNED, {0: {}, 6: {"sway": 7, "twist": 12, "lean": 6, "nod": 8, "l_hip": 30, "l_knee": 40}, 14: {"sway": -4, "twist": -8, "lean": -8, "nod": -10, "l_hip": 8, "l_knee": 14, "r_hip": 24, "r_knee": 34}, 24: {"sway": -7, "twist": -12, "lean": 5, "nod": 6, "r_hip": 4, "r_knee": 18}}, True, breathe(4, 0.6)),
    "held_hurt": play(12, PINNED, {0: {}, 2: {"lean": 26, "nod": 22, "l_hip": 34, "l_knee": 50, "r_hip": 22, "r_knee": 44, "ease": "out"}, 6: {"lean": 16}, 12: {**PINNED, "nod": 6}}),

    # They have seen someone they'd rather not have seen
    "startle": play(16, {**LEGS, **FREE, "hips": 8, "twist": 10, "lean": 5, "rh": (6, 17, -5), "lh": (-5.5, 18.5, -5.5)}, {0: {}, 3: {"lean": -12, "nod": -4, "hips": 0, "twist": 0, "rh": (8, 21.5, -5), "lh": (-8, 21.5, -5), "l_hip": 16, "l_knee": 22, "r_hip": 6, "r_knee": 26, "lift": 1.6, "ease": "out"}, 6: {"lift": 0, "ease": "in"}, 16: {**MEEK, "rh": (7, 20, -6), "lh": (-7, 20, -6)}}),
    "scared": play(44, MEEK, {0: {}, 10: {"turn": 12}, 16: {"turn": -12}, 22: {"turn": 6, "rh": (6.4, 23.4, -7)}, 32: {"turn": 0, "nod": 8, "lean": -3}}, True, shiver(11, 1.0)),
    "scared_2": play(48, {**MEEK, "rh": (3, 20.6, -6.4), "lh": (-2.6, 19.4, -6), "lean": 5, "nod": 12}, {0: {}, 14: {"turn": -22, "nod": 14}, 26: {"turn": -6}, 36: {"turn": 16}}, True, shiver(13, 1.2)),

    # Hands up, on their knees, or on the ground: whatever they're told to
    "surrender": play(60, {**STAND, "rh": (11.4, 30.4, -0.6), "lh": (-11.4, 30.4, -0.6), "lean": -3, "nod": 3}, {0: {}, 15: {"turn": 14}, 30: {"turn": 0, "rh": (11.8, 29.8, -1)}, 45: {"turn": -14, "nod": 7}}, True, breathe(2, 0.5)),
    "surrender_2": play(64, {**KNEEL, **NAPE, "lean": 4, "nod": 12}, {0: {}, 20: {"nod": 17, "turn": 8}, 44: {"nod": 9, "turn": -10}}, True, breathe(2, 0.4)),
    "surrender_3": play(64, {**KNEEL, "rh": (11.2, 30.4, -0.6), "lh": (-11.2, 30.4, -0.6), "lean": -2, "nod": 6}, {0: {}, 24: {"nod": 12, "rh": (11.6, 29.8, -1.2)}, 44: {"turn": 12}}, True, breathe(2, 0.5)),
    "surrender_4": play(72, {**SIT, "rh": (4.2, 25.2, -6.6), "lh": (-4.2, 25.2, -6.6), "lean": 20, "nod": 24}, {0: {}, 36: {"lean": 24, "nod": 30}}, True, shiver(9, 0.6)),

    # Being arrested
    "cuff": play(30, {**FREE, "l_hip": 44, "l_knee": 56, "r_hip": 12, "r_knee": 50, "lean": 30, "nod": -4, "rh": (2.5, 14, -9.5), "lh": (-2.5, 13.6, -9.5)}, {0: {}, 6: {"rh": (3.5, 15, -8.4)}, 11: {"rh": (1.6, 13.4, -10)}, 18: {"lh": (-3.6, 14.6, -8.6)}, 24: {"lh": (-1.6, 13.2, -10)}}, True, breathe(1, 0.5)),
    "cuffed": play(64, {**KNEEL, **BACK, "lean": 8, "nod": 16}, {0: {}, 22: {"nod": 22, "turn": -10}, 46: {"nod": 11, "turn": 12}}, True, breathe(2, 0.4)),
    "guard": play(64, {**FREE, "l_leg_out": 6, "r_leg_out": 6, "rh": (4.4, 13.6, -5), "lh": (-4, 13.8, -5)}, {0: {}, 16: {"turn": 24}, 32: {"turn": 4}, 48: {"turn": -26}}, True, breathe(2, 0.6)),
}

# On the legs of somebody who walks, see fight.carry()
CARRY = {
    "scared_step": {**REST, **MEEK, "lean": -4},
    "led": {**REST, **FREE, **BACK, "lean": 14, "nod": 14},
    "escort": {**REST, **FREE, "lean": 5, "lh": (-6.5, 19, -9.5), "rh": (6.5, 14.5, -4)},
}
