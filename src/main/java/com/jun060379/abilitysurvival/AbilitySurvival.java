package com.jun060379.abilitysurvival;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 서버·공통 진입점. 판정(데미지, 쿨타임, 스탯)은 전부 여기서 시작한다. */
public class AbilitySurvival implements ModInitializer {
	public static final String MOD_ID = "abilitysurvival";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Ability Survival 로드됨");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
