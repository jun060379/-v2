package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.net.PlayAnimationPayload;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;

/**
 * 스킬 모션 재생. Better Combat과 같은 방식으로 Player Animation Library 컨트롤러를 하나 등록하고,
 * 서버가 보낸 PlayAnimationPayload를 받으면 해당 플레이어에게 모션을 재생한다.
 */
public final class SkillAnimations {
	public static final Identifier LAYER = AbilitySurvival.id("skill");

	private SkillAnimations() {
	}

	public static void init() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1500,
				player -> new PlayerAnimationController(player, (controller, state, animSetter) -> PlayState.STOP));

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
