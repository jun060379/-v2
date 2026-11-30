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

# ---- 삼재검법 (三才劍法), 양손 쥐기: 검은 오른손, 왼손은 매 장면 오른손 옆 손잡이에 붙임 (motionlib.two_hand 로 왼팔 자동 계산)
# 손목(right_item) X: + 면 칼끝이 내려감, - 면 올라감. Y·Z 는 칼날 축으로 굴리는 것이라 거의 차이 없음.
# 양손 대기 팔([-45,0,-45])에서 실측: 0 = 대각선 위, 30 = 정면에서 살짝 아래 → 20 이 정면 겨눔
from motionlib import two_hand

WRIST = {"rot": [20, 0, 0]}
WRIST_THRUST = {"rot": [25, 0, 0]}


def grip(right_rot, fold, wrist=None):
    """오른팔 각도로 양손 쥔 두 팔 포즈를 만든다"""
    left, err = two_hand(right_rot, fold)
    if err > 2.0:
        print(f"  경고: 왼손이 손잡이에서 {err:.1f}픽셀 떨어짐 (오른팔 {right_rot}, 접힘 {fold})")
    return {"right_arm": {"rot": list(right_rot), "pos": [0, 0, 0], "bend": fold}, "left_arm": {**left, "pos": [0, 0, 0]},
            "right_item": wrist or WRIST}


SWORD_READY = {
    "body": {"rot": [0, R(10), 0]}, "torso": {"rot": [0, R(4), 0]},
    **grip([-45, 0, -45], 5),
    "right_leg": {"rot": [-18, 0, 3], "bend": 22},
    "left_leg": {"rot": [15, 0, -3], "bend": 26},
}

# 세로베기(천): 두 손으로 머리 위로 들어 칼끝을 뒤로 넘겼다가, 내딛으며 내려 벤다
vertical = [
    (0.00, SWORD_READY),
    (0.16, {"body": {"rot": [-6, R(6), 0]}, "right_arm": {"rot": [-178, 0, 26], "bend": 5},
            "left_arm": {"rot": [-178, 0, -26], "bend": 5}, "right_item": {"rot": [45, 0, 0]},
            # 머리 위는 두 팔 대칭으로 곧게 (자동 계산 쓰지 않음). 손목 45 = 칼끝이 머리 뒤로 넘어감 (실측)
            "right_leg": {"rot": [-12, 0, 3], "bend": 18}}),
    (0.26, {"body": {"rot": [15, R(12), 0]}, **grip([-50, 0, -40], 0),
            "right_leg": {"rot": [-32, 0, 3], "bend": 45}, "left_leg": {"rot": [22, 0, -3], "bend": 15}}),
    (0.34, {"body": {"rot": [18, R(14), 0]}, **grip([-28, 0, -42], 15)}),
    (0.60, SWORD_READY),
]

# 가로베기(지): 검을 오른쪽 어깨 옆에 수평으로 감았다가, 정면을 가로질러 왼쪽까지 크게 휩쓴다
# 손목 60: 팔을 앞으로 든 이 자세들에서 칼이 수평으로 눕는 값 (게임 화면 실측)
WRIST_FLAT = {"rot": [60, 0, 0]}
horizontal = [
    (0.00, SWORD_READY),
    (0.15, {"body": {"rot": [2, L(40), 0]}, "torso": {"rot": [0, L(12), 0]}, **grip([-80, 0, 0], 100, WRIST_FLAT),
            "right_leg": {"rot": [-14, 0, 3], "bend": 28}, "left_leg": {"rot": [12, 0, -3], "bend": 22}}),
    (0.26, {"body": {"rot": [6, R(20), 0]}, "torso": {"rot": [0, R(8), 0]}, **grip([-80, -35, 0], 5, WRIST_FLAT),
            "right_leg": {"rot": [-24, 0, 3], "bend": 32}, "left_leg": {"rot": [18, 0, -3], "bend": 24}}),
    (0.36, {"body": {"rot": [7, R(45), 0]}, "torso": {"rot": [0, R(15), 0]}, **grip([-75, -60, 0], 20, WRIST_FLAT)}),
    (0.60, SWORD_READY),
]

# 찌르기(인): 두 손으로 허리까지 당겼다가, 오른발을 크게 내딛으며 찌른다
thrust = [
    (0.00, SWORD_READY),
    (0.18, {"body": {"rot": [-5, R(5), 0]}, **grip([15, 0, -40], 80),
            "right_leg": {"rot": [-10, 0, 3], "bend": 35}, "left_leg": {"rot": [15, 0, -3], "bend": 35}}),
    (0.28, {"body": {"rot": [16, R(12), 0]}, **grip([-55, 0, -40], 0, WRIST_THRUST),
            "right_leg": {"rot": [-38, 0, 3], "bend": 55}, "left_leg": {"rot": [30, 0, -3], "bend": 5}}),
    (0.38, {"body": {"rot": [18, R(14), 0]}}),
    (0.70, SWORD_READY),
]

# 꽂기 시작은 양손 대기 자세에서
sheathe[0] = (0.00, {k: v for k, v in SWORD_READY.items() if k not in ("right_leg", "left_leg")})
sheathe[1] = (0.15, {**sheathe[1][1], "right_item": {"rot": [0, 0, 0]}})
# 뽑기 끝은 양손 대기 자세로 (0.32 이후)
draw.insert(3, (0.32, {k: v for k, v in SWORD_READY.items() if k not in ("right_leg", "left_leg")}))

write(sys.argv[1] if len(sys.argv) > 1 else OUT, {
    "samjae_vertical": build(vertical, 0.60),
    "samjae_horizontal": build(horizontal, 0.60),
    "samjae_thrust": build(thrust, 0.70),
    "sword_draw": build(draw, 0.45),
    "sword_sheathe": build(sheathe, 0.50),
})
