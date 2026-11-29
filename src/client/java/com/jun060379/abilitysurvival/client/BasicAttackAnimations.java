package com.jun060379.abilitysurvival.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.Items;

/**
 * 평타 모션 재생. 내 캐릭터는 ComboController가 박자(1→2→3타, 선입력)를 정하고,
 * 다른 플레이어는 휘두르는 간격으로 몇 타째인지 추정해서 같은 모션을 보여 준다.
 * 지금은 테스트로 손에 뭘 들었든 무협 맨손 3연타를 쓴다.
 */
public final class BasicAttackAnimations {
	private static final int OTHER_COMBO_WINDOW = 20;

	private record State(int index, int lastTick) {
	}

	private static final Map<UUID, State> OTHERS = new HashMap<>();

	private BasicAttackAnimations() {
	}

	public static void onSwing(AbstractClientPlayer player) {
		// 방향 확인용: 막대기를 들고 휘두르면 테스트 모션
		if (player.getMainHandItem().is(Items.STICK)) {
			SkillAnimations.play(player, "abilitysurvival:calibration");
			return;
		}
		if (player == Minecraft.getInstance().player) {
			SkillAnimations.play(player, ComboController.nextStep().animation());
			return;
		}
		int now = player.tickCount;
		State prev = OTHERS.get(player.getUUID());
		int index = 0;
		if (prev != null && now - prev.lastTick() <= OTHER_COMBO_WINDOW && now >= prev.lastTick()) {
			index = (prev.index() + 1) % ComboController.FIST.length;
		}
		OTHERS.put(player.getUUID(), new State(index, now));
		SkillAnimations.play(player, ComboController.FIST[index].animation());
	}
}
