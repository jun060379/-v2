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
    (0.32, {"body": {"rot": [0, R(15), 0]}, "torso": {"rot": [0, R(5), 0]},
            "right_arm": {"rot": [-35, 0, 2], "bend": 5}, "left_arm": {"rot": [-50, 0, 15], "bend": 100}}),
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

# ---- 삼재검법 (三才劍法): 검 오른손. 팔을 내리면 칼끝이 앞, 팔을 들수록 칼끝이 위로 선다 (바닐라 쥐는 자세 기준)
# 검 대기: 오른발·오른어깨 앞, 칼끝으로 상대를 겨눔, 왼손 검지는 가슴 앞
SWORD_READY = {
    "body": {"rot": [0, R(15), 0]}, "torso": {"rot": [0, R(5), 0]},
    "right_arm": {"rot": [-35, 0, 2], "pos": [0, 0, 0], "bend": 5},
    "left_arm": {"rot": [-50, 0, 15], "pos": [0, 0, 0], "bend": 100},
    "right_leg": {"rot": [-18, 0, 3], "bend": 20},
    "left_leg": {"rot": [15, 0, -3], "bend": 25},
}

# 세로베기(천): 머리 위로 들어 칼끝을 뒤로 넘겼다가 내려 벤다
vertical = [
    (0.00, SWORD_READY),
    (0.16, {"body": {"rot": [-6, R(8), 0]}, "right_arm": {"rot": [-165, 0, 5], "bend": 30},
            "left_arm": {"rot": [-40, 0, 15], "bend": 90}, "right_leg": {"rot": [-12, 0, 3], "bend": 15}}),
    (0.26, {"body": {"rot": [14, R(20), 0]}, "torso": {"rot": [0, R(8), 0]},
            "right_arm": {"rot": [-40, 0, 0], "bend": 0}, "left_arm": {"rot": [-20, 0, 20], "bend": 60},
            "right_leg": {"rot": [-32, 0, 3], "bend": 45}, "left_leg": {"rot": [22, 0, -3], "bend": 15}}),
    (0.34, {"body": {"rot": [17, R(22), 0]}, "right_arm": {"rot": [-15, 0, 0], "bend": 0}}),
    (0.60, SWORD_READY),
]

# 가로베기(지): 왼쪽으로 감았다가 몸을 돌리며 오른쪽으로 휩쓴다 (팔을 옆으로 벌려 칼끝을 수평으로)
horizontal = [
    (0.00, SWORD_READY),
    (0.15, {"body": {"rot": [4, R(30), 0]}, "torso": {"rot": [0, R(10), 0]},
            "right_arm": {"rot": [-30, 0, -50], "bend": 45}, "left_arm": {"rot": [-30, 0, 20], "bend": 80}}),
    (0.26, {"body": {"rot": [6, L(25), 0]}, "torso": {"rot": [0, L(12), 0]},
            "right_arm": {"rot": [-12, 0, 82], "bend": 3}, "left_arm": {"rot": [-60, 0, -20], "bend": 100},
            "right_leg": {"rot": [-22, 0, 3], "bend": 30}, "left_leg": {"rot": [18, 0, -3], "bend": 25}}),
    (0.34, {"body": {"rot": [6, L(34), 0]}, "right_arm": {"rot": [-10, 0, 92], "bend": 3}}),
    (0.60, SWORD_READY),
]

# 찌르기(인): 검을 허리로 당겼다가 오른발을 크게 내딛으며 뻗는다
thrust = [
    (0.00, SWORD_READY),
    (0.18, {"body": {"rot": [-5, L(15), 0]}, "torso": {"rot": [0, L(5), 0]},
            "right_arm": {"rot": [15, 0, 10], "pos": [0, 0, 1], "bend": 70}, "left_arm": {"rot": [-60, 0, 20], "bend": 90},
            "right_leg": {"rot": [-10, 0, 3], "bend": 35}, "left_leg": {"rot": [15, 0, -3], "bend": 35}}),
    (0.28, {"body": {"rot": [16, R(30), 0]}, "torso": {"rot": [0, R(10), 0]},
            "right_arm": {"rot": [-45, 0, 0], "pos": [0, 0, -3], "bend": 0}, "left_arm": {"rot": [-20, 0, -40], "bend": 30},
            "right_item": {"rot": [-60, 0, 0]},
            "right_leg": {"rot": [-38, 0, 3], "bend": 55}, "left_leg": {"rot": [30, 0, -3], "bend": 5}}),
    (0.38, {"body": {"rot": [18, R(32), 0]}}),
    (0.70, {**SWORD_READY, "right_item": {"rot": [0, 0, 0]}}),
]

write(sys.argv[1] if len(sys.argv) > 1 else OUT, {
    "samjae_vertical": build(vertical, 0.60),
    "samjae_horizontal": build(horizontal, 0.60),
    "samjae_thrust": build(thrust, 0.70),
    "sword_draw": build(draw, 0.45),
    "sword_sheathe": build(sheathe, 0.50),
})
