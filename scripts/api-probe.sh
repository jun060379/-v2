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
# Fabric API 렌더링 모듈도 같이 검색 (fabric: 접두어)
FJAR=$(find ~/.gradle -name 'fabric-*.jar' 2>/dev/null | grep -v sources | tr '\n' ':')
emit() { python3 -c "import sys;t=sys.stdin.read()[:3800].replace('%','%25').replace('\r','').replace('\n','%0A');print('::notice title=api probe '+sys.argv[1]+'::'+t)" "$1"; }
while read -r cls pat; do
	[[ -z "$cls" || "$cls" == \#* ]] && continue
	if [[ "$cls" == fabric:* ]]; then
		javap -cp "$FJAR:$JAR" -p "${cls#fabric:}" 2>&1 | head -40 | emit "fabric ${cls##*.}"
		continue
	fi
	if [[ "$cls" == code:* ]]; then
		c="${cls#code:}"; javap -cp "$JAR" -c -p "${c%%#*}" 2>&1 | grep -E "invoke|Method|public|private" | head -60 | emit "code ${c##*.}"
		continue
	fi
	if [[ "$cls" == flist:* ]]; then
		for j in ${FJAR//:/ }; do unzip -l "$j" | awk '{print $4}' | grep -i "${cls#flist:}" | grep -v '\$'; done | sort -u | head -60 | emit "flist"
		continue
	fi
	if [[ "$cls" == list:* ]]; then
		unzip -l "$JAR" | awk '{print $4}' | grep "^${cls#list:}" | grep -v '\$' | head -80 | emit "list"
		continue
	fi
	if [[ -n "${pat:-}" ]]; then
		javap -cp "$JAR" -p "$cls" 2>&1 | grep -iE "$pat" | head -40 | emit "${cls##*.}"
	else
		javap -cp "$JAR" -p "$cls" 2>&1 | head -60 | emit "${cls##*.}"
	fi
done < "$LIST"
