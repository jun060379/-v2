package com.jun060379.abilitysurvival.client.avatar;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 블록벤치 베드락 지오메트리(YSM 모델과 같은 형식)를 읽어 둔 아바타 모델.
 * 모든 큐브는 읽을 때 기본 자세(rest) 상태의 모델 좌표로 미리 계산해 두고, 그릴 때는 뼈 그룹별 행렬만 곱한다.
 *
 * 좌표 변환 (GeckoLib 과 같은 규칙에서 바닐라 모델 공간으로 유도):
 *   모델(x, y, z) = (bx·s, 24 − by·s, bz·s)  — y 아래가 +, z 앞이 −, x 캐릭터 왼쪽이 +
 *   뼈 회전 [rx, ry, rz](도) → 바닐라 ModelPart 와 같은 rotationZYX(rz, ry, rx)
 *   s = 24 / (Head 뼈 피벗 높이): 목 높이를 바닐라(발에서 24픽셀)와 맞춤
 *
 * 뼈 이름은 YSM 표준을 따른다: Head / UpperBody(가슴) / UpBody(허리) / DownBody(골반) /
 * RightArm, RightForeArm / LeftArm, LeftForeArm / RightLeg, RightLowerLeg / LeftLeg, LeftLowerLeg.
 * 이름이 없는 뼈(머리카락·옷자락·눈…)는 가장 가까운 위쪽 표준 뼈를 따라 움직인다.
 */
public final class AvatarModel {
	/** 뼈 그룹 = 어떤 움직임을 따라가나 */
	public enum Driver {
		ROOT, HEAD, CHEST, WAIST, PELVIS, R_ARM, R_FORE, L_ARM, L_FORE, R_LEG, R_LOWER, L_LEG, L_LOWER
	}

	private static final Map<String, Driver> NAMES = Map.ofEntries(
			Map.entry("head", Driver.HEAD),
			Map.entry("upperbody", Driver.CHEST), Map.entry("chest", Driver.CHEST),
			Map.entry("upbody", Driver.WAIST), Map.entry("waist", Driver.WAIST),
			Map.entry("downbody", Driver.PELVIS), Map.entry("pelvis", Driver.PELVIS),
			Map.entry("rightarm", Driver.R_ARM), Map.entry("rightforearm", Driver.R_FORE),
			Map.entry("leftarm", Driver.L_ARM), Map.entry("leftforearm", Driver.L_FORE),
			Map.entry("rightleg", Driver.R_LEG), Map.entry("rightlowerleg", Driver.R_LOWER),
			Map.entry("leftleg", Driver.L_LEG), Map.entry("leftlowerleg", Driver.L_LOWER));

	/** 사각형 면 하나: 정점 4개 (x,y,z 픽셀), uv 4개 (0~1), 법선 */
	public record Quad(float[] pos, float[] uv, float nx, float ny, float nz) {
	}

	public final Identifier id;
	public final Identifier texture;
	/** 텍스처 자리에 "skin" 이면 각 플레이어의 스킨을 씀 (바닐라 스킨 배치 64x64) */
	public final boolean useSkin;
	public final float scale;
	public final EnumMap<Driver, List<Quad>> groups = new EnumMap<>(Driver.class);
	/** 표준 뼈의 기본 자세 피벗 (모델 좌표, 픽셀) */
	public final EnumMap<Driver, Vector3f> pivots = new EnumMap<>(Driver.class);
	public int quadCount;

	private record Bone(String name, String parent, JsonObject json) {
	}

	public AvatarModel(Identifier id, JsonObject root) {
		this.id = id;
		JsonObject extra = root.has("abilitysurvival") ? root.getAsJsonObject("abilitysurvival") : new JsonObject();
		JsonObject geo = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
		JsonObject desc = geo.getAsJsonObject("description");
		float texW = desc.has("texture_width") ? desc.get("texture_width").getAsFloat() : 64f;
		float texH = desc.has("texture_height") ? desc.get("texture_height").getAsFloat() : 64f;
		String texName = extra.get("texture").getAsString();
		this.useSkin = "skin".equals(texName);
		this.texture = useSkin ? null : Identifier.parse(texName);

		Map<String, Bone> bones = new HashMap<>();
		List<Bone> order = new ArrayList<>();
		for (JsonElement e : geo.getAsJsonArray("bones")) {
			JsonObject b = e.getAsJsonObject();
			String name = b.get("name").getAsString();
			Bone bone = new Bone(name, b.has("parent") ? b.get("parent").getAsString() : null, b);
			bones.put(name, bone);
			order.add(bone);
		}
		float s = 1f;
		if (extra.has("scale")) {
			s = extra.get("scale").getAsFloat();
		} else {
			for (Bone b : order) {
				if (b.name.equalsIgnoreCase("head") && b.json.has("pivot")) {
					float py = b.json.getAsJsonArray("pivot").get(1).getAsFloat();
					if (py > 1f) {
						s = 24f / py;
					}
				}
			}
		}
		this.scale = s;

		// 뼈별 기본 자세 월드 행렬 (모델 좌표)
		Map<String, Matrix4f> world = new HashMap<>();
		Map<String, Driver> driverOf = new HashMap<>();
		for (Bone b : order) {
			resolve(b, bones, world, driverOf, s);
		}
		for (Driver d : Driver.values()) {
			groups.put(d, new ArrayList<>());
		}
		for (Bone b : order) {
			Driver d = driverOf.get(b.name);
			if (!b.json.has("cubes")) {
				continue;
			}
			boolean boneMirror = b.json.has("mirror") && b.json.get("mirror").getAsBoolean();
			for (JsonElement ce : b.json.getAsJsonArray("cubes")) {
				addCube(ce.getAsJsonObject(), world.get(b.name), s, texW, texH, boneMirror, groups.get(d));
			}
		}
		for (List<Quad> l : groups.values()) {
			quadCount += l.size();
		}
		if (!pivots.containsKey(Driver.HEAD)) {
			pivots.put(Driver.HEAD, new Vector3f());
		}
	}

	private static Vector3f toModel(JsonArray a, float s) {
		return new Vector3f(a.get(0).getAsFloat() * s, 24f - a.get(1).getAsFloat() * s, a.get(2).getAsFloat() * s);
	}

	private static Matrix4f rotAbout(Vector3f p, JsonArray rotDeg) {
		Matrix4f m = new Matrix4f().translate(p);
		if (rotDeg != null) {
			float rx = (float) Math.toRadians(rotDeg.get(0).getAsFloat());
			float ry = (float) Math.toRadians(rotDeg.get(1).getAsFloat());
			float rz = (float) Math.toRadians(rotDeg.get(2).getAsFloat());
			m.rotateZYX(rz, ry, rx);
		}
		return m.translate(-p.x, -p.y, -p.z);
	}

	private Matrix4f resolve(Bone b, Map<String, Bone> bones, Map<String, Matrix4f> world,
			Map<String, Driver> driverOf, float s) {
		Matrix4f done = world.get(b.name);
		if (done != null) {
			return done;
		}
		Matrix4f parentM = new Matrix4f();
		Driver parentD = Driver.ROOT;
		Bone parent = b.parent == null ? null : bones.get(b.parent);
		if (parent != null) {
			parentM = resolve(parent, bones, world, driverOf, s);
			parentD = driverOf.get(parent.name);
		}
		Vector3f pivot = b.json.has("pivot") ? toModel(b.json.getAsJsonArray("pivot"), s) : new Vector3f();
		JsonArray rot = b.json.has("rotation") ? b.json.getAsJsonArray("rotation") : null;
		Matrix4f m = new Matrix4f(parentM).mul(rotAbout(pivot, rot));
		world.put(b.name, m);
		Driver own = NAMES.get(b.name.toLowerCase());
		Driver d = own != null ? own : parentD;
		driverOf.put(b.name, d);
		if (own != null && !pivots.containsKey(own)) {
			// 피벗의 월드 위치 = 부모 행렬로 옮긴 피벗 (자기 회전은 피벗을 안 움직임)
			pivots.put(own, parentM.transformPosition(new Vector3f(pivot)));
		}
		return m;
	}

	private static float f(JsonObject o, String k, float def) {
		return o.has(k) ? o.get(k).getAsFloat() : def;
	}

	private void addCube(JsonObject c, Matrix4f boneWorld, float s, float texW, float texH, boolean boneMirror,
			List<Quad> out) {
		JsonArray o = c.getAsJsonArray("origin");
		JsonArray sz = c.getAsJsonArray("size");
		float ox = o.get(0).getAsFloat(), oy = o.get(1).getAsFloat(), oz = o.get(2).getAsFloat();
		float sx = sz.get(0).getAsFloat(), sy = sz.get(1).getAsFloat(), szz = sz.get(2).getAsFloat();
		float inf = f(c, "inflate", 0f);
		boolean mirror = c.has("mirror") ? c.get("mirror").getAsBoolean() : boneMirror;
		// 모델 좌표 상자 (y 는 위아래가 뒤집힘)
		float x0 = (ox - inf) * s, x1 = (ox + sx + inf) * s;
		float y0 = 24f - (oy + sy + inf) * s, y1 = 24f - (oy - inf) * s;
		float z0 = (oz - inf) * s, z1 = (oz + szz + inf) * s;
		if (mirror) {
			float t = x0;
			x0 = x1;
			x1 = t;
		}
		Matrix4f m = new Matrix4f(boneWorld);
		if (c.has("rotation")) {
			Vector3f cp = c.has("pivot") ? toModel(c.getAsJsonArray("pivot"), s) : new Vector3f();
			m.mul(rotAbout(cp, c.getAsJsonArray("rotation")));
		}
		Vector3f[] v = new Vector3f[9];
		v[1] = new Vector3f(x0, y0, z0);
		v[2] = new Vector3f(x1, y0, z0);
		v[3] = new Vector3f(x1, y1, z0);
		v[4] = new Vector3f(x0, y1, z0);
		v[5] = new Vector3f(x0, y0, z1);
		v[6] = new Vector3f(x1, y0, z1);
		v[7] = new Vector3f(x1, y1, z1);
		v[8] = new Vector3f(x0, y1, z1);
		Vector3f center = new Vector3f((x0 + x1) / 2f, (y0 + y1) / 2f, (z0 + z1) / 2f);
		m.transformPosition(center);
		for (int i = 1; i <= 8; i++) {
			m.transformPosition(v[i]);
		}
		// 면: 0=위(top) 1=아래 2=x−(오른쪽) 3=앞(z−) 4=x+(왼쪽) 5=뒤(z+)   — 바닐라 ModelPart.Cube 순서
		int[][] faces = {{6, 5, 1, 2}, {3, 4, 8, 7}, {1, 5, 8, 4}, {2, 1, 4, 3}, {6, 2, 3, 7}, {5, 6, 7, 8}};
		float[][] uvs = new float[6][];
		JsonElement uvEl = c.get("uv");
		if (uvEl != null && uvEl.isJsonObject()) {
			// 면별 UV (베드락 이름 → 위치)
			String[] names = {"up", "down", "east", "north", "west", "south"};
			JsonObject fu = uvEl.getAsJsonObject();
			for (int i = 0; i < 6; i++) {
				if (!fu.has(names[i])) {
					continue;
				}
				JsonObject face = fu.getAsJsonObject(names[i]);
				JsonArray a = face.getAsJsonArray("uv");
				JsonArray b = face.has("uv_size") ? face.getAsJsonArray("uv_size") : null;
				float u = a.get(0).getAsFloat(), vv = a.get(1).getAsFloat();
				float w = b == null ? 0 : b.get(0).getAsFloat(), h = b == null ? 0 : b.get(1).getAsFloat();
				// 블록벤치는 위·아래 면을 뒤집힌 방향으로 저장함 (박스 UV 와 같은 그림이 되도록 되돌림)
				uvs[i] = i <= 1 ? new float[] {u + w, vv + h, u, vv} : new float[] {u, vv, u + w, vv + h};
			}
		} else {
			float u = 0, vv = 0;
			if (uvEl != null && uvEl.isJsonArray()) {
				u = uvEl.getAsJsonArray().get(0).getAsFloat();
				vv = uvEl.getAsJsonArray().get(1).getAsFloat();
			}
			// 박스 UV: 블록벤치처럼 크기를 내림
			float w = (float) Math.floor(sx + 1e-4), h = (float) Math.floor(sy + 1e-4), d = (float) Math.floor(szz + 1e-4);
			float l = u, mm = u + d, n = u + d + w, oo = u + d + w + w, p = u + d + w + d, q = u + d + w + d + w;
			float r = vv, st = vv + d, t = vv + d + h;
			uvs[0] = new float[] {mm, r, n, st};
			uvs[1] = new float[] {n, st, oo, r};
			uvs[2] = new float[] {l, st, mm, t};
			uvs[3] = new float[] {mm, st, n, t};
			uvs[4] = new float[] {n, st, p, t};
			uvs[5] = new float[] {p, st, q, t};
		}
		for (int i = 0; i < 6; i++) {
			if (uvs[i] == null) {
				continue;
			}
			int[] f = faces[i];
			float[] pos = new float[12];
			for (int k = 0; k < 4; k++) {
				pos[k * 3] = v[f[k]].x;
				pos[k * 3 + 1] = v[f[k]].y;
				pos[k * 3 + 2] = v[f[k]].z;
			}
			float u1 = uvs[i][0] / texW, v1 = uvs[i][1] / texH, u2 = uvs[i][2] / texW, v2 = uvs[i][3] / texH;
			// 바닐라 Polygon 규칙: [0]=(u2,v1) [1]=(u1,v1) [2]=(u1,v2) [3]=(u2,v2)
			float[] uv = {u2, v1, u1, v1, u1, v2, u2, v2};
			Vector3f fc = new Vector3f();
			for (int k = 0; k < 4; k++) {
				fc.add(v[f[k]]);
			}
			fc.div(4f).sub(center);
			if (fc.lengthSquared() < 1e-8f) {
				fc.set(0, -1, 0);
			}
			fc.normalize();
			out.add(new Quad(pos, uv, fc.x, fc.y, fc.z));
		}
	}
}
