package com.jun060379.abilitysurvival.client.motion;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;

/**
 * 기본 이동 모션 (대기·걷기·달리기·웅크리기). 모션 데이터는 player_animations/locomotion.json (tools/gen_locomotion.py).
 * 매 틱 플레이어 상태를 보고 모션을 고르고, 바뀔 때는 짧게 섞어서 넘긴다.
 * 걷기·달리기는 실제 이동 속도에 맞춰 재생 속도를 조절해 발이 미끄러지지 않게 한다.
 * 수영·겉날개·탈것·잠·아이템 사용 중에는 끄고 원래 움직임에 맡긴다.
 * 스킬·평타 레이어(우선순위 1500)가 이것(1000)보다 위에 덮인다.
 */
public final class LocomotionAnimations {
	public static final Identifier LAYER = AbilitySurvival.id("locomotion");
	private static final int FADE_TICKS = 4;
	/** 모션이 1배속일 때의 이동 속도 (블록/틱) */
	private static final double WALK_REF = 0.216;
	private static final double RUN_REF = 0.28;
	private static final double CROUCH_REF = 0.065;

	private static final class State {
		final PlayerAnimationController controller;
		final SpeedModifier speed = new SpeedModifier(1f);
		String current;

		State(PlayerAnimationController controller) {
			this.controller = controller;
		}
	}

	private static final Map<Avatar, State> STATES = new WeakHashMap<>();

	private LocomotionAnimations() {
	}

	public static void init() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1000, player -> {
			var controller = new PlayerAnimationController(player, (c, state, animSetter) -> PlayState.STOP);
			State s = new State(controller);
			controller.addModifierLast(s.speed);
			STATES.put(player, s);
			return controller;
		});
	}

	private static String choose(AbstractClientPlayer p, double speed, String current) {
		if (p.isSwimming() || p.isFallFlying() || p.isPassenger() || p.isSleeping() || p.isUsingItem()) {
			return null;
		}
		if (!p.onGround() && current != null) {
			return current;
		}
		boolean moving = speed > 0.02;
		if (p.isCrouching()) {
			return moving ? "loco_crouch_walk" : "loco_crouch_idle";
		}
		if (!moving) {
			return "loco_idle";
		}
		return p.isSprinting() || speed > 0.25 ? "loco_run" : "loco_walk";
	}

	private static float playSpeed(String anim, double speed) {
		double ref = switch (anim) {
			case "loco_walk" -> WALK_REF;
			case "loco_run" -> RUN_REF;
			case "loco_crouch_walk" -> CROUCH_REF;
			default -> 0;
		};
		if (ref == 0) {
			return 1f;
		}
		return (float) Math.max(0.5, Math.min(1.6, speed / ref));
	}

	public static void clientTick(Minecraft mc) {
		if (mc.level == null) {
			return;
		}
		for (var p : mc.level.players()) {
			State s = STATES.get(p);
			if (s == null) {
				continue;
			}
			double dx = p.getX() - p.xo;
			double dz = p.getZ() - p.zo;
			double speed = Math.sqrt(dx * dx + dz * dz);
			String next = choose(p, speed, s.current);
			if (next == null) {
				if (s.current != null) {
					s.controller.stop();
					s.current = null;
				}
				continue;
			}
			s.speed.speed = playSpeed(next, speed);
			if (!next.equals(s.current)) {
				var anim = PlayerAnimResources.getAnimation(AbilitySurvival.id(next));
				if (anim == null) {
					continue;
				}
				s.controller.replaceAnimationWithFade(
						AbstractFadeModifier.standardFadeIn(FADE_TICKS, EasingType.EASE_IN_OUT_SINE), anim,
						s.current == null);
				s.current = next;
			}
		}
	}
}
