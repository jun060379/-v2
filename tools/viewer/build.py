"""뷰어 페이지 만들기: 모션 JSON들을 템플릿에 넣어 tools/viewer/index.html 을 만든다.
사용법: python3 tools/viewer/build.py <모션.json> [<모션.json> ...]"""
import json
import os
import sys

here = os.path.dirname(__file__)
anims = {}
for path in sys.argv[1:]:
    anims.update(json.load(open(path))["animations"])
tpl = open(os.path.join(here, "template.html")).read()
out = tpl.replace("/*ANIMS*/{}", json.dumps(anims, ensure_ascii=False).replace("</", "<\\/"))
open(os.path.join(here, "index.html"), "w").write(out)
print(os.path.join(here, "index.html"), len(anims), "animations")
