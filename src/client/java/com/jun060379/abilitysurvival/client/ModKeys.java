package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/**
 * 스킬 키. 원칙: F1~F12는 기본값으로 쓰지 않는다. 전부 옵션 > 조작 > 키 설정에서 변경 가능.
 * 기본값: R, Z, X, C (바닐라와 안 겹치는 키)
 */
public final class ModKeys {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(AbilitySurvival.id("main"));

	public static final KeyMapping[] SKILLS = {
			key("skill_1", InputConstants.KEY_R),
			key("skill_2", InputConstants.KEY_Z),
			key("skill_3", InputConstants.KEY_X),
			key("skill_4", InputConstants.KEY_C),
	};

	private ModKeys() {
	}

	private static KeyMapping key(String name, int code) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.abilitysurvival." + name, InputConstants.Type.KEYSYM, code, CATEGORY));
	}

	public static void init() {
	}
}
