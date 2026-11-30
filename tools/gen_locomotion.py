"""기본 이동 모션. 반복: 대기, 걷기, 달리기, 웅크린 대기, 웅크려 걷기 / 한 번: 달리다 멈춤, 방향 전환.
공용 함수·좌표 방향은 motionlib.py. 다리 rot X는 바닥 기준 각도 (body 숙임은 자동 보정), bend는 접힌 정도.
머리(head)는 건드리지 않는다 → 시선은 원래대로 따라감.
게임에서는 실제 이동 속도에 맞춰 재생 속도를 조절한다 (기준 속도에서 1배).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from motionlib import build, mirror, write

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitysurvival/player_animations/locomotion.json")


def cycle(contact, passing, length, extra=None):
    """반 주기 포즈 두 개(디딤, 지나감)로 한 주기를 만든다. 뒤 반은 좌우 반전."""
    frames = [
        (0.0, contact),
        (length * 0.25, passing),
        (length * 0.5, mirror(contact)),
        (length * 0.75, mirror(passing)),
        (length, contact),
    ]
    if extra:
        frames[0] = (0.0, {**extra, **contact})
    return frames


# 대기: 무릎을 살짝 풀고, 팔이 천천히 숨쉬듯 흔들림
idle = [
    (0.0, {"body": {"rot": [0, 0, 0]}, "torso": {"rot": [0, 0, 0]},
           "right_leg": {"rot": [0, 0, 3], "bend": 4}, "left_leg": {"rot": [0, 0, -3], "bend": 4},
           "right_arm": {"rot": [0, 0, 3], "bend": 8}, "left_arm": {"rot": [0, 0, -3], "bend": 8}}),
    (1.5, {"right_arm": {"rot": [-3, 0, 5], "bend": 12}, "left_arm": {"rot": [-3, 0, -5], "bend": 12},
           "right_leg": {"rot": [0, 0, 3], "bend": 7}, "left_leg": {"rot": [0, 0, -3], "bend": 7}}),
    (3.0, {"right_arm": {"rot": [0, 0, 3], "bend": 8}, "left_arm": {"rot": [0, 0, -3], "bend": 8},
           "right_leg": {"rot": [0, 0, 3], "bend": 4}, "left_leg": {"rot": [0, 0, -3], "bend": 4}}),
]

# 걷기: 오른발 디딤(앞) / 왼발 뒤, 팔은 반대로
walk_contact = {
    "body": {"rot": [0, 0, 0]}, "torso": {"rot": [0, 4, 0]},
    "right_leg": {"rot": [-24, 0, 1], "bend": 5}, "left_leg": {"rot": [20, 0, -1], "bend": 12},
    "right_arm": {"rot": [18, 0, 3], "bend": 10}, "left_arm": {"rot": [-20, 0, -3], "bend": 20},
}
walk_pass = {
    "torso": {"rot": [0, 0, 0]},
    "right_leg": {"rot": [2, 0, 1], "bend": 6}, "left_leg": {"rot": [-12, 0, -1], "bend": 45},
    "right_arm": {"rot": [0, 0, 3], "bend": 12}, "left_arm": {"rot": [0, 0, -3], "bend": 12},
}

# 달리기: 앞으로 숙이고, 무릎을 높이, 팔은 90도로 접어 크게
run_contact = {
    "body": {"rot": [18, 0, 0]}, "torso": {"rot": [0, 12, 0]},
    "right_leg": {"rot": [-50, 0, 1], "bend": 15}, "left_leg": {"rot": [45, 0, -1], "bend": 50},
    "right_arm": {"rot": [60, 0, 6], "bend": 85}, "left_arm": {"rot": [-70, 0, -6], "bend": 100},
}
run_pass = {
    "torso": {"rot": [0, 0, 0]},
    "right_leg": {"rot": [10, 0, 1], "bend": 30}, "left_leg": {"rot": [-55, 0, -1], "bend": 125},
    "right_arm": {"rot": [0, 0, 6], "bend": 90}, "left_arm": {"rot": [-10, 0, -6], "bend": 90},
}

# 웅크리기: 엉덩이를 뒤로 빼고 상체를 숙이며 무릎을 깊게
crouch_base = {
    "body": {"rot": [22, 0, 0]}, "torso": {"rot": [0, 0, 0]},
    "right_arm": {"rot": [-25, 0, 6], "bend": 35}, "left_arm": {"rot": [-25, 0, -6], "bend": 35},
}
crouch_idle = [
    (0.0, {**crouch_base, "right_leg": {"rot": [-30, 0, 4], "bend": 75}, "left_leg": {"rot": [-34, 0, -4], "bend": 80}}),
    (1.5, {"right_leg": {"rot": [-32, 0, 4], "bend": 80}, "left_leg": {"rot": [-36, 0, -4], "bend": 85},
           "right_arm": {"rot": [-28, 0, 7], "bend": 40}, "left_arm": {"rot": [-28, 0, -7], "bend": 40}}),
    (3.0, {"right_leg": {"rot": [-30, 0, 4], "bend": 75}, "left_leg": {"rot": [-34, 0, -4], "bend": 80},
           "right_arm": {"rot": [-25, 0, 6], "bend": 35}, "left_arm": {"rot": [-25, 0, -6], "bend": 35}}),
]
crouch_contact = {
    **crouch_base,
    "right_leg": {"rot": [-48, 0, 3], "bend": 80}, "left_leg": {"rot": [-12, 0, -3], "bend": 70},
    "right_arm": {"rot": [-18, 0, 6], "bend": 35}, "left_arm": {"rot": [-32, 0, -6], "bend": 40},
}
crouch_pass = {
    "right_leg": {"rot": [-30, 0, 3], "bend": 75}, "left_leg": {"rot": [-40, 0, -3], "bend": 115},
    "right_arm": {"rot": [-25, 0, 6], "bend": 35}, "left_arm": {"rot": [-25, 0, -6], "bend": 35},
}

# 달리다 멈춤: 몸을 뒤로 젖히고 앞발을 뻗어 버팀 → 뒷무릎 깊게 → 바로 섬 (참고: 사용자 레퍼런스 그림)
BRAKE = {
    "body": {"rot": [-14, 0, 0]}, "torso": {"rot": [0, -6, 0]},
    "left_leg": {"rot": [-34, 0, -3], "bend": 5}, "right_leg": {"rot": [14, 0, 3], "bend": 55},
    "right_arm": {"rot": [-50, 0, 8], "bend": 15}, "left_arm": {"rot": [15, 0, -12], "bend": 35},
}
stop = [
    (0.00, run_contact),
    (0.10, BRAKE),
    (0.26, {"body": {"rot": [-18, 0, 0]}, "left_leg": {"rot": [-38, 0, -3], "bend": 8},
            "right_leg": {"rot": [18, 0, 3], "bend": 72},
            "right_arm": {"rot": [-60, 0, 12], "bend": 10}, "left_arm": {"rot": [20, 0, -15], "bend": 30}}),
    (0.55, idle[0][1]),
]

# 방향 전환: (멈춤 동작의 버팀 자세에서 이어서) 낮고 넓게 돌아서며 버팀 → 앞으로 숙여 박차고 달림
turn = [
    (0.00, BRAKE),
    (0.14, {"body": {"rot": [0, 0, 0]}, "torso": {"rot": [0, 0, 0]},
            "right_leg": {"rot": [-6, 0, 20], "bend": 55}, "left_leg": {"rot": [-6, 0, -20], "bend": 55},
            "right_arm": {"rot": [-25, 0, 50], "bend": 30}, "left_arm": {"rot": [-25, 0, -50], "bend": 30}}),
    (0.24, {}),
    (0.38, {**run_contact, "body": {"rot": [16, 0, 0]}}),
]

# 전투 대기: 초식 준비 자세(막싸움 READY)와 같은 자세. 가볍게 들썩이며 숨 고르기
GUARD = {
    "body": {"rot": [0, 0, 0]}, "torso": {"rot": [0, -8, 0]},
    "right_arm": {"rot": [-45, 0, -10], "pos": [0, 0, 0], "bend": 110},
    "left_arm": {"rot": [-60, 0, 10], "pos": [0, 0, 0], "bend": 100},
    "right_leg": {"rot": [12, 0, 3], "bend": 15},
    "left_leg": {"rot": [-15, 0, -3], "bend": 15},
}
guard_idle = [
    (0.0, GUARD),
    (0.5, {"right_leg": {"rot": [13, 0, 3], "bend": 24}, "left_leg": {"rot": [-16, 0, -3], "bend": 24},
           "right_arm": {"rot": [-47, 0, -10], "bend": 114}, "left_arm": {"rot": [-62, 0, 10], "bend": 104}}),
    (1.0, GUARD),
]
# 전투 걸음: 가드를 올린 채 보폭 작게
guard_contact = {**GUARD, "right_leg": {"rot": [-16, 0, 3], "bend": 20}, "left_leg": {"rot": [14, 0, -3], "bend": 22}}
guard_pass = {"right_leg": {"rot": [0, 0, 3], "bend": 22}, "left_leg": {"rot": [-8, 0, -3], "bend": 45},
              "torso": {"rot": [0, -6, 0]}}

# 제자리 점프: 뛰는 순간 무릎을 당기고 팔을 들어 올림 → 공중에서 유지 (반복 없음 = 마지막 자세로 멈춤)
jump = [
    (0.00, {"body": {"rot": [4, 0, 0]}, "torso": {"rot": [0, 0, 0]},
            "right_leg": {"rot": [-5, 0, 4], "bend": 30}, "left_leg": {"rot": [-5, 0, -4], "bend": 30},
            "right_arm": {"rot": [-20, 0, 15], "bend": 30}, "left_arm": {"rot": [-20, 0, -15], "bend": 30}}),
    (0.15, {"body": {"rot": [6, 0, 0]},
            "right_leg": {"rot": [-35, 0, 6], "bend": 85}, "left_leg": {"rot": [-25, 0, -6], "bend": 70},
            "right_arm": {"rot": [-45, 0, 25], "bend": 40}, "left_arm": {"rot": [-45, 0, -25], "bend": 40}}),
    (0.30, {}),
]
# 달리기 점프: 다리를 앞뒤로 크게 벌리고 앞으로 숙임, 팔은 반대로 크게
run_jump = [
    (0.00, {"body": {"rot": [14, 0, 0]}, "torso": {"rot": [0, 8, 0]},
            "right_leg": {"rot": [-40, 0, 1], "bend": 40}, "left_leg": {"rot": [35, 0, -1], "bend": 40},
            "right_arm": {"rot": [50, 0, 8], "bend": 70}, "left_arm": {"rot": [-60, 0, -8], "bend": 80}}),
    (0.15, {"body": {"rot": [12, 0, 0]},
            "right_leg": {"rot": [-60, 0, 1], "bend": 30}, "left_leg": {"rot": [45, 0, -1], "bend": 80},
            "right_arm": {"rot": [60, 0, 15], "bend": 60}, "left_arm": {"rot": [-80, 0, -15], "bend": 70}}),
    (0.30, {}),
]

# 검 전투 대기 (삼재검법): 오른발 앞, 칼끝 겨눔, 왼손 검지 가슴 앞
SWORD_GUARD = {
    "right_item": {"rot": [60, 0, 0]},   # 손목(검 각도) 실험값
    "body": {"rot": [0, -15, 0]}, "torso": {"rot": [0, -5, 0]},
    "right_arm": {"rot": [-35, 0, 2], "pos": [0, 0, 0], "bend": 5},
    "left_arm": {"rot": [-50, 0, 15], "pos": [0, 0, 0], "bend": 100},
    "right_leg": {"rot": [-18, 0, 3], "bend": 20},
    "left_leg": {"rot": [15, 0, -3], "bend": 25},
}
sword_guard_idle = [
    (0.0, SWORD_GUARD),
    (0.6, {"right_arm": {"rot": [-37, 0, 2], "bend": 7}, "left_arm": {"rot": [-52, 0, 15], "bend": 104},
           "right_leg": {"rot": [-18, 0, 3], "bend": 26}, "left_leg": {"rot": [15, 0, -3], "bend": 31}}),
    (1.2, SWORD_GUARD),
]
sg_contact = {**SWORD_GUARD, "right_leg": {"rot": [-24, 0, 3], "bend": 22}, "left_leg": {"rot": [18, 0, -3], "bend": 24}}
sg_pass = {"right_leg": {"rot": [-6, 0, 3], "bend": 26}, "left_leg": {"rot": [2, 0, -3], "bend": 45}}
sg_contact2 = {"right_leg": {"rot": [-10, 0, 3], "bend": 22}, "left_leg": {"rot": [8, 0, -3], "bend": 24}}
sg_pass2 = {"right_leg": {"rot": [-20, 0, 3], "bend": 45}, "left_leg": {"rot": [12, 0, -3], "bend": 26}}

write(sys.argv[1] if len(sys.argv) > 1 else OUT, {
    "loco_idle": build(idle, 3.0, loop=True),
    "loco_walk": build(cycle(walk_contact, walk_pass, 0.56), 0.56, loop=True),
    "loco_run": build(cycle(run_contact, run_pass, 0.42), 0.42, loop=True),
    "loco_crouch_idle": build(crouch_idle, 3.0, loop=True),
    "loco_crouch_walk": build(cycle(crouch_contact, crouch_pass, 1.0), 1.0, loop=True),
    "loco_stop": build(stop, 0.55),
    "loco_sword_guard_idle": build(sword_guard_idle, 1.2, loop=True),
    "loco_sword_guard_walk": build([(0.0, sg_contact), (0.14, sg_pass), (0.28, sg_contact2), (0.42, sg_pass2), (0.56, sg_contact)], 0.56, loop=True),
    "loco_jump": build(jump, 0.30),
    "loco_run_jump": build(run_jump, 0.30),
    "loco_guard_idle": build(guard_idle, 1.0, loop=True),
    "loco_guard_walk": build([(0.0, guard_contact), (0.14, guard_pass), (0.28, {**guard_contact, "right_leg": guard_contact["left_leg"] | {"rot": [14, 0, 3]}, "left_leg": {"rot": [-16, 0, -3], "bend": 20}}),
                              (0.42, {"right_leg": {"rot": [-8, 0, 3], "bend": 45}, "left_leg": {"rot": [0, 0, -3], "bend": 22}}), (0.56, guard_contact)], 0.56, loop=True),
    "loco_turn": build(turn, 0.38),
})
