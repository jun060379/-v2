package com.jun060379.abilitysurvival.core;

/**
 * 스탯 종류. vanilla = 마크 기본 속성(Attribute)에 매핑되는 것, false = 모드가 직접 계산하는 것.
 */
public enum StatType {
	MAX_HEALTH(true),
	ATTACK_DAMAGE(true),
	ATTACK_SPEED(true),
	MOVE_SPEED(true),
	ARMOR(true),
	KNOCKBACK_RESIST(true),
	SKILL_AMP(false),
	COOLDOWN_REDUCTION(false),
	CRIT_CHANCE(false),
	LIFESTEAL(false),
	MAX_MANA(false);

	public final boolean vanilla;

	StatType(boolean vanilla) {
		this.vanilla = vanilla;
	}
}
