package com.jun060379.abilitysurvival.data;

import com.jun060379.abilitysurvival.core.CharacterDef;
import com.jun060379.abilitysurvival.core.SkillDef;
import java.util.Map;
import net.minecraft.resources.Identifier;

/** 현재 로드된 데이터. 리로드 때마다 통째로 교체된다. */
public final class ModData {
	public static volatile Map<Identifier, SkillDef> skills = Map.of();
	public static volatile Map<Identifier, CharacterDef> characters = Map.of();

	private ModData() {
	}
}
