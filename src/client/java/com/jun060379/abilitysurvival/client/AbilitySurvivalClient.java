package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.client.appearance.HairLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

/**
 * 클라이언트 진입점. 모션, 이펙트 렌더링, 단축키, HUD는 여기서 등록한다.
 * 단축키 원칙: F1~F12는 기본값으로 쓰지 않는다 (폰+블루투스 키보드에서 F키 줄이 시스템 키로 먹힘).
 */
public class AbilitySurvivalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SkillAnimations.init();
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new HairLayer(avatar));
			}
		});
	}
}
