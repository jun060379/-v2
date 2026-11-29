# Ability Survival (가제)

능력자 서바이벌 + 이터널 리턴풍 스킬 모드. Fabric / Minecraft 26.1.2.

## 빌드 받기
push할 때마다 GitHub Actions가 자동으로 빌드한다.
저장소 → **Actions** → 최신 실행 → 아래 **Artifacts**에서 zip을 받으면 안에 모드 .jar가 있다.
(`-sources.jar`가 아닌 쪽을 `mods` 폴더에 넣는다. Fabric API도 같이 필요.)

## 구조
- `src/main` 서버·공통: 판정, 스탯, 쿨타임, 데이터
- `src/client` 클라이언트: 모션, 이펙트, 단축키, HUD
- `docs/기획.md` 기획 문서
