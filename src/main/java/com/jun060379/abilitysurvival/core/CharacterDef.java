package com.jun060379.abilitysurvival.core;

import java.util.List;
import java.util.Map;

/**
 * 캐릭터 정의. 나중에 data/abilitysurvival/characters/*.json 에서 읽어 온다.
 * 캐릭터를 추가할 때는 코드가 아니라 이 데이터만 늘린다.
 */
public record CharacterDef(
		String id,
		String name,
		Map<StatType, Double> baseStats,
		List<String> skills,
		List<String> exclusiveRecipes
) {
}
