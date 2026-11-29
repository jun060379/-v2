package com.jun060379.abilitysurvival.net;

import com.jun060379.abilitysurvival.AbilitySurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 클라이언트 → 서버: "이 슬롯 스킬 쓰고 싶다". 판정은 전부 서버가 한다. */
public record UseSkillPayload(int slot) implements CustomPacketPayload {
	public static final Type<UseSkillPayload> TYPE = new Type<>(AbilitySurvival.id("use_skill"));
	public static final StreamCodec<RegistryFriendlyByteBuf, UseSkillPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, UseSkillPayload::slot, UseSkillPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
