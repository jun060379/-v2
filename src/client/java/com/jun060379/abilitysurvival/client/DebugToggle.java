package com.jun060379.abilitysurvival.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** F3 디버그 화면 토글. (임시: API 확인 전까지 안내 메시지만) */
final class DebugToggle {
	private DebugToggle() {
	}

	static void toggle(Minecraft client) {
		if (client.player != null) {
			client.player.sendSystemMessage(Component.literal("[Ability Survival] 디버그 토글 키 인식됨"));
		}
	}
}
