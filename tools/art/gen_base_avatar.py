"""기본 소체(커스터마이징 바탕) 아바타 모델 + 텍스처 생성 — 2판.

참고 모델 8개(YSM 커뮤니티)의 비율을 실측해 평균값으로 잡음 (목 높이 24 기준):
  머리 큐브 5.6, 어깨 관절 ±2.85·높이 22.3, 팔꿈치 18.2, 엉덩이 관절 ±1.4·높이 14.4, 무릎 8.3,
  위팔 1.7~2.1, 허벅지 2.6, 정강이 2.3. 머리가 커 보이는 건 머리카락 부피로.
기법: 눈·입은 별도 큐브(고해상도 텍스처), 머리카락은 두 마디로 꺾인 가닥, 가슴·골반 별도 뼈.

- 블록벤치 베드락 지오메트리(YSM 표준 뼈 이름), 면별 UV(블록벤치 규칙) → 블록벤치에서 바로 열어 칠할 수 있음.
- 몸에 붙는 기본 이너웨어. 옷은 이 위에 파츠로 얹는 구조.
출력: src/main/resources/assets/abilitysurvival/avatar/base_f.json, textures/avatar/base_f.png
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'abilitysurvival')
NAME = 'base_f'

# ── 색 ──────────────────────────────
SKIN = (255, 214, 188)
SKIN_SH = (238, 176, 156)
BLUSH = (255, 150, 150)
HAIR = (54, 48, 72)
HAIR_HI = (112, 104, 148)
HAIR_SH = (30, 26, 42)
TOP = (44, 48, 70)
TOP_HI = (74, 80, 112)
TOP_SH = (30, 32, 50)
LASH = (40, 26, 38)
WHITE = (255, 255, 255)
IRIS_DK = (60, 30, 96)
IRIS = (132, 78, 220)
IRIS_LT = (226, 170, 255)
PUPIL = (34, 18, 52)
MOUTH = (200, 110, 116)
BROW = (70, 54, 70)

# ── 뼈 ─────────────────────────────
BONES = [
    ('Root', None, (0, 0, 0), None),
    ('AllBody', 'Root', (0, 0, 0), None),
    ('DownBody', 'AllBody', (0, 15.5, 0), None),
    ('UpBody', 'AllBody', (0, 17.6, 0), None),
    ('UpperBody', 'UpBody', (0, 19.6, 0), None),
    ('Bust', 'UpperBody', (0, 22.4, -1.15), (-12, 0, 0)),
    ('Head', 'UpperBody', (0, 24.0, 0), None),
    ('Face', 'Head', (0, 24.0, 0), None),
    ('Hair', 'Head', (0, 24.0, 0), None),
    ('RightArm', 'UpperBody', (-2.85, 22.3, 0), None),
    ('RightForeArm', 'RightArm', (-2.85, 18.2, 0), None),
    ('RightHand', 'RightForeArm', (-2.85, 14.6, 0), None),
    ('LeftArm', 'UpperBody', (2.85, 22.3, 0), None),
    ('LeftForeArm', 'LeftArm', (2.85, 18.2, 0), None),
    ('LeftHand', 'LeftForeArm', (2.85, 14.6, 0), None),
    ('RightLeg', 'DownBody', (-1.4, 14.4, 0), None),
    ('RightLowerLeg', 'RightLeg', (-1.4, 8.3, 0), None),
    ('RightFoot', 'RightLowerLeg', (-1.4, 1.0, 0), None),
    ('LeftLeg', 'DownBody', (1.4, 14.4, 0), None),
    ('LeftLowerLeg', 'LeftLeg', (1.4, 8.3, 0), None),
    ('LeftFoot', 'LeftLowerLeg', (1.4, 1.0, 0), None),
]
EXTRA_BONES = []  # 머리카락 가닥 마디 등 (코드에서 추가)

CUBES = []


def cube(bone, mat, cx, y0, cz, w, h, d, k=2, rot=None, pivot=None, name=''):
    CUBES.append(dict(bone=bone, mat=mat, origin=[cx - w / 2, y0, cz - d / 2], size=[w, h, d], k=k, rot=rot,
                      pivot=pivot, name=name))


def limb(bone, mat, x, y0, y1, w, d, cz=0.0, **kw):
    cube(bone, mat, x, y0, cz, w, y1 - y0, d, **kw)


def strand(parent, name, x, z, top, mid, bottom, w, d, tilt1=(0, 0, 0), tilt2=(0, 0, 0), w2=None, d2=None, k=4):
    """두 마디 머리카락 가닥: 위 마디(top→mid) + 아래 마디(mid→bottom, 끝이 가늘어짐)"""
    EXTRA_BONES.append((name, parent, (x, top, z), tilt1 if any(tilt1) else None))
    cube(name, 'hair', x, mid, z, w, top - mid, d, k=k, name=name + '_a')
    EXTRA_BONES.append((name + '2', name, (x, mid, z), tilt2 if any(tilt2) else None))
    cube(name + '2', 'hair_tip', x, bottom, z, w2 if w2 else w * 0.7, mid - bottom, d2 if d2 else d * 0.85, k=k,
         name=name + '_b')


# ── 머리·얼굴 (머리 큐브 5.6: y 24.3~29.9, x·z ±2.8) ──
cube('Head', 'face', 0, 24.3, 0, 5.6, 5.6, 5.6, k=5, name='head')
# 눈: 얼굴 앞에 살짝 붙인 별도 큐브 (고해상도)
for sx, nm in ((-1, 'R'), (1, 'L')):
    cube('Face', 'eye_' + nm, 1.22 * sx, 25.15, -2.86, 1.9, 2.05, 0.12, k=12, name='eye_' + nm)
    cube('Face', 'brow', 1.25 * sx, 27.55, -2.86, 1.1, 0.18, 0.1, k=10, rot=(0, 0, -8 * sx),
         pivot=(1.25 * sx, 27.64, -2.86), name='brow_' + nm)
cube('Face', 'mouth', 0, 24.62, -2.84, 0.38, 0.2, 0.1, k=10, name='mouth')
cube('UpperBody', 'skin', 0, 23.3, 0.1, 1.4, 1.4, 1.4, name='neck')

# ── 몸통 (짧고 좁게) ──
cube('UpperBody', 'top', 0, 19.7, 0, 4.4, 3.2, 2.6, name='chest')
cube('UpperBody', 'top', 0, 22.7, 0, 3.8, 0.9, 2.3, name='chest_top')
cube('Bust', 'top', 0, 20.3, -1.45, 3.8, 2.0, 0.9, name='bust')
cube('UpBody', 'waist', 0, 17.4, 0.05, 3.4, 2.5, 2.2, name='waist')
cube('DownBody', 'shorts', 0, 14.1, 0, 4.3, 2.6, 2.7, name='pelvis')
cube('DownBody', 'shorts', 0, 13.9, 1.05, 4.0, 2.2, 0.9, name='hip_back')
# ── 팔 (가늘게) ──
for side, sx in (('Right', -1), ('Left', 1)):
    x = 2.85 * sx
    limb(f'{side}Arm', 'skin', x, 21.2, 22.9, 1.85, 1.85, name='shoulder')
    limb(f'{side}Arm', 'skin', x, 18.1, 21.4, 1.65, 1.65, name='upper_arm')
    limb(f'{side}ForeArm', 'skin', x, 15.6, 18.3, 1.5, 1.5, name='forearm')
    limb(f'{side}ForeArm', 'skin', x, 14.5, 15.8, 1.3, 1.35, name='wrist')
    limb(f'{side}Hand', 'skin', x, 12.9, 14.7, 1.35, 1.7, name='hand')
# ── 다리 (허벅지 통통, 아래로 가늘게) ──
for side, sx in (('Right', -1), ('Left', 1)):
    x = 1.4 * sx
    limb(f'{side}Leg', 'shorts', x, 12.6, 14.9, 2.7, 2.8, name='thigh_top')
    limb(f'{side}Leg', 'skin', x, 10.4, 12.8, 2.6, 2.7, name='thigh')
    limb(f'{side}Leg', 'skin', x, 8.2, 10.6, 2.3, 2.4, name='knee_up')
    limb(f'{side}LowerLeg', 'skin', x, 4.9, 8.4, 2.2, 2.35, cz=0.1, name='calf')
    limb(f'{side}LowerLeg', 'skin', x, 1.0, 5.1, 1.65, 1.85, name='ankle')
    cube(f'{side}Foot', 'skin', x, 0.0, -0.5, 1.75, 1.05, 3.0, name='foot')

# ── 머리카락 (머리보다 한참 크게, 가닥) ──
H = 'Hair'
cube(H, 'hair', 0, 29.5, 0.15, 6.5, 1.1, 6.5, k=4, name='cap')
cube(H, 'hair', 0, 30.5, 0.35, 5.4, 0.6, 5.2, k=4, name='crown')
cube(H, 'hair', 0, 23.6, 3.15, 6.4, 6.6, 0.9, k=4, name='back')
for sx, nm in ((-1, 'R'), (1, 'L')):
    cube(H, 'hair', 3.15 * sx, 24.8, 0.25, 0.8, 5.2, 5.95, k=4, name='side_' + nm)
# 긴 뒷머리 (두 마디, 등으로 흘러내림)
strand(H, 'LongHair', 0, 3.3, 25.0, 19.5, 15.5, 6.0, 0.9, tilt1=(-6, 0, 0), tilt2=(-6, 0, 0), w2=5.0, d2=0.8)
for sx, nm in ((-1, 'R'), (1, 'L')):
    strand(H, 'BackLock' + nm, 2.7 * sx, 2.8, 27.0, 21.0, 16.5, 1.3, 1.1, tilt1=(-4, 0, 4 * sx),
           tilt2=(-3, 0, 3 * sx))
# 옆 가닥 (얼굴을 감싸며 어깨 앞까지)
for sx, nm in ((-1, 'R'), (1, 'L')):
    strand(H, 'SideLock' + nm, 3.0 * sx, -2.2, 29.6, 25.0, 21.2, 1.05, 1.1, tilt1=(0, 0, 5 * sx),
           tilt2=(4, 0, -3 * sx))
    strand(H, 'SideLockB' + nm, 3.25 * sx, -0.6, 29.4, 25.6, 22.8, 0.9, 1.4, tilt1=(0, 0, 7 * sx),
           tilt2=(0, 0, 4 * sx))
# 앞머리 7가닥 (두 마디, 끝이 뾰족, 길이 들쭉날쭉)
BANGS = [(-2.5, 26.9, 12), (-1.75, 27.4, 6), (-0.95, 26.9, 3), (-0.15, 27.5, 0), (0.65, 26.95, -2), (1.45, 27.45, -5),
         (2.25, 26.9, -8), (2.75, 27.6, -14)]
for i, (x, bottom, t) in enumerate(BANGS):
    mid = (30.2 + bottom) / 2 + 0.3
    strand(H, f'Bang{i}', x, -3.05 - 0.04 * (i % 2), 30.2, mid, bottom, 1.15, 0.6, tilt1=(-5, 0, t * 0.5),
           tilt2=(-8, 0, t * 0.7), w2=0.8, d2=0.5)
# 바보털
EXTRA_BONES.append(('Ahoge', H, (0.2, 31.0, 0.0), (-20, 0, 15)))
cube('Ahoge', 'hair', 0.2, 31.0, 0.0, 0.3, 1.4, 0.3, k=4, name='ahoge_a')
EXTRA_BONES.append(('Ahoge2', 'Ahoge', (0.2, 32.4, 0.0), (45, 0, 0)))
cube('Ahoge2', 'hair_tip', 0.2, 32.4, 0.0, 0.25, 1.0, 0.25, k=4, name='ahoge_b')


# ── UV 배치 ─────────────────────────
def face_sizes(c):
    return [max(1, math.ceil(s * c['k'] - 1e-6)) for s in c['size']]


def pack(tex_w):
    x = y = row_h = 0
    for c in sorted(CUBES, key=lambda c: -(face_sizes(c)[2] + face_sizes(c)[1])):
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
assert need <= TEX_H, need


def rects(c):
    w, h, d = face_sizes(c)
    u, v = c['uvo']
    return {
        'up': (u + d, v, u + d + w, v + d), 'down': (u + d + w, v, u + d + 2 * w, v + d),
        'east': (u, v + d, u + d, v + d + h), 'north': (u + d, v + d, u + d + w, v + d + h),
        'west': (u + d + w, v + d, u + 2 * d + w, v + d + h), 'south': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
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
LIGHT = {'up': 1.05, 'down': 0.8, 'north': 1.0, 'east': 0.93, 'west': 0.93, 'south': 0.9}


def col(c, f=1.0):
    return tuple(max(0, min(255, int(round(a * f)))) for a in c[:3]) + (255,)


def mix(a, b, t):
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3)) + (255,)


def fill(r, color, face, top=0.0, bottom=0.08, shade=None):
    x0, y0, x1, y1 = r
    hgt = max(1, y1 - y0)
    for yy in range(y0, y1):
        t = (yy - y0) / hgt
        c = mix(color, shade, t * 0.5) if shade else color
        f = LIGHT[face] * (1 + top * (1 - t) - bottom * t)
        for xx in range(x0, x1):
            px[xx, yy] = col(c, f)


def paint_hair(r, face, tip):
    x0, y0, x1, y1 = r
    w, h = x1 - x0, y1 - y0
    fill(r, HAIR, face, top=0.06, bottom=0.2, shade=HAIR_SH)
    if face in ('up', 'down'):
        return
    # 가닥 결: 세로 어두운 줄
    for xx in range(x0, x1):
        if (xx - x0) % 3 == 2 and w > 3:
            for yy in range(y0, y1):
                px[xx, yy] = col(mix(HAIR, HAIR_SH, 0.7), LIGHT[face])
    # 윤기: 위쪽 1/4 지점 밝은 띠 (끊긴 점선)
    if not tip and h >= 8:
        band = y0 + max(2, h // 4)
        for xx in range(x0, x1):
            if (xx - x0) % 3 != 2:
                px[xx, band] = col(HAIR_HI, LIGHT[face])
                if (xx - x0) % 2 == 0 and band + 1 < y1:
                    px[xx, band + 1] = col(mix(HAIR, HAIR_HI, 0.5), LIGHT[face])
    # 끝 마디: 맨 끝 어둡게, 바깥 모서리 투명(뾰족하게)
    if tip:
        for xx in range(x0, x1):
            px[xx, y1 - 1] = col(HAIR_SH, LIGHT[face])
        if w >= 3:
            px[x0, y1 - 1] = (0, 0, 0, 0)
            px[x1 - 1, y1 - 1] = (0, 0, 0, 0)


def paint_face_skin(r, face):
    fill(r, SKIN, face, top=0.02, bottom=0.04)
    if face == 'north':
        x0, y0, x1, y1 = r
        w, h = x1 - x0, y1 - y0
        for sx in (0, 1):  # 볼 홍조 (눈 아래)
            cx = x0 + (int(w * 0.2) if sx == 0 else int(w * 0.8))
            cy = y0 + int(h * 0.86)
            for dx in range(-3, 3):
                for dy in range(0, 2):
                    px[cx + dx, cy + dy] = mix(SKIN, BLUSH, 0.45 if abs(dx + 0.5) < 2 else 0.22)
        for xx in range(x0, x1):  # 턱 그림자
            px[xx, y1 - 1] = mix(SKIN, SKIN_SH, 0.6)


def paint_eye(r, face, right):
    """눈 큐브 앞면 (약 23x25): 두꺼운 위 속눈썹+눈꼬리, 큰 세로 타원 홍채(위 어둡고 아래 밝음), 세로 눈동자,
    하이라이트 2개, 안쪽에만 작은 흰자, 옅은 아래 속눈썹. 오른눈은 좌우 반전."""
    x0, y0, x1, y1 = r
    if face != 'north':
        for yy in range(y0, y1):
            for xx in range(x0, x1):
                px[xx, yy] = col(LASH)
        return
    w, h = x1 - x0, y1 - y0
    for yy in range(y0, y1):
        for xx in range(x0, x1):
            px[xx, yy] = (0, 0, 0, 0)

    def P(x, y, c):
        x, y = int(x), int(y)
        if 0 <= x < w and 0 <= y < h:
            xx = x if right else w - 1 - x  # x=0 이 눈 안쪽(코 쪽)
            px[x0 + xx, y0 + y] = c if len(c) == 4 else c + (255,)
    # 홍채: 세로로 긴 타원
    cx, cy = w * 0.52, h * 0.55
    rx, ry = w * 0.36, h * 0.42
    for y in range(h):
        for x in range(w):
            nx, ny = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            d = nx * nx + ny * ny
            if d <= 1.0:
                t = (y - (cy - ry)) / (2 * ry)
                if t < 0.45:
                    c = mix(IRIS_DK, IRIS, t / 0.45)
                else:
                    c = mix(IRIS, IRIS_LT, min(1.0, (t - 0.45) / 0.5))
                if d > 0.78:  # 홍채 테두리 어둡게
                    c = mix(c, IRIS_DK, 0.55)
                P(x, y, c)
    # 눈동자 (세로 타원)
    for y in range(h):
        for x in range(w):
            nx, ny = (x + 0.5 - cx) / (rx * 0.38), (y + 0.5 - (cy - 0.5)) / (ry * 0.48)
            if nx * nx + ny * ny <= 1.0:
                P(x, y, PUPIL)
    # 위 속눈썹: 두껍고 바깥으로 갈수록 내려오는 눈꼬리
    top = int(cy - ry) - 1
    for x in range(0, w):
        thick = 3 if x < w - 4 else 4
        for t in range(thick):
            P(x, top + t + (1 if x < 2 else 0), LASH)
    for t in range(5):  # 바깥 눈꼬리
        P(w - 1, top + 2 + t, LASH)
        P(w - 2, top + 3 + t, LASH)
    for x in range(2, w - 3):  # 속눈썹 아래 그림자 한 줄
        P(x, top + 3, mix(IRIS_DK, LASH, 0.5))
    # 아래 속눈썹 (옅게, 바깥쪽 위주)
    bot = int(cy + ry)
    for x in range(int(w * 0.35), w - 2):
        P(x, bot, mix(SKIN, LASH, 0.5))
    # 하이라이트: 큰 것 (위 안쪽), 작은 것 (아래 바깥)
    hx, hy = int(cx - rx * 0.55), int(cy - ry * 0.55)
    for dy in range(4):
        for dx in range(4):
            if (dx, dy) not in ((0, 0), (3, 0), (0, 3), (3, 3)):
                P(hx + dx, hy + dy, WHITE)
    P(int(cx + rx * 0.35), int(cy + ry * 0.45), WHITE)
    P(int(cx + rx * 0.35) + 1, int(cy + ry * 0.45), WHITE)
    P(int(cx + rx * 0.35), int(cy + ry * 0.45) + 1, mix(WHITE, IRIS_LT, 0.5))


def paint_solid(r, c):
    x0, y0, x1, y1 = r
    for yy in range(y0, y1):
        for xx in range(x0, x1):
            px[xx, yy] = col(c)


for c in CUBES:
    m = c['mat']
    for face, r in rects(c).items():
        if m == 'skin':
            fill(r, SKIN, face, shade=SKIN_SH, bottom=0.04)
        elif m == 'face':
            paint_face_skin(r, face)
        elif m in ('hair', 'hair_tip'):
            paint_hair(r, face, m == 'hair_tip')
        elif m.startswith('eye_'):
            paint_eye(r, face, m == 'eye_R')
        elif m == 'brow':
            paint_solid(r, BROW)
        elif m == 'mouth':
            paint_solid(r, MOUTH)
        elif m == 'top':
            fill(r, TOP, face, top=0.06, bottom=0.12, shade=TOP_SH)
            x0, y0, x1, y1 = r
            if c['name'] == 'bust' and face == 'north':
                for xx in range(x0, x1):
                    px[xx, y1 - 1] = col(TOP_SH)
                    px[xx, y0] = col(TOP_HI)
            if c['name'] == 'chest_top' and face in ('north', 'up'):
                mid = (x0 + x1) // 2  # 파인 목선
                for yy in range(y0, y1):
                    for dx in range(-2, 2):
                        px[mid + dx, yy] = col(SKIN, LIGHT[face])
        elif m == 'waist':
            x0, y0, x1, y1 = r
            if face in ('up', 'down'):
                fill(r, SKIN, face)
                continue
            cut = y0 + max(1, (y1 - y0) // 4)
            fill((x0, y0, x1, cut), TOP, face)
            fill((x0, cut, x1, y1), SKIN, face, shade=SKIN_SH)
            for xx in range(x0, x1):
                px[xx, cut - 1] = col(TOP_HI, LIGHT[face])
        elif m == 'shorts':
            fill(r, TOP_SH, face, bottom=0.1)
            x0, y0, x1, y1 = r
            if face not in ('up', 'down'):
                for xx in range(x0, x1):
                    px[xx, y1 - 1] = col(TOP_HI, LIGHT[face])

# ── JSON ───────────────────────────
bones_out = []
for name, parent, pivot, rot in BONES + EXTRA_BONES:
    b = {'name': name, 'pivot': [round(v, 4) for v in pivot]}
    if parent:
        b['parent'] = parent
    if rot:
        b['rotation'] = list(rot)
    cubes = []
    for c in CUBES:
        if c['bone'] != name:
            continue
        e = {'origin': [round(v, 4) for v in c['origin']], 'size': [round(v, 4) for v in c['size']],
             'uv': {k: bb_uv(k, r) for k, r in rects(c).items()}}
        if c['rot']:
            e['rotation'] = list(c['rot'])
            e['pivot'] = list(c['pivot'])
        cubes.append(e)
    if cubes:
        b['cubes'] = cubes
    bones_out.append(b)

doc = {'format_version': '1.12.0', 'minecraft:geometry': [{
    'description': {'identifier': f'geometry.{NAME}', 'texture_width': TEX_W, 'texture_height': TEX_H,
                    'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1.5, 0]},
    'bones': bones_out}],
    'abilitysurvival': {'texture': f'abilitysurvival:textures/avatar/{NAME}.png'}}
os.makedirs(os.path.join(ROOT, 'avatar'), exist_ok=True)
os.makedirs(os.path.join(ROOT, 'textures', 'avatar'), exist_ok=True)
with open(os.path.join(ROOT, 'avatar', NAME + '.json'), 'w') as f:
    json.dump(doc, f, indent=1)
img.save(os.path.join(ROOT, 'textures', 'avatar', NAME + '.png'))
print('큐브', len(CUBES), '뼈', len(bones_out), '텍스처', TEX_W, TEX_H)
