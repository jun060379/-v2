#!/usr/bin/env bash
# playit.gg 터널을 켠다. 서버(server.sh)와 별도 터미널에서 실행.
# 처음 실행하면 연결 링크가 나온다 → 링크를 열어 playit 계정에 이 기기를 연결.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BIN="$ROOT/run-server/playit"
mkdir -p "$ROOT/run-server"

if [[ ! -x "$BIN" ]]; then
	echo "== playit 받는 중..."
	curl -fsSL -o "$BIN" https://github.com/playit-cloud/playit-agent/releases/latest/download/playit-linux-amd64
	chmod +x "$BIN"
fi

exec "$BIN"
