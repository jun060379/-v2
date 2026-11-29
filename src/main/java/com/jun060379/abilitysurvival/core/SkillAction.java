package com.jun060379.abilitysurvival.core;

import com.google.gson.JsonObject;

/**
 * 스킬 시간표의 한 칸. tick에 type 동작을 params로 실행한다.
 * 동작 종류(type)는 skill/SkillActions 참고.
 */
public record SkillAction(int tick, String type, JsonObject params) {
	public double num(String key, double def) {
		return params.has(key) ? params.get(key).getAsDouble() : def;
	}

	public String str(String key, String def) {
		return params.has(key) ? params.get(key).getAsString() : def;
	}
}
