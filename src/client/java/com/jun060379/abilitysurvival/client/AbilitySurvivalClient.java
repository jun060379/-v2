package com.jun060379.abilitysurvival.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** 클라이언트 진입점. 모션, 이펙트 렌더링, 단축키, HUD는 여기서 등록한다. */
public class AbilitySurvivalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModKeys.init();
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (ModKeys.TOGGLE_DEBUG.consumeClick()) {
				DebugToggle.toggle(client);
			}
		});
	}
}
