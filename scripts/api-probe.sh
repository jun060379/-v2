#!/usr/bin/env bash
# 개발용: 마인크래프트 클래스의 메서드 목록을 annotation으로 출력한다.
# 조사할 클래스는 scripts/api-probe.txt 에 한 줄에 하나씩 (클래스명 [grep 패턴]).
set -uo pipefail
LIST="$(dirname "$0")/api-probe.txt"
[[ -s "$LIST" ]] || exit 0
JAR=""
for j in $(find ~/.gradle .gradle -name '*.jar' 2>/dev/null | grep -i minecraft | grep -v sources); do
	if unzip -l "$j" 2>/dev/null | grep -q 'net/minecraft/client/Minecraft.class'; then JAR="$j"; break; fi
done
[[ -n "$JAR" ]] || { echo "::warning title=api probe::minecraft jar not found"; exit 0; }
OUT="jar: $JAR"$'\n'
while read -r cls pat; do
	[[ -z "$cls" || "$cls" == \#* ]] && continue
	if [[ "$cls" == list:* ]]; then
		OUT+="== classes under ${cls#list:}"$'\n'
		OUT+="$(unzip -l "$JAR" | awk '{print $4}' | grep "^${cls#list:}" | grep -v '\$' | head -80)"$'\n'
		continue
	fi
	OUT+="== $cls"$'\n'
	if [[ -n "${pat:-}" ]]; then
		OUT+="$(javap -cp "$JAR" -p "$cls" 2>&1 | grep -iE "$pat" | head -60)"$'\n'
	else
		OUT+="$(javap -cp "$JAR" -p "$cls" 2>&1 | head -80)"$'\n'
	fi
done < "$LIST"
python3 -c "import sys;t=sys.stdin.read()[:60000].replace('%','%25').replace('\r','').replace('\n','%0A');print('::notice title=api probe::'+t)" <<< "$OUT"
