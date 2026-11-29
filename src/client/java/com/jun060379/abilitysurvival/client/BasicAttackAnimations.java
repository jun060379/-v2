package com.jun060379.abilitysurvival.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.player.AbstractClientPlayer;

/**
 * 평타 모션. 맨손이면 주먹(오른손 → 왼손), 뭔가 들고 있으면 베기(1타 → 2타)를 번갈아 재생한다.
 * 잠깐 쉬면 첫 타로 돌아간다. 모션은 Kelvin's Better Player Animations(MIT) 것을 쓴다 (THIRD_PARTY_NOTICES.md).
 */
public final class BasicAttackAnimations {
	private static final String[] FISTS = {"abilitysurvival:punch_right", "abilitysurvival:punch_left"};
	private static final String[] SWORD = {"abilitysurvival:sword_swing_first", "abilitysurvival:sword_swing_second"};
	/** 이 틱 수 안에 다시 휘두르면 다음 타로 이어진다. */
	private static final int COMBO_WINDOW = 20;

	private record State(int index, int lastTick) {
	}

	private static final Map<UUID, State> STATES = new HashMap<>();

	private BasicAttackAnimations() {
	}

	public static void onSwing(AbstractClientPlayer player) {
		String[] combo = player.getMainHandItem().isEmpty() ? FISTS : SWORD;
		int now = player.tickCount;
		State prev = STATES.get(player.getUUID());
		int index = 0;
		if (prev != null && now - prev.lastTick() <= COMBO_WINDOW && now >= prev.lastTick()) {
			index = (prev.index() + 1) % combo.length;
		}
		STATES.put(player.getUUID(), new State(index, now));
		SkillAnimations.play(player, combo[index]);
	}
}
