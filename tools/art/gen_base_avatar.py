"""기본 소체(커스터마이징 바탕) 아바타 모델 + 텍스처 생성.

- 블록벤치 베드락 지오메트리 형식(YSM 과 같은 뼈 이름). 블록벤치에서 바로 열어 칠할 수 있음.
- 면별 UV(블록벤치 규칙). 얼굴·머리카락은 1칸=4픽셀, 나머지 1칸=2픽셀.
- 몸에 붙는 기본 이너웨어(민소매+짧은 하의), 기본 얼굴, 짧은 기본 머리.
- 단위: 바닐라 픽셀, 발 = y 0, 목(Head 피벗) = y 24 → 로더 배율 1.

출력: src/main/resources/assets/abilitysurvival/avatar/base_f.json, textures/avatar/base_f.png
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'abilitysurvival')
NAME = 'base_f'

# ── 색 ──────────────────────────────
SKIN = (250, 224, 208)
SKIN_DK = (226, 188, 172)
BLUSH = (246, 176, 176)
HAIR = (46, 42, 60)
HAIR_HI = (92, 86, 122)
HAIR_DK = (24, 22, 32)
TOP = (40, 44, 68)
TOP_HI = (66, 72, 104)
TOP_DK = (28, 30, 48)
LASH = (34, 24, 34)
IRIS_A = (70, 44, 104)
IRIS_B = (126, 86, 204)
IRIS_C = (196, 160, 246)
PUPIL = (40, 24, 62)
WHITE = (255, 255, 255)
MOUTH = (196, 116, 116)

# ── 뼈 (이름, 부모, 피벗, 회전) ──────────
BONES = [
    ('Root', None, (0, 0, 0), None),
    ('AllBody', 'Root', (0, 0, 0), None),
    ('DownBody', 'AllBody', (0, 15.5, 0), None),
    ('UpBody', 'AllBody', (0, 17.0, 0), None),
    ('UpperBody', 'UpBody', (0, 19.5, 0), None),
    ('Bust', 'UpperBody', (0, 22.9, -1.4), (-9, 0, 0)),
    ('Head', 'UpperBody', (0, 24.0, 0), None),
    ('Face', 'Head', (0, 24.0, 0), None),
    ('Hair', 'Head', (0, 24.0, 0), None),
    ('RightArm', 'UpperBody', (-3.75, 23.0, 0), None),
    ('RightForeArm', 'RightArm', (-3.75, 18.6, 0), None),
    ('RightHand', 'RightForeArm', (-3.75, 14.2, 0), None),
    ('LeftArm', 'UpperBody', (3.75, 23.0, 0), None),
    ('LeftForeArm', 'LeftArm', (3.75, 18.6, 0), None),
    ('LeftHand', 'LeftForeArm', (3.75, 14.2, 0), None),
    ('RightLeg', 'DownBody', (-1.45, 15.0, 0), None),
    ('RightLowerLeg', 'RightLeg', (-1.45, 8.0, 0), None),
    ('RightFoot', 'RightLowerLeg', (-1.45, 1.0, 0), None),
    ('LeftLeg', 'DownBody', (1.45, 15.0, 0), None),
    ('LeftLowerLeg', 'LeftLeg', (1.45, 8.0, 0), None),
    ('LeftFoot', 'LeftLowerLeg', (1.45, 1.0, 0), None),
]

# ── 큐브: (뼈, 재질, 중심x, 아래y, 중심z, 폭, 높이, 깊이, [옵션]) ──
CUBES = []


def cube(bone, mat, cx, y0, cz, w, h, d, k=2, rot=None, pivot=None, inflate=0.0, name=''):
    CUBES.append(dict(bone=bone, mat=mat, origin=[cx - w / 2, y0, cz - d / 2], size=[w, h, d], k=k, rot=rot,
                      pivot=pivot, inflate=inflate, name=name))


def limb(bone, mat, x, y0, y1, w, d, cz=0.0, **kw):
    cube(bone, mat, x, y0, cz, w, y1 - y0, d, **kw)


# 머리·목
cube('Head', 'face', 0, 24.7, 0, 6.5, 6.5, 6.5, k=4, name='head')
cube('UpperBody', 'skin', 0, 23.3, 0.05, 1.9, 1.8, 1.9, name='neck')
# 몸통
cube('UpperBody', 'top', 0, 19.6, 0, 5.4, 3.6, 3.2, name='chest')
cube('UpperBody', 'top', 0, 23.1, 0, 4.6, 0.8, 2.9, name='chest_top')
cube('Bust', 'top', 0, 20.7, -1.75, 4.5, 2.2, 1.0, name='bust')
cube('UpBody', 'top_skin', 0, 16.8, 0.05, 4.4, 3.0, 2.8, name='waist')
cube('DownBody', 'shorts', 0, 14.2, 0, 5.6, 2.9, 3.4, name='pelvis')
cube('DownBody', 'shorts', 0, 13.9, 1.45, 5.0, 2.3, 1.0, name='hip_back')
# 팔
for side, sx in (('Right', -1), ('Left', 1)):
    x = 3.75 * sx
    limb(f'{side}Arm', 'skin', x, 21.9, 23.7, 2.15, 2.2, name='shoulder')
    limb(f'{side}Arm', 'skin', x, 18.4, 22.1, 1.95, 2.0, name='upper_arm')
    limb(f'{side}ForeArm', 'skin', x, 15.0, 18.6, 1.75, 1.8, name='forearm')
    limb(f'{side}ForeArm', 'skin', x, 13.8, 15.2, 1.5, 1.6, name='wrist')
    limb(f'{side}Hand', 'skin', x, 11.8, 13.9, 1.55, 2.0, name='hand')
# 다리
for side, sx in (('Right', -1), ('Left', 1)):
    x = 1.45 * sx
    limb(f'{side}Leg', 'shorts', x, 13.0, 15.4, 3.0, 3.2, k=2, name='thigh_top', inflate=0.0)
    limb(f'{side}Leg', 'skin', x, 11.2, 13.2, 2.9, 3.1, name='thigh')
    limb(f'{side}Leg', 'skin', x, 8.0, 11.4, 2.6, 2.8, name='knee_up')
    limb(f'{side}LowerLeg', 'skin', x, 4.6, 8.2, 2.5, 2.7, cz=0.1, name='calf')
    limb(f'{side}LowerLeg', 'skin', x, 1.0, 4.8, 2.0, 2.2, name='ankle')
    cube(f'{side}Foot', 'skin', x, 0.0, -0.6, 2.1, 1.1, 3.6, name='foot')
# 머리카락 (짧은 기본 단발)
H = 'Hair'
cube(H, 'hair', 0, 30.9, 0.2, 7.4, 1.4, 7.4, k=4, name='hair_top')
cube(H, 'hair', 0, 24.4, 3.7, 7.4, 6.9, 1.0, k=4, name='hair_back')
cube(H, 'hair', -3.65, 24.9, 0.45, 0.9, 6.4, 6.4, k=4, name='hair_side_r')
cube(H, 'hair', 3.65, 24.9, 0.45, 0.9, 6.4, 6.4, k=4, name='hair_side_l')
# 얼굴 옆 가닥
cube(H, 'hair', -3.55, 23.2, -2.75, 0.9, 5.6, 1.3, k=4, rot=(0, 0, -5), pivot=(-3.55, 28.8, -2.75), name='lock_r')
cube(H, 'hair', 3.55, 23.2, -2.75, 0.9, 5.6, 1.3, k=4, rot=(0, 0, 5), pivot=(3.55, 28.8, -2.75), name='lock_l')
# 앞머리 가닥 (길이 조금씩 다르게)
for i, (x, bottom, tilt) in enumerate([(-2.6, 28.3, 6), (-1.3, 27.8, 2), (0.0, 28.5, 0), (1.3, 27.9, -2), (2.6, 28.4, -6)]):
    cube(H, 'hair', x, bottom, -3.45, 1.45, 31.2 - bottom, 0.8, k=4, rot=(0, 0, tilt), pivot=(x, 31.2, -3.45),
         name=f'bang{i}')


# ── UV 배치 (블록 하나 = 박스 UV 배치를 k배) ──
def face_sizes(c):
    w, h, d = [max(1, math.ceil(s * c['k'] - 1e-6)) for s in c['size']]
    return w, h, d


def pack(tex_w):
    x = y = row_h = 0
    for c in CUBES:
        w, h, d = face_sizes(c)
        bw, bh = 2 * d + 2 * w, d + h
        if x + bw > tex_w:
            x, y, row_h = 0, y + row_h, 0
        c['uvo'] = (x, y)
        x += bw
        row_h = max(row_h, bh)
    return y + row_h


TEX_W = 256
need = pack(TEX_W)
TEX_H = 256 if need <= 256 else 512
if need > TEX_H:
    raise SystemExit(f'텍스처 부족 {need}')


def rects(c):
    """면 이름 → 텍스처 사각형 (x0, y0, x1, y1). 바닐라 박스 배치."""
    w, h, d = face_sizes(c)
    u, v = c['uvo']
    return {
        'up': (u + d, v, u + d + w, v + d),
        'down': (u + d + w, v, u + d + 2 * w, v + d),
        'east': (u, v + d, u + d, v + d + h),          # 모델 x−(캐릭터 오른쪽)
        'north': (u + d, v + d, u + d + w, v + d + h),  # 앞
        'west': (u + d + w, v + d, u + 2 * d + w, v + d + h),
        'south': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    }


def bb_uv(name, r):
    x0, y0, x1, y1 = r
    w, h = x1 - x0, y1 - y0
    if name == 'up':
        return {'uv': [x1, y1], 'uv_size': [-w, -h]}
    if name == 'down':
        return {'uv': [x1, y0], 'uv_size': [-w, h]}
    return {'uv': [x0, y0], 'uv_size': [w, h]}


# ── 칠하기 ─────────────────────────
img = Image.new('RGBA', (TEX_W, TEX_H), (0, 0, 0, 0))
px = img.load()


def mul(c, f):
    return tuple(max(0, min(255, int(round(a * f)))) for a in c[:3]) + (255,)


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3)) + (255,)


FACE_LIGHT = {'up': 1.04, 'down': 0.82, 'north': 1.0, 'east': 0.94, 'west': 0.94, 'south': 0.92}


def fill(r, color, face, grad=0.06):
    x0, y0, x1, y1 = r
    hgt = max(1, y1 - y0)
    for yy in range(y0, y1):
        t = (yy - y0) / hgt
        f = FACE_LIGHT[face] * (1 - grad * t)
        for xx in range(x0, x1):
            px[xx, yy] = mul(color, f)


def paint_hair(r, face, c):
    x0, y0, x1, y1 = r
    fill(r, HAIR, face, grad=0.15)
    if face in ('up', 'down'):
        return
    w = x1 - x0
    for xx in range(x0, x1):
        if (xx - x0) % 3 == 2:
            for yy in range(y0, y1):
                px[xx, yy] = mul(HAIR_DK, FACE_LIGHT[face])
    # 윤기 띠 (위쪽 큰 머리판에만)
    if c['name'] in ('hair_back', 'hair_side_r', 'hair_side_l') and y1 - y0 > 12:
        band = y0 + 4
        for xx in range(x0, x1):
            if (xx - x0) % 3 != 2:
                px[xx, band] = mul(HAIR_HI, FACE_LIGHT[face])
                if (xx - x0) % 4 == 0:
                    px[xx, band + 1] = mul(HAIR_HI, FACE_LIGHT[face])
    # 끝을 살짝 어둡게
    for xx in range(x0, x1):
        px[xx, y1 - 1] = mul(HAIR_DK, FACE_LIGHT[face])


EYE = [
    "KKKKKKKK",
    "KAAAAAAK",
    ".AHHBBA.",
    ".AHBBBA.",
    ".BBPPBB.",
    ".BCPPCB.",
    ".CCCCCC.",
    "..KKKK..",
]
EYE_COL = {'K': LASH, 'A': IRIS_A, 'B': IRIS_B, 'C': IRIS_C, 'P': PUPIL, 'H': WHITE}


def paint_face(r):
    x0, y0, x1, y1 = r
    fill(r, SKIN, 'north', grad=0.03)
    w = x1 - x0  # 26
    eye_top = y0 + 12
    for side in (0, 1):
        ex = x0 + (4 if side == 0 else w - 4 - len(EYE[0]))
        for ry, row in enumerate(EYE):
            cols = row if side == 0 else row[::-1]
            for rx, ch in enumerate(cols):
                if ch in EYE_COL:
                    px[ex + rx, eye_top + ry] = EYE_COL[ch] + (255,)
        # 눈꼬리 속눈썹
        tip = ex - 1 if side == 0 else ex + len(EYE[0])
        px[tip, eye_top] = LASH + (255,)
        px[tip, eye_top + 1] = LASH + (255,)
        # 볼 홍조
        bx = ex + 1
        for rx in range(5):
            px[bx + rx, eye_top + 9] = mix(SKIN, BLUSH, 0.55 if 0 < rx < 4 else 0.3)
    # 입
    mx = x0 + w // 2 - 1
    px[mx, eye_top + 10] = MOUTH + (255,)
    px[mx + 1, eye_top + 10] = MOUTH + (255,)
    px[mx, eye_top + 11] = mix(SKIN, MOUTH, 0.35)
    px[mx + 1, eye_top + 11] = mix(SKIN, MOUTH, 0.35)


for c in CUBES:
    rs = rects(c)
    mat = c['mat']
    for face, r in rs.items():
        if mat == 'skin':
            fill(r, SKIN, face)
        elif mat == 'face':
            if face == 'north':
                paint_face(r)
            else:
                fill(r, SKIN, face)
        elif mat == 'hair':
            paint_hair(r, face, c)
        elif mat == 'top':
            fill(r, TOP, face, grad=0.12)
            if c['name'] == 'chest' and face == 'north':
                # 파인 목선
                x0, y0, x1, y1 = r
                mid = (x0 + x1) // 2
                for dy in range(3):
                    for dx in range(-3 + dy, 3 - dy):
                        px[mid + dx, y0 + dy] = SKIN + (255,)
            if c['name'] == 'chest' and face == 'up':
                # 어깨끈 사이 피부
                x0, y0, x1, y1 = r
                for yy in range(y0, y1):
                    for xx in range(x0 + 3, x1 - 3):
                        px[xx, yy] = mul(SKIN, 1.04)
        elif mat == 'top_skin':
            # 허리: 위쪽 절반은 상의, 아래는 맨살 (배꼽티)
            x0, y0, x1, y1 = r
            if face in ('up', 'down'):
                fill(r, TOP if face == 'up' else SKIN, face)
                continue
            cut = y0 + (y1 - y0) // 2
            fill((x0, y0, x1, cut), TOP, face, grad=0.1)
            fill((x0, cut, x1, y1), SKIN, face)
            for xx in range(x0, x1):
                px[xx, cut - 1] = mul(TOP_HI, FACE_LIGHT[face])
        elif mat == 'shorts':
            fill(r, TOP_DK, face, grad=0.08)
            if c['name'] == 'pelvis' and face in ('north', 'south', 'east', 'west'):
                x0, y0, x1, y1 = r
                for xx in range(x0, x1):
                    px[xx, y0] = mul(TOP_HI, FACE_LIGHT[face])

# ── JSON ───────────────────────────
bones_out = []
for name, parent, pivot, rot in BONES:
    b = {'name': name, 'pivot': list(pivot)}
    if parent:
        b['parent'] = parent
    if rot:
        b['rotation'] = list(rot)
    cubes = []
    for c in CUBES:
        if c['bone'] != name:
            continue
        rs = rects(c)
        e = {'origin': [round(v, 4) for v in c['origin']], 'size': [round(v, 4) for v in c['size']],
             'uv': {k: bb_uv(k, r) for k, r in rs.items()}}
        if c['inflate']:
            e['inflate'] = c['inflate']
        if c['rot']:
            e['rotation'] = list(c['rot'])
            e['pivot'] = list(c['pivot'])
        cubes.append(e)
    if cubes:
        b['cubes'] = cubes
    bones_out.append(b)

doc = {
    'format_version': '1.12.0',
    'minecraft:geometry': [{
        'description': {'identifier': f'geometry.{NAME}', 'texture_width': TEX_W, 'texture_height': TEX_H,
                        'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1.5, 0]},
        'bones': bones_out,
    }],
    'abilitysurvival': {'texture': f'abilitysurvival:textures/avatar/{NAME}.png'},
}
os.makedirs(os.path.join(ROOT, 'avatar'), exist_ok=True)
os.makedirs(os.path.join(ROOT, 'textures', 'avatar'), exist_ok=True)
with open(os.path.join(ROOT, 'avatar', NAME + '.json'), 'w') as f:
    json.dump(doc, f, indent=1)
img.save(os.path.join(ROOT, 'textures', 'avatar', NAME + '.png'))
print('큐브', len(CUBES), '텍스처', TEX_W, TEX_H)
