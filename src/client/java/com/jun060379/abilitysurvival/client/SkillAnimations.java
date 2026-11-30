package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.net.PlayAnimationPayload;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.enums.PlayState;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;

/**
 * 스킬 모션 재생. Better Combat과 같은 방식으로 Player Animation Library 컨트롤러를 하나 등록하고,
 * 서버가 보낸 PlayAnimationPayload를 받으면 해당 플레이어에게 모션을 재생한다.
 */
public final class SkillAnimations {
	public static final Identifier LAYER = AbilitySurvival.id("skill");
	/** 히트스톱용 속도 조절 (내 캐릭터 것만). Map에 플레이어를 키로 넣지 않는다 (Entity는 id로 같음 판정 → 싱글플레이에서 서버·화면 플레이어가 섞임) */

	/** 내 캐릭터의 모션 재생 속도 (히트스톱에 사용: 0 = 멈춤, 1 = 정상) */
	public static void setLocalSpeed(float speed) {
		var player = Minecraft.getInstance().player;
		if (player != null && PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof PlayerAnimationController c) {
			for (var m : c.getModifiers()) {
				if (m instanceof SpeedModifier sm) {
					sm.speed = speed;
				}
			}
		}
	}

	private SkillAnimations() {
	}

	public static void init() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1500, player -> {
			var controller = new PlayerAnimationController(player, (c, state, animSetter) -> PlayState.STOP);
			// 히트스톱용 속도 조절
			SpeedModifier speed = new SpeedModifier(1f);
			controller.addModifierLast(speed);
			return controller;
		});

		ClientPlayNetworking.registerGlobalReceiver(PlayAnimationPayload.TYPE, (payload, context) -> {
			var level = context.client().level;
			if (level == null) {
				return;
			}
			if (level.getEntity(payload.entityId()) instanceof AbstractClientPlayer player) {
				play(player, payload.animation());
			}
		});
	}

	public static void play(AbstractClientPlayer player, String animationId) {
		try {
			var animation = PlayerAnimResources.getAnimation(Identifier.parse(animationId));
			if (animation == null) {
				AbilitySurvival.LOGGER.warn("모션 없음: {}", animationId);
				return;
			}
			var controller = (PlayerAnimationController) PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER);
			if (controller != null) {
				controller.triggerAnimation(animation);
			}
		} catch (Exception e) {
			AbilitySurvival.LOGGER.error("모션 재생 실패 {}: {}", animationId, e.toString());
		}
	}
}
