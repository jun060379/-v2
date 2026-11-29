"""플레이어 모션 JSON 생성기 (Player Animation Library의 emote 형식).

키프레임을 파이썬으로 적고 실행하면 assets/abilitysurvival/player_animations/ 에 JSON을 만든다.
각도는 라디안. 부위: head, torso, rightArm, leftArm, rightLeg, leftLeg
pitch(앞뒤), yaw(좌우 회전), roll(옆으로 기울기), bend(관절 굽힘: 팔=팔꿈치, 다리=무릎, 몸통=허리)
bend는 Bendable Cuboids 모드가 있어야 화면에 보인다.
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
# 1타: 오른쪽 → 왼쪽 가로 베기. 휘두르기 전 팔꿈치를 접었다가 펴면서 벤다.
def r(yaw, tyaw, elbow, knee):
    return {"rightArm": {"pitch": -1.55, "yaw": yaw, "roll": 0.0, "bend": elbow},
            "torso": {"yaw": tyaw, "bend": 0.1},
            "leftArm": {"pitch": -0.4, "bend": 0.5},
            "rightLeg": {"pitch": 0.2, "bend": knee}, "leftLeg": {"pitch": -0.25, "bend": knee}}
anim("basic_1", [(0, "LINEAR", r(-0.9, -0.35, 0.9, 0.3)), (3, "EASEINQUAD", r(0.95, 0.45, 0.1, 0.35)),
                 (6, "EASEOUTQUAD", r(1.0, 0.45, 0.2, 0.3))],
     end=6, stop=11, desc="평타 1타")

# 2타: 왼쪽 → 오른쪽 되베기
anim("basic_2", [(0, "LINEAR", r(0.95, 0.45, 0.9, 0.3)), (3, "EASEINQUAD", r(-1.0, -0.5, 0.1, 0.35)),
                 (6, "EASEOUTQUAD", r(-1.05, -0.5, 0.2, 0.3))],
     end=6, stop=11, desc="평타 2타")

# 3타: 머리 위에서 내려찍기 (마무리라 조금 더 길고 무겁게). 들 때 팔꿈치 접고, 찍을 때 무릎을 굽혀 체중을 싣는다.
up = {"rightArm": {"pitch": -3.2, "yaw": 0.0, "bend": 1.0}, "torso": {"pitch": 0.25, "yaw": 0.0, "bend": -0.15},
      "leftArm": {"pitch": -0.4, "bend": 0.6}, "rightLeg": {"pitch": 0.0, "bend": 0.1}, "leftLeg": {"pitch": 0.0, "bend": 0.1}}
down = {"rightArm": {"pitch": -0.85, "yaw": 0.0, "bend": 0.1}, "torso": {"pitch": -0.45, "yaw": 0.0, "bend": 0.35},
        "leftArm": {"pitch": -0.2, "bend": 0.4}, "rightLeg": {"pitch": 0.3, "bend": 0.5}, "leftLeg": {"pitch": -0.45, "bend": 0.7}}
anim("basic_3", [(0, "LINEAR", {}), (3, "EASEOUTQUAD", up), (6, "EASEINQUAD", down), (9, "LINEAR", down)],
     end=9, stop=14, desc="평타 3타")

print("done")
