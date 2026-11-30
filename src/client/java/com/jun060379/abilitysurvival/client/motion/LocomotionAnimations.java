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
import com.jun060379.abilitysurvival.client.CombatState;
import com.jun060379.abilitysurvival.client.SkillAnimations;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;

/**
 * 기본 이동 모션 (대기·걷기·달리기·웅크리기). 모션 데이터는 player_animations/locomotion.json (tools/gen_locomotion.py).
 * 매 틱 플레이어 상태를 보고 모션을 고르고, 바뀔 때는 짧게 섞어서 넘긴다.
 * 걷기·달리기는 실제 이동 속도에 맞춰 재생 속도를 조절해 발이 미끄러지지 않게 한다.
 * 한 번만 나오는 동작:
 * - 달리다 멈춤(loco_stop): 일정 시간 달리다가 속도가 확 떨어지면
 * - 방향 전환(loco_turn): 빠르게 달리던 방향과 반대쪽으로 다시 가속하면 (멈춤의 버팀 자세에서 이어짐)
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
	private static final int STOP_TICKS = 11;
	private static final int TURN_TICKS = 8;

	private static final class State {
		final PlayerAnimationController controller;
		final SpeedModifier speed = new SpeedModifier(1f);
		String current;
		/** 한 번만 재생하는 동작(멈춤·방향 전환)이 끝나는 시점 (플레이어 tickCount 기준) */
		int oneShotUntil = -1;
		/** 연속으로 달린 틱 수 */
		int runTicks;
		/** 마지막으로 빠르게 달린 방향과 그 시점 */
		double runDirX, runDirZ;
		int lastFastTick = -1000;
		double prevSpeed;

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
		boolean combat = CombatState.inCombat(p);
		if (!moving) {
			return combat ? "loco_guard_idle" : "loco_idle";
		}
		if (p.isSprinting() || speed > 0.25) {
			return "loco_run";
		}
		return combat ? "loco_guard_walk" : "loco_walk";
	}

	private static float playSpeed(String anim, double speed) {
		double ref = switch (anim) {
			case "loco_walk" -> WALK_REF;
			case "loco_run" -> RUN_REF;
			case "loco_crouch_walk" -> CROUCH_REF;
			case "loco_guard_walk" -> WALK_REF * 0.8;
			default -> 0;
		};
		if (ref == 0) {
			return 1f;
		}
		return (float) Math.max(0.5, Math.min(1.6, speed / ref));
	}

	/** 확인용: 내 캐릭터의 이동 모션 상태를 화면 아래(액션바)에 표시. 게임 확인이 끝나면 끈다. */
	public static boolean debug = true;
	private static int debugTimer;

	private static void showDebug(Minecraft mc, String text) {
		if (debug) {
			mc.gui.setOverlayMessage(Component.literal("[이동] " + text), false);
		}
	}

	public static void clientTick(Minecraft mc) {
		if (mc.level == null) {
			return;
		}
		if (debug && mc.player != null && ++debugTimer % 10 == 0) {
			State me = STATES.get(mc.player);
			var skill = PlayerAnimationAccess.getPlayerAnimationLayer(mc.player, SkillAnimations.LAYER);
			double vx = mc.player.getX() - mc.player.xo, vz = mc.player.getZ() - mc.player.zo;
			showDebug(mc, me == null ? "이동 레이어가 내 캐릭터에 안 붙음"
					: (me.current == null ? "꺼짐" : me.current) + " | 이동층 " + (me.controller.isActive() ? "재생중" : "멈춤")
							+ " | 공격층 " + (skill != null && skill.isActive() ? "켜짐" : "꺼짐")
							+ String.format(" | 속도 %.2f", Math.sqrt(vx * vx + vz * vz)));
		}
		for (var p : mc.level.players()) {
			State s = STATES.get(p);
			if (s == null) {
				continue;
			}
			int now = p.tickCount;
			double dx = p.getX() - p.xo;
			double dz = p.getZ() - p.zo;
			double speed = Math.sqrt(dx * dx + dz * dz);
			double prevSpeed = s.prevSpeed;
			s.prevSpeed = speed;
			String next = choose(p, speed, s.current);
			if (next == null) {
				if (s.current != null) {
					s.controller.stop();
					s.current = null;
				}
				s.oneShotUntil = -1;
				s.runTicks = 0;
				continue;
			}
			boolean grounded = p.onGround() && !p.isCrouching();
			// 방향 전환: 최근까지 빠르게 달리던 방향과 반대쪽으로 다시 가속
			if (grounded && speed > 0.1 && now - s.lastFastTick <= 8 && !"loco_turn".equals(s.current)) {
				double dot = (dx * s.runDirX + dz * s.runDirZ) / speed;
				if (dot < -0.3) {
					play(s, "loco_turn", 1f);
					s.oneShotUntil = now + TURN_TICKS;
					s.lastFastTick = -1000;
					s.runTicks = 0;
					continue;
				}
			}
			if (speed > 0.18) {
				s.runDirX = dx / speed;
				s.runDirZ = dz / speed;
				s.lastFastTick = now;
			}
			// 달리다 멈춤: 충분히 달리다가 속도가 확 떨어짐
			if ("loco_run".equals(s.current) && s.runTicks >= 6 && grounded && speed < 0.16) {
				play(s, "loco_stop", 1f);
				s.oneShotUntil = now + STOP_TICKS;
				s.runTicks = 0;
				continue;
			}
			s.runTicks = "loco_run".equals(next) ? s.runTicks + 1 : 0;
			// 한 번 재생 동작 중: 끝날 때까지 유지 (멈춤 중에 다시 움직이기 시작하면 바로 넘어감)
			if (now < s.oneShotUntil) {
				// 감속 중이 아니라 다시 가속할 때만
				boolean resumed = "loco_stop".equals(s.current) && speed > 0.08 && speed > prevSpeed + 0.01;
				if (!resumed) {
					continue;
				}
				s.oneShotUntil = -1;
			}
			play(s, next, playSpeed(next, speed));
		}
	}

	private static void play(State s, String anim, float speed) {
		s.speed.speed = speed;
		if (anim.equals(s.current)) {
			return;
		}
		var a = PlayerAnimResources.getAnimation(AbilitySurvival.id(anim));
		if (a == null) {
			var mc = Minecraft.getInstance();
			if (mc.player != null && STATES.get(mc.player) == s) {
				showDebug(mc, anim + " 모션 파일 못 찾음");
			}
			return;
		}
		if (s.current == null) {
			s.controller.triggerAnimation(a);
		} else {
			s.controller.replaceAnimationWithFade(
					AbstractFadeModifier.standardFadeIn(FADE_TICKS, EasingType.EASE_IN_OUT_SINE), a, false);
		}
		s.current = anim;
	}
}
