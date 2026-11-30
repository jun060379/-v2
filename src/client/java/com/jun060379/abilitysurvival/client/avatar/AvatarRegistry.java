package com.jun060379.abilitysurvival.client.avatar;

import com.google.gson.JsonParser;
import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.client.appearance.BodyShape;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * assets/<네임스페이스>/avatar/<이름>.json 아바타 모델들을 읽어 둔다.
 * 어떤 아바타를 쓸지는 config/abilitysurvival_body.json 의 "avatar" (예: "abilitysurvival:hwaryeon").
 */
public final class AvatarRegistry extends SimplePreparableReloadListener<Map<Identifier, AvatarModel>> {
	private static Map<Identifier, AvatarModel> models = Map.of();

	/** 지금 쓰는 아바타. 설정이 비었거나 못 읽었으면 null (= 바닐라/기존 몸) */
	public static AvatarModel active() {
		String name = BodyShape.get().avatar;
		if (name == null || name.isEmpty()) {
			return null;
		}
		Identifier id = Identifier.tryParse(name);
		return id == null ? null : models.get(id);
	}

	public static Map<Identifier, AvatarModel> all() {
		return models;
	}

	@Override
	protected Map<Identifier, AvatarModel> prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<Identifier, AvatarModel> map = new HashMap<>();
		Map<Identifier, Resource> found = manager.listResources("avatar", id -> id.getPath().endsWith(".json"));
		for (var e : found.entrySet()) {
			Identifier file = e.getKey();
			String path = file.getPath();
			Identifier id = Identifier.fromNamespaceAndPath(file.getNamespace(),
					path.substring("avatar/".length(), path.length() - ".json".length()));
			try (Reader reader = e.getValue().openAsReader()) {
				AvatarModel m = new AvatarModel(id, JsonParser.parseReader(reader).getAsJsonObject());
				map.put(id, m);
				AbilitySurvival.LOGGER.info("아바타 {}: 면 {}개, 배율 {}", id, m.quadCount, m.scale);
			} catch (Exception ex) {
				AbilitySurvival.LOGGER.warn("아바타 읽기 실패 {}", file, ex);
			}
		}
		return map;
	}

	@Override
	protected void apply(Map<Identifier, AvatarModel> loaded, ResourceManager manager, ProfilerFiller profiler) {
		models = Map.copyOf(loaded);
	}
}
