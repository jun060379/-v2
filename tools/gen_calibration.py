"""게임 안 방향 확인용 테스트 모션. 동작 하나씩 1초 멈춤, 사이에 차렷.
1 왼무릎 굽힘 -45 / 2 오른팔꿈치 굽힘 -45 / 3 몸 위치 y -3 / 4 몸 위치 z -3 / 5 왼다리 회전 x -30
"""
import json
SEG = [("left_leg", "bend", [-45, 0, 0]), ("right_arm", "bend", [-45, 0, 0]),
       ("body", "position", [0, -3, 0]), ("body", "position", [0, 0, -3]),
       ("left_leg", "rotation", [-30, 0, 0])]
STEP = 1.6
bones = {}
for i, (bone, ch, v) in enumerate(SEG):
    t0 = i * STEP + 0.3
    keys = bones.setdefault(bone, {}).setdefault(ch, {})
    for t, val in [(t0, [0, 0, 0]), (t0 + 0.2, v), (t0 + 1.2, v), (t0 + 1.4, [0, 0, 0])]:
        keys[f"{t:.2f}"] = {"vector": val}
for bone in bones.values():
    for ch in bone.values():
        ch.setdefault("0.00", {"vector": [0, 0, 0]})
        items = sorted(ch.items(), key=lambda kv: float(kv[0]))
        ch.clear(); ch.update(items)
out = {"format_version": "1.8.0", "animations": {"calibration": {
    "animation_length": len(SEG) * STEP + 0.3, "bones": bones}}}
json.dump(out, open("src/main/resources/assets/abilitysurvival/player_animations/calibration.json", "w"), indent=1)
