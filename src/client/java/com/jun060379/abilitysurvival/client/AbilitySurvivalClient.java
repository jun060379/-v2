package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.net.UseSkillPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * 클라이언트 진입점. 모션, 이펙트 렌더링, 단축키, HUD는 여기서 등록한다.
 * 단축키 원칙: F1~F12는 기본값으로 쓰지 않는다 (폰+블루투스 키보드에서 F키 줄이 시스템 키로 먹힘).
 */
public class AbilitySurvivalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModKeys.init();
		SkillAnimations.init();
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			for (int i = 0; i < ModKeys.SKILLS.length; i++) {
				while (ModKeys.SKILLS[i].consumeClick()) {
					if (client.player != null && ClientPlayNetworking.canSend(UseSkillPayload.TYPE)) {
						ClientPlayNetworking.send(new UseSkillPayload(i));
					}
				}
			}
		});
	}
}
