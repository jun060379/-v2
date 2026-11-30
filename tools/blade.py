"""손에 든 검의 칼끝 방향 계산 (마크 손 아이템 그리기 순서를 그대로 옮김) + 원하는 방향이 되는 손목(right_item) 각도 찾기.
순서: 팔(ZYX) → 팔꿈치 굽힘(X) → 손 기준 X-90 → Y180 → 손목(PAL: Z(-y) Y(-z) X(-x)) → 쥐는 자세(display XYZ 0,-90,55) → 모델 칼날(대각선)
좌표: 모델 공간 (y 아래+, 정면 -z, +x = 캐릭터 왼쪽)
"""
import math
import numpy as np


def Rx(d):
    a = math.radians(d); c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def Ry(d):
    a = math.radians(d); c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def Rz(d):
    a = math.radians(d); c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


BLADE = np.array([math.sin(math.radians(45)), math.cos(math.radians(45)), 0.0])  # 모델 안에서 칼끝 방향 (Z -45도)


def blade_dir(arm_rot, fold, wrist=(0, 0, 0), body=(0, 0, 0)):
    ax, ay, az = arm_rot
    wx, wy, wz = wrist
    m = Rx(body[0]) @ Ry(body[1]) @ Rz(body[2]) if any(body) else np.eye(3)
    m = m @ Rz(az) @ Ry(ay) @ Rx(ax)          # 팔
    m = m @ Rx(-fold)                         # 팔꿈치 (게임 값 = -fold)
    m = m @ Rx(-90) @ Ry(180)                 # 손 기준
    m = m @ Rz(-wy) @ Ry(-wz) @ Rx(-wx)       # 손목 (PAL right_item)
    m = m @ Rx(0) @ Ry(-90) @ Rz(55)          # 쥐는 자세 (thirdperson_righthand)
    v = m @ BLADE
    return v / np.linalg.norm(v)


def describe(v):
    """화면(정면 카메라) 기준 설명: 오른쪽 = 캐릭터 왼쪽(+x), 위 = -y, 카메라 쪽 = -z"""
    x, y, z = v
    parts = []
    parts.append(f"{'화면오른쪽' if x > 0 else '화면왼쪽'} {abs(x):.2f}")
    parts.append(f"{'위' if y < 0 else '아래'} {abs(y):.2f}")
    parts.append(f"{'앞(카메라쪽)' if z < 0 else '뒤'} {abs(z):.2f}")
    return ", ".join(parts)


def solve_wrist(arm_rot, fold, target, body=(0, 0, 0)):
    target = np.array(target, dtype=float)
    target /= np.linalg.norm(target)
    best = None
    for wx in range(-180, 181, 10):
        for wz in range(-180, 181, 10):
            for wy in range(-90, 91, 30):
                d = float(np.dot(blade_dir(arm_rot, fold, (wx, wy, wz), body), target))
                if best is None or d > best[0]:
                    best = (d, wx, wy, wz)
    d, wx, wy, wz = best
    for step in (5, 2, 1):
        improved = True
        while improved:
            improved = False
            for dx, dy, dz in ((step, 0, 0), (-step, 0, 0), (0, step, 0), (0, -step, 0), (0, 0, step), (0, 0, -step)):
                c = (best[1] + dx, best[2] + dy, best[3] + dz)
                d = float(np.dot(blade_dir(arm_rot, fold, c, body), target))
                if d > best[0] + 1e-9:
                    best = (d, *c)
                    improved = True
    return [best[1], best[2], best[3]], best[0]


if __name__ == "__main__":
    print("검증 (게임 화면과 비교):")
    print(" 한손 대기 [-35,0,2] 손목0  →", describe(blade_dir([-35, 0, 2], 5)), "  (화면: 대각선 위)")
    print(" 한손 대기 손목 +60        →", describe(blade_dir([-35, 0, 2], 5, (60, 0, 0))), "  (화면: 아래)")
    print(" 한손 찌르기 [-45,0,0] 손목-60 →", describe(blade_dir([-45, 0, 0], 0, (-60, 0, 0))), "  (화면: 위로 섬)")
    print(" 양손 대기 [-45,0,-45] 손목30 →", describe(blade_dir([-45, 0, -45], 5, (30, 0, 0))), "  (화면: 대각선 아래)")
