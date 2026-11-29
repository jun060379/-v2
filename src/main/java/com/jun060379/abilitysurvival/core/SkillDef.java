package com.jun060379.abilitysurvival.core;

/**
 * 스킬 정의. 나중에 data/abilitysurvival/skills/*.json 에서 읽어 온다.
 * 실제 효과(effect)는 이름으로 엔진의 실행기와 연결한다.
 *
 * @param slot Q, W, E, R, WEAPON, PASSIVE
 */
public record SkillDef(
		String id,
		String name,
		String slot,
		int cooldownTicks,
		int manaCost,
		String effect,
		String animation
) {
}
