"""검 뽑기·꽂기 모션. 검은 왼쪽 허리 검집. 공용 함수·좌표는 motionlib.py, 회전 부호는 gen_chosik_brawl.py 설명 참고.
뽑기: 0.2초(4틱)에 검이 손으로 옮겨감 / 꽂기: 0.3초(6틱)에 검집으로 (SwordState 의 DRAW_SWAP/SHEATHE_SWAP 과 맞출 것)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from motionlib import build, write

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitysurvival/player_animations/sword.json")
R = lambda d: -d
L = lambda d: d

draw = [
    (0.00, {"body": {"rot": [0, 0, 0]}, "torso": {"rot": [0, 0, 0]},
            "right_arm": {"rot": [0, 0, 5], "bend": 10}, "left_arm": {"rot": [0, 0, -5], "bend": 10}}),
    (0.12, {"body": {"rot": [4, L(12), 0]}, "torso": {"rot": [0, L(6), 0]},
            "right_arm": {"rot": [-28, 0, -48], "bend": 45}, "left_arm": {"rot": [-12, 0, 10], "bend": 35}}),
    (0.22, {"body": {"rot": [2, R(14), 0]}, "torso": {"rot": [0, R(8), 0]},
            "right_arm": {"rot": [-80, 0, 28], "bend": 12}, "left_arm": {"rot": [-5, 0, 8], "bend": 25}}),
    (0.32, {"body": {"rot": [0, R(6), 0]}, "torso": {"rot": [0, 0, 0]},
            "right_arm": {"rot": [-55, 0, 6], "bend": 28}, "left_arm": {"rot": [-30, 0, 10], "bend": 60}}),
    (0.45, {}),
]

sheathe = [
    (0.00, {"body": {"rot": [0, 0, 0]}, "torso": {"rot": [0, 0, 0]},
            "right_arm": {"rot": [-55, 0, 6], "bend": 28}, "left_arm": {"rot": [-30, 0, 10], "bend": 60}}),
    (0.15, {"body": {"rot": [3, L(12), 0]}, "torso": {"rot": [0, L(6), 0]},
            "right_arm": {"rot": [-45, 0, -42], "bend": 55}, "left_arm": {"rot": [-14, 0, 12], "bend": 35}}),
    (0.30, {"body": {"rot": [4, L(14), 0]},
            "right_arm": {"rot": [-18, 0, -42], "bend": 45}}),
    (0.50, {"body": {"rot": [0, 0, 0]}, "torso": {"rot": [0, 0, 0]},
            "right_arm": {"rot": [0, 0, 5], "bend": 10}, "left_arm": {"rot": [0, 0, -5], "bend": 10}}),
]

write(sys.argv[1] if len(sys.argv) > 1 else OUT, {
    "sword_draw": build(draw, 0.45),
    "sword_sheathe": build(sheathe, 0.50),
})
