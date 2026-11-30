"""블록벤치 프로젝트(.bbmodel, free/bedrock 형식) → 베드락 지오메트리(.json) + 텍스처 아틀라스.

- 블록벤치 베드락 내보내기와 같은 규칙: x 반전(origin.x = −to.x, pivot.x = −origin.x), 회전 [−x, −y, z],
  위·아래 면 UV 는 뒤집어 저장.
- 여러 텍스처를 쓰는 모델은 쓰인 텍스처만 한 장 아틀라스로 합치고 UV 를 옮김.
- --group 이름: 그 그룹(과 하위)만 뽑음. --list: 최상위 그룹 목록.
사용: python3 tools/bbmodel_convert.py in.bbmodel out.json out.png [--group 이름] [--texture-id ns:path]
"""
import base64
import io
import json
import sys

from PIL import Image


def load_textures(d):
    texs = []
    for t in d.get('textures', []):
        src = t.get('source', '')
        img = None
        if src.startswith('data:image'):
            img = Image.open(io.BytesIO(base64.b64decode(src.split(',', 1)[1]))).convert('RGBA')
        texs.append(img)
    return texs


def main():
    args = sys.argv[1:]
    group = None
    tex_id = 'abilitysurvival:textures/avatar/converted.png'
    if '--group' in args:
        i = args.index('--group'); group = args[i + 1]; del args[i:i + 2]
    if '--texture-id' in args:
        i = args.index('--texture-id'); tex_id = args[i + 1]; del args[i:i + 2]
    src = args[0]
    d = json.load(open(src, encoding='utf-8'))
    if args[1:2] == ['--list']:
        def walk(o, dep):
            for c in o:
                if isinstance(c, dict):
                    print('  ' * dep + c['name'], len(c.get('children', [])))
                    if dep < 2:
                        walk(c.get('children', []), dep + 1)
        walk(d.get('outliner', []), 0)
        return
    out_json, out_png = args[1], args[2]
    res = d.get('resolution', {'width': 16, 'height': 16})
    elems = {e['uuid']: e for e in d.get('elements', []) if e.get('type', 'cube') == 'cube'}
    texs = load_textures(d)

    bones = []
    used_tex = {}

    def find(o, name):
        for c in o:
            if isinstance(c, dict):
                if c['name'] == name:
                    return c
                r = find(c.get('children', []), name)
                if r:
                    return r
        return None

    roots = d.get('outliner', [])
    if group:
        g = find(roots, group)
        if g is None:
            raise SystemExit('그룹 없음: ' + group)
        roots = [g]

    cube_faces = []  # (cube dict, face name, tex index, uv)

    def visit(node, parent):
        if not isinstance(node, dict):
            return
        if node.get('visibility') is False:
            return
        o = node.get('origin', [0, 0, 0])
        b = {'name': node['name'], 'pivot': [-o[0], o[1], o[2]]}
        if parent:
            b['parent'] = parent
        r = node.get('rotation')
        if r and any(r):
            b['rotation'] = [-r[0], -r[1], r[2]]
        cubes = []
        for ch in node.get('children', []):
            if isinstance(ch, str):
                e = elems.get(ch)
                if not e or e.get('visibility') is False or e.get('export') is False:
                    continue
                fr, to = e['from'], e['to']
                c = {'origin': [-to[0], fr[1], fr[2]], 'size': [to[0] - fr[0], to[1] - fr[1], to[2] - fr[2]]}
                if e.get('inflate'):
                    c['inflate'] = e['inflate']
                er = e.get('rotation')
                if er and any(er):
                    eo = e.get('origin', [0, 0, 0])
                    c['rotation'] = [-er[0], -er[1], er[2]]
                    c['pivot'] = [-eo[0], eo[1], eo[2]]
                faces = {}
                for fname, f in e.get('faces', {}).items():
                    ti = f.get('texture')
                    if ti is None or f.get('uv') is None:
                        continue
                    if isinstance(ti, str):
                        ti = next((i for i, t in enumerate(d['textures']) if t.get('uuid') == ti), None)
                        if ti is None:
                            continue
                    used_tex[ti] = True
                    faces[fname] = (ti, f['uv'])
                c['_faces'] = faces
                cubes.append(c)
        if cubes:
            b['cubes'] = cubes
        bones.append(b)
        for ch in node.get('children', []):
            if isinstance(ch, dict):
                visit(ch, node['name'])

    for r in roots:
        visit(r, None)

    # 아틀라스: 쓰인 텍스처를 세로로 쌓음 (각 텍스처는 프로젝트 해상도 기준 UV)
    order = sorted(used_tex)
    imgs = []
    for ti in order:
        t = d['textures'][ti]
        uw = t.get('uv_width', res['width']); uh = t.get('uv_height', res['height'])
        img = texs[ti] if ti < len(texs) and texs[ti] is not None else Image.new('RGBA', (uw, uh), (255, 0, 255, 255))
        # UV 단위 = uw 기준 → 아틀라스에선 픽셀 = UV 로 맞춤 (해상도가 다르면 늘림)
        if img.size != (uw, uh):
            img = img.resize((int(uw), int(uh)), Image.NEAREST)
        imgs.append((ti, img))
    W = max((i.size[0] for _, i in imgs), default=16)
    H = sum(i.size[1] for _, i in imgs) or 16
    atlas = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    offs = {}
    y = 0
    for ti, img in imgs:
        atlas.paste(img, (0, y)); offs[ti] = y; y += img.size[1]

    for b in bones:
        for c in b.get('cubes', []):
            uv = {}
            for fname, (ti, u) in c.pop('_faces').items():
                oy = offs[ti]
                u1, v1, u2, v2 = u[0], u[1] + oy, u[2], u[3] + oy
                if fname in ('up', 'down'):
                    uv[fname] = {'uv': [u2, v2], 'uv_size': [u1 - u2, v1 - v2]}
                else:
                    uv[fname] = {'uv': [u1, v1], 'uv_size': [u2 - u1, v2 - v1]}
            c['uv'] = uv
    doc = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.converted', 'texture_width': W, 'texture_height': H},
        'bones': bones}], 'abilitysurvival': {'texture': tex_id}}
    json.dump(doc, open(out_json, 'w', encoding='utf-8'), ensure_ascii=False)
    atlas.save(out_png)
    print('뼈', len(bones), '큐브', sum(len(b.get('cubes', [])) for b in bones), '텍스처', len(imgs), atlas.size)


if __name__ == '__main__':
    main()
