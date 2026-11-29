package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.client.motion.LocomotionTuning;
import com.jun060379.abilitysurvival.client.motion.ProceduralLocomotion;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;

/**
 * 클라이언트 진입점. 모션, 이펙트 렌더링, 단축키, HUD는 여기서 등록한다.
 * 단축키 원칙: F1~F12는 기본값으로 쓰지 않는다 (폰+블루투스 키보드에서 F키 줄이 시스템 키로 먹힘).
 * 외형 파츠(appearance/HairLayer)는 테스트 후 일단 꺼 둠.
 */
public class AbilitySurvivalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// 기본 이동 모션: 가장 낮은 우선순위. 평타(1500) 등은 이 위에 덮인다.
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(AbilitySurvival.id("locomotion"), 100,
				ProceduralLocomotion::new);
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AbilitySurvival.id("locomotion_tuning"),
				new LocomotionTuning());
		SkillAnimations.init();
	}
}
