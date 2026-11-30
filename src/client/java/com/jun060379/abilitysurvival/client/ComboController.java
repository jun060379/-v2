package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.client.chosik.Chosik;
import com.jun060379.abilitysurvival.client.chosik.ComboLoadout;
import com.jun060379.abilitysurvival.client.chosik.Synergy;
import com.jun060379.abilitysurvival.client.mixin.MinecraftInvoker;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * 내 캐릭터의 평타 박자 (클라이언트 전용). 콤보는 ComboLoadout의 초식 순서를 따른다.
 * - 콤보 유지 시간: 이어치기 시점부터 0.4초 안에 다음 공격을 해야 다음 타로 이어짐 (아니면 1타부터)
 * - 종결타 후 텀: 마지막 타 뒤에는 모션이 끝나고 0.4초 동안 공격이 안 나감
 * - 공격 속도 제한: 초식의 "이어치기 시점"에 닿기 전엔 새 공격이 나가지 않음
 * - 상성: 지금 초식과 다음 초식의 상성에 따라 이어치기 시점이 당겨지거나(좋음) 늦어짐(나쁨)
 * - 선입력: 그 전에 누른 공격은 저장해 뒀다가 이어치기 시점에 자동으로 실행 (종결타 뒤 텀에서는 저장 안 함)
 * - 이동: 초식마다 정해진 순간에 앞으로 들어가거나 뒤로 빠짐
 * - 히트스톱: 맞힌 순간 모션을 잠깐 멈춤
 */
public final class ComboController {
	/** 이어치기 가능 시점부터 이 틱 수 안에 다음 공격을 해야 콤보가 이어짐. 지나면 1타부터 */
	private static final int COMBO_WINDOW = 8;
	private static final int HITSTOP_TICKS = 2;
	/** 마지막 타(종결) 뒤 숨 고르는 시간: 모션이 끝나고도 이만큼(틱) 공격이 안 나감 */
	private static final int FINISH_RECOVERY = 8;

	private static int tick;
	private static int startTick = -1000;
	private static Chosik current;
	private static int index = -1;
	/** 지금 초식 다음에 이어치기 가능한 시점 (상성 반영) */
	private static int linkAt;
	private static boolean buffered;
	/** 지금 초식이 콤보의 마지막(종결)인지 */
	private static boolean finisher;
	private static boolean bypass;
	private static int hitstopUntil = -1;

	private ComboController() {
	}

	private static int elapsed() {
		return tick - startTick;
	}

	private static boolean expired() {
		return current == null || elapsed() > linkAt + COMBO_WINDOW;
	}

	/** 공격 입력이 들어왔을 때 지금 실행해도 되는지. 안 되면 선입력으로 저장한다. */
	public static boolean allowAttack() {
		var me = Minecraft.getInstance().player;
		if (me != null && com.jun060379.abilitysurvival.client.gear.SwordState.busy(me)) {
			return false;
		}
		if (bypass || current == null || elapsed() >= linkAt) {
			return true;
		}
		// 종결타 뒤 텀 동안 누른 공격은 저장하지 않고 버린다
		if (!finisher) {
			buffered = true;
		}
		return false;
	}

	/** 내 캐릭터가 휘두를 때 다음 초식을 고른다. 구성이 비어 있으면 null. */
	private static String lastStance;

	public static Chosik nextStep() {
		// 자세(무기)가 바뀌었으면 콤보를 처음부터
		var st = com.jun060379.abilitysurvival.client.chosik.ComboLoadout.stance();
		String sid = st == null ? null : st.id();
		if (!java.util.Objects.equals(sid, lastStance)) {
			lastStance = sid;
			current = null;
			index = -1;
		}
		List<Chosik> seq = ComboLoadout.sequence();
		if (seq.isEmpty()) {
			current = null;
			return null;
		}
		if (expired() || index + 1 >= seq.size()) {
			index = 0;
		} else {
			index++;
		}
		current = seq.get(index);
		startTick = tick;
		linkAt = current.link();
		if (index + 1 < seq.size()) {
			linkAt = Math.max(current.strike() + 1, current.link() + Synergy.judge(current, seq.get(index + 1)).rating().linkAdjust);
		} else {
			// 종결타: 모션이 끝나고 텀이 지나야 다시 1타
			linkAt = current.length() + FINISH_RECOVERY;
		}
		finisher = index + 1 >= seq.size();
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
		// 초식의 전진·후퇴
		if (current != null && player.onGround()) {
			for (Chosik.Move m : current.moves()) {
				if (elapsed() == m.at()) {
					Vec3 look = player.getLookAngle();
					Vec3 flat = new Vec3(look.x, 0, look.z);
					if (flat.lengthSqr() > 1.0E-4) {
						player.push(flat.normalize().scale(m.push()));
					}
				}
			}
		}
		if (buffered && current != null && elapsed() >= linkAt) {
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
		if (expired()) {
			buffered = false;
		}
	}
}
