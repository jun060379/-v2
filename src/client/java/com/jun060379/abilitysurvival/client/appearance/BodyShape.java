package com.jun060379.abilitysurvival.client.appearance;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.jun060379.abilitysurvival.AbilitySurvival;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 개선 모델 체형 수치. config/abilitysurvival_body.json 에서 고친다 (게임 재시작 시 반영).
 * avatar   : 아바타 모델 이름 (예: "abilitysurvival:hwaryeon"). 비우면 아래 enabled 규칙
 * enabled  : (아바타가 없을 때) 스킨을 늘려 쓰는 간이 개선 몸. false 면 바닐라 몸
 * chest    : 가슴 0(없음) ~ 1(큼)
 * hip      : 골반 너비 배율 (1 = 기본)
 * shoulder : 어깨 너비 배율 (1 = 기본)
 * waist    : 허리 너비 배율 (1 = 기본, 작을수록 잘록)
 * head     : 머리 크기 배율 (바닐라 1)
 * sway     : S자 자세 정도 (골반 앞기울임 + 가슴 젖힘, 0 = 꼿꼿이)
 * hair     : 머리카락 길이 (0 = 없음, 1 = 등 중간까지)
 */
public final class BodyShape {
	public String avatar = "abilitysurvival:combo_f";
	public boolean enabled = false;
	public float chest = 0.6f;
	public float hip = 1.0f;
	public float shoulder = 1.0f;
	public float waist = 1.0f;
	public float head = 0.9f;
	public float sway = 1.0f;
	public float hair = 1.0f;

	private static BodyShape current;

	public static BodyShape get() {
		if (current == null) {
			current = load();
		}
		return current;
	}

	private static BodyShape load() {
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		Path path = FabricLoader.getInstance().getConfigDir().resolve("abilitysurvival_body.json");
		try {
			if (Files.exists(path)) {
				BodyShape s = gson.fromJson(Files.readString(path), BodyShape.class);
				if (s != null) {
					if ("abilitysurvival:base_f".equals(s.avatar)) { // 예전 기본값은 새 소체로
						s.avatar = "abilitysurvival:combo_f";
						Files.writeString(path, gson.toJson(s));
					}
					return s;
				}
			}
			BodyShape s = new BodyShape();
			Files.writeString(path, gson.toJson(s));
			return s;
		} catch (Exception e) {
			AbilitySurvival.LOGGER.warn("체형 설정 읽기 실패, 기본값 사용", e);
			return new BodyShape();
		}
	}
}
