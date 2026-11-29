package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/**
 * 모드 단축키. 원칙: F1~F12는 기본값으로 쓰지 않는다 (폰+블루투스 키보드에서 F키가 시스템 키로 먹힘).
 * 전부 옵션 > 조작 > 키 설정에서 바꿀 수 있다.
 */
public final class ModKeys {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(AbilitySurvival.id("main"));

	/** F3 대신 쓰는 디버그 화면 토글. 기본값: ` (숫자 1 왼쪽 키) */
	public static final KeyMapping TOGGLE_DEBUG = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.abilitysurvival.toggle_debug",
			InputConstants.Type.KEYSYM,
			InputConstants.KEY_GRAVE,
			CATEGORY));

	private ModKeys() {
	}

	/** 클래스 로딩으로 등록을 일으키기 위한 호출용. */
	public static void init() {
	}
}
