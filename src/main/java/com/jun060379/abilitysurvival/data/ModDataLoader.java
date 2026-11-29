package com.jun060379.abilitysurvival.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.core.CharacterDef;
import com.jun060379.abilitysurvival.core.SkillAction;
import com.jun060379.abilitysurvival.core.SkillDef;
import com.jun060379.abilitysurvival.core.StatType;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** 스킬·캐릭터 JSON을 읽는다. 서버 시작과 /reload 때 실행된다. */
public class ModDataLoader extends SimplePreparableReloadListener<ModDataLoader.Loaded> {
	public record Loaded(Map<Identifier, SkillDef> skills, Map<Identifier, CharacterDef> characters) {
	}

	private static final String SKILLS = "abilitysurvival/skills";
	private static final String CHARACTERS = "abilitysurvival/characters";

	@Override
	protected Loaded prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<Identifier, SkillDef> skills = new HashMap<>();
		for (var e : manager.listResources(SKILLS, p -> p.getPath().endsWith(".json")).entrySet()) {
			Identifier id = toId(e.getKey(), SKILLS);
			try {
				skills.put(id, parseSkill(id, read(e.getValue())));
			} catch (Exception ex) {
				AbilitySurvival.LOGGER.error("스킬 로드 실패 {}: {}", id, ex.toString());
			}
		}
		Map<Identifier, CharacterDef> characters = new HashMap<>();
		for (var e : manager.listResources(CHARACTERS, p -> p.getPath().endsWith(".json")).entrySet()) {
			Identifier id = toId(e.getKey(), CHARACTERS);
			try {
				characters.put(id, parseCharacter(id, read(e.getValue())));
			} catch (Exception ex) {
				AbilitySurvival.LOGGER.error("캐릭터 로드 실패 {}: {}", id, ex.toString());
			}
		}
		return new Loaded(Map.copyOf(skills), Map.copyOf(characters));
	}

	@Override
	protected void apply(Loaded loaded, ResourceManager manager, ProfilerFiller profiler) {
		ModData.skills = loaded.skills();
		ModData.characters = loaded.characters();
		AbilitySurvival.LOGGER.info("데이터 로드: 스킬 {}개, 캐릭터 {}개", loaded.skills().size(), loaded.characters().size());
	}

	private static Identifier toId(Identifier file, String folder) {
		String path = file.getPath().substring(folder.length() + 1, file.getPath().length() - ".json".length());
		return Identifier.fromNamespaceAndPath(file.getNamespace(), path);
	}

	private static JsonObject read(Resource resource) throws Exception {
		try (Reader reader = resource.openAsReader()) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static SkillDef parseSkill(Identifier id, JsonObject json) {
		List<SkillAction> timeline = new ArrayList<>();
		JsonArray arr = json.has("timeline") ? json.getAsJsonArray("timeline") : new JsonArray();
		for (JsonElement el : arr) {
			JsonObject o = el.getAsJsonObject();
			timeline.add(new SkillAction(o.get("tick").getAsInt(), o.get("type").getAsString(), o));
		}
		timeline.sort(Comparator.comparingInt(SkillAction::tick));
		int last = timeline.isEmpty() ? 0 : timeline.get(timeline.size() - 1).tick();
		return new SkillDef(
				id,
				json.has("name") ? json.get("name").getAsString() : id.toString(),
				json.has("cooldown") ? json.get("cooldown").getAsInt() : 20,
				json.has("duration") ? json.get("duration").getAsInt() : last + 1,
				List.copyOf(timeline));
	}

	private static CharacterDef parseCharacter(Identifier id, JsonObject json) {
		Map<StatType, Double> stats = new EnumMap<>(StatType.class);
		if (json.has("stats")) {
			for (var e : json.getAsJsonObject("stats").entrySet()) {
				stats.put(StatType.valueOf(e.getKey().toUpperCase(Locale.ROOT)), e.getValue().getAsDouble());
			}
		}
		Map<Integer, Identifier> skills = new HashMap<>();
		if (json.has("skills")) {
			JsonArray arr = json.getAsJsonArray("skills");
			for (int i = 0; i < arr.size(); i++) {
				skills.put(i, Identifier.parse(arr.get(i).getAsString()));
			}
		}
		return new CharacterDef(
				id,
				json.has("name") ? json.get("name").getAsString() : id.toString(),
				Map.copyOf(stats),
				Map.copyOf(skills));
	}
}
