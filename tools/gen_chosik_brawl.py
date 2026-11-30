"""무공 없는 기본 초식 (막싸움). 몸통(torso) 비틀기는 작게 — 크게 돌리면 과해 보임. 훈련 안 된 사람: 자세는 높고, 동작은 크고 투박하게, 체중은 싣는다.
공용 함수·좌표 방향은 motionlib.py 참고. 팔다리 bend 값은 "접힌 정도"(0~150).
초식 하나 = 애니메이션 하나. 모든 초식은 같은 준비 자세(READY)에서 시작해 READY로 돌아온다 (이어 붙이기용).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from motionlib import build, write

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitysurvival/player_animations/brawl.json")

# 준비 자세: 왼발·왼어깨가 앞, 두 주먹은 턱 앞
READY = {
    "body": {"rot": [0, 0, 0]},
    "torso": {"rot": [0, -8, 0]},
    "right_arm": {"rot": [-45, 0, -10], "pos": [0, 0, 0], "bend": 110},
    "left_arm": {"rot": [-60, 0, 10], "pos": [0, 0, 0], "bend": 100},
    "right_leg": {"rot": [12, 0, 3], "bend": 15},
    "left_leg": {"rot": [-15, 0, -3], "bend": 15},
}

# 잽 (기본): 앞손으로 짧게
jab = [
    (0.00, READY),
    (0.08, {"torso": {"rot": [0, -6, 0]}, "left_arm": {"rot": [-55, 0, 10], "bend": 110}}),
    (0.16, {"torso": {"rot": [0, -16, 0]}, "left_arm": {"rot": [-90, -5, 0], "pos": [0, 0, -2], "bend": 0}}),
    (0.30, {}),
    (0.50, READY),
]

# 스트레이트 (기본): 뒷손으로 곧게, 뒷발로 밀며
straight = [
    (0.00, READY),
    (0.12, {"torso": {"rot": [0, -14, 0]}, "right_arm": {"rot": [-40, 0, -10], "bend": 120}}),
    (0.22, {"torso": {"rot": [0, 14, 0]},
            "right_arm": {"rot": [-90, 5, 0], "pos": [0, 0, -3], "bend": 0},
            "left_arm": {"rot": [-35, 0, 12], "pos": [0, 0, 1], "bend": 120},
            "right_leg": {"rot": [18, 0, 3], "bend": 10}, "left_leg": {"rot": [-22, 0, -3], "bend": 30}}),
    (0.40, {}),
    (0.60, READY),
]

# 훅 (기본): 뒷손을 옆으로 크게 휘두름. 팔을 옆으로 들고 팔꿈치를 접어 안쪽으로
hook = [
    (0.00, READY),
    (0.15, {"torso": {"rot": [0, -19, 0]}, "right_arm": {"rot": [-30, 0, 30], "bend": 80}}),
    (0.25, {"torso": {"rot": [0, 22, 0]},
            "right_arm": {"rot": [-80, 0, 80], "pos": [0, 0, -1], "bend": 90},
            "left_arm": {"rot": [-35, 0, 12], "bend": 120},
            "right_leg": {"rot": [15, 20, 3], "bend": 15}, "left_leg": {"rot": [-18, 0, -3], "bend": 25}}),
    (0.43, {}),
    (0.65, READY),
]

# 어퍼컷 (강화): 낮게 숙였다가 앞손으로 쳐 올림
uppercut = [
    (0.00, READY),
    (0.18, {"torso": {"rot": [0, 8, 0]}, "body": {"rot": [8, 0, 0]},
            "left_arm": {"rot": [15, 0, 10], "bend": 100},
            "right_leg": {"rot": [20, 0, 3], "bend": 45}, "left_leg": {"rot": [-25, 0, -3], "bend": 55}}),
    (0.30, {"torso": {"rot": [0, -16, 0]}, "body": {"rot": [-6, 0, 0]},
            "left_arm": {"rot": [-75, 0, 5], "pos": [0, 0, -1], "bend": 110},
            "right_leg": {"rot": [12, 0, 3], "bend": 5}, "left_leg": {"rot": [-15, 0, -3], "bend": 10}}),
    (0.50, {}),
    (0.70, READY),
]

# 큰 주먹 (강화): 크게 뒤로 젖혔다가 한 발 내딛으며 온몸으로
heavy = [
    (0.00, READY),
    (0.25, {"torso": {"rot": [0, -22, 0]}, "body": {"rot": [-5, 0, 0]},
            "right_arm": {"rot": [20, 0, -15], "pos": [0, 0, 1], "bend": 100},
            "right_leg": {"rot": [15, 0, 3], "bend": 35}, "left_leg": {"rot": [-10, 0, -3], "bend": 10}}),
    (0.36, {"torso": {"rot": [0, 22, 0]}, "body": {"rot": [8, 0, 0]},
            "right_arm": {"rot": [-95, 8, 0], "pos": [0, 0, -4], "bend": 0},
            "left_arm": {"rot": [-20, 0, 12], "pos": [0, 0, 1], "bend": 120},
            "right_leg": {"rot": [25, 0, 3], "bend": 5}, "left_leg": {"rot": [-35, 0, -3], "bend": 40}}),
    (0.60, {}),
    (0.85, READY),
]

# 물러서며 잽 (기본): 뒤로 한 발 빠지면서 앞손으로 견제
backjab = [
    (0.00, READY),
    (0.10, {"right_leg": {"rot": [18, 0, 3], "bend": 30}, "left_leg": {"rot": [-8, 0, -3], "bend": 30},
            "left_arm": {"rot": [-55, 0, 10], "bend": 110}}),
    (0.22, {"torso": {"rot": [0, -14, 0]}, "left_arm": {"rot": [-90, -5, 0], "pos": [0, 0, -2], "bend": 0},
            "right_leg": {"rot": [14, 0, 3], "bend": 18}, "left_leg": {"rot": [-18, 0, -3], "bend": 12}}),
    (0.36, {}),
    (0.55, READY),
]

# 밀어차기 (종결): 앞발 무릎을 접어 올렸다가 배를 걷어차 밀어냄
pushkick = [
    (0.00, READY),
    (0.25, {"body": {"rot": [-8, 0, 0]}, "torso": {"rot": [0, -3, 0]},
            "left_leg": {"rot": [-80, 0, -3], "bend": 110}, "right_leg": {"rot": [5, 0, 3], "bend": 15}}),
    (0.38, {"body": {"rot": [-15, 0, 0]},
            "left_leg": {"rot": [-85, 0, -3], "bend": 5},
            "right_arm": {"rot": [-30, 0, -15], "bend": 110}, "left_arm": {"rot": [-20, 0, 20], "bend": 90}}),
    (0.58, {}),
    (0.72, {"left_leg": {"rot": [-60, 0, -3], "bend": 90}, "body": {"rot": [-5, 0, 0]}}),
    (0.90, READY),
]

write(sys.argv[1] if len(sys.argv) > 1 else OUT, {
    "brawl_jab": build(jab, 0.50),
    "brawl_straight": build(straight, 0.60),
    "brawl_hook": build(hook, 0.65),
    "brawl_uppercut": build(uppercut, 0.70),
    "brawl_heavy": build(heavy, 0.85),
    "brawl_backjab": build(backjab, 0.55),
    "brawl_pushkick": build(pushkick, 0.90),
})
