package com.jun060379.abilitysurvival.client.chosik;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jun060379.abilitysurvival.AbilitySurvival;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * 콤보 구성 (자세마다 따로): 1·2타 기본초식, 3타 강화초식, 4타 종결초식. 빈 칸이 있으면 거기서 콤보가 끝난다.
 * 처음 구성은 자세 파일의 defaults. config/abilitysurvival_combo.json 에 자세별로 저장.
 */
public final class ComboLoadout {
	public static final Chosik.SlotType[] SLOTS = {Chosik.SlotType.BASIC, Chosik.SlotType.BASIC,
			Chosik.SlotType.ENHANCED, Chosik.SlotType.FINISHER};
	private static final Map<String, String[]> byStance = new HashMap<>();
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
			if (Files.exists(file())) {
				JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
				if (o.has("stances")) {
					for (var e : o.getAsJsonObject("stances").entrySet()) {
						JsonArray arr = e.getValue().getAsJsonArray();
						String[] s = new String[4];
						for (int i = 0; i < 4 && i < arr.size(); i++) {
							s[i] = arr.get(i).isJsonNull() ? null : arr.get(i).getAsString();
						}
						byStance.put(e.getKey(), s);
					}
				}
			}
		} catch (Exception ex) {
			AbilitySurvival.LOGGER.error("콤보 구성 읽기 실패: {}", ex.toString());
		}
	}

	/** 지금 내 자세 (없으면 null) */
	public static Stance stance() {
		var p = Minecraft.getInstance().player;
		return p == null ? null : StanceManager.current(p);
	}

	private static String[] slots(Stance st) {
		ensureLoaded();
		return byStance.computeIfAbsent(st.id(), k -> st.defaults().toArray(new String[4]));
	}

	public static String getId(int i) {
		Stance st = stance();
		return st == null ? null : slots(st)[i];
	}

	public static void set(int i, String id) {
		Stance st = stance();
		if (st != null) {
			slots(st)[i] = id;
		}
	}

	public static void save() {
		JsonObject stances = new JsonObject();
		byStance.forEach((k, v) -> {
			JsonArray arr = new JsonArray();
			for (String s : v) {
				arr.add(s);
			}
			stances.add(k, arr);
		});
		JsonObject o = new JsonObject();
		o.add("stances", stances);
		try {
			Files.writeString(file(), new Gson().toJson(o));
		} catch (Exception ex) {
			AbilitySurvival.LOGGER.error("콤보 구성 저장 실패: {}", ex.toString());
		}
	}

	/** 지금 자세에서 실제로 쓸 수 있는 초식 순서 (앞에서부터, 빈 칸이나 맞지 않는 초식에서 끊김) */
	public static List<Chosik> sequence() {
		List<Chosik> list = new ArrayList<>();
		Stance st = stance();
		if (st == null) {
			return list;
		}
		String[] s = slots(st);
		for (int i = 0; i < s.length; i++) {
			Chosik c = ChosikRegistry.get(s[i]);
			if (c == null || !c.fits(SLOTS[i]) || !c.stance().equals(st.id())) {
				break;
			}
			list.add(c);
		}
		return list;
	}
}
