#!/usr/bin/env python3
"""
What people did long ago: sit at a table and drink, sell and buy, ride, cast spells; and how
something huge moves. fight.py explains how poses work.

Whoever sits has the feet on the ground and the seat where the benches of fantasy.py are. Times
have to go with Residents.java, Weapon.java and FightSimulation.java.
"""

from fight import HEAVY, LEGS, ON_BACK, breathe, play

# What the right hand has stays upright
MUG = {"held": 1, "two": 0, "w": (0, 0, 0)}
SEAT = {**MUG, "r_hip": 66, "l_hip": 66, "r_knee": 66, "l_knee": 66, "r_leg_out": 5, "l_leg_out": 6, "lean": 9, "nod": 2, "rh": (4.6, 18.6, -8.2), "lh": (-4.6, 18.2, -8)}
STAND = {**MUG, "l_leg_out": 4, "r_leg_out": 4, "r_knee": 4, "l_knee": 4, "r_hip": 2, "l_hip": 2, "rh": (4.6, 18, -7), "lh": (-7, 13.5, -2.5)}
STALL = {"held": 1, "two": 0, "w": (0, 0, 0), "l_leg_out": 5, "r_leg_out": 5, "lean": 8, "rh": (6.4, 16.4, -7), "lh": (-6.4, 16.4, -7)}
SADDLE = {"r_hip": 62, "l_hip": 62, "r_knee": 62, "l_knee": 62, "r_leg_out": 34, "l_leg_out": 34, "lean": 4}
REINS = {"lh": (-1.6, 17.4, -7.5), "rh": (1.8, 17.2, -7.3), "held": 0}

STAFF = {**LEGS, "hips": 18, "twist": 18, "lean": 3, "rh": (7.4, 17, -5.5), "w": (80, 0, 0), "lh": (-5, 17, -6)}
# Huge, heavy and slow. The club hangs down beside it
GIANT = {"l_leg_out": 9, "r_leg_out": 9, "l_hip": 20, "l_knee": 26, "r_hip": 4, "r_knee": 26, "lean": 17, "nod": -6, "hips": 8, "twist": 8, "rh": (9.4, 14.6, -4), "w": (-28, 10, 0), "two": 0, "lh": (-9.6, 15.4, -4), "r_roll": 12, "l_roll": 12}


def bob(rate, much):
    """In the saddle."""
    import math

    def idle(o, f):
        s = math.sin(f * math.tau * rate)
        o["lean"] += s * 2.4 * much
        o["lift"] += (1 + s) * 0.45 * much
        o["nod"] -= s * 1.6 * much

    return idle


TRAY_LOW = {**STAND, "rh": (3.6, 15.4, -5.6), "lh": (-3.6, 15.4, -5.6), "w": (84, 0, 0)}


def hand_over(take, put, first, base=None):
    """The left hand brings four mugs from one place to the other, one every 8 ticks."""
    keys = {}

    for i in range(4):
        keys[first + i * 8 - (0 if i else 1)] = {**(base or {}), "lh": take, "lean": 12, "twist": 6, "nod": 6}
        keys[first + i * 8 + 4] = {"lh": put, "lean": 15, "twist": -6, "nod": 9}

    return keys


def drink(base, sip):
    return {0: {}, 7: {"rh": (3.4, 22, -8.4), "lean": base["lean"] - 3, "ease": "out"}, 13: {"rh": (1.6, 25.4, -7.2), "w": (22, 0, 0), "nod": -6}, 20: {"rh": (1.5, 26.4, -6.6), "w": (sip, 0, 0), "nod": -20, "lean": base["lean"] - 8}, 28: {"w": (sip + 8, 0, 0), "nod": -23}, 34: {"rh": (2.4, 23, -8), "w": (4, 0, 0), "nod": 0, "lean": base["lean"]}, 40: dict(base)}


def toast(base):
    return {0: {}, 5: {"rh": (4.4, 20, -7.4), "lean": base["lean"] + 4, "ease": "out"}, 11: {"rh": (5.6, 30.5, -5), "lean": base["lean"] - 12, "nod": -14, "lh": (-8.4, 19, -5), "ease": "out"}, 15: {"rh": (5, 28.6, -6.6)}, 19: {"rh": (5.6, 30.6, -5), "lean": base["lean"] - 13}, 23: {"rh": (3.6, 27.5, -8.4), "w": (-10, 0, 0), "lean": base["lean"] - 2}, 26: {"rh": (3.8, 27.9, -7.6), "w": (4, 0, 0)}, 32: {"rh": (1.6, 26.2, -6.8), "w": (54, 0, 0), "nod": -18, "lean": base["lean"] - 7, "lh": (-6, 17, -5)}, 42: {"w": (64, 0, 0), "nod": -24}, 50: dict(base)}


ANIMATIONS = {
    # At a table
    "sit": play(80, SEAT, {0: {}, 24: {"turn": 10, "tilt": 3}, 44: {"turn": -8, "tilt": -2, "lh": (-4.2, 18.4, -8.4)}, 64: {"turn": -4}}, True, breathe(2, 0.5)),
    "sit_2": play(90, {**SEAT, "lean": 19, "nod": -4, "lh": (-3.4, 18.4, -8.6), "rh": (4.6, 18.4, -8.4)}, {0: {}, 30: {"tilt": 5, "sway": 2}, 60: {"tilt": -2, "turn": 12}}, True, breathe(2, 0.5)),
    "sit_3": play(80, {**SEAT, "lean": -3, "nod": 4, "lh": (-6.5, 15.4, -4), "rh": (5.2, 18.4, -8.2), "r_hip": 64, "l_hip": 58, "l_knee": 52}, {0: {}, 26: {"turn": -14}, 56: {"turn": 9, "tilt": 4}}, True, breathe(2, 0.6)),
    "sit_talk": play(70, SEAT, {0: {}, 8: {"lh": (-5, 21.5, -9), "twist": 6, "ease": "out"}, 14: {"lh": (-7.5, 20.5, -7.5), "nod": 6}, 20: {"lh": (-4.4, 22, -9.2), "nod": -3}, 28: {"lh": (-8.6, 20, -6.5), "tilt": 6, "lean": 5}, 38: {"lh": (-5, 21, -9), "tilt": 0}, 46: {"lh": (-4.6, 18.2, -8), "lean": 12, "nod": 4}, 58: {"nod": -2, "lean": 9, "twist": 0}}, True, breathe(3, 0.5)),
    "sit_talk_2": play(64, SEAT, {0: {}, 6: {"lean": 2, "nod": -12, "ease": "out"}, 9: {"lean": 5, "nod": -4}, 12: {"lean": 1, "nod": -14}, 15: {"lean": 5, "nod": -5}, 18: {"lean": 0, "nod": -15, "lh": (-5, 19.5, -7)}, 22: {"lean": 9, "nod": 2, "lh": (-4.6, 18.2, -8), "ease": "in"}, 25: {"lh": (-4.6, 20.4, -8)}, 28: {"lh": (-4.6, 18.2, -8), "ease": "in"}, 44: {"lean": 13, "turn": 8}}, True, breathe(2, 0.4)),
    "sit_talk_3": play(72, {**SEAT, "lean": 14}, {0: {}, 10: {"rh": (4, 21.6, -9), "w": (0, 0, 0), "twist": -8, "lean": 17, "ease": "out"}, 18: {"rh": (5.4, 21, -8.4), "nod": 6}, 26: {"rh": (3.6, 22, -9.2), "nod": -2}, 36: {"rh": (4.6, 18.6, -8.2), "twist": 0}, 46: {"lh": (-3, 20.8, -9), "turn": -8}, 56: {"lh": (-7, 19.6, -7.6)}}, True, breathe(2, 0.5)),
    "sit_drink": play(40, SEAT, drink(SEAT, 58)),
    "sit_toast": play(50, SEAT, toast(SEAT)),

    # Standing around with something to drink
    "drink": play(40, {**STAND, "lean": 2}, drink({**STAND, "lean": 2}, 58)),
    "toast": play(50, {**STAND, "lean": 2}, toast({**STAND, "lean": 2})),
    "mug": play(80, {**STAND, "lean": 2}, {0: {}, 26: {"turn": 12, "sway": 2, "rh": (4.8, 18.6, -6.8)}, 54: {"turn": -10, "sway": -2}}, True, breathe(2, 0.8)),
    "mug_talk": play(60, {**STAND, "lean": 3}, {0: {}, 8: {"lh": (-4.5, 20.5, -9), "ease": "out"}, 16: {"lh": (-8.5, 19, -6), "tilt": 6}, 24: {"lh": (-5, 21, -8.6), "nod": 5}, 34: {"lh": (-7, 13.5, -2.5), "lean": -3, "nod": -10, "tilt": 0}, 40: {"lean": 2, "nod": -2}, 46: {"lean": -2, "nod": -9}}, True, breathe(2, 0.6)),

    "mug_talk_2": play(70, {**STAND, "lean": 5}, {0: {}, 8: {"rh": (4, 21, -8.6), "twist": -8, "lean": 8, "ease": "out"}, 16: {"rh": (5.6, 20, -7.6), "nod": 7}, 24: {"rh": (3.8, 21.6, -8.8), "nod": -3}, 34: {"rh": (4.6, 18, -7), "twist": 0, "lean": 4}, 42: {"lh": (-3.6, 20, -9), "turn": -10, "ease": "out"}, 52: {"lh": (-8, 18.6, -6.4), "tilt": -5}, 60: {"lh": (-7, 13.5, -2.5), "tilt": 0, "turn": 0}}, True, breathe(2, 0.6)),

    # Behind the counter
    "sell": play(90, STALL, {0: {}, 26: {"turn": 20, "twist": 8}, 48: {"turn": -16, "twist": -8, "sway": -2}, 70: {"turn": 0, "lean": 5}}, True, breathe(2, 0.6)),
    "sell_2": play(80, {**STALL, "lean": 2, "rh": (-0.8, 18.6, -6), "lh": (1, 17.6, -5.6), "r_roll": 16, "l_roll": 16}, {0: {}, 28: {"turn": 18, "sway": 2}, 56: {"turn": -14, "sway": -2}}, True, breathe(2, 0.7)),
    # "Fresh bread! Come and buy!"
    "hawk": play(72, STALL, {0: {}, 8: {"lh": (-3.4, 27, -6), "rh": (8, 27, -5), "lean": 2, "nod": -8, "ease": "out"}, 14: {"rh": (10, 28.5, -2), "twist": 8}, 20: {"rh": (6.5, 28, -6), "twist": -6}, 26: {"rh": (10, 28.5, -2), "twist": 8, "turn": 16}, 34: {"rh": (6.5, 27, -6), "twist": -4}, 44: {"lh": (-8, 18.5, -7.4), "rh": (8, 18.5, -7.4), "lean": 9, "nod": 2, "turn": 0, "twist": 0, "ease": "out"}, 56: {"rh": (6.4, 16.4, -7), "lh": (-6.4, 16.4, -7), "lean": 8}}, True, breathe(3, 0.5)),
    "hawk_2": play(64, STALL, {0: {}, 8: {"rh": (3.5, 20.5, -9.4), "w": (20, 0, 0), "lean": 12, "turn": 14, "ease": "out"}, 16: {"rh": (5.4, 24, -8.4), "lean": 5}, 24: {"rh": (3.5, 20, -9.6), "lean": 13}, 34: {"rh": (8.5, 20, -6.5), "lh": (-8.5, 20, -6.5), "w": (0, 0, 0), "lean": 0, "nod": -8, "turn": 0, "ease": "out"}, 48: {"rh": (6.4, 16.4, -7), "lh": (-6.4, 16.4, -7), "lean": 8, "nod": 0}}, True, breathe(2, 0.5)),
    # Takes something, hands it over, and nods
    "offer": play(50, STALL, {0: {}, 8: {"rh": (3, 16.4, -8), "lean": 18, "twist": 10, "nod": 10, "ease": "out"}, 13: {}, 20: {"rh": (3, 21.5, -10), "lean": 14, "nod": -2, "twist": -6}, 32: {"rh": (2.8, 21.8, -10.4)}, 38: {"rh": (6, 17.5, -7), "lean": 6, "twist": 0}, 43: {"nod": 14, "lean": 12}, 50: dict(STALL, nod=0)}),
    "buy": play(50, {**STAND, "rh": (7, 13.5, -2.5)}, {0: {}, 7: {"rh": (3.5, 20, -9), "lean": 8, "ease": "out"}, 14: {}, 20: {"rh": (5, 18, -6)}, 27: {"rh": (3, 21.6, -10), "lean": 12, "twist": -8, "ease": "out"}, 32: {}, 38: {"rh": (4.6, 18, -6), "lean": 3, "twist": 0, "nod": 6}, 44: {"nod": 10, "lean": 7}, 50: {"rh": (4.6, 18, -6), "nod": 0, "lean": 2}}),
    "browse": play(90, {**STAND, "rh": (7, 13.5, -2.5), "lean": 12, "nod": 14}, {0: {}, 18: {"rh": (2, 23.4, -6), "turn": 12, "lean": 7, "ease": "out"}, 42: {"turn": -14, "tilt": 5}, 54: {"rh": (3.6, 19, -10), "lean": 15, "turn": -6, "tilt": 0, "ease": "out"}, 66: {}, 78: {"rh": (7, 13.5, -2.5), "turn": 4}}, True, breathe(2, 0.5)),
    "browse_2": play(80, {**STAND, "rh": (3, 14, 4), "lh": (-3, 14, 4), "r_roll": 12, "l_roll": 12, "lean": 14, "nod": 10}, {0: {}, 26: {"turn": 20}, 52: {"turn": -18, "lean": 18}}, True, breathe(2, 0.5)),
    # Somebody who brings what was ordered. Each mug goes from one place to the other at its own time
    "tray_idle": play(80, TRAY_LOW, {0: {}, 24: {"turn": 20, "sway": 2}, 50: {"turn": -18, "sway": -2}}, True, breathe(2, 0.7)),
    "take_order": play(50, {**STAND, "rh": (7.6, 14, -2), "w": (0, 0, 78)}, {0: {}, 8: {"lean": 14, "nod": -4, "tilt": 6, "lh": (-3.4, 19, -7), "ease": "out"}, 16: {"nod": 10}, 20: {"nod": -4}, 30: {"tilt": -4}, 36: {"nod": 12}, 40: {"nod": -2}, 50: {"lean": 0, "nod": 0, "tilt": 0, "lh": (-7, 13.5, -2.5)}}),
    "load": play(40, {**STAND, "rh": (6.4, 18.6, -6.4)}, {0: {}, **hand_over((-3, 17, -10.4), (1.6, 20.4, -8), 6), 40: {"lh": (-7, 13.5, -2.5), "rh": (10.6, 24.4, -6.4), "lean": 0, "twist": 0, "nod": 0}}),
    "serve": play(48, {**STAND, "rh": (10.6, 24.4, -6.4)}, {0: {}, **hand_over((1.8, 21.6, -7.6), (-2.6, 16.8, -10.6), 6, {"rh": (7, 20, -6.4)}), 42: {"lh": (-7, 15, -4), "rh": (7.4, 18, -4), "lean": 15, "nod": 12, "twist": 0}, 48: {"lh": (-7, 13.5, -2.5), "rh": (7.6, 14, -2), "w": (0, 0, 78), "lean": 0, "nod": 0}}),
    # At the barrel: one hand on the tap, and the mug below it
    "pour": play(60, {**STALL, "lean": 2, "rh": (5, 16, -6), "lh": (-6, 15, -4)}, {0: {}, 10: {"lean": 30, "nod": -4, "rh": (1.2, 14.6, -9), "lh": (-1.8, 18.4, -9), "l_hip": 30, "l_knee": 44, "r_hip": 16, "r_knee": 44, "ease": "out"}, 14: {"lh": (-1.4, 17, -9.4)}, 30: {"tilt": 5}, 44: {"tilt": -3}, 47: {"lh": (-1.8, 18.4, -9), "tilt": 0}, 60: {"lean": 2, "nod": 0, "rh": (4.6, 18.4, -7), "lh": (-6, 15, -4), "l_hip": 0, "l_knee": 0, "r_hip": 0, "r_knee": 0}}),
    "wipe": play(36, {**STALL, "lean": 17, "nod": 4}, {0: {"rh": (7.4, 16.4, -7.6), "twist": 8}, 9: {"rh": (3, 16.4, -9.4), "twist": -4}, 18: {"rh": (-1.4, 16.4, -8.2), "twist": -12}, 27: {"rh": (3, 16.4, -6.6), "twist": -2}}, True, breathe(1, 0.3)),
    # "Over here!"
    "sit_call": play(36, {**SEAT, "lean": 0, "nod": -6}, {0: {"lh": (-8.4, 29.5, -3.4)}, 9: {"lh": (-5.6, 31, -3.6), "sway": 3}, 18: {"lh": (-8.4, 29.5, -3.4)}, 27: {"lh": (-5.8, 31, -3.6), "sway": 1}}, True, breathe(1, 0.5)),
    "call": play(36, {**STAND, "lean": -2, "nod": -6}, {0: {"lh": (-8.4, 29.5, -3.4)}, 9: {"lh": (-5.6, 31, -3.6), "sway": 3}, 18: {"lh": (-8.4, 29.5, -3.4)}, 27: {"lh": (-5.8, 31, -3.6), "sway": 1}}, True, breathe(1, 0.5)),

    # A lute, which hangs in front of the belly
    "strum": play(32, {"held": 0, "l_leg_out": 5, "r_leg_out": 5, "lh": (-9.5, 20.6, -5.4), "rh": (3.6, 17.2, -5.6), "lean": -2, "tilt": -5}, {0: {}, 3: {"rh": (3.8, 15, -5.6)}, 8: {"rh": (3.6, 17.2, -5.6), "sway": 2}, 11: {"rh": (3.8, 15, -5.6)}, 14: {"rh": (3.6, 17.2, -5.6), "lh": (-8.4, 20, -5.6)}, 17: {"rh": (3.8, 15, -5.6)}, 22: {"rh": (3.6, 17.2, -5.6), "sway": -2, "tilt": 3}, 26: {"rh": (3.8, 15, -5.6)}}, True, breathe(2, 1)),
    "strum_2": play(36, {"held": 0, "l_leg_out": 6, "r_leg_out": 6, "lh": (-9.5, 20.6, -5.4), "rh": (3.6, 17.2, -5.6), "lean": -5, "nod": -10}, {0: {"l_knee": 16, "l_hip": 8}, 4: {"rh": (3.8, 15, -5.6)}, 9: {"rh": (3.6, 17.2, -5.6), "l_knee": 2, "l_hip": 1, "tilt": 8}, 13: {"rh": (3.8, 15, -5.6)}, 18: {"rh": (3.6, 17.2, -5.6), "l_knee": 16, "l_hip": 8, "lh": (-8.2, 20, -5.6)}, 22: {"rh": (3.8, 15, -5.6)}, 27: {"rh": (3.6, 17.2, -5.6), "l_knee": 2, "l_hip": 1, "tilt": -8}, 31: {"rh": (3.8, 15, -5.6)}}, True, breathe(2, 1)),
    # Grabs whatever is there, and throws it
    "toss": play(18, {**LEGS, **MUG, "hips": 14, "twist": 16, "lean": 6, "rh": (6, 17, -5), "lh": (-5, 19, -6)}, {0: {}, 5: {"rh": (8.4, 27, 4), "twist": 50, "hips": 30, "lean": -10, "lh": (-5, 23, -8), "ease": "out"}, 8: {"rh": (2, 25, -10.4), "twist": -24, "hips": -4, "lean": 20, "l_hip": 36, "l_knee": 32, "ease": "in"}, 11: {"rh": (-3, 17, -9), "twist": -34, "ease": "out"}, 18: {**LEGS, "rh": (6, 17, -5), "lh": (-5, 19, -6), "twist": 16, "hips": 14, "lean": 6}}),

    # On a horse
    "ride_horse": play(16, {**SADDLE, **REINS}, {0: {}}, True, bob(1, 0.7)),
    "ride_horse_2": play(16, {**SADDLE, **REINS, "lean": 10, "rh": (6.6, 14.5, -3)}, {0: {}}, True, bob(1, 0.7)),
    # With the reins, on the seat of a cart
    "drive": play(60, {**SEAT, "held": 0, "lean": 7, "lh": (-2.4, 16.8, -7.6), "rh": (2.4, 16.8, -7.6)}, {0: {}, 22: {"turn": 9, "sway": 1}, 44: {"turn": -9, "sway": -1}}, True, breathe(2, 0.7)),
    "blade_mount": play(12, {**SADDLE, "lean": 12, "lh": (-3.5, 18.5, -7.5), "rh": (8.6, 26, -2), "w": (92, 14, 0)}, {0: {}}, True, bob(1, 1)),
    "pole_mount": play(12, {**SADDLE, "lean": 18, "twist": 16, "lh": (-2.6, 17.6, -7.5), "rh": (7.4, 17.6, -2.6), "w": (-5, -3, 0), "two": 0}, {0: {}}, True, bob(1, 1)),
    "mount": play(12, {**SADDLE, "lean": 14, "lh": (-3.5, 18.5, -7.5), "rh": (8.6, 25, -2), "w": (80, 14, 0), "two": 0}, {0: {}}, True, bob(1, 1)),
    "blade_mount_hit": play(16, {**SADDLE, "lean": 12, "lh": (-3.5, 18.5, -7.5), "rh": (8.6, 26, -2), "w": (92, 14, 0)}, {0: {}, 3: {"rh": (8.8, 27, 3), "w": (120, 30, -20), "twist": 36, "ease": "out"}, 7: {"rh": (7, 15.6, -7), "w": (-22, 20, -30), "twist": -18, "lean": 24, "sway": -10, "ease": "in"}, 10: {"rh": (8.6, 15, 2), "w": (-40, 110, -40), "twist": 30}, 16: {"rh": (8.6, 26, -2), "w": (92, 14, 0), "twist": 0, "lean": 12, "sway": 0}}),
    "pole_mount_hit": play(16, {**SADDLE, "lean": 18, "twist": 16, "lh": (-2.6, 17.6, -7.5), "rh": (7.4, 17.6, -2.6), "w": (-5, -3, 0), "two": 0}, {0: {}, 3: {"rh": (7.6, 18, 2), "twist": 34, "ease": "out"}, 7: {"rh": (5.6, 17.6, -8.8), "w": (-8, -2, 0), "twist": -14, "lean": 26, "ease": "in"}, 9: {"rh": (6, 18, -5), "ease": "out"}, 16: {"rh": (7.4, 17.6, -2.6), "twist": 16, "lean": 18, "w": (-5, -3, 0)}}),
    "mount_hit": play(16, {**SADDLE, "lean": 14, "lh": (-3.5, 18.5, -7.5), "rh": (8.6, 25, -2), "w": (80, 14, 0), "two": 0}, {0: {}, 3: {"rh": (8.8, 27, 3), "w": (120, 30, -20), "twist": 36, "ease": "out"}, 7: {"rh": (7, 15.6, -7), "w": (-22, 20, -30), "twist": -18, "lean": 24, "sway": -10, "ease": "in"}, 10: {"rh": (8.6, 15, 2), "w": (-40, 110, -40), "twist": 30}, 16: {"rh": (8.6, 25, -2), "w": (80, 14, 0), "twist": 0, "lean": 14, "sway": 0}}),

    # A staff. Whatever comes out of it does at tick 16
    "staff_ready": play(44, STAFF, {0: {}, 14: {"w": (84, 10, 0), "lh": (-5.4, 18, -6.4)}, 30: {"w": (77, -8, 0), "sway": 1.5}}, True, breathe(2, 0.8)),
    "staff_shoot": play(28, STAFF, {0: {}, 6: {"rh": (7.6, 23, 0), "w": (96, 20, 0), "twist": 44, "hips": 28, "lean": -6, "lh": (-3.5, 23, -8), "ease": "out"}, 12: {"rh": (7.8, 24, 1.4), "w": (100, 24, 0), "lean": -9, "lift": 0.3}, 16: {"rh": (2.6, 22.4, -9.6), "w": (18, -4, 0), "twist": -20, "hips": -2, "lean": 16, "l_hip": 36, "l_knee": 30, "r_hip": -24, "lh": (-8.6, 18, 0), "lift": 0, "ease": "in"}, 21: {}, 28: dict(STAFF)}),
    "staff_shoot_2": play(28, STAFF, {0: {}, 8: {"rh": (6, 29.5, -4), "w": (90, 0, 0), "lh": (-7, 28.5, -3.5), "lean": -10, "nod": -16, "twist": 0, "hips": 0, "ease": "out"}, 13: {"rh": (6, 30.4, -3.6), "lh": (-8, 29.5, -3), "lean": -13, "lift": 0.8}, 16: {"rh": (6, 21.5, -8.6), "w": (82, 0, 0), "lh": (-7, 19, -7.6), "lean": 14, "nod": 2, "l_hip": 34, "l_knee": 36, "r_knee": 30, "lift": 0, "ease": "in"}, 22: {}, 28: dict(STAFF, nod=0)}),
    "staff_shoot_3": play(28, STAFF, {0: {}, 7: {"lh": (-2, 24, -8), "rh": (7.6, 18, -4), "twist": -6, "hips": 0, "lean": 2, "ease": "out"}, 12: {"lh": (-7.6, 23, -7), "twist": -24}, 16: {"lh": (-2.6, 23.4, -10.4), "twist": 20, "lean": 13, "l_hip": 32, "l_knee": 28, "ease": "in"}, 21: {}, 28: dict(STAFF)}),
    "staff_attack": play(16, {**STAFF}, {0: {}, 4: {"rh": (7, 23, 1), "w": (100, 40, -40), "twist": 46, "lean": -2, "ease": "out"}, 7: {"rh": (0, 20, -9.6), "w": (4, -30, -60), "twist": -24, "lean": 15, "l_hip": 32, "l_knee": 28, "ease": "in"}, 9: {"rh": (-4, 18, -7), "w": (-10, -80, -70), "twist": -40, "ease": "out"}, 16: dict(STAFF)}),
    "staff_block": play(14, STAFF, {0: {}, 4: {"rh": (3.4, 22, -8.6), "w": (88, 0, 0), "lh": (-3, 23, -9), "lean": 8, "twist": 4, "l_knee": 30, "l_hip": 28, "ease": "out"}, 6: {"lean": -5, "ease": "out"}, 10: {"lean": 5}, 14: dict(STAFF)}),
    # Solid ice from head to toe
    "frozen": play(20, {**LEGS, "held": 0, "lean": -8, "nod": -6, "rh": (6, 24, -7.4), "lh": (-7.4, 21.5, -6.4), "r_roll": 12, "l_roll": 12}, {0: {}}, True, None),

    # Something huge. What it does lands at tick 18
    "giant_ready": play(60, GIANT, {0: {}, 20: {"sway": 4, "turn": 14, "rh": (9.6, 15.2, -3.4)}, 42: {"sway": -4, "turn": -12, "lh": (-9.8, 16.2, -3.4)}}, True, breathe(2, 1.6)),
    "giant_attack": play(38, GIANT, {0: {}, 10: {"rh": (5, 30.6, 1), "lh": (-2.5, 30.4, 1), "w": (132, 0, 0), "lean": -18, "nod": -8, "twist": 0, "hips": 0, "l_hip": 6, "l_knee": 20, "ease": "out"}, 14: {"lean": -21, "lift": 0.6}, 18: {"rh": (1.6, 15.6, -9), "lh": (-1.6, 15.8, -9), "w": (-26, 0, 0), "lean": 42, "nod": -18, "l_hip": 54, "l_knee": 62, "r_hip": 8, "r_knee": 54, "lift": 0, "ease": "in"}, 25: {}, 38: dict(GIANT)}),
    "giant_attack_2": play(38, GIANT, {0: {}, 11: {"rh": (9, 20, 4), "w": (10, 120, -80), "twist": 66, "hips": 44, "lean": 8, "lh": (-3, 20, -9), "ease": "out"}, 14: {}, 18: {"rh": (1, 17.5, -9.6), "w": (-8, -4, -84), "twist": -10, "hips": 0, "lean": 24, "lh": (-9, 17, -3), "l_hip": 34, "l_knee": 40, "ease": "in"}, 21.5: {"rh": (-7.6, 18.5, -5), "w": (-2, -100, -88), "twist": -62, "hips": -30, "ease": "out"}, 27: {}, 38: dict(GIANT)}),
    # A kick
    "giant_attack_3": play(38, GIANT, {0: {}, 11: {"r_hip": -34, "r_knee": 74, "l_hip": 10, "l_knee": 20, "lean": 12, "twist": -14, "rh": (10, 18, 0), "lh": (-9, 19, -7), "ease": "out"}, 14: {}, 18: {"r_hip": 78, "r_knee": 10, "lean": -14, "twist": 16, "lh": (-9.6, 18, 2), "nod": 6, "ease": "in"}, 22: {}, 38: dict(GIANT, nod=-6)}),
    "roar": play(56, GIANT, {0: {}, 10: {"lean": 34, "nod": 10, "rh": (6, 14, -7), "lh": (-6, 14, -7), "l_knee": 44, "l_hip": 36, "r_knee": 44, "ease": "out"}, 18: {"lean": -16, "nod": -26, "rh": (13.6, 21, -1), "lh": (-13.6, 21, -1), "w": (30, 60, 0), "l_hip": 14, "l_knee": 16, "r_hip": -4, "r_knee": 16, "twist": 0, "hips": 0, "ease": "out"}, 22: {"turn": 7}, 26: {"turn": -7}, 30: {"turn": 7}, 34: {"turn": -6}, 38: {"turn": 5, "lean": -14}, 44: {"turn": 0}, 56: dict(GIANT)}),
    "giant_hurt": play(20, GIANT, {0: {}, 4: {"lean": -6, "sway": -10, "twist": -22, "nod": -14, "lh": (-4, 21, -8), "ease": "out"}, 10: {"lean": 22, "sway": -4, "nod": 8}, 20: dict(GIANT, sway=0)}),
    # Down on its knees, and then flat on the face: the ground shakes at tick 34
    "giant_fall": play(50, GIANT, {0: {}, 6: {"lean": -14, "nod": -22, "rh": (11, 24, -5), "lh": (-11, 24, -5), "ease": "out"}, 16: {"l_hip": 34, "l_knee": 104, "r_hip": 10, "r_knee": 92, "lean": 24, "nod": 22, "fall": 6, "rh": (9, 15, -4), "lh": (-9, 15, -4), "twist": 0, "hips": 0, "ease": "in"}, 24: {"sway": 5, "lean": 16}, 34: {"fall": 88, "slide": 5, "lean": 0, "sway": 0, "rh": (9, 28.5, -1.8), "lh": (-12.5, 17, -1.2), "r_hip": -2, "r_knee": 4, "l_hip": 4, "l_knee": 18, "r_leg_out": 10, "l_leg_out": 16, "nod": -6, "turn": 58, "w": (58, 90, 0), "ease": "in"}, 37: {"lift": 0.9, "ease": "out"}, 40: {"lift": 0, "ease": "in"}, 50: {}}),
}

CARRY = {
    "tray_walk": {**STAND, "rh": (10.6, 24.4, -6.4), "lh": (-7, 13.5, -2.5), "lean": 1}, "tray_empty": {**STAND, "rh": (7.6, 14, -1.5), "w": (0, 0, 78), "lh": (-7, 13.5, -2.5), "lean": 3},
    "staff_step": {**STAFF, "hips": 8, "twist": 10, "w": (72, 0, 0)}, "staff_charge": {**STAFF, "hips": 0, "twist": 8, "lean": 15, "rh": (7, 18, -4), "w": (40, -10, 0), "lh": (-6, 17.5, -5)},
    "giant_step": {**GIANT, "lean": 15, "rh": (9.6, 14.6, -3.4), "w": (-20, 10, 0)}, "giant_charge": {**GIANT, "lean": 24, "rh": (9.6, 18, -3), "w": (44, 20, 0), "lh": (-9.6, 17, -5)},
    "scared_back": {**STAND, "lean": -5},
}
del CARRY["scared_back"]
