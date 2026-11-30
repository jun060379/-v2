package com.jun060379.abilitysurvival.client.chosik;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jun060379.abilitysurvival.AbilitySurvival;
import com.jun060379.abilitysurvival.item.ModItems;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 자세 목록(stance/*.json)과, 무기 종류마다 지금 쓰는 자세.
 * 무기를 바꿔 들면 그 무기의 자세가 자동 적용, 같은 무기에서는 단축키로 다음 자세로.
 * 지금 자세는 config/abilitysurvival_stance.json 에 저장.
 */
public final class StanceManager extends SimplePreparableReloadListener<Map<String, Stance>> {
	private static volatile Map<String, Stance> all = Map.of();
	/** 무기 종류 → 지금 자세 id */
	private static final Map<String, String> selected = new HashMap<>();
	private static boolean loaded;

	public static String weaponOf(ItemStack stack) {
		if (stack.is(ModItems.JIAN) || stack.is(ItemTags.SWORDS)) {
			return "sword";
		}
		return "unarmed";
	}

	public static List<Stance> forWeapon(String weapon) {
		List<Stance> list = new ArrayList<>();
		for (Stance s : all.values()) {
			if (s.weapon().equals(weapon)) {
				list.add(s);
			}
		}
		return list;
	}

	public static Stance get(String id) {
		return id == null ? null : all.get(id);
	}

	/** 이 플레이어의 지금 자세 (내 캐릭터는 고른 자세, 다른 사람은 그 무기의 첫 자세) */
	public static Stance current(Player p) {
		String weapon = weaponOf(p.getMainHandItem());
		List<Stance> list = forWeapon(weapon);
		if (list.isEmpty()) {
			return null;
		}
		if (p == Minecraft.getInstance().player) {
			ensureLoaded();
			Stance s = all.get(selected.get(weapon));
			if (s != null && s.weapon().equals(weapon)) {
				return s;
			}
		}
		return list.get(0);
	}

	/** 단축키: 지금 무기의 다음 자세로 */
	public static void cycle(Minecraft mc) {
		if (mc.player == null) {
			return;
		}
		String weapon = weaponOf(mc.player.getMainHandItem());
		List<Stance> list = forWeapon(weapon);
		if (list.isEmpty()) {
			return;
		}
		Stance cur = current(mc.player);
		int i = list.indexOf(cur);
		Stance next = list.get((i + 1) % list.size());
		selected.put(weapon, next.id());
		save();
		mc.gui.setOverlayMessage(Component.literal("자세: " + next.name()
				+ (list.size() == 1 ? " (이 무기는 자세가 하나뿐)" : "")), false);
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("abilitysurvival_stance.json");
	}

	private static void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			if (Files.exists(file())) {
				JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
				for (var e : o.entrySet()) {
					selected.put(e.getKey(), e.getValue().getAsString());
				}
			}
		} catch (Exception ex) {
			AbilitySurvival.LOGGER.error("자세 설정 읽기 실패: {}", ex.toString());
		}
	}

	private static void save() {
		JsonObject o = new JsonObject();
		selected.forEach(o::addProperty);
		try {
			Files.writeString(file(), new Gson().toJson(o));
		} catch (Exception ex) {
			AbilitySurvival.LOGGER.error("자세 설정 저장 실패: {}", ex.toString());
		}
	}

	@Override
	protected Map<String, Stance> prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<String, Stance> map = new LinkedHashMap<>();
		Map<Identifier, Resource> found = manager.listResources("stance", id -> id.getPath().endsWith(".json"));
		List<Identifier> keys = new ArrayList<>(found.keySet());
		keys.sort((a, b) -> a.getPath().compareTo(b.getPath()));
		for (Identifier key : keys) {
			String path = key.getPath();
			String id = path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
			try (Reader reader = found.get(key).openAsReader()) {
				JsonObject j = JsonParser.parseReader(reader).getAsJsonObject();
				List<String> defaults = new ArrayList<>();
				JsonArray arr = j.getAsJsonArray("defaults");
				for (int i = 0; i < 4; i++) {
					defaults.add(arr != null && i < arr.size() && !arr.get(i).isJsonNull() ? arr.get(i).getAsString() : null);
				}
				map.put(id, new Stance(id, j.get("name").getAsString(), j.get("weapon").getAsString(),
						j.get("guard_idle").getAsString(), j.get("guard_walk").getAsString(), defaults));
			} catch (Exception ex) {
				AbilitySurvival.LOGGER.error("자세 {} 읽기 실패: {}", path, ex.toString());
			}
		}
		return map;
	}

	@Override
	protected void apply(Map<String, Stance> loaded, ResourceManager manager, ProfilerFiller profiler) {
		all = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(loaded));
		AbilitySurvival.LOGGER.info("자세 {}개 로드", loaded.size());
	}
}
