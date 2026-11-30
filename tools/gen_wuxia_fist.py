"""무협 맨손 평타 3연타 (Blockbench 형식, 각도=도, 시간=초, 위치=픽셀).

레퍼런스: 팔극권·영춘권식 직권과 쌍장.
- 자세를 낮게(몸 전체 아래로), 상체는 숙이지 않고 비틀기만 (몸통은 목 기준으로 돌기 때문에 숙이면 다리와 떨어짐)
- 숙임이 필요하면 body(골반 기준 전신)로 숙인다
- 치는 손은 곧게 뻗고, 반대 손은 허리로 당긴다 (拉手)
- 준비 → 끊어 치기 → 자세 유지 → 복귀
굽힘(bend, 도): Bendable Cuboids 필요. 팔·다리 모두 같은 규칙 — 양수는 아래쪽이 뒤로, 음수는 앞으로 접힘
  (BC 코드 확인: 팔다리 모두 같은 방향 설정, rotateX(굽힘)). 그래서 무릎은 양수, 팔꿈치는 음수
  포즈에는 "접힌 정도"(0~150)만 쓴다. 방향은 fold_to_bend가 정하고, 범위를 벗어나면 생성이 멈춘다
좌표 방향 (미리보기로 확인함): 팔 X -90 = 정면 수평, 다리 X 음수 = 앞, body X 양수 = 앞으로 숙임, body 위치 Y 음수 = 낮아짐 (PAL 코드 확인)
body 위치 Z는 쓰지 않음: 발까지 통째로 밀려서 발이 미끄러져 보임
"""
import json
import math
import os
import sys

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitysurvival/player_animations/wuxia_fist.json")
BONES = ["right_leg", "left_leg", "torso", "head", "right_arm", "left_arm", "body"]


def leg_height(rot_x, bend):
    """골반에서 발바닥까지 세로 길이(픽셀). 허벅지·종아리 6픽셀씩, 무릎은 종아리를 뒤로 접음"""
    a = math.radians(rot_x)
    k = math.radians(bend)
    return 6 * math.cos(a) + 6 * math.cos(a + k)


MAX_FOLD = 150


def fold_to_bend(bone, fold):
    """접힌 정도(0~150도)를 게임 값으로. 사람 관절은 한쪽으로만 접히므로 반대 방향 값은 아예 못 넣게 막는다.
    무릎: 종아리가 뒤로 → 양수 / 팔꿈치: 아래팔이 앞으로 → 음수"""
    if fold < 0 or fold > MAX_FOLD:
        raise ValueError(f"{bone}: 접힌 정도는 0~{MAX_FOLD}도만 가능 (받은 값 {fold})")
    return fold if bone.endswith("_leg") else -fold


def build(frames, length):
    """frames: [(시간, {뼈: {"rot": [x,y,z], "pos": [x,y,z]}})] — 빠진 값은 이전 프레임 값 유지"""
    bones = {}
    state = {b: {"rot": [0, 0, 0], "pos": [0, 0, 0], "bend": 0} for b in BONES}
    for t, pose in frames:
        for b in BONES:
            if b in pose:
                for k in ("rot", "pos", "bend"):
                    if k in pose[b]:
                        state[b][k] = pose[b][k]
            if b == "body":
                # 발 붙이기: 무릎을 굽히거나 다리를 벌리면 다리 높이가 줄어드니, 그만큼 몸 전체를 내려 바닥에 발을 붙인다
                h = max(leg_height(state[l]["rot"][0], state[l]["bend"]) for l in ("right_leg", "left_leg"))
                state["body"]["pos"] = [state["body"]["pos"][0], -(12 - h), 0]
            ch = bones.setdefault(b, {"rotation": {}, "position": {}, "bend": {}})
            ch["rotation"][f"{t:.2f}"] = {"vector": state[b]["rot"]}
            ch["position"][f"{t:.2f}"] = {"vector": state[b]["pos"]}
            if b != "body" and b != "head":
                ch["bend"][f"{t:.2f}"] = {"vector": [fold_to_bend(b, state[b]["bend"]), 0, 0]}
    for ch in bones.values():
        if not ch["bend"]:
            del ch["bend"]
    return {"animation_length": length, "bones": bones}


READY = {
    "body": {"pos": [0, -0.8, 0], "rot": [0, 0, 0]},
    "torso": {"rot": [0, -12, 0]},
    "head": {"rot": [0, 0, 0]},
    "right_arm": {"rot": [15, 0, 8], "pos": [0, 0, 1], "bend": 85},
    "left_arm": {"rot": [-60, -15, -5], "pos": [0, 0, -1], "bend": 55},
    "right_leg": {"rot": [10, 0, 4], "bend": 30},
    "left_leg": {"rot": [-30, 0, -3], "bend": 45},
}


def mirror(pose):
    """좌우 반전 (오른쪽↔왼쪽, Y·Z 회전과 X 위치 부호 반전)"""
    out = {}
    for b, v in pose.items():
        nb = b.replace("right", "@").replace("left", "right").replace("@", "left")
        nv = {}
        if "rot" in v:
            x, y, z = v["rot"]
            nv["rot"] = [x, -y, -z]
        if "pos" in v:
            x, y, z = v["pos"]
            nv["pos"] = [-x, y, z]
        if "bend" in v:
            nv["bend"] = v["bend"]
        out[nb] = nv
    return out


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

data = {
    "format_version": "1.8.0",
    "animations": {
        "wuxia_fist_1": build(fist1, 0.60),
        "wuxia_fist_2": build(fist2, 0.60),
        "wuxia_fist_3": build(fist3, 0.85),
    },
}
path = sys.argv[1] if len(sys.argv) > 1 else OUT
os.makedirs(os.path.dirname(path), exist_ok=True)
json.dump(data, open(path, "w"), indent=1)
print(path)
