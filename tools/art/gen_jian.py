"""중국식 직검(直劍) 아이템 모델 + 텍스처, 허리 검집 텍스처 생성.
아이템 모델: 바닐라 검(handheld)과 같은 대각선 배치라 바닐라 쥐는 자세를 그대로 씀.
  세로로 만든 뒤 전체를 Z축 -45도 회전(원점 8,8,8) → 손잡이가 바닐라 검 손잡이 자리(왼쪽 아래)에 옴.
"""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src/main/resources/assets/abilitysurvival")

# ---- 아이템 텍스처 16x16: 색 칸 (u,v 4x4 단위)
PAL = {
    "steel": [(200, 206, 214), (232, 236, 240), (150, 158, 170)],  # 검신: 밝은 강철, 가운데 능선
    "bronze": [(176, 132, 60), (214, 172, 92), (120, 86, 36)],
    "grip": [(120, 24, 28), (160, 40, 40), (70, 14, 18)],          # 붉은 끈 감은 손잡이
    "tassel": [(196, 32, 36), (230, 70, 60), (130, 18, 24)],
}
tex = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
cells = {"steel": (0, 0), "bronze": (4, 0), "grip": (8, 0), "tassel": (12, 0)}
for name, (cx, cy) in cells.items():
    base, hi, lo = PAL[name]
    for x in range(4):
        for y in range(16 if name == "steel" else 4):
            c = base
            if name == "steel":
                c = hi if x in (1, 2) and y % 4 != 3 else base   # 능선
                if x == 0: c = lo
            elif name == "grip":
                c = hi if (x + y) % 2 == 0 else lo               # 끈 감은 무늬
            elif name == "tassel":
                c = hi if x % 2 == 0 else base
            else:
                c = hi if y == 0 else (lo if y == 3 else base)
            if name == "steel" and cy == 0 and y < 16:
                tex.putpixel((cx + x, y), c + (255,))
            elif y < 4:
                tex.putpixel((cx + x, cy + y), c + (255,))
os.makedirs(f"{ROOT}/textures/item", exist_ok=True)
tex.save(f"{ROOT}/textures/item/jian.png")

UV = {"steel": [0, 0, 4, 16], "bronze": [4, 0, 8, 4], "grip": [8, 0, 12, 4], "tassel": [12, 0, 16, 4]}


def box(frm, to, mat):
    faces = {f: {"uv": UV[mat], "texture": "#0"} for f in ("north", "south", "east", "west", "up", "down")}
    return {"from": frm, "to": to, "rotation": {"angle": -45, "axis": "z", "origin": [8, 8, 8]}, "faces": faces}


# 세로 배치 (x 가운데 8, 두께 z 7.5~8.5). 손잡이 중심 y≈0
els = [
    box([7.0, 3.6, 7.8], [9.0, 26, 8.2], "steel"),       # 검신: 넓고 얇게 (폭 2, 두께 0.4) — 날과 면이 구분되게
    box([7.45, 26, 7.85], [8.55, 27.6, 8.15], "steel"),  # 칼끝
    box([5.6, 2.6, 7.3], [10.4, 3.6, 8.7], "bronze"),    # 코등이(검격)
    box([7.3, -2.2, 7.4], [8.7, 2.6, 8.6], "grip"),      # 손잡이
    box([7.0, -3.4, 7.2], [9.0, -2.2, 8.8], "bronze"),   # 검수(손잡이 끝)
    box([7.6, -7.0, 7.7], [8.4, -3.4, 8.3], "tassel"),   # 술
]
model = {
    "textures": {"0": "abilitysurvival:item/jian", "particle": "abilitysurvival:item/jian"},
    "elements": els,
    "display": {
        "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
        "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
        "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
        "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
        "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 180, 0], "scale": [0.7, 0.7, 0.7]},
    },
}
os.makedirs(f"{ROOT}/models/item", exist_ok=True)
json.dump(model, open(f"{ROOT}/models/item/jian.json", "w"), indent=1)
os.makedirs(f"{ROOT}/items", exist_ok=True)
json.dump({"model": {"type": "minecraft:model", "model": "abilitysurvival:item/jian"}}, open(f"{ROOT}/items/jian.json", "w"), indent=1)

# ---- 허리 검집 텍스처 64x32 (상자 UV라 넓은 단색 칸으로): 검은 옻칠 / 청동 / 붉은 손잡이·술
sc = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
def fill(x0, y0, x1, y1, base, hi):
    for x in range(x0, x1):
        for y in range(y0, y1):
            sc.putpixel((x, y), (hi if (x + y) % 5 == 0 else base) + (255,))
fill(0, 0, 32, 20, (28, 22, 26), (52, 40, 44))      # 검집 몸통 (u0 v0)
fill(32, 0, 64, 16, (176, 132, 60), (214, 172, 92))  # 청동 장식 (u32 v0)
fill(32, 16, 64, 32, (120, 24, 28), (160, 40, 40))   # 손잡이 (u32 v16)
fill(0, 20, 32, 32, (196, 32, 36), (230, 70, 60))    # 술 (u0 v20)
os.makedirs(f"{ROOT}/textures/entity/gear", exist_ok=True)
sc.save(f"{ROOT}/textures/entity/gear/jian_scabbard.png")
print("ok")
