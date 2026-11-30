package com.jun060379.abilitysurvival.movement;

import com.jun060379.abilitysurvival.AbilitySurvival;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** 기본 이동 속도 보정 (+10%). 걷기·달리기 모두 적용. 이동 모션 재생 속도 기준(LocomotionAnimations)도 같이 맞춤. */
public final class MovementTuning {
	public static final double BASE_SPEED_BONUS = 0.10;
	private static final Identifier ID = AbilitySurvival.id("base_speed");

	private MovementTuning() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (var player : server.getPlayerList().getPlayers()) {
				var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
				if (speed != null && !speed.hasModifier(ID)) {
					speed.addTransientModifier(
							new AttributeModifier(ID, BASE_SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
				}
			}
		});
	}
}
