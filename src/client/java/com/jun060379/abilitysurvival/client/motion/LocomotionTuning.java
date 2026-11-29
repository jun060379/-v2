package com.jun060379.abilitysurvival.client.motion;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jun060379.abilitysurvival.AbilitySurvival;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * 기본 이동 모션 수치. assets/abilitysurvival/motion/locomotion.json 에서 읽는다.
 * 리소스 리로드(F3+T, 조작 설정에서 바꾼 키)로 게임을 끄지 않고 다시 읽힌다.
 * 각도는 라디안. 키가 없으면 코드의 기본값을 쓴다.
 */
public final class LocomotionTuning extends SimplePreparableReloadListener<Map<String, Float>> {
	public static final Identifier FILE = AbilitySurvival.id("motion/locomotion.json");
	private static volatile Map<String, Float> values = Map.of();

	public static float get(String key, float def) {
		Float v = values.get(key);
		return v == null ? def : v;
	}

	@Override
	protected Map<String, Float> prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<String, Float> map = new HashMap<>();
		manager.getResource(FILE).ifPresent(resource -> {
			try (Reader reader = resource.openAsReader()) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				for (var e : json.entrySet()) {
					if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
						map.put(e.getKey(), e.getValue().getAsFloat());
					}
				}
			} catch (Exception ex) {
				AbilitySurvival.LOGGER.error("locomotion.json 읽기 실패: {}", ex.toString());
			}
		});
		return map;
	}

	@Override
	protected void apply(Map<String, Float> loaded, ResourceManager manager, ProfilerFiller profiler) {
		values = Map.copyOf(loaded);
		AbilitySurvival.LOGGER.info("이동 모션 수치 {}개 로드", loaded.size());
	}
}
