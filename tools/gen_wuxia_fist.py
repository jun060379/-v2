"""무협 맨손 3연타 (보관용 — 지금은 초식 시스템으로 대체). 공용 함수는 motionlib.py"""
import os
import sys
sys.path.insert(0, os.path.dirname(__file__))
from motionlib import build, mirror, write

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitysurvival/player_animations/wuxia_fist.json")

READY = {
    "body": {"pos": [0, -0.8, 0], "rot": [0, 0, 0]},
    "torso": {"rot": [0, -12, 0]},
    "head": {"rot": [0, 0, 0]},
    "right_arm": {"rot": [15, 0, 8], "pos": [0, 0, 1], "bend": 85},
    "left_arm": {"rot": [-60, -15, -5], "pos": [0, 0, -1], "bend": 55},
    "right_leg": {"rot": [10, 0, 4], "bend": 30},
    "left_leg": {"rot": [-30, 0, -3], "bend": 45},
}


# 1타: 오른손 직권
fist1 = [
    (0.00, READY),
    (0.15, {"torso": {"rot": [0, -28, 0]}, "right_arm": {"rot": [28, 0, 8], "pos": [0, 0, 2]},
            "body": {"pos": [0, -1, 1]}}),
    (0.22, {"torso": {"rot": [0, 22, 0]},
            "right_arm": {"rot": [-90, 6, 0], "pos": [0, 0, -3], "bend": 0},
            "left_arm": {"rot": [22, 0, -10], "pos": [0, 0, 2], "bend": 100},
            "body": {"pos": [0, -1.5, -2]},
            "right_leg": {"rot": [22, 0, 4], "bend": 15}, "left_leg": {"rot": [-42, 0, -3], "bend": 55}}),
    (0.42, {}),
    (0.60, READY),
]

# 2타: 왼손 직권 (1타 좌우 반전)
fist2 = [(t, mirror(p)) for t, p in fist1]

# 3타: 쌍장 (두 손바닥으로 밀기) — 더 낮게, 더 오래 버팀
fist3 = [
    (0.00, READY),
    (0.22, {"torso": {"rot": [0, 0, 0]},
            "right_arm": {"rot": [30, 0, 15], "pos": [0, 0, 2], "bend": 100},
            "left_arm": {"rot": [30, 0, -15], "pos": [0, 0, 2], "bend": 100},
            "body": {"pos": [0, -1, 1], "rot": [-4, 0, 0]}}),
    (0.32, {"right_arm": {"rot": [-85, 10, 0], "pos": [1, 0, -3], "bend": 10},
            "left_arm": {"rot": [-85, -10, 0], "pos": [-1, 0, -3], "bend": 10},
            "body": {"pos": [0, -2, -3], "rot": [10, 0, 0]},
            "right_leg": {"rot": [28, 0, 6], "bend": 20}, "left_leg": {"rot": [-50, 0, -4], "bend": 70}}),
    (0.62, {}),
    (0.85, READY),
]

write(sys.argv[1] if len(sys.argv) > 1 else OUT, {
    "wuxia_fist_1": build(fist1, 0.60),
    "wuxia_fist_2": build(fist2, 0.60),
    "wuxia_fist_3": build(fist3, 0.85),
})
