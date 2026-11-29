"""모션 미리보기: 애니메이션 JSON을 읽어 블록 인간으로 장면들을 그려 PNG로 저장한다.

사용법:
  python3 tools/preview_animation.py <파일.json> [애니메이션 이름] [--frames 8] [--negate-xy] [-o out.png]

- Blockbench(bedrock/geckolib) 형식만 지원: 각도는 도, 시간은 초, 위치는 픽셀
- Player Animation Library와 같은 해석: 회전 = 도→라디안 그대로 ModelPart 회전, 위치 y는 위가 +
- 모델 좌표: 마크 모델 공간 (y는 아래가 +, 정면은 -z, 오른팔은 -x)
- --negate-xy: X·Y 회전 부호를 뒤집어 보는 비교용 옵션 (형식 차이 확인용)
"""
import argparse
import json
import math

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib import font_manager

for _f in ("Noto Sans CJK KR", "Noto Serif CJK KR", "Noto Sans CJK JP", "Noto Serif CJK SC", "NanumGothic"):
    if any(_f == f.name for f in font_manager.fontManager.ttflist):
        plt.rcParams["font.family"] = _f
        break
import numpy as np
from mpl_toolkits.mplot3d.art3d import Poly3DCollection

# 부위: (피벗, 상자 최소, 상자 최대, 색)
PARTS = {
    "head": ((0, 0, 0), (-4, -8, -4), (4, 0, 4), "#e8b796"),
    "torso": ((0, 0, 0), (-4, 0, -2), (4, 12, 2), "#3b6fb6"),
    "right_arm": ((-5, 2, 0), (-3, -2, -2), (1, 10, 2), "#d9534f"),
    "left_arm": ((5, 2, 0), (-1, -2, -2), (3, 10, 2), "#5cb85c"),
    "right_leg": ((-1.9, 12, 0), (-2, 0, -2), (2, 12, 2), "#8a4fb0"),
    "left_leg": ((1.9, 12, 0), (-2, 0, -2), (2, 12, 2), "#c9a227"),
}


def keyframes(channel):
    """{"0.0": {"vector": [..]}, ...} 또는 [..] → [(t, [x,y,z])]"""
    if isinstance(channel, list):
        return [(0.0, channel)]
    out = []
    for t, v in channel.items():
        if isinstance(v, dict):
            v = v.get("vector") or v.get("post") or v.get("pre")
        if isinstance(v, (int, float)):
            v = [v, 0, 0]
        out.append((float(t), [float(x) for x in v]))
    out.sort()
    return out


def sample(kfs, t):
    if not kfs:
        return None
    if t <= kfs[0][0]:
        return kfs[0][1]
    for (t0, v0), (t1, v1) in zip(kfs, kfs[1:]):
        if t0 <= t <= t1:
            a = 0 if t1 == t0 else (t - t0) / (t1 - t0)
            return [v0[i] + (v1[i] - v0[i]) * a for i in range(3)]
    return kfs[-1][1]


def rot_matrix(xr, yr, zr):
    """ModelPart.translateAndRotate 순서: Z → Y → X (rotateZYX)"""
    cx, sx = math.cos(xr), math.sin(xr)
    cy, sy = math.cos(yr), math.sin(yr)
    cz, sz = math.cos(zr), math.sin(zr)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def box_faces(mn, mx):
    x0, y0, z0 = mn
    x1, y1, z1 = mx
    v = np.array([[x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0],
                  [x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]], dtype=float)
    idx = [[0, 1, 2, 3], [4, 5, 6, 7], [0, 1, 5, 4], [2, 3, 7, 6], [1, 2, 6, 5], [0, 3, 7, 4]]
    return v, idx


def pose_at(bones, t, negate_xy):
    pose = {}
    b = bones.get("body", {})
    brot = sample(keyframes(b["rotation"]), t) if "rotation" in b else None
    bpos = sample(keyframes(b["position"]), t) if "position" in b else None
    pose["__body__"] = ([math.radians(r) for r in (brot or [0, 0, 0])], bpos or [0, 0, 0])
    for name in PARTS:
        b = bones.get(name, {})
        rot = sample(keyframes(b["rotation"]), t) if "rotation" in b else None
        pos = sample(keyframes(b["position"]), t) if "position" in b else None
        bend = sample(keyframes(b["bend"]), t) if "bend" in b else None
        rot = rot or [0, 0, 0]
        pos = pos or [0, 0, 0]
        if negate_xy:
            rot = [-rot[0], -rot[1], rot[2]]
        pose[name] = ([math.radians(r) for r in rot], pos, math.radians(bend[0]) if bend else 0.0)
    return pose


def draw(ax, pose, elev, azim, title):
    (bxr, byr, bzr), bpos = pose["__body__"]
    hip = np.array([0, 12, 0], dtype=float)
    body_rot = rot_matrix(bxr, byr, bzr)
    body_off = np.array([bpos[0], -bpos[1], bpos[2]], dtype=float)
    for name, (pivot, mn, mx, color) in PARTS.items():
        (xr, yr, zr), pos, bend = pose[name]
        p = np.array(pivot, dtype=float) + np.array([pos[0], -pos[1], pos[2]])
        pieces = []
        if name.endswith("_arm") or name.endswith("_leg"):
            # 관절: 팔다리를 위·아래 반으로 나눠 아래쪽을 가운데에서 굽힘 (Bendable Cuboids 근사)
            # 굽힘 값은 음수가 정방향: 다리는 종아리가 뒤로, 팔은 아래팔이 앞으로
            mid = (mn[1] + mx[1]) / 2
            ang = -bend if name.endswith("_leg") else bend
            upper = box_faces(mn, (mx[0], mid, mx[2]))
            lv, li = box_faces((mn[0], mid, mn[2]), mx)
            jr = rot_matrix(ang, 0, 0)
            joint = np.array([0, mid, (mn[2] + mx[2]) / 2])
            lv = (jr @ (lv - joint).T).T + joint
            pieces = [upper, (lv, li)]
        else:
            pieces = [box_faces(mn, mx)]
        for v, idx in pieces:
            v = (rot_matrix(xr, yr, zr) @ v.T).T + p
            # body 뼈: 골반(모델 y=12)을 축으로 몸 전체를 돌리고 옮김 (Player Animation Library와 같은 해석)
            v = (body_rot @ (v - hip).T).T + hip + body_off
            # 화면용: 모델 좌표(y 아래+, 정면 -z) → 그림 좌표(위+, 정면 +y)
            w = np.stack([v[:, 0], -v[:, 2], -v[:, 1]], axis=1)
            polys = [[w[i] for i in f] for f in idx]
            ax.add_collection3d(Poly3DCollection(polys, facecolor=color, edgecolor="k", linewidths=0.3, alpha=0.95))
    # 바닥 (발바닥 높이, 모델 y=24) — 발이 파묻히는지 확인용
    g = np.array([[-14, -14, -24], [14, -14, -24], [14, 14, -24], [-14, 14, -24]])
    ax.add_collection3d(Poly3DCollection([g], facecolor="#bbbbbb", alpha=0.25, edgecolor="none"))
    ax.set_xlim(-18, 18)
    ax.set_ylim(-18, 18)
    ax.set_zlim(-26, 14)
    ax.set_box_aspect((1, 1, 1.1))
    ax.view_init(elev=elev, azim=azim)
    ax.set_axis_off()
    ax.set_title(title, fontsize=8)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("file")
    ap.add_argument("name", nargs="?")
    ap.add_argument("--frames", type=int, default=8)
    ap.add_argument("--negate-xy", action="store_true")
    ap.add_argument("-o", "--out", default="preview.png")
    args = ap.parse_args()

    data = json.load(open(args.file))
    anims = data["animations"]
    name = args.name or next(iter(anims))
    anim = anims[name]
    length = float(anim.get("animation_length", 1.0))
    bones = anim.get("bones", {})

    n = args.frames
    views = [(10, -90, "정면"), (10, 180, "오른쪽 옆"), (20, -135, "비스듬히"), (80, -90, "위에서")]
    fig = plt.figure(figsize=(2.0 * n, 2.3 * len(views)))
    for r, (elev, azim, label) in enumerate(views):
        for c in range(n):
            t = length * c / (n - 1)
            ax = fig.add_subplot(len(views), n, r * n + c + 1, projection="3d")
            draw(ax, pose_at(bones, t, args.negate_xy), elev, azim, f"{label} {t:.2f}s")
    fig.suptitle(f"{name} ({length}s){' [X/Y 반전]' if args.negate_xy else ''}", fontsize=10)
    plt.tight_layout()
    fig.savefig(args.out, dpi=95)
    print(args.out)


if __name__ == "__main__":
    main()
