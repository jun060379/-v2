package com.jun060379.abilitysurvival.client.motion;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jun060379.abilitysurvival.AbilitySurvival;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * 모션 파일(Blockbench 형식)을 직접 읽어 두고, 시간에 맞춰 뼈 값을 계산한다.
 * PAL의 재생 기능을 거치지 않으려고 만든 것 (이동 모션 레이어용).
 * 값 단위: 회전·굽힘은 도 → 라디안으로 바꿔 둠, 위치는 픽셀 그대로.
 */
public final class MotionClips extends SimplePreparableReloadListener<Map<String, MotionClips.Clip>> {
	public static final Identifier FILE = AbilitySurvival.id("player_animations/locomotion.json");
	private static volatile Map<String, Clip> clips = Map.of();
	/** 확인용: 마지막 읽기 결과 */
	public static volatile String status = "아직 안 읽음";

	public static Clip get(String name) {
		return clips.get(name);
	}

	/** 한 채널(회전/위치/굽힘)의 키프레임: 시간(초) 순서대로 */
	public record Track(float[] times, float[][] values) {
		void sample(float t, float[] out) {
			int n = times.length;
			if (t <= times[0]) {
				System.arraycopy(values[0], 0, out, 0, 3);
				return;
			}
			if (t >= times[n - 1]) {
				System.arraycopy(values[n - 1], 0, out, 0, 3);
				return;
			}
			int i = 1;
			while (times[i] < t) {
				i++;
			}
			float a = (t - times[i - 1]) / (times[i] - times[i - 1]);
			for (int k = 0; k < 3; k++) {
				out[k] = values[i - 1][k] + (values[i][k] - values[i - 1][k]) * a;
			}
		}
	}

	public record BoneTracks(Track rotation, Track position, Track bend) {
	}

	public record Clip(float length, boolean loop, Map<String, BoneTracks> bones) {
		/** 재생 시간(초)을 클립 안의 시간으로 (반복이면 감고, 아니면 끝에서 멈춤) */
		public float wrap(float t) {
			if (length <= 0) {
				return 0;
			}
			return loop ? t % length : Math.min(t, length);
		}
	}

	private static Track track(JsonObject channel, boolean angle) {
		if (channel == null || channel.size() == 0) {
			return null;
		}
		List<Map.Entry<Float, float[]>> list = new ArrayList<>();
		for (var e : channel.entrySet()) {
			JsonObject kf = e.getValue().getAsJsonObject();
			var v = kf.getAsJsonArray("vector");
			float[] val = new float[3];
			for (int k = 0; k < 3; k++) {
				val[k] = v.get(k).getAsFloat();
				if (angle) {
					val[k] = (float) Math.toRadians(val[k]);
				}
			}
			list.add(Map.entry(Float.parseFloat(e.getKey()), val));
		}
		list.sort(Map.Entry.comparingByKey());
		float[] times = new float[list.size()];
		float[][] values = new float[list.size()][];
		for (int i = 0; i < list.size(); i++) {
			times[i] = list.get(i).getKey();
			values[i] = list.get(i).getValue();
		}
		return new Track(times, values);
	}

	@Override
	protected Map<String, Clip> prepare(ResourceManager manager, ProfilerFiller profiler) {
		Map<String, Clip> map = new HashMap<>();
		manager.getResource(FILE).ifPresent(resource -> {
			try (Reader reader = resource.openAsReader()) {
				JsonObject anims = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
				for (var a : anims.entrySet()) {
					JsonObject o = a.getValue().getAsJsonObject();
					Map<String, BoneTracks> bones = new HashMap<>();
					for (var b : o.getAsJsonObject("bones").entrySet()) {
						JsonObject ch = b.getValue().getAsJsonObject();
						bones.put(b.getKey(), new BoneTracks(track(ch.getAsJsonObject("rotation"), true),
								track(ch.getAsJsonObject("position"), false), track(ch.getAsJsonObject("bend"), true)));
					}
					map.put(a.getKey(), new Clip(o.get("animation_length").getAsFloat(),
							o.has("loop") && o.get("loop").getAsBoolean(), bones));
				}
			} catch (Exception ex) {
				AbilitySurvival.LOGGER.error("이동 모션 파일 읽기 실패: {}", ex.toString());
				status = "읽기 실패: " + ex;
			}
		});
		return map;
	}

	@Override
	protected void apply(Map<String, Clip> loaded, ResourceManager manager, ProfilerFiller profiler) {
		clips = Map.copyOf(loaded);
		if (!status.startsWith("읽기 실패") || !loaded.isEmpty()) {
			status = loaded.isEmpty() ? "파일 없음 (" + FILE + ")" : loaded.size() + "개 읽음";
		}
		AbilitySurvival.LOGGER.info("이동 모션 {}개 로드", loaded.size());
	}
}
