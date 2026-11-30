"""무공 없는 기본 초식 (막싸움). 훈련 안 된 사람: 자세는 높고, 동작은 크고 투박하게, 체중은 싣는다.
공용 함수·좌표 방향은 motionlib.py 참고. 팔다리 bend 값은 "접힌 정도"(0~150).
모든 초식은 같은 준비 자세(READY)에서 시작해 READY로 돌아온다 (이어 붙이기용).

역동감 원칙: 예비 동작(반대로 감기) → 골반(body)부터 돌며 체중 이동 → 타격 → 살짝 지나침(팔로스루) → 복귀.
회전 부호 (미리보기로 확인): body/torso Y 가 + 이면 정면이 캐릭터 오른쪽으로 돈다 = 왼쪽 어깨가 앞으로.
  → 오른손으로 칠 때는 Y 를 - 로. 헷갈리지 않게 R()/L() 로 쓴다.
팔 Z: 오른팔 + = 바깥(옆으로 들기), 왼팔 - = 바깥. 다리 Z 도 같음.
body Z: + 면 몸이 캐릭터 왼쪽으로 기울어짐. 다리 X·Z 는 바닥 기준 각도로 쓰면 body 기울기만큼 자동 보정됨.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from motionlib import build, write

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitysurvival/player_animations/brawl.json")


def R(deg):
    """오른쪽 어깨를 deg 만큼 앞으로 (Y 회전값)"""
    return -deg


def L(deg):
    """왼쪽 어깨를 deg 만큼 앞으로"""
    return deg


# 준비 자세: 왼발·왼어깨가 앞, 두 주먹은 턱 앞
READY = {
    "body": {"rot": [0, L(10), 0]},
    "torso": {"rot": [0, L(6), 0]},
    "right_arm": {"rot": [-45, 0, -10], "pos": [0, 0, 0], "bend": 110},
    "left_arm": {"rot": [-60, 0, 10], "pos": [0, 0, 0], "bend": 100},
    "right_leg": {"rot": [12, 0, 3], "bend": 15},
    "left_leg": {"rot": [-15, 0, -3], "bend": 15},
}

# 잽 (기본): 앞손으로 짧고 빠르게. 앞으로 살짝 쏠림
jab = [
    (0.00, READY),
    (0.07, {"body": {"rot": [2, L(4), 0]}, "left_arm": {"rot": [-50, 0, 12], "bend": 115}}),
    (0.14, {"body": {"rot": [7, L(22), 0]}, "torso": {"rot": [0, L(10), 0]},
            "left_arm": {"rot": [-92, -4, 0], "pos": [0, 0, -2], "bend": 0},
            "left_leg": {"rot": [-20, 0, -3], "bend": 22}}),
    (0.20, {"body": {"rot": [8, L(25), 0]}}),
    (0.32, {"body": {"rot": [3, L(14), 0]}, "left_arm": {"rot": [-70, 0, 10], "bend": 60}}),
    (0.50, READY),
]

# 스트레이트 (기본): 뒷손. 골반을 비틀며 뒷발로 밀어 체중을 싣는다
straight = [
    (0.00, READY),
    (0.12, {"body": {"rot": [-3, L(22), 0]}, "torso": {"rot": [0, L(10), 0]},
            "right_arm": {"rot": [-38, 0, -8], "pos": [0, 0, 1], "bend": 125},
            "right_leg": {"rot": [14, 0, 3], "bend": 30}}),
    (0.21, {"body": {"rot": [10, R(28), 0]}, "torso": {"rot": [0, R(14), 0]},
            "right_arm": {"rot": [-92, 4, 0], "pos": [0, 0, -3], "bend": 0},
            "left_arm": {"rot": [-30, 0, 14], "pos": [0, 0, 1], "bend": 125},
            "right_leg": {"rot": [26, 0, 3], "bend": 22}, "left_leg": {"rot": [-24, 0, -3], "bend": 32}}),
    (0.27, {"body": {"rot": [12, R(32), 0]}}),
    (0.42, {"body": {"rot": [4, R(10), 0]}, "right_arm": {"rot": [-70, 0, -5], "bend": 70}}),
    (0.60, READY),
]

# 훅 (기본): 뒷손. 팔을 옆으로 들어 팔꿈치를 90도로 접고, 골반부터 크게 돌려 옆에서 휘두른다
hook = [
    (0.00, READY),
    (0.15, {"body": {"rot": [0, L(30), 0]}, "torso": {"rot": [0, L(12), 0]},
            "right_arm": {"rot": [-20, 0, 45], "bend": 80},
            "right_leg": {"rot": [14, 0, 3], "bend": 32}, "left_leg": {"rot": [-15, 0, -3], "bend": 22}}),
    (0.25, {"body": {"rot": [6, R(35), 0]}, "torso": {"rot": [0, R(18), 0]},
            "right_arm": {"rot": [-20, 0, 85], "pos": [0, 0, -1], "bend": 95},
            "left_arm": {"rot": [-40, 0, 14], "bend": 120},
            "right_leg": {"rot": [18, 0, 3], "bend": 18}, "left_leg": {"rot": [-20, 0, -3], "bend": 30}}),
    (0.32, {"body": {"rot": [8, R(48), 0]}, "torso": {"rot": [0, R(24), 0]},
            "right_arm": {"rot": [-25, 0, 70], "bend": 100}}),
    (0.46, {"body": {"rot": [3, R(15), 0]}, "torso": {"rot": [0, 0, 0]}, "right_arm": {"rot": [-40, 0, 20], "bend": 105}}),
    (0.65, READY),
]

# 물러서며 잽 (기본): 뒤로 빠지며 웅크렸다가 앞손으로 견제
backjab = [
    (0.00, READY),
    (0.10, {"body": {"rot": [-6, L(8), 0]},
            "right_leg": {"rot": [20, 0, 3], "bend": 35}, "left_leg": {"rot": [-8, 0, -3], "bend": 30},
            "left_arm": {"rot": [-55, 0, 10], "bend": 110}}),
    (0.21, {"body": {"rot": [2, L(22), 0]}, "left_arm": {"rot": [-90, -5, 0], "pos": [0, 0, -2], "bend": 0},
            "right_leg": {"rot": [16, 0, 3], "bend": 22}, "left_leg": {"rot": [-18, 0, -3], "bend": 14}}),
    (0.35, {"body": {"rot": [-2, L(12), 0]}, "left_arm": {"rot": [-65, 0, 10], "bend": 70}}),
    (0.55, READY),
]

# 어퍼컷 (강화): 무릎을 깊게 굽히며 앞으로 숙였다가, 다리를 펴는 힘으로 앞손을 쳐 올린다
uppercut = [
    (0.00, READY),
    (0.18, {"body": {"rot": [16, R(18), 0]}, "torso": {"rot": [0, R(8), 0]},
            "left_arm": {"rot": [20, 0, 12], "bend": 100},
            "right_leg": {"rot": [22, 0, 3], "bend": 60}, "left_leg": {"rot": [-28, 0, -3], "bend": 70}}),
    (0.29, {"body": {"rot": [-8, L(28), 0]}, "torso": {"rot": [0, L(12), 0]},
            "left_arm": {"rot": [-80, 0, 4], "pos": [0, 0, -1], "bend": 115},
            "right_arm": {"rot": [-40, 0, -14], "bend": 120},
            "right_leg": {"rot": [10, 0, 3], "bend": 5}, "left_leg": {"rot": [-14, 0, -3], "bend": 6}}),
    (0.36, {"body": {"rot": [-11, L(32), 0]}, "left_arm": {"rot": [-100, 0, 4], "bend": 100}}),
    (0.52, {"body": {"rot": [-2, L(14), 0]}, "left_arm": {"rot": [-70, 0, 8], "bend": 90}}),
    (0.70, READY),
]

# 큰 주먹 (강화): 크게 뒤로 젖혀 감았다가, 한 발 내딛으며 온몸을 던진다
heavy = [
    (0.00, READY),
    (0.25, {"body": {"rot": [-8, L(40), 0]}, "torso": {"rot": [0, L(15), 0]},
            "right_arm": {"rot": [25, 0, -10], "pos": [0, 0, 2], "bend": 105},
            "left_arm": {"rot": [-75, 0, 18], "bend": 70},
            "right_leg": {"rot": [16, 0, 3], "bend": 42}, "left_leg": {"rot": [-8, 0, -3], "bend": 12}}),
    (0.36, {"body": {"rot": [16, R(38), 0]}, "torso": {"rot": [0, R(18), 0]},
            "right_arm": {"rot": [-95, 6, 0], "pos": [0, 0, -4], "bend": 0},
            "left_arm": {"rot": [-15, 0, 15], "pos": [0, 0, 2], "bend": 125},
            "right_leg": {"rot": [32, 0, 3], "bend": 15}, "left_leg": {"rot": [-38, 0, -3], "bend": 50}}),
    (0.44, {"body": {"rot": [19, R(44), 0]}}),
    (0.62, {"body": {"rot": [8, R(20), 0]}, "right_arm": {"rot": [-60, 0, -5], "bend": 60}}),
    (0.85, READY),
]

# 돌려차기 (종결): 앞발을 축으로 골반을 돌리며 뒷다리를 옆으로 휘둘러 찬다. 몸은 반대로 기울여 균형
roundhouse = [
    (0.00, READY),
    (0.12, {"body": {"rot": [-4, L(20), 0]}, "torso": {"rot": [0, L(8), 0]},
            "right_leg": {"rot": [-30, 0, 25], "bend": 100, "pivot": True}, "left_leg": {"rot": [-5, 0, -3], "bend": 22},
            "right_arm": {"rot": [-30, 0, -20], "bend": 110}, "left_arm": {"rot": [-55, 0, 25], "bend": 90}}),
    (0.22, {"body": {"rot": [-6, R(55), 18]}, "torso": {"rot": [0, L(10), 0]},
            "right_leg": {"rot": [-65, 0, 70], "bend": 5, "pivot": True}, "left_leg": {"rot": [0, 0, -3], "bend": 15},
            "right_arm": {"rot": [10, 0, 35], "bend": 40}, "left_arm": {"rot": [-70, 0, 30], "bend": 100}}),
    (0.30, {"body": {"rot": [-6, R(80), 16]}, "right_leg": {"rot": [-55, 0, 60], "bend": 30}}),
    (0.44, {"body": {"rot": [-2, R(40), 6]}, "right_leg": {"rot": [-30, 0, 25], "bend": 100, "pivot": False},
            "right_arm": {"rot": [-30, 0, -15], "bend": 110}, "left_arm": {"rot": [-55, 0, 15], "bend": 100}}),
    (0.62, READY),
]

write(sys.argv[1] if len(sys.argv) > 1 else OUT, {
    "brawl_jab": build(jab, 0.50),
    "brawl_straight": build(straight, 0.60),
    "brawl_hook": build(hook, 0.65),
    "brawl_uppercut": build(uppercut, 0.70),
    "brawl_heavy": build(heavy, 0.85),
    "brawl_backjab": build(backjab, 0.55),
    "brawl_roundhouse": build(roundhouse, 0.62),
})
