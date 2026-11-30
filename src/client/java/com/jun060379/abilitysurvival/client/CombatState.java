package com.jun060379.abilitysurvival.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;

/** 전투 중인지 (최근에 공격했거나 맞았으면). 이동 모션이 전투 대기 자세로 바뀌는 기준. */
public final class CombatState {
	/** 마지막 공격·피격 후 이만큼(틱) 전투 자세 유지 */
	private static final int COMBAT_TICKS = 80;
	private static final Map<UUID, Integer> LAST = new ConcurrentHashMap<>();

	private CombatState() {
	}

	public static void mark(Player p) {
		LAST.put(p.getUUID(), p.tickCount);
	}

	public static boolean inCombat(Player p) {
		if (p.hurtTime > 0) {
			mark(p);
		}
		Integer t = LAST.get(p.getUUID());
		return t != null && p.tickCount - t >= 0 && p.tickCount - t < COMBAT_TICKS;
	}
}
