package com.jun060379.abilitysurvival.core;

import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * 스킬 정의. data/<ns>/abilitysurvival/skills/<이름>.json 에서 읽는다. (/reload 로 다시 읽힘)
 *
 * @param timeline tick 순으로 정렬된 동작 목록
 * @param duration 시전 전체 길이(틱). 마지막 동작 이후 이만큼 지나면 시전 종료
 */
public record SkillDef(Identifier id, String name, int cooldownTicks, int duration, List<SkillAction> timeline) {
}
