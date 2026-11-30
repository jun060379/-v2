package com.jun060379.abilitysurvival.client.chosik;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jun060379.abilitysurvival.AbilitySurvival;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 내 콤보 구성: 1·2타 기본초식, 3타 강화초식, 4타 종결초식. 빈 칸이 있으면 거기서 콤보가 끝난다.
 * config/abilitysurvival_combo.json 에 저장.
 */
public final class ComboLoadout {
	public static final Chosik.SlotType[] SLOTS = {Chosik.SlotType.BASIC, Chosik.SlotType.BASIC,
			Chosik.SlotType.ENHANCED, Chosik.SlotType.FINISHER};
	private static final String[] DEFAULT = {"brawl_jab", "brawl_hook", "brawl_uppercut", "brawl_roundhouse"};
	private static final String[] slots = DEFAULT.clone();
	private static boolean loaded;

	private ComboLoadout() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("abilitysurvival_combo.json");
	}

	private static void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			Path f = file();
			if (Files.exists(f)) {
				JsonArray arr = new Gson().fromJson(Files.readString(f), JsonObject.class).getAsJsonArray("slots");
				for (int i = 0; i < slots.length && i < arr.size(); i++) {
					slots[i] = arr.get(i).isJsonNull() ? null : arr.get(i).getAsString();
				}
			}
		} catch (Exception ex) {
			AbilitySurvival.LOGGER.error("콤보 구성 읽기 실패: {}", ex.toString());
		}
	}

	public static String getId(int i) {
		ensureLoaded();
		return slots[i];
	}

	public static void set(int i, String id) {
		ensureLoaded();
		slots[i] = id;
	}

	public static void save() {
		JsonObject o = new JsonObject();
		JsonArray arr = new JsonArray();
		for (String s : slots) {
			arr.add(s);
		}
		o.add("slots", arr);
		try {
			Files.writeString(file(), new Gson().toJson(o));
		} catch (Exception ex) {
			AbilitySurvival.LOGGER.error("콤보 구성 저장 실패: {}", ex.toString());
		}
	}

	/** 실제로 쓸 수 있는 초식 순서 (앞에서부터, 빈 칸이나 없는 초식에서 끊김) */
	public static List<Chosik> sequence() {
		ensureLoaded();
		List<Chosik> list = new ArrayList<>();
		for (int i = 0; i < slots.length; i++) {
			Chosik c = ChosikRegistry.get(slots[i]);
			if (c == null || c.slot() != SLOTS[i]) {
				break;
			}
			list.add(c);
		}
		return list;
	}
}
