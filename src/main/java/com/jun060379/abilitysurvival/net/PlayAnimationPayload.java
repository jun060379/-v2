package com.jun060379.abilitysurvival.net;

import com.jun060379.abilitysurvival.AbilitySurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** 서버 → 클라이언트: "이 플레이어(entityId)가 이 모션(animation)을 재생" */
public record PlayAnimationPayload(int entityId, String animation) implements CustomPacketPayload {
	public static final Type<PlayAnimationPayload> TYPE = new Type<>(AbilitySurvival.id("play_animation"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlayAnimationPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PlayAnimationPayload::entityId,
			ByteBufCodecs.STRING_UTF8, PlayAnimationPayload::animation,
			PlayAnimationPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
