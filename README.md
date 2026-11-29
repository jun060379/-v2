# Ability Survival (가제)

능력자 서바이벌 + 이터널 리턴풍 스킬 모드. Fabric / Minecraft 26.1.2.

## 빌드 받기
**바로 받기 (폰 추천):** https://github.com/jun060379/-v2/releases/download/latest/abilitysurvival.jar

main에 push할 때마다 위 파일이 최신으로 바뀐다. 아래는 다른 방법.

push할 때마다 GitHub Actions가 자동으로 빌드한다.
저장소 → **Actions** → 최신 실행 → 아래 **Artifacts**에서 zip을 받으면 안에 모드 .jar가 있다.
(`-sources.jar`가 아닌 쪽을 `mods` 폴더에 넣는다. Fabric API도 같이 필요.)

## 테스트 서버 (Codespaces)
1. 저장소 → **Code** → **Codespaces** → **Create codespace on main** (처음엔 설치로 몇 분 걸림)
2. 터미널에서 `./scripts/server.sh` → 빌드 후 서버가 켜짐
3. 터미널 **+**로 새 탭을 열고 `./scripts/tunnel.sh`
   - 처음엔 연결 링크가 나옴 → 열어서 playit.gg 계정에 연결
   - playit 웹에서 터널 추가: **Minecraft Java**, 로컬 주소 `127.0.0.1:25565`
   - 받은 주소(`xxx.joinmc.link` 같은 것)로 접속
4. 다 쓰면 서버 터미널에 `stop`, Codespace도 정지 (무료 사용 시간 절약)

접속하는 클라이언트에도 같은 모드 .jar + Fabric API가 있어야 한다.

## 구조
- `src/main` 서버·공통: 판정, 스탯, 쿨타임, 데이터
- `src/client` 클라이언트: 모션, 이펙트, 단축키, HUD
- `docs/기획.md` 기획 문서
