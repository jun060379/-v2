package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.client.motion.LocomotionAnimations;
import com.jun060379.abilitysurvival.client.motion.MotionClips;
import com.jun060379.abilitysurvival.client.motion.LocomotionTuning;
import com.jun060379.abilitysurvival.client.motion.ProceduralLocomotion;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import com.jun060379.abilitysurvival.client.chosik.ChosikRegistry;
import com.jun060379.abilitysurvival.client.chosik.ComboScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * 클라이언트 진입점. 모션, 이펙트 렌더링, 단축키, HUD는 여기서 등록한다.
 * 단축키 원칙: F1~F12는 기본값으로 쓰지 않는다 (폰+블루투스 키보드에서 F키 줄이 시스템 키로 먹힘).
 * 외형 파츠(appearance/HairLayer)는 테스트 후 일단 꺼 둠. 개선 몸(PrettyBodyLayer)은 켬.
 */
public class AbilitySurvivalClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// 기본 이동 모션: LocomotionAnimations (키프레임 반복). 예전 자체 코드(ProceduralLocomotion)는 안 씀.
		if (false) {
			PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(AbilitySurvival.id("locomotion"), 100,
					ProceduralLocomotion::new);
		}
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AbilitySurvival.id("locomotion_tuning"),
				new LocomotionTuning());
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AbilitySurvival.id("chosik"),
				new ChosikRegistry());
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AbilitySurvival.id("stance"),
				new com.jun060379.abilitysurvival.client.chosik.StanceManager());
		// 초식 조합 화면 (기본 K)
		KeyMapping.Category category = KeyMapping.Category.register(AbilitySurvival.id("main"));
		KeyMapping comboKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.abilitysurvival.combo", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
		// 자세 전환 (기본 R): 같은 무기의 다음 자세로
		KeyMapping stanceKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.abilitysurvival.stance", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (stanceKey.consumeClick()) {
				if (mc.screen == null) {
					com.jun060379.abilitysurvival.client.chosik.StanceManager.cycle(mc);
				}
			}
			while (comboKey.consumeClick()) {
				if (mc.screen == null) {
					mc.setScreen(new ComboScreen());
				}
			}
		});
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AbilitySurvival.id("avatar"),
				new com.jun060379.abilitysurvival.client.avatar.AvatarRegistry());
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AbilitySurvival.id("motion_clips"),
				new MotionClips());
		LocomotionAnimations.init();
		ClientTickEvents.END_CLIENT_TICK.register(LocomotionAnimations::clientTick);
		SkillAnimations.init();
		ClientTickEvents.END_CLIENT_TICK.register(com.jun060379.abilitysurvival.client.gear.SwordState::clientTick);
		// 허리 검집
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register(
				(type, renderer, helper, context) -> {
					if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> avatar) {
						helper.register(new com.jun060379.abilitysurvival.client.avatar.AvatarLayer(avatar));
						helper.register(new com.jun060379.abilitysurvival.client.appearance.PrettyBodyLayer(avatar));
						helper.register(new com.jun060379.abilitysurvival.client.gear.ScabbardLayer(avatar));
					}
				});
		ClientTickEvents.END_CLIENT_TICK.register(ComboController::clientTick);
		// 맞힌 순간 히트스톱 (내 캐릭터, 클라이언트 쪽에서만)
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) {
				ComboController.onHit();
			}
			return InteractionResult.PASS;
		});
	}
}
