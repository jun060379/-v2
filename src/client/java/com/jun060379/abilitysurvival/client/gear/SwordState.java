package com.jun060379.abilitysurvival.client.gear;

import com.jun060379.abilitysurvival.client.CombatState;
import com.jun060379.abilitysurvival.client.SkillAnimations;
import com.jun060379.abilitysurvival.item.ModItems;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * 검을 꽂았는지/뽑았는지 (클라이언트에서 플레이어마다, UUID로 관리 — 플레이어 객체를 Map 키로 쓰지 않음).
 * - 검을 손(주 손)에 들고 있으면 허리에 검집이 보인다.
 * - 비전투: 검은 검집에 꽂힌 채로 보이고 손에는 안 보인다.
 * - 꽂힌 채로 공격하면: 첫 동작이 뽑기(sword_draw). 중간(DRAW_SWAP 틱)부터 검이 손으로 옮겨간다.
 * - 전투가 끝나면: 꽂기(sword_sheathe). 중간(SHEATHE_SWAP 틱)부터 검이 검집으로.
 */
public final class SwordState {
	public static final String DRAW_ANIM = "abilitysurvival:sword_draw";
	public static final String SHEATHE_ANIM = "abilitysurvival:sword_sheathe";
	/** 뽑기 모션 길이와, 검이 손으로 옮겨가는 시점 (틱) */
	public static final int DRAW_TICKS = 9, DRAW_SWAP = 4;
	public static final int SHEATHE_TICKS = 10, SHEATHE_SWAP = 6;

	/** 칼날 굴림 (초식마다): 시작 틱, 길이, 목표 각도 */
	private record Roll(int start, int length, double deg) {
	}

	private static final Map<UUID, Roll> ROLLS = new ConcurrentHashMap<>();

	public static void setRoll(Player p, double deg, int length) {
		ROLLS.put(p.getUUID(), new Roll(p.tickCount, length, deg));
	}

	/** 지금 칼날 굴림 각도 (초식 시작 2틱 동안 굴리고, 끝나기 3틱 전부터 되돌림) */
	public static float rollOf(Player p, float partial) {
		Roll r = ROLLS.get(p.getUUID());
		if (r == null || r.deg() == 0) {
			return 0;
		}
		float t = p.tickCount - r.start() + partial;
		if (t < 0 || t > r.length()) {
			return 0;
		}
		float in = Math.min(1f, t / 2f);
		float out = Math.min(1f, Math.max(0f, (r.length() - t) / 3f));
		return (float) (r.deg() * Math.min(in, out));
	}

	private static final class S {
		boolean drawn;
		int changeTick = -1000;
		boolean drawing, sheathing;
	}

	private static final Map<UUID, S> STATES = new ConcurrentHashMap<>();

	private SwordState() {
	}

	public static boolean holdsSword(Player p) {
		return p.getMainHandItem().is(ModItems.JIAN);
	}

	private static S of(Player p) {
		return STATES.computeIfAbsent(p.getUUID(), k -> new S());
	}

	/** 지금 검이 검집에 꽂혀 보여야 하는지 */
	public static boolean inScabbard(Player p) {
		S s = of(p);
		int t = p.tickCount - s.changeTick;
		if (s.drawing) {
			return t < DRAW_SWAP;
		}
		if (s.sheathing) {
			return t >= SHEATHE_SWAP;
		}
		return !s.drawn;
	}

	/** 뽑거나 꽂는 중이라 공격을 받지 않는지 */
	public static boolean busy(Player p) {
		S s = of(p);
		int t = p.tickCount - s.changeTick;
		return (s.drawing && t < DRAW_TICKS) || (s.sheathing && t < SHEATHE_TICKS);
	}

	/** 휘두를 때: 검을 꽂은 채면 뽑기 동작으로 대신하고 true (평타는 나가지 않음) */
	public static boolean onSwing(AbstractClientPlayer p) {
		if (!holdsSword(p)) {
			return false;
		}
		S s = of(p);
		if (!s.drawn && !s.drawing) {
			s.drawing = true;
			s.sheathing = false;
			s.changeTick = p.tickCount;
			SkillAnimations.play(p, DRAW_ANIM);
			return true;
		}
		return busy(p);
	}

	public static void clientTick(Minecraft mc) {
		if (mc.level == null) {
			return;
		}
		for (var p : mc.level.players()) {
			S s = of(p);
			int t = p.tickCount - s.changeTick;
			if (s.drawing && t >= DRAW_TICKS) {
				s.drawing = false;
				s.drawn = true;
			}
			if (s.sheathing && t >= SHEATHE_TICKS) {
				s.sheathing = false;
				s.drawn = false;
			}
			if (!holdsSword(p)) {
				// 검을 손에서 내려놓으면 꽂은 상태로
				s.drawn = false;
				s.drawing = s.sheathing = false;
				continue;
			}
			if (s.drawn && !s.sheathing && !CombatState.inCombat(p)) {
				s.sheathing = true;
				s.changeTick = p.tickCount;
				SkillAnimations.play(p, SHEATHE_ANIM);
			}
		}
	}
}
