package com.jun060379.abilitysurvival.client.chosik;

import java.util.List;

/**
 * 자세(무공·검법 등). assets/abilitysurvival/stance/*.json.
 *
 * @param id         파일 이름
 * @param name       화면 이름
 * @param weapon     어떤 무기용인지 (unarmed / sword)
 * @param guardIdle  전투 대기 모션 (이동 모션 파일 안의 이름)
 * @param guardWalk  전투 걸음 모션
 * @param defaults   처음 콤보 구성 (4칸, 빈 칸은 null)
 */
public record Stance(String id, String name, String weapon, String guardIdle, String guardWalk, List<String> defaults) {
}
