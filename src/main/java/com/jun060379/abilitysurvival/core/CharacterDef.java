package com.jun060379.abilitysurvival.core;

import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * 캐릭터 정의. data/<ns>/abilitysurvival/characters/<이름>.json 에서 읽는다.
 *
 * @param skills 슬롯 번호(0~3) → 스킬 id
 */
public record CharacterDef(Identifier id, String name, Map<StatType, Double> baseStats, Map<Integer, Identifier> skills) {
}
