"""플레이어 모션 JSON 생성기 (Player Animation Library의 emote 형식).

키프레임을 파이썬으로 적고 실행하면 assets/abilitysurvival/player_animations/ 에 JSON을 만든다.
각도는 라디안. 부위: head, torso, rightArm, leftArm, rightLeg, leftLeg
pitch(앞뒤), yaw(좌우 회전), roll(옆으로 기울기)
팔 pitch: 음수일수록 앞으로/위로 (-1.6 ≈ 정면, -3.0 ≈ 머리 위)
몸통 pitch: 음수 = 앞으로 숙임
"""
import json, os

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/abilitysurvival/player_animations")


def anim(name, frames, end, stop, desc=""):
    moves = []
    for tick, easing, parts in frames:
        for part, axes in parts.items():
            for axis, value in axes.items():
                moves.append({"tick": tick, "easing": easing, "turn": 0, part: {axis: value}})
    data = {
        "name": name,
        "author": "abilitysurvival",
        "description": desc,
        "emote": {
            "isLoop": "false",
            "returnTick": 2,
            "beginTick": 0,
            "endTick": end,
            "stopTick": stop,
            "degrees": False,
            "moves": moves,
        },
    }
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name + ".json"), "w") as f:
        json.dump(data, f, indent=1)


# ===== 평타 콤보 (테스트용) =====
# 1타: 오른쪽 → 왼쪽 가로 베기
r = lambda yaw, tyaw: {"rightArm": {"pitch": -1.55, "yaw": yaw, "roll": 0.0}, "torso": {"yaw": tyaw},
                       "leftArm": {"pitch": -0.3}}
anim("basic_1", [(0, "LINEAR", r(-0.9, -0.35)), (3, "EASEINQUAD", r(0.95, 0.4)), (6, "EASEOUTQUAD", r(1.0, 0.4))],
     end=6, stop=11, desc="평타 1타")

# 2타: 왼쪽 → 오른쪽 되베기
anim("basic_2", [(0, "LINEAR", r(0.95, 0.4)), (3, "EASEINQUAD", r(-1.0, -0.45)), (6, "EASEOUTQUAD", r(-1.05, -0.45))],
     end=6, stop=11, desc="평타 2타")

# 3타: 머리 위에서 내려찍기 (마무리라 조금 더 길고 무겁게)
up = {"rightArm": {"pitch": -3.2, "yaw": 0.0}, "torso": {"pitch": 0.25, "yaw": 0.0},
      "leftArm": {"pitch": -0.4}, "rightLeg": {"pitch": 0.0}, "leftLeg": {"pitch": 0.0}}
down = {"rightArm": {"pitch": -0.85, "yaw": 0.0}, "torso": {"pitch": -0.45, "yaw": 0.0},
        "leftArm": {"pitch": -0.2}, "rightLeg": {"pitch": 0.25}, "leftLeg": {"pitch": -0.4}}
anim("basic_3", [(0, "LINEAR", {}), (3, "EASEOUTQUAD", up), (6, "EASEINQUAD", down), (9, "LINEAR", down)],
     end=9, stop=14, desc="평타 3타")

print("done")
