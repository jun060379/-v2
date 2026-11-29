#!/usr/bin/env bash
# 모드를 빌드하고 테스트용 Fabric 서버를 켠다.
# 사용법: ./scripts/server.sh            (빌드 후 실행)
#         ./scripts/server.sh --no-build (빌드 생략)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SERVER="$ROOT/run-server"
MC_VERSION="$(grep '^minecraft_version=' "$ROOT/gradle.properties" | cut -d= -f2)"
LOADER_VERSION="$(grep '^loader_version=' "$ROOT/gradle.properties" | cut -d= -f2)"
MEMORY="${MEMORY:-4G}"

mkdir -p "$SERVER/mods"
cd "$SERVER"

# 1. 모드 빌드
if [[ "${1:-}" != "--no-build" ]]; then
	echo "== 모드 빌드 중..."
	(cd "$ROOT" && ./gradlew build --quiet)
fi

# 2. Fabric 서버 런처 (처음 한 번만 받음)
if [[ ! -f fabric-server.jar ]]; then
	echo "== Fabric 서버 받는 중 ($MC_VERSION / loader $LOADER_VERSION)..."
	INSTALLER="$(curl -fsSL https://meta.fabricmc.net/v2/versions/installer | jq -r '[.[] | select(.stable)][0].version')"
	curl -fsSL -o fabric-server.jar \
		"https://meta.fabricmc.net/v2/versions/loader/$MC_VERSION/$LOADER_VERSION/$INSTALLER/server/jar"
fi

# 3. Fabric API (처음 한 번만 받음)
if ! ls mods/fabric-api-*.jar >/dev/null 2>&1; then
	echo "== Fabric API 받는 중..."
	URL="$(curl -fsSL -G https://api.modrinth.com/v2/project/fabric-api/version \
		--data-urlencode "game_versions=[\"$MC_VERSION\"]" \
		--data-urlencode 'loaders=["fabric"]' | jq -r '.[0].files[] | select(.primary) | .url')"
	curl -fsSL -o "mods/$(basename "$URL")" "$URL"
fi

# 4. 방금 빌드한 내 모드 복사 (-sources 제외)
rm -f mods/abilitysurvival-*.jar
cp "$(ls "$ROOT"/build/libs/abilitysurvival-*.jar | grep -v -- '-sources')" mods/

# 5. 기본 설정
echo "eula=true" > eula.txt
if [[ ! -f server.properties ]]; then
	cat > server.properties <<EOF
motd=Ability Survival 테스트 서버
server-port=25565
online-mode=true
difficulty=normal
spawn-protection=0
EOF
fi

echo "== 서버 시작 (종료: stop 입력)"
exec java -Xmx"$MEMORY" -jar fabric-server.jar nogui
