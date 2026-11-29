package com.jun060379.abilitysurvival.skill;

import com.jun060379.abilitysurvival.core.CharacterDef;
import com.jun060379.abilitysurvival.core.SkillAction;
import com.jun060379.abilitysurvival.core.SkillDef;
import com.jun060379.abilitysurvival.data.ModData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** 서버 쪽 스킬 실행기. 캐릭터 배정, 쿨타임, 시전 중인 스킬의 시간표 진행을 맡는다. */
public final class SkillEngine {
	/** 시전 중인 스킬 하나. */
	private static final class Cast {
		final UUID player;
		final SkillDef skill;
		int age = 0;
		int next = 0;

		Cast(UUID player, SkillDef skill) {
			this.player = player;
			this.skill = skill;
		}
	}

	public static final Identifier DEFAULT_CHARACTER = Identifier.fromNamespaceAndPath("abilitysurvival", "test_swordsman");

	private static final Map<UUID, Identifier> CHARACTER = new HashMap<>();
	/** 플레이어 → (스킬 id → 쿨타임 끝나는 서버 틱) */
	private static final Map<UUID, Map<Identifier, Long>> COOLDOWN = new HashMap<>();
	private static final List<Cast> CASTS = new ArrayList<>();
	private static long serverTick = 0;

	private SkillEngine() {
	}

	public static void setCharacter(ServerPlayer player, Identifier id) {
		CHARACTER.put(player.getUUID(), id);
		COOLDOWN.remove(player.getUUID());
	}

	public static CharacterDef characterOf(ServerPlayer player) {
		Identifier id = CHARACTER.getOrDefault(player.getUUID(), DEFAULT_CHARACTER);
		return ModData.characters.get(id);
	}

	/** 클라이언트가 슬롯 스킬 사용을 요청했을 때. */
	public static void requestUse(ServerPlayer player, int slot) {
		CharacterDef character = characterOf(player);
		if (character == null) {
			player.sendSystemMessage(Component.literal("[AS] 캐릭터가 없어요. /as character 로 골라 주세요"));
			return;
		}
		Identifier skillId = character.skills().get(slot);
		SkillDef skill = skillId == null ? null : ModData.skills.get(skillId);
		if (skill == null) {
			return;
		}
		for (Cast c : CASTS) {
			if (c.player.equals(player.getUUID())) {
				return; // 이미 다른 스킬 시전 중
			}
		}
		Map<Identifier, Long> cds = COOLDOWN.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
		long readyAt = cds.getOrDefault(skillId, 0L);
		if (readyAt > serverTick) {
			double left = (readyAt - serverTick) / 20.0;
			player.sendSystemMessage(Component.literal(String.format("[AS] %s 쿨타임 %.1f초", skill.name(), left)));
			return;
		}
		cds.put(skillId, serverTick + skill.cooldownTicks());
		CASTS.add(new Cast(player.getUUID(), skill));
	}

	/** 매 서버 틱. 시전 중인 스킬들의 시간표를 진행한다. */
	public static void tick(MinecraftServer server) {
		serverTick++;
		Iterator<Cast> it = CASTS.iterator();
		while (it.hasNext()) {
			Cast c = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(c.player);
			if (player == null || !player.isAlive()) {
				it.remove();
				continue;
			}
			List<SkillAction> tl = c.skill.timeline();
			while (c.next < tl.size() && tl.get(c.next).tick() <= c.age) {
				SkillActions.run(player, tl.get(c.next));
				c.next++;
			}
			c.age++;
			if (c.age >= c.skill.duration()) {
				it.remove();
			}
		}
	}
}
