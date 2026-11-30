"""바닐라 플레이어(64x64 스킨, 슬림 팔) 기준 아바타: 관절 나누기 (흉곽·허리·골반 / 팔꿈치 / 무릎).
텍스처는 각 플레이어의 스킨 ("skin"). 좌표는 베드락 단위(목 높이 24), 앞이 −z.
사용: python3 tools/art/gen_mc_avatar.py [출력 json]
"""
import json, sys

OUT = sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/assets/abilitysurvival/avatar/mc_f.json'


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
# 몸통 3마디: 흉곽(0~5행) / 허리(5~8행, 살짝 좁게) / 골반(8~12행)
bone('Pelvis', 'AllBody', (0, 12, 0), part(-4.1, 4.1, 12, 16, -2.05, 2.05, (16, 16), (16, 32), BODY, 8, 12, False, True))
bone('Waist', 'AllBody', (0, 16, 0), part(-3.5, 3.5, 16, 19, -1.85, 1.85, (16, 16), (16, 32), BODY, 5, 8, False, False))
bone('UpperBody', 'AllBody', (0, 24, 0), part(-4, 4, 19, 24, -2, 2, (16, 16), (16, 32), BODY, 0, 5, True, False))
# 머리
bone('Head', 'UpperBody', (0, 24, 0), part(-4, 4, 24, 32, -4, 4, (0, 0), (32, 0), (8, 8, 8), 0, 8, True, True, 0.5))
# 팔 (슬림 3px): 위팔 0~6행 / 아래팔 6~12행, 팔꿈치에서 꺾임
ARM = (3, 12, 4)
for nm, sx, uv, ouv in (('Right', -1, (40, 16), (40, 32)), ('Left', 1, (32, 48), (48, 48))):
    x0, x1 = (-7, -4) if sx < 0 else (4, 7)
    bone(nm + 'Arm', 'UpperBody', (sx * 5, 21.5, 0), part(x0, x1, 17.5, 23.5, -2, 2, uv, ouv, ARM, 0, 6, True, False))
    bone(nm + 'ForeArm', nm + 'Arm', (sx * 5, 17.5, 0), part(x0, x1, 11.5, 17.5, -2, 2, uv, ouv, ARM, 6, 12, False, True))
# 다리: 허벅지 0~6행 / 정강이 6~12행, 무릎에서 꺾임
LEG = (4, 12, 4)
for nm, sx, uv, ouv in (('Right', -1, (0, 16), (0, 32)), ('Left', 1, (16, 48), (0, 48))):
    x0, x1 = (-3.9, 0.1) if sx < 0 else (-0.1, 3.9)
    bone(nm + 'Leg', 'AllBody', (sx * 1.9, 12, 0), part(x0, x1, 6, 12, -2, 2, uv, ouv, LEG, 0, 6, True, False))
    bone(nm + 'LowerLeg', nm + 'Leg', (sx * 1.9, 6, 0), part(x0, x1, 0, 6, -2, 2, uv, ouv, LEG, 6, 12, False, True))

doc = {'format_version': '1.12.0',
       'minecraft:geometry': [{'description': {'identifier': 'geometry.mc_f', 'texture_width': 64, 'texture_height': 64}, 'bones': B}],
       'abilitysurvival': {'texture': 'skin', 'source': 'original (vanilla player layout)', 'license': 'same as mod', 'authors': ['jun060379']}}
json.dump(doc, open(OUT, 'w'), indent=1)
print('완료', OUT, '뼈', len(B), '큐브', sum(len(b['cubes']) for b in B))
