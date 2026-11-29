package com.jun060379.abilitysurvival.client;

import net.fabricmc.api.ClientModInitializer;

/**
 * 클라이언트 진입점. 모션, 이펙트 렌더링, 단축키, HUD는 여기서 등록한다.
 * 단축키 원칙: F1~F12는 기본값으로 쓰지 않는다 (폰+블루투스 키보드에서 F키 줄이 시스템 키로 먹힘).
 * 바닐라 F키 기능(디버그 F3, 시점 F5 등)은 26.1.2부터 조작 설정에서 다른 키로 바꿀 수 있다.
 */
public class AbilitySurvivalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
	}
}
