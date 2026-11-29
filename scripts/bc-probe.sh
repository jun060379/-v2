#!/usr/bin/env bash
# 개발용: Bendable Cuboids가 굽힘을 어느 방향으로 적용하는지 확인 (디컴파일 일부만 annotation으로)
set -uo pipefail
[[ -f scripts/bc-probe.on ]] || exit 0
emit() { python3 -c "import sys;t=sys.stdin.read()[:3800].replace('%','%25').replace('\r','').replace('\n','%0A');print('::notice title=bc '+sys.argv[1]+'::'+t)" "$1"; }
W=$(mktemp -d)
for j in $(find ~/.gradle .gradle -name '*.jar' 2>/dev/null | grep -iE 'bend|player-?anim|playeranim' | grep -v sources); do
  echo "$j"; unzip -l "$j" | awk '{print $4}' | grep -E '\.jar$' | while read n; do unzip -o -q "$j" "$n" -d "$W/nested" ; done
done > "$W/jars.txt"
find "$W/nested" -name '*.jar' >> "$W/jars.txt" 2>/dev/null
cat "$W/jars.txt" | emit jars
BC=$(grep -iE 'bend' "$W/jars.txt" | head -1)
if [[ -z "$BC" ]]; then
  URL=$(curl -s 'https://api.modrinth.com/v2/project/bendable-cuboids/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%2226.1.2%22%5D' | python3 -c "import json,sys;v=json.load(sys.stdin);print(v[0]['files'][0]['url'] if v else '')")
  echo "$URL" | emit url
  curl -sL -o "$W/bc.jar" "$URL" && BC="$W/bc.jar"
fi
[[ -n "$BC" ]] || exit 0
unzip -l "$BC" | awk '{print $4}' | grep '\.class$' | head -60 | emit classes
curl -sL -o "$W/cfr.jar" https://repo1.maven.org/maven2/org/benf/cfr/0.152/cfr-0.152.jar
ls -la "$W/cfr.jar" | emit cfr
mkdir -p "$W/cls" && (cd "$W/cls" && unzip -q -o "$BC")
n=0
for c in impl/compatibility/PlayerBendHelper impl/BendUtil mixin/playeranim/PlayerModelMixin_playerAnim impl/BendableCuboid; do
  javap -c -p -cp "$W/cls" "com.zigythebird.bendable_cuboids.${c//\//.}" 2>&1 | grep -vE '^\s*(Code:|[0-9]+: (aload|iload|fload|dload|astore|fstore|istore|dup|pop|return|areturn|freturn)\b)' | sed -E 's/^ +/ /; s/ +\/\/ / ; /' > "$W/t"
  rm -f "$W"/part_*; split -b 3600 "$W/t" "$W/part_"
  for p in "$W"/part_*; do n=$((n+1)); [[ $n -le 12 ]] && emit "${c##*/} $n" < "$p"; done
done
