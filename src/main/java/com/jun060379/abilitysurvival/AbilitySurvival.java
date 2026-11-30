package com.jun060379.abilitysurvival;

import com.jun060379.abilitysurvival.command.ModCommands;
import com.jun060379.abilitysurvival.data.ModDataLoader;
import com.jun060379.abilitysurvival.net.PlayAnimationPayload;
import com.jun060379.abilitysurvival.net.UseSkillPayload;
import com.jun060379.abilitysurvival.skill.SkillEngine;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 서버·공통 진입점. 판정(데미지, 쿨타임, 스탯)은 전부 여기서 시작한다. */
public class AbilitySurvival implements ModInitializer {
	public static final String MOD_ID = "abilitysurvival";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		com.jun060379.abilitysurvival.movement.MovementTuning.init();
		com.jun060379.abilitysurvival.item.ModItems.init();
		PayloadTypeRegistry.serverboundPlay().register(UseSkillPayload.TYPE, UseSkillPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlayAnimationPayload.TYPE, PlayAnimationPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(UseSkillPayload.TYPE,
				(payload, context) -> SkillEngine.requestUse(context.player(), payload.slot()));

		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(id("data"), new ModDataLoader());
		ServerTickEvents.END_SERVER_TICK.register(SkillEngine::tick);
		ModCommands.register();
		LOGGER.info("Ability Survival 로드됨");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
