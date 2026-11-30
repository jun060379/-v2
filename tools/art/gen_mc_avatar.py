"""바닐라 플레이어(64x64 스킨, 슬림 팔) 기준 아바타: 관절 나누기 (흉곽·허리·골반 / 팔꿈치 / 무릎).
텍스처는 각 플레이어의 스킨 ("skin"). 좌표는 베드락 단위(목 높이 24), 앞이 −z.
사용: python3 tools/art/gen_mc_avatar.py [출력 json]
"""
import json, sys

OUT = sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/assets/abilitysurvival/avatar/mc_f.json'
# 비율 (기본 = 바닐라). 길이: 흉곽·허리·골반, 허벅지·정강이 / 반폭: 흉곽·허리·골반 / 허벅지 위·아래 폭
P = dict(chestL=5, waistL=3, pelvisL=4, thighL=6, shinL=6, chest=4.0, waist=3.5, pelvis=4.1, depth=4.0,
         thighTop=4.0, thighLow=4.0, shin=4.0, legGap=0.0, boot=0.0, bootL=2.0, hair=0.5)
for a in sys.argv[2:]:
    k, v = a.split('='); P[k] = float(v)


def seg(origin, size, uv, dims, r0, r1, top, bottom, inflate=0.0):
    """스킨 상자 UV(uv=(u,v), dims=(w,h,d) 텍스처 픽셀)의 r0~r1 행만 쓰는 직육면체 한 마디"""
    u, v = uv
    w, h, d = dims
    faces = {
        'east': {'uv': [u, v + d + r0], 'uv_size': [d, r1 - r0]},            # x−쪽 (캐릭터 오른쪽)
        'north': {'uv': [u + d, v + d + r0], 'uv_size': [w, r1 - r0]},       # 앞
        'west': {'uv': [u + d + w, v + d + r0], 'uv_size': [d, r1 - r0]},    # x+쪽 (왼쪽)
        'south': {'uv': [u + 2 * d + w, v + d + r0], 'uv_size': [w, r1 - r0]},  # 뒤
    }
    if top:
        faces['up'] = {'uv': [u + d + w, v + d], 'uv_size': [-w, -d]}
    if bottom:
        faces['down'] = {'uv': [u + d + 2 * w, v], 'uv_size': [-w, d]}
    c = {'origin': [round(x, 4) for x in origin], 'size': [round(x, 4) for x in size], 'uv': faces}
    if inflate:
        c['inflate'] = inflate
    return c


def part(x0, x1, y0, y1, z0, z1, uv, ouv, dims, r0, r1, top, bottom, oinf=0.25):
    """기본층 + 바깥층(재킷·소매·바지) 한 쌍"""
    o, s = [x0, y0, z0], [x1 - x0, y1 - y0, z1 - z0]
    out = [seg(o, s, uv, dims, r0, r1, top, bottom)]
    if ouv:
        out.append(seg(o, s, ouv, dims, r0, r1, top, bottom, oinf))
    return out


B = []
def bone(name, parent, pivot, cubes):
    b = {'name': name, 'pivot': list(pivot), 'cubes': cubes}
    if parent:
        b['parent'] = parent
    B.append(b)

BODY = (8, 12, 4)
bone('Root', None, (0, 0, 0), [])
bone('AllBody', 'Root', (0, 0, 0), [])
# 몸통 3마디: 흉곽(0~5행) / 허리(5~8행) / 골반(8~12행)
L = P['thighL'] + P['shinL']
yP0 = L; yP1 = L + P['pelvisL']; yW1 = yP1 + P['waistL']; yC1 = yW1 + P['chestL']
dz = P['depth'] / 2
bone('Pelvis', 'AllBody', (0, yP0, 0), part(-P['pelvis'], P['pelvis'], yP0, yP1, -dz - 0.05, dz + 0.05, (16, 16), (16, 32), BODY, 8, 12, False, True))
bone('Waist', 'AllBody', (0, yP1, 0), part(-P['waist'], P['waist'], yP1, yW1, -dz + 0.15, dz - 0.15, (16, 16), (16, 32), BODY, 5, 8, False, False))
bone('UpperBody', 'AllBody', (0, yC1, 0), part(-P['chest'], P['chest'], yW1, yC1, -dz, dz, (16, 16), (16, 32), BODY, 0, 5, True, False))
Y = yC1 - 24
# 머리
bone('Head', 'UpperBody', (0, 24 + Y, 0), part(-4, 4, 24 + Y, 32 + Y, -4, 4, (0, 0), (32, 0), (8, 8, 8), 0, 8, True, True, P['hair']))
# 팔 (슬림 3px): 위팔 0~6행 / 아래팔 6~12행, 팔꿈치에서 꺾임
ARM = (3, 12, 4)
for nm, sx, uv, ouv in (('Right', -1, (40, 16), (40, 32)), ('Left', 1, (32, 48), (48, 48))):
    c = P['chest']; ax = c + 1.5
    x0, x1 = (-c - 3, -c) if sx < 0 else (c, c + 3)
    ad = min(2.0, dz)
    bone(nm + 'Arm', 'UpperBody', (sx * ax, 21.5 + Y, 0), part(x0, x1, 17.5 + Y, 23.5 + Y, -ad, ad, uv, ouv, ARM, 0, 6, True, False))
    bone(nm + 'ForeArm', nm + 'Arm', (sx * ax, 17.5 + Y, 0), part(x0, x1, 11.5 + Y, 17.5 + Y, -ad, ad, uv, ouv, ARM, 6, 12, False, True))
# 다리: 허벅지 0~6행 / 정강이 6~12행, 무릎에서 꺾임
LEG = (4, 12, 4)
for nm, sx, uv, ouv in (('Right', -1, (0, 16), (0, 32)), ('Left', 1, (16, 48), (0, 48))):
    cx = sx * (P['pelvis'] - P['thighTop'] / 2 + P['legGap'])  # 허벅지 바깥선 = 골반 바깥선
    kx = sx * (1.9 + P['legGap'])
    tL, sL = P['thighL'], P['shinL']
    def cols(c, w): return (c - w / 2, c + w / 2)
    t0 = cols(cx, P['thighTop']); t1 = cols((cx + kx) / 2, (P['thighTop'] + P['thighLow']) / 2); sh = cols(kx, P['shin'])
    cubes = part(t0[0], t0[1], sL + tL / 2, sL + tL, -2.1, 2.1, uv, ouv, LEG, 0, 3, True, False)
    cubes += part(t1[0], t1[1], sL, sL + tL / 2, -2.0, 2.0, uv, ouv, LEG, 3, 6, False, False)
    bone(nm + 'Leg', 'AllBody', (kx, L, 0), cubes)
    low = part(sh[0], sh[1], 0, sL, -2, 2, uv, ouv, LEG, 6, 12, False, True)
    if P['boot'] > 0:  # 신발: 정강이 아래 몇 행을 굵게 (스킨의 발 부분 무늬 그대로)
        b0 = cols(kx, P['shin'] + P['boot'])
        bl = P['bootL']; rows = 12 * 0 + 12 - max(1, round(6 * bl / sL))
        low += [seg([b0[0], 0, -2 - P['boot'] / 2 - 0.4], [b0[1] - b0[0], bl, 4 + P['boot'] + 0.4], uv, LEG, rows, 12, True, True)]
    bone(nm + 'LowerLeg', nm + 'Leg', (kx, sL, 0), low)

doc = {'format_version': '1.12.0',
       'minecraft:geometry': [{'description': {'identifier': 'geometry.mc_f', 'texture_width': 64, 'texture_height': 64}, 'bones': B}],
       'abilitysurvival': {'texture': 'skin', 'source': 'original (vanilla player layout)', 'license': 'same as mod', 'authors': ['jun060379']}}
json.dump(doc, open(OUT, 'w'), indent=1)
print('완료', OUT, '뼈', len(B), '큐브', sum(len(b['cubes']) for b in B))
