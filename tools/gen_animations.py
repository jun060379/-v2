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


# 내려찍기: 0~7틱 두 팔 머리 위로 들며 뒤로 젖힘 → 10틱 내려찍기(판정) → 15틱까지 유지
windup = {"rightArm": {"pitch": -3.6, "roll": 0.1}, "leftArm": {"pitch": -3.4, "roll": -0.1},
          "torso": {"pitch": 0.35}, "rightLeg": {"pitch": 0.15}, "leftLeg": {"pitch": -0.15}}
strike = {"rightArm": {"pitch": -1.1, "roll": 0.0}, "leftArm": {"pitch": -1.0, "roll": 0.0},
          "torso": {"pitch": -0.8}, "rightLeg": {"pitch": 0.35}, "leftLeg": {"pitch": -0.7}}
anim("slam", [(0, "LINEAR", {}), (7, "EASEOUTQUAD", windup), (10, "EASEINQUAD", strike), (15, "LINEAR", strike)],
     end=15, stop=22, desc="내려찍기")

# 돌진 베기: 칼을 왼쪽으로 당겼다가(0~2) 오른쪽으로 크게 휘두름(5)
draw = {"rightArm": {"pitch": -1.4, "yaw": 1.1, "roll": 0.0}, "torso": {"pitch": -0.35, "yaw": 0.5},
        "leftArm": {"pitch": -0.6}, "rightLeg": {"pitch": 0.4}, "leftLeg": {"pitch": -0.5}}
slash = {"rightArm": {"pitch": -1.5, "yaw": -1.1, "roll": 0.2}, "torso": {"pitch": -0.35, "yaw": -0.6},
         "leftArm": {"pitch": -0.3}, "rightLeg": {"pitch": 0.4}, "leftLeg": {"pitch": -0.5}}
anim("dash_slash", [(0, "LINEAR", {}), (2, "EASEOUTQUAD", draw), (5, "EASEINQUAD", slash), (10, "LINEAR", slash)],
     end=10, stop=16, desc="돌진 베기")

# 회전베기: 팔을 옆으로 벌리고 몸통을 좌우로 크게 비틀기 3번 (0, 6, 12틱 판정)
spread = lambda y: {"rightArm": {"pitch": -1.5, "roll": 1.3}, "leftArm": {"pitch": -1.5, "roll": -1.3},
                    "torso": {"yaw": y, "pitch": -0.15}}
anim("whirlwind", [(0, "LINEAR", spread(0.0)), (3, "EASEINOUTQUAD", spread(-1.3)), (6, "EASEINOUTQUAD", spread(1.3)),
                   (9, "EASEINOUTQUAD", spread(-1.3)), (12, "EASEINOUTQUAD", spread(1.3)), (15, "EASEINOUTQUAD", spread(0.0))],
     end=15, stop=21, desc="회전베기")

# 도약: 웅크렸다(0~2) 두 팔 들고 다리 접고 공중(3~15) → 착지하며 내리찍기(18)
crouch = {"torso": {"pitch": -0.4}, "rightLeg": {"pitch": -0.5}, "leftLeg": {"pitch": -0.5},
          "rightArm": {"pitch": 0.4}, "leftArm": {"pitch": 0.4}}
air = {"torso": {"pitch": 0.2}, "rightLeg": {"pitch": -0.9}, "leftLeg": {"pitch": -0.6},
       "rightArm": {"pitch": -2.9}, "leftArm": {"pitch": -2.7}}
land = {"torso": {"pitch": -0.75}, "rightLeg": {"pitch": 0.3}, "leftLeg": {"pitch": -0.8},
        "rightArm": {"pitch": -0.9}, "leftArm": {"pitch": -0.8}}
anim("leap", [(0, "EASEOUTQUAD", crouch), (3, "EASEOUTQUAD", air), (15, "LINEAR", air), (18, "EASEINQUAD", land),
              (22, "LINEAR", land)],
     end=22, stop=28, desc="도약")

print("done")
