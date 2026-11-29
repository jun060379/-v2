package com.jun060379.abilitysurvival.client;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.player.AbstractClientPlayer;

/**
 * 평타 콤보 모션. 휘두를 때마다 1 → 2 → 3타 순서로 바뀌고, 잠깐 쉬면 1타로 돌아간다.
 * 지금은 테스트용으로 무기 종류와 상관없이 같은 모션을 쓴다.
 */
public final class BasicAttackAnimations {
	private static final String[] COMBO = {
			"abilitysurvival:basic_1",
			"abilitysurvival:basic_2",
			"abilitysurvival:basic_3",
	};
	/** 이 틱 수 안에 다시 휘두르면 다음 타로 이어진다. */
	private static final int COMBO_WINDOW = 20;

	private record State(int index, int lastTick) {
	}

	private static final Map<UUID, State> STATES = new java.util.HashMap<>();

	private BasicAttackAnimations() {
	}

	public static void onSwing(AbstractClientPlayer player) {
		int now = player.tickCount;
		State prev = STATES.get(player.getUUID());
		int index = 0;
		if (prev != null && now - prev.lastTick() <= COMBO_WINDOW && now >= prev.lastTick()) {
			index = (prev.index() + 1) % COMBO.length;
		}
		STATES.put(player.getUUID(), new State(index, now));
		SkillAnimations.play(player, COMBO[index]);
	}
}
