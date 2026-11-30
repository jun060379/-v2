"""모션 생성 공용 함수 (Blockbench 형식, 각도=도, 시간=초, 위치=픽셀).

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

BONES = ["right_leg", "left_leg", "torso", "head", "right_arm", "left_arm", "body", "right_item"]


def leg_height(rot_x, bend, rot_z=0):
    """골반에서 발바닥까지 세로 길이(픽셀). 허벅지·종아리 6픽셀씩, 무릎은 종아리를 뒤로 접음. 옆으로 벌리면(Z) 그만큼 낮아짐"""
    a = math.radians(rot_x)
    k = math.radians(bend)
    return (6 * math.cos(a) + 6 * math.cos(a + k)) * math.cos(math.radians(rot_z))


MAX_FOLD = 150


def fold_to_bend(bone, fold):
    """접힌 정도(0~150도)를 게임 값으로. 사람 관절은 한쪽으로만 접히므로 반대 방향 값은 아예 못 넣게 막는다.
    무릎: 종아리가 뒤로 → 양수 / 팔꿈치: 아래팔이 앞으로 → 음수"""
    if fold < 0 or fold > MAX_FOLD:
        raise ValueError(f"{bone}: 접힌 정도는 0~{MAX_FOLD}도만 가능 (받은 값 {fold})")
    return fold if bone.endswith("_leg") else -fold


def build(frames, length, loop=False):
    """frames: [(시간, {뼈: {"rot": [x,y,z], "pos": [x,y,z], "bend": 접힌정도}})] — 빠진 값은 이전 프레임 값 유지.
    - 다리 rot X는 "바닥 기준" 각도로 쓴다. body를 앞으로 숙이면(rot X) 다리도 같이 돌아가므로, 그만큼 빼서 보정한다.
    - 한 번도 안 쓴 뼈(예: head)는 출력하지 않는다 → 그 뼈는 원래 움직임(시선 등)을 그대로 따른다.
    - body 위치 Y는 다리 높이로 자동 계산 (발 붙이기), Z는 항상 0.
    """
    used = {b for _, pose in frames for b in pose} | {"body"}
    bones = {}
    state = {b: {"rot": [0, 0, 0], "pos": [0, 0, 0], "bend": 0, "pivot": False} for b in BONES}
    for t, pose in frames:
        for b in BONES:
            if b in pose:
                for k in ("rot", "pos", "bend", "pivot"):
                    if k in pose[b]:
                        state[b][k] = list(pose[b][k]) if k in ("rot", "pos") else pose[b][k]
        lean = state["body"]["rot"][0]
        tilt = state["body"]["rot"][2]
        yaw = state["body"]["rot"][1]
        # 발 붙이기: 무릎을 굽히거나 다리를 벌리면 다리 높이가 줄어드니, 그만큼 몸 전체를 내려 바닥에 발을 붙인다
        h = max(leg_height(state[l]["rot"][0], state[l]["bend"], state[l]["rot"][2]) for l in ("right_leg", "left_leg"))
        state["body"]["pos"] = [state["body"]["pos"][0], -(12 - h), 0]
        for b in BONES:
            if b not in used:
                continue
            rot = list(state[b]["rot"])
            if b.endswith("_leg"):
                rot[0] = rot[0] - lean
                rot[2] = rot[2] - tilt
                # 골반(body)을 돌려도 발은 바닥 방향 유지 (다리 Y 를 반대로). 단 pivot=True 인 다리는 같이 돈다
                if not state[b].get("pivot"):
                    rot[1] = rot[1] - yaw
            ch = bones.setdefault(b, {"rotation": {}, "position": {}, "bend": {}})
            ch["rotation"][f"{t:.2f}"] = {"vector": rot}
            ch["position"][f"{t:.2f}"] = {"vector": state[b]["pos"]}
            if b not in ("body", "head", "right_item"):
                ch["bend"][f"{t:.2f}"] = {"vector": [fold_to_bend(b, state[b]["bend"]), 0, 0]}
    for ch in bones.values():
        if not ch["bend"]:
            del ch["bend"]
    out = {"animation_length": length, "bones": bones}
    if loop:
        out["loop"] = True
    return out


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


def write(path, anims):
    data = {"format_version": "1.8.0", "animations": anims}
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(data, open(path, "w"), indent=1)
    print(path)


# ---- 양손 쥐기: 왼손을 오른손 바로 아래(손잡이)에 붙이는 왼팔 각도 찾기 (미리보기와 같은 좌표·회전 순서)
def _rot(xd, yd, zd):
    import numpy as np
    x, y, z = (math.radians(v) for v in (xd, yd, zd))
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def hand_pos(side, rot, fold, along=9.0):
    """팔 끝(손) 위치. side='right'/'left', rot=[x,y,z]도, fold=팔꿈치 접힌 정도(도). 모델 좌표(y 아래+, 정면 -z)"""
    import numpy as np
    pivot = np.array([-5.0 if side == "right" else 5.0, 2.0, 0.0])
    cxo = -1.0 if side == "right" else 1.0
    elbow = np.array([cxo, 4.0, 0.0])
    hand = np.array([cxo, along, 0.0])
    lower = _rot(-fold, 0, 0) @ (hand - elbow) + elbow  # 팔꿈치는 앞으로 접힘 (게임 값 = -fold)
    return pivot + _rot(*rot) @ lower


def two_hand(right_rot, right_fold, grip_gap=1.8):
    """오른손 바로 옆 grip_gap 픽셀 지점에 왼손이 오도록 왼팔 [rot, fold] 를 찾는다 (X·Y·Z 회전 + 팔꿈치)."""
    import numpy as np
    import numpy as np
    target = hand_pos("right", right_rot, right_fold, 9.0) + np.array([grip_gap, 0.6, 0.3])  # 오른손 바로 옆(캐릭터 왼쪽)
    def err(x, y, z, f):
        return float(np.linalg.norm(hand_pos("left", [x, y, z], f) - target))
    best = None
    for x in range(-200, 61, 10):
        for y in range(-60, 61, 20):
            for z in range(-30, 91, 10):
                for f in range(0, 141, 20):
                    d = err(x, y, z, f)
                    if best is None or d < best[0]:
                        best = (d, x, y, z, f)
    step = 5
    while step >= 1:
        improved = True
        while improved:
            improved = False
            d0, x, y, z, f = best
            for dx, dy, dz, df in ((step, 0, 0, 0), (-step, 0, 0, 0), (0, step, 0, 0), (0, -step, 0, 0),
                                   (0, 0, step, 0), (0, 0, -step, 0), (0, 0, 0, step), (0, 0, 0, -step)):
                nf = min(150, max(0, f + df))
                d = err(x + dx, y + dy, z + dz, nf)
                if d < best[0] - 1e-6:
                    best = (d, x + dx, y + dy, z + dz, nf)
                    improved = True
        step //= 2 if step > 1 else 2
        if step == 0:
            break
    d, x, y, z, f = best
    return {"rot": [x, y, z], "bend": f}, d
