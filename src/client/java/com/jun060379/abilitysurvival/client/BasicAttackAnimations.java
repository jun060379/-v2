package com.jun060379.abilitysurvival.client;

import com.jun060379.abilitysurvival.client.chosik.Chosik;
import com.jun060379.abilitysurvival.client.chosik.ComboLoadout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

/**
 * 평타 모션 재생. 내 캐릭터는 ComboController가 초식과 박자를 정한다.
 * 다른 플레이어의 콤보 구성은 아직 서버로 주고받지 않으므로, 휘두르는 간격으로 몇 타째인지 추정해서
 * 내 구성의 같은 칸 초식을 보여 준다 (임시).
 */
public final class BasicAttackAnimations {
	private static final int OTHER_COMBO_WINDOW = 25;

	private record State(int index, int lastTick) {
	}

	private static final Map<UUID, State> OTHERS = new HashMap<>();

	private BasicAttackAnimations() {
	}

	public static void onSwing(AbstractClientPlayer player) {
		CombatState.mark(player);
		// 검을 꽂은 채면 첫 동작은 뽑기
		if (com.jun060379.abilitysurvival.client.gear.SwordState.onSwing(player)) {
			return;
		}
		if (player == Minecraft.getInstance().player) {
			Chosik c = ComboController.nextStep();
			if (c != null) {
				SkillAnimations.play(player, c.animation());
				com.jun060379.abilitysurvival.client.gear.SwordState.setRoll(player, c.roll(), c.length());
			}
			return;
		}
		List<Chosik> seq = ComboLoadout.sequence();
		if (seq.isEmpty()) {
			return;
		}
		int now = player.tickCount;
		State prev = OTHERS.get(player.getUUID());
		int index = 0;
		if (prev != null && now - prev.lastTick() <= OTHER_COMBO_WINDOW && now >= prev.lastTick()) {
			index = (prev.index() + 1) % seq.size();
		}
		OTHERS.put(player.getUUID(), new State(index, now));
		SkillAnimations.play(player, seq.get(index).animation());
		com.jun060379.abilitysurvival.client.gear.SwordState.setRoll(player, seq.get(index).roll(), seq.get(index).length());
	}
}
