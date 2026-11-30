package com.jun060379.abilitysurvival.client.chosik;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jun060379.abilitysurvival.AbilitySurvival;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** 초식 목록. assets/abilitysurvival/chosik/*.json 을 읽는다. */
public final class ChosikRegistry extends SimplePreparableReloadListener<Map<String, Chosik>> {
	private static volatile Map<String, Chosik> all = Map.of();

	public static Chosik get(String id) {
		return id == null ? null : all.get(id);
	}

	/** 그 자세의 초식 중 그 칸에 들어갈 수 있는 것 */
	public static List<Chosik> forSlot(String stance, Chosik.SlotType type) {
		List<Chosik> list = new ArrayList<>();
		for (Chosik c : all.values()) {
			if (c.stance().equals(stance) && c.fits(type)) {
				list.add(c);
			}
		}
		return list;
	}

	private static Chosik.Form form(JsonObject o) {
		return new Chosik.Form(o.get("side").getAsString(), o.get("height").getAsString(), o.get("lean").getAsString(),
				o.get("twist").getAsString());
	}

	private static List<Chosik.Move> moves(JsonObject j) {
		List<Chosik.Move> list = new ArrayList<>();
		if (j.has("moves")) {
			for (var e : j.getAsJsonArray("moves")) {
				JsonObject m = e.getAsJsonObject();
				list.add(new Chosik.Move(m.get("at").getAsInt(), m.get("push").getAsDouble()));
			}
		} else if (j.has("push")) {
			list.add(new Chosik.Move(j.get("strike").getAsInt(), j.get("push").getAsDouble()));
		}
		return List.copyOf(list);
	}

	@Override
	protected Map<String, Chosik> prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<String, Chosik> map = new LinkedHashMap<>();
		Map<Identifier, Resource> found = manager.listResources("chosik", id -> id.getPath().endsWith(".json"));
		for (var e : found.entrySet()) {
			String path = e.getKey().getPath();
			String id = path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
			try (Reader reader = e.getValue().openAsReader()) {
				JsonObject j = JsonParser.parseReader(reader).getAsJsonObject();
				java.util.Set<Chosik.SlotType> slots = java.util.EnumSet.noneOf(Chosik.SlotType.class);
				if (j.has("slots")) {
					for (var e2 : j.getAsJsonArray("slots")) {
						slots.add(Chosik.SlotType.valueOf(e2.getAsString().toUpperCase()));
					}
				} else {
					slots.add(Chosik.SlotType.valueOf(j.get("slot").getAsString().toUpperCase()));
				}
				map.put(id, new Chosik(id, j.get("name").getAsString(),
						j.has("stance") ? j.get("stance").getAsString() : "brawl", slots,
						j.has("attack") ? j.get("attack").getAsString() : "strike",
						j.get("animation").getAsString(), j.get("length").getAsInt(), j.get("link").getAsInt(),
						j.get("strike").getAsInt(), moves(j), j.has("roll") ? j.get("roll").getAsDouble() : 0, form(j.getAsJsonObject("start")),
						form(j.getAsJsonObject("end"))));
			} catch (Exception ex) {
				AbilitySurvival.LOGGER.error("초식 {} 읽기 실패: {}", path, ex.toString());
			}
		}
		return map;
	}

	@Override
	protected void apply(Map<String, Chosik> loaded, ResourceManager manager, ProfilerFiller profiler) {
		all = Map.copyOf(loaded);
		AbilitySurvival.LOGGER.info("초식 {}개 로드", loaded.size());
	}
}
