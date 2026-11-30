package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.client.mixin.MinecraftInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * 내 캐릭터의 평타 박자 (클라이언트 전용).
 * - 공격 속도 제한: 모션이 "이어치기 가능" 시점에 닿기 전엔 새 공격이 나가지 않음
 * - 선입력: 그 전에 누른 공격은 저장해 뒀다가 이어치기 시점에 자동으로 실행
 * - 관성: 타격 순간 몸을 앞으로 살짝 밀어 줌
 * - 히트스톱: 맞힌 순간 모션을 잠깐 멈춤 (SkillAnimations의 속도 조절)
 */
public final class ComboController {
	/** 콤보 각 타: 모션 이름, 전체 길이(틱), 이어치기 가능 시점(틱), 타격 순간(틱), 앞으로 밀리는 양 */
	public record Step(String animation, int length, int link, int strike, double push) {
	}

	public static final Step[] FIST = {
			new Step("abilitysurvival:wuxia_fist_1", 12, 9, 4, 0.18),
			new Step("abilitysurvival:wuxia_fist_2", 12, 9, 4, 0.18),
			new Step("abilitysurvival:wuxia_fist_3", 17, 14, 6, 0.32),
	};
	/** 마지막 타가 끝나고 이 틱 수가 지나면 1타부터 다시 시작 */
	private static final int RESET_AFTER = 12;
	private static final int HITSTOP_TICKS = 2;

	private static int tick;
	private static int startTick = -1000;
	private static Step current;
	private static int index = -1;
	private static boolean buffered;
	private static boolean bypass;
	private static int pushAt = -1;
	private static double pushAmount;
	private static int hitstopUntil = -1;

	private ComboController() {
	}

	private static int elapsed() {
		return tick - startTick;
	}

	/** 공격 입력이 들어왔을 때 지금 실행해도 되는지. 안 되면 선입력으로 저장한다. */
	public static boolean allowAttack() {
		if (bypass || current == null || elapsed() >= current.link()) {
			return true;
		}
		buffered = true;
		return false;
	}

	/** 내 캐릭터가 휘두를 때 다음 타를 고른다. */
	public static Step nextStep() {
		if (current == null || elapsed() > current.length() + RESET_AFTER) {
			index = 0;
		} else {
			index = (index + 1) % FIST.length;
		}
		current = FIST[index];
		startTick = tick;
		pushAt = tick + current.strike();
		pushAmount = current.push();
		return current;
	}

	public static void onHit() {
		hitstopUntil = tick + HITSTOP_TICKS;
		SkillAnimations.setLocalSpeed(0f);
	}

	public static void clientTick(Minecraft mc) {
		tick++;
		var player = mc.player;
		if (player == null) {
			return;
		}
		if (hitstopUntil >= 0 && tick >= hitstopUntil) {
			hitstopUntil = -1;
			SkillAnimations.setLocalSpeed(1f);
		}
		if (tick == pushAt && player.onGround()) {
			Vec3 look = player.getLookAngle();
			Vec3 flat = new Vec3(look.x, 0, look.z);
			if (flat.lengthSqr() > 1.0E-4) {
				player.push(flat.normalize().scale(pushAmount));
			}
		}
		if (buffered && current != null && elapsed() >= current.link()) {
			buffered = false;
			if (mc.screen == null && player.isAlive()) {
				bypass = true;
				try {
					((MinecraftInvoker) mc).abilitysurvival$startAttack();
				} finally {
					bypass = false;
				}
			}
		}
		if (current != null && elapsed() > current.length() + RESET_AFTER) {
			buffered = false;
		}
	}
}
