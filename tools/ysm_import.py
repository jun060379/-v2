"""YSM(Yes Steve Model) zip 모델 → 이 모드의 아바타 형식으로 변환.

하는 일
  - ysm.json 에서 메인 모델·텍스처 경로를 찾음
  - idle 애니메이션 첫 프레임과 상시(parallel/pre_parallel) 애니메이션의 고정 크기 값을 모델에 구워 넣음
    (표정·변신 형태 같은 '숨겨진 뼈'는 크기 0 이거나 머리 안쪽으로 밀어 넣는 식이라 이걸 해야 정상으로 보임)
  - 크기 0 인 뼈는 자식까지 통째로 뺌
  - molang 식은 안전한 미니 계산기로 평가 (eval 안 씀). 변수: 배고픔·체력 등은 가득, 나머지 0

결과: <out_dir>/avatar/<name>.json (베드락 지오메트리 + "abilitysurvival" 정보), <out_dir>/textures/avatar/<name>.png
사용: python3 tools/ysm_import.py model.zip <assets/네임스페이스 폴더> <이름> [네임스페이스]
"""
import ast
import json
import operator
import os
import re
import sys
import zipfile

FULL = {'ysm.food_level': 20, 'ysm.health': 20, 'ysm.max_health': 20, 'query.health': 20, 'q.health': 20}


def safe_eval(expr):
    """molang 식 하나를 숫자로. 모르는 변수는 0, 허용하지 않은 문법이면 0."""
    if isinstance(expr, (int, float)):
        return float(expr)
    s = str(expr).strip().lower()
    s = s.replace('math.', 'm_')
    # 변수 → 숫자
    def var(m):
        name = m.group(0)
        return str(FULL.get(name, 0))
    s = re.sub(r'\b(?:ysm|v|variable|q|query|c|context|t|temp)\.[a-z0-9_.]+', var, s)
    s = s.replace('&&', ' and ').replace('||', ' or ')
    # a ? b : c → (b if a else c)  (한 겹만)
    m = re.match(r'^(.*?)\?(.*):(.*)$', s)
    if m:
        s = f'(({m.group(2)}) if ({m.group(1)}) else ({m.group(3)}))'
    try:
        tree = ast.parse(s, mode='eval')
    except SyntaxError:
        return 0.0
    ops = {ast.Add: operator.add, ast.Sub: operator.sub, ast.Mult: operator.mul, ast.Div: operator.truediv,
           ast.USub: operator.neg, ast.UAdd: operator.pos, ast.Lt: operator.lt, ast.LtE: operator.le,
           ast.Gt: operator.gt, ast.GtE: operator.ge, ast.Eq: operator.eq, ast.NotEq: operator.ne}

    def ev(n):
        if isinstance(n, ast.Expression):
            return ev(n.body)
        if isinstance(n, ast.Constant) and isinstance(n.value, (int, float)):
            return n.value
        if isinstance(n, ast.BinOp) and type(n.op) in ops:
            a, b = ev(n.left), ev(n.right)
            if isinstance(n.op, ast.Div) and b == 0:
                return 0
            return ops[type(n.op)](a, b)
        if isinstance(n, ast.UnaryOp) and type(n.op) in ops:
            return ops[type(n.op)](ev(n.operand))
        if isinstance(n, ast.UnaryOp) and isinstance(n.op, ast.Not):
            return not ev(n.operand)
        if isinstance(n, ast.Compare) and len(n.ops) == 1 and type(n.ops[0]) in ops:
            return ops[type(n.ops[0])](ev(n.left), ev(n.comparators[0]))
        if isinstance(n, ast.BoolOp):
            vals = [ev(v) for v in n.values]
            return all(vals) if isinstance(n.op, ast.And) else any(vals)
        if isinstance(n, ast.IfExp):
            return ev(n.body) if ev(n.test) else ev(n.orelse)
        if isinstance(n, ast.Name):
            return 0
        if isinstance(n, ast.Call):
            return 0
        raise ValueError('허용 안 된 식')
    try:
        return float(ev(tree))
    except Exception:
        return 0.0


def first_value(ch):
    """애니메이션 채널 값의 t=0 값 → [x,y,z] 또는 숫자"""
    if isinstance(ch, dict):
        keys = sorted(ch.keys(), key=lambda k: float(k))
        v = ch[keys[0]]
        if isinstance(v, dict):
            v = v.get('post', v.get('pre', v.get('vector', [0, 0, 0])))
        return v
    return ch


def vec(v, default):
    if v is None:
        return None
    if isinstance(v, list):
        return [safe_eval(x) for x in (v + [0, 0, 0])[:3]]
    x = safe_eval(v)
    return [x, x, x] if default == 1 else [x, x, x]


def lenient(b):
    """주석·끝 쉼표·제어문자가 섞인 느슨한 JSON 도 읽음"""
    t = b.decode('utf-8-sig', errors='replace')
    t = re.sub(r'(?m)^\s*//.*$', '', t)
    t = re.sub(r',(\s*[}\]])', r'\1', t)
    return json.loads(t, strict=False)


def main():
    src, out_dir, name = sys.argv[1:4]
    ns = sys.argv[4] if len(sys.argv) > 4 else os.path.basename(os.path.normpath(out_dir))
    z = zipfile.ZipFile(src)
    raw = z.namelist()
    # zip 안에 폴더가 한 겹 더 있는 경우: ysm.json 이 있는 폴더를 기준으로
    ysm = sorted([f for f in raw if f.endswith('ysm.json')], key=len)
    prefix = ysm[0][:-len('ysm.json')] if ysm else ''
    if not ysm:
        mains = sorted([f for f in raw if f.lower().endswith('main.json') and '/models/' in '/' + f], key=len)
        if mains:
            prefix = mains[0][:mains[0].lower().rfind('models/')]
    files = [f[len(prefix):] for f in raw if f.startswith(prefix)]
    _read = z.read
    z.read = lambda n: _read(prefix + n)
    meta = lenient(z.read('ysm.json')) if 'ysm.json' in files else {}
    player = meta.get('files', {}).get('player', {})
    model_path = player.get('model', {}).get('main') or next(
        (f for f in ('models/main.json', 'main.json') if f in files), 'models/main.json')
    tex = player.get('texture', [{}])
    tex_path = (tex[0].get('uv') if isinstance(tex, list) and tex and isinstance(tex[0], dict) else None) or next(
        (f for f in files if f.startswith('textures/') and f.endswith('.png') and 'arrow' not in f), None) or next(
        f for f in files if f.endswith('.png') and 'arrow' not in f.lower() and '/' not in f)
    anim_path = player.get('animation', {}).get('main') or next(
        (f for f in ('animations/main.animation.json', 'main.animation.json') if f in files), '')

    geo_doc = lenient(z.read(model_path))
    geo = geo_doc['minecraft:geometry'][0]
    bones = {b['name']: b for b in geo['bones']}
    children = {}
    for b in geo['bones']:
        children.setdefault(b.get('parent'), []).append(b['name'])

    rot_add, pos_add, scale0 = {}, {}, set()
    if anim_path in files:
        anims = lenient(z.read(anim_path)).get('animations', {})
        use = [k for k in anims if k == 'idle' or k.startswith('parallel') or k.startswith('pre_parallel')]
        for k in use:
            for bn, bd in anims[k].get('bones', {}).items():
                sc = bd.get('scale')
                if sc is not None:
                    v = vec(first_value(sc), 1)
                    if v and any(abs(c) < 1e-4 for c in v):
                        scale0.add(bn)
                if k != 'idle':
                    continue
                r = bd.get('rotation')
                if r is not None:
                    rot_add[bn] = vec(first_value(r), 0)
                p = bd.get('position')
                if p is not None:
                    pos_add[bn] = vec(first_value(p), 0)

    # 크기 0 → 자식까지 제거
    removed = set()
    def drop(n):
        removed.add(n)
        for c in children.get(n, []):
            drop(c)
    for n in scale0:
        if n in bones:
            drop(n)

    # 위치 오프셋: 뼈와 그 아래 모든 큐브·피벗을 옮김
    def shift(n, d):
        b = bones[n]
        if 'pivot' in b:
            b['pivot'] = [b['pivot'][i] + d[i] for i in range(3)]
        for c in b.get('cubes', []):
            c['origin'] = [c['origin'][i] + d[i] for i in range(3)]
            if 'pivot' in c:
                c['pivot'] = [c['pivot'][i] + d[i] for i in range(3)]
        for ch in children.get(n, []):
            shift(ch, d)
    for n, d in pos_add.items():
        if n in bones and n not in removed and any(abs(x) > 1e-6 for x in d):
            shift(n, d)
    for n, r in rot_add.items():
        if n in bones and n not in removed and any(abs(x) > 1e-6 for x in r):
            base = bones[n].get('rotation', [0, 0, 0])
            bones[n]['rotation'] = [base[i] + r[i] for i in range(3)]

    geo['bones'] = [b for b in geo['bones'] if b['name'] not in removed]
    out = {
        'format_version': geo_doc.get('format_version', '1.12.0'),
        'minecraft:geometry': [geo],
        'abilitysurvival': {
            'texture': f'{ns}:textures/avatar/{name}.png',
            'source': os.path.basename(src),
            'license': meta.get('metadata', {}).get('license', {}).get('type', ''),
            'authors': [a.get('name') for a in meta.get('metadata', {}).get('authors', [])],
        },
    }
    os.makedirs(os.path.join(out_dir, 'avatar'), exist_ok=True)
    os.makedirs(os.path.join(out_dir, 'textures', 'avatar'), exist_ok=True)
    with open(os.path.join(out_dir, 'avatar', name + '.json'), 'w', encoding='utf-8') as f:
        json.dump(out, f, ensure_ascii=False, separators=(',', ':'))
    with open(os.path.join(out_dir, 'textures', 'avatar', name + '.png'), 'wb') as f:
        f.write(z.read(tex_path))
    print('뼈', len(geo['bones']), '제거', len(removed), sorted(removed)[:20], '회전', len(rot_add), '위치', len(pos_add))


if __name__ == '__main__':
    main()
