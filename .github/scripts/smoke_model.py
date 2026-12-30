"""Makes a model with animations for the smoke test out of the Steve that comes with BBS."""
import json
import pathlib
import shutil
import sys

source = pathlib.Path(sys.argv[1]) / "src/client/resources/assets/bbs/assets/models/player/steve"
target = pathlib.Path(sys.argv[2]) / "config/bbs/assets/models/crowdtest/citizen"
target.mkdir(parents=True, exist_ok=True)

shutil.copy(source / "steve.png", target / "steve.png")

config = json.loads((source / "config.json").read_text())
config["procedural"] = False
config["texture"] = "assets:models/crowdtest/citizen/steve.png"
(target / "config.json").write_text(json.dumps(config))


def rotate(*frames):
    return {"rotate": [[time, "linear", x, 0, z] for time, x, z in frames]}


def swing(angle, half, arms=0):
    a = rotate((0, angle, 0), (half, -angle, 0), (half * 2, angle, 0))
    b = rotate((0, -angle, 0), (half, angle, 0), (half * 2, -angle, 0))
    up = rotate((0, arms, 0), (half, arms + 20, 0), (half * 2, arms, 0))
    parts = {"left_leg": a, "right_leg": b, "left_arm": up if arms else b, "right_arm": up if arms else a}
    return {"duration": half * 2, "groups": parts}


model = json.loads((source / "steve.bbs.json").read_text())
model["animations"] = {
    "animation.citizen.idle": {"duration": 2, "groups": {"left_arm": rotate((0, 0, 4), (1, 0, 9), (2, 0, 4)), "right_arm": rotate((0, 0, -4), (1, 0, -9), (2, 0, -4))}},
    "animation.citizen.walk": swing(32, 0.4),
    "animation.citizen.run": swing(55, 0.25),
    "animation.citizen.talk": {"duration": 1, "groups": {"right_arm": rotate((0, 80, 0), (0.5, 110, 0), (1, 80, 0))}},
    "animation.citizen.panic": swing(55, 0.25, 170),
    "animation.citizen.cheer": {"duration": 0.6, "groups": {"left_arm": rotate((0, 150, 0), (0.3, 178, 0), (0.6, 150, 0)), "right_arm": rotate((0, 178, 0), (0.3, 150, 0), (0.6, 178, 0))}},
}
(target / "citizen.bbs.json").write_text(json.dumps(model))
