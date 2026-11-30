"""아바타 모델(.json, 베드락 지오메트리) 미리보기. 게임 로더(AvatarModel.java)와 같은 계산을 쓴다.
사용: python3 tools/avatar_preview.py model.json texture.png out.png [각도...]
"""
import json
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

FACES = [(6, 5, 1, 2), (3, 4, 8, 7), (1, 5, 8, 4), (2, 1, 4, 3), (6, 2, 3, 7), (5, 6, 7, 8)]
NAMES = ['up', 'down', 'east', 'north', 'west', 'south']


def rot_zyx(rx, ry, rz):
    """joml rotateZYX(z, y, x) = Rz·Ry·Rx (라디안)"""
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0, 0], [0, cx, -sx, 0], [0, sx, cx, 0], [0, 0, 0, 1]])
    Ry = np.array([[cy, 0, sy, 0], [0, 1, 0, 0], [-sy, 0, cy, 0], [0, 0, 0, 1]])
    Rz = np.array([[cz, -sz, 0, 0], [sz, cz, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]])
    return Rz @ Ry @ Rx


def T(v):
    m = np.eye(4)
    m[:3, 3] = v
    return m


def rot_about(p, rot):
    m = T(p)
    if rot is not None:
        m = m @ rot_zyx(*[math.radians(a) for a in rot])
    return m @ T(-np.array(p))


def load(path):
    doc = json.load(open(path))
    extra = doc.get('abilitysurvival', {})
    geo = doc['minecraft:geometry'][0]
    tw = geo['description'].get('texture_width', 64)
    th = geo['description'].get('texture_height', 64)
    bones = {b['name']: b for b in geo['bones']}
    s = extra.get('scale')
    if s is None:
        s = 1.0
        for b in geo['bones']:
            if b['name'].lower() == 'head' and 'pivot' in b and b['pivot'][1] > 1:
                s = 24.0 / b['pivot'][1]
    tm = lambda a: np.array([a[0] * s, 24 - a[1] * s, a[2] * s], float)
    world = {}

    def W(name):
        if name in world:
            return world[name]
        b = bones[name]
        pm = W(b['parent']) if b.get('parent') in bones else np.eye(4)
        p = tm(b.get('pivot', [0, 0, 0]))
        world[name] = pm @ rot_about(p, b.get('rotation'))
        return world[name]

    quads = []
    for b in geo['bones']:
        bw = W(b['name'])
        for c in b.get('cubes', []):
            o, sz = c['origin'], c['size']
            inf = c.get('inflate', 0)
            x0, x1 = (o[0] - inf) * s, (o[0] + sz[0] + inf) * s
            y0, y1 = 24 - (o[1] + sz[1] + inf) * s, 24 - (o[1] - inf) * s
            z0, z1 = (o[2] - inf) * s, (o[2] + sz[2] + inf) * s
            if c.get('mirror', b.get('mirror', False)):
                x0, x1 = x1, x0
            m = bw.copy()
            if 'rotation' in c:
                m = m @ rot_about(tm(c.get('pivot', [0, 0, 0])), c['rotation'])
            V = {1: (x0, y0, z0), 2: (x1, y0, z0), 3: (x1, y1, z0), 4: (x0, y1, z0),
                 5: (x0, y0, z1), 6: (x1, y0, z1), 7: (x1, y1, z1), 8: (x0, y1, z1)}
            V = {k: (m @ np.array([*v, 1.0]))[:3] for k, v in V.items()}
            uv = c.get('uv', [0, 0])
            rects = [None] * 6
            if isinstance(uv, dict):
                for i, n in enumerate(NAMES):
                    if n in uv:
                        u, v = uv[n]['uv']
                        w, h = uv[n].get('uv_size', [0, 0])
                        rects[i] = (u + w, v + h, u, v) if i <= 1 else (u, v, u + w, v + h)
            else:
                u, v = uv
                w, h, d = [math.floor(a + 1e-4) for a in sz]
                l, mm, n_, oo, p, q = u, u + d, u + d + w, u + d + 2 * w, u + 2 * d + w, u + 2 * d + 2 * w
                r, st, t = v, v + d, v + d + h
                rects = [(mm, r, n_, st), (n_, st, oo, r), (l, st, mm, t), (mm, st, n_, t), (n_, st, p, t), (p, st, q, t)]
            for i, f in enumerate(FACES):
                if rects[i] is None:
                    continue
                u1, v1, u2, v2 = rects[i]
                pts = np.array([V[k] for k in f])
                quads.append((pts, [(u2, v1), (u1, v1), (u1, v2), (u2, v2)]))
    return quads, tw, th


def render(quads, tex, yaw, scale=18, size=(420, 680), ground=640):
    img = Image.new('RGBA', size, (52, 58, 70, 255))
    a = math.radians(yaw)
    # 모델을 yaw 만큼 돌린 뒤 앞(−z)에서 봄. 화면 x = 모델 x, 화면 y = 모델 y − 24 (발 기준)
    R = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    tw, th = tex.size
    items = []
    for pts, uvs in quads:
        q = pts @ R.T
        sx = size[0] / 2 + q[:, 0] * scale
        sy = ground + (q[:, 1] - 24) * scale
        n = np.cross(q[1] - q[0], q[3] - q[0])
        light = 0.62 + 0.38 * abs(n[1] / (np.linalg.norm(n) + 1e-9)) * (1 if n[1] < 0 else 0.7) + 0.0
        items.append((q[:, 2].mean(), sx, sy, uvs, min(1.0, light)))
    items.sort(key=lambda it: -it[0])
    for depth, sx, sy, uvs, light in items:
        us = [u for u, v in uvs]; vs = [v for u, v in uvs]
        umin, umax, vmin, vmax = min(us), max(us), min(vs), max(vs)
        if umax - umin < 1e-3 or vmax - vmin < 1e-3:
            continue
        minx, miny = int(math.floor(min(sx))), int(math.floor(min(sy)))
        maxx, maxy = int(math.ceil(max(sx))) + 1, int(math.ceil(max(sy))) + 1
        if maxx - minx < 1 or maxy - miny < 1 or maxx - minx > 2000:
            continue
        K = 8
        crop = tex.crop((int(math.floor(umin)), int(math.floor(vmin)), int(math.ceil(umax)), int(math.ceil(vmax))))
        big = crop.resize((max(1, crop.size[0] * K), max(1, crop.size[1] * K)), Image.NEAREST)
        src = [((u - math.floor(umin)) * K, (v - math.floor(vmin)) * K) for u, v in uvs]
        dst = [(x - minx, y - miny) for x, y in zip(sx, sy)]
        A, B = [], []
        for (X, Y), (U, V) in zip(dst, src):
            A.append([X, Y, 1, 0, 0, 0, -U * X, -U * Y]); B.append(U)
            A.append([0, 0, 0, X, Y, 1, -V * X, -V * Y]); B.append(V)
        try:
            coef = np.linalg.solve(np.array(A, float), np.array(B, float))
        except np.linalg.LinAlgError:
            continue
        patch = big.transform((maxx - minx, maxy - miny), Image.PERSPECTIVE, tuple(coef), Image.NEAREST)
        arr = np.array(patch).astype(float)
        arr[..., :3] *= light
        patch = Image.fromarray(arr.clip(0, 255).astype('uint8'))
        mask = Image.new('L', patch.size, 0)
        ImageDraw.Draw(mask).polygon(dst, fill=255)
        mask = Image.fromarray(np.minimum(np.array(mask), (np.array(patch)[..., 3] > 8) * 255).astype('uint8'))
        img.paste(patch, (minx, miny), mask)
    return img


if __name__ == '__main__':
    model, texp, out = sys.argv[1:4]
    angles = [float(a) for a in sys.argv[4:]] or [0, 35, 90, 180]
    quads, tw, th = load(model)
    tex = Image.open(texp).convert('RGBA')
    if tex.size != (tw, th):
        tex = tex.resize((int(tw), int(th)), Image.NEAREST)
    views = [render(quads, tex, a) for a in angles]
    sheet = Image.new('RGBA', (sum(v.size[0] for v in views), views[0].size[1]))
    x = 0
    for v in views:
        sheet.paste(v, (x, 0)); x += v.size[0]
    sheet.save(out)
