package com.jun060379.abilitysurvival.client.appearance;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.accessors.IAvatarAnimationState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * 개선 모델 (애니풍 비율). 바닐라 몸통·팔·다리는 PlayerModelShapeMixin 이 숨기고, 관절 위치도 거기서 옮긴다.
 * 이 레이어는 바닐라 부위(PAL이 움직인 값)를 따라가며 새 몸을 그린다.
 *  - 몸통 9: 가슴(상체 회전 100%) / 허리(비틀기 65%) / 골반(비틀기 30%), S자 자세(골반 앞기울임 + 가슴 젖힘)
 *  - 팔: 어깨 좁게, 위팔 / 팔꿈치 굽힘 / 아래팔 / 손
 *  - 다리 15: 허벅지(통통) / 무릎 굽힘 / 정강이(가늘게) / 발(크게)
 *  - 목, 머리카락(뒷머리·옆머리: 스킨 뒤통수·옆머리 색을 늘려 씀)
 * 좌표 단위는 픽셀(1/16블록), y 아래가 +, z 앞이 -, x 캐릭터 왼쪽이 +.
 */
public class PrettyBodyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public PrettyBodyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	// ── 비율 (믹스인이 관절 위치를 옮길 때도 씀) ──
	/** 몸통 길이 (바닐라 12) */
	public static final float TORSO = 9f;
	/** 다리 길이 (바닐라 12): 몸통이 짧아진 만큼 길게 → 발 위치는 그대로 */
	public static final float LEG = 24f - TORSO;
	/** 팔 중심이 몸 가운데서 떨어진 거리 (바닐라 6) */
	public static final float ARM_CENTER = 3.55f;
	/** 다리 중심 (바닐라 1.9) */
	public static final float LEG_CENTER = 1.35f;
	/** 처진 어깨: 어깨 관절을 내림 */
	public static final float SHOULDER_DROP = 0.4f;
	/** 목 길이: 머리를 올림 */
	public static final float NECK = 1.0f;
	/** S자 자세 기본 각도 (라디안, sway 1 기준) */
	public static final float PELVIS_TILT = 0.17f;
	public static final float CHEST_ARCH = 0.14f;
	/** 가슴 젖힘 회전 중심 (몸통 y) */
	public static final float ARCH_PIVOT = 4.0f;
	/** 골반 기울임 회전 중심 */
	public static final float TILT_PIVOT = 5.6f;

	/** 팔 모양 중심이 관절에서 떨어진 거리 (바닐라와 같게 둬야 손에 든 아이템과 손이 맞음) */
	public static float armOffset(boolean slim) {
		return slim ? 0.5f : 1f;
	}

	/** 스킨 위 상자 하나 (바닐라 큐브 UV 배치). flat=true 면 모든 면이 (u,v,w,h) 한 칸을 씀 */
	record Skin(float u, float v, float w, float h, float d, boolean flat) {
		Skin(float u, float v, float w, float h, float d) {
			this(u, v, w, h, d, false);
		}
	}

	/** 위(y0)·아래(y1) 단면이 다른 상자. c=중심, h=반폭. f0~f1: 스킨 세로 구간 비율 */
	record Seg(float y0, float y1, float cx0, float cz0, float hx0, float hz0, float cx1, float cz1, float hx1,
			float hz1, float f0, float f1) {
		static Seg of(float y0, float y1, float hx0, float hz0, float hx1, float hz1, float f0, float f1) {
			return new Seg(y0, y1, 0, 0, hx0, hz0, 0, 0, hx1, hz1, f0, f1);
		}

		Seg shiftX(float dx) {
			return new Seg(y0, y1, cx0 + dx, cz0, hx0, hz0, cx1 + dx, cz1, hx1, hz1, f0, f1);
		}

		Seg inflate(float g) {
			return new Seg(y0 - g, y1 + g, cx0, cz0, hx0 + g, hz0 + g, cx1, cz1, hx1 + g, hz1 + g, f0, f1);
		}
	}

	record Piece(Seg seg, Skin skin) {
	}

	// 스킨 위치 (64x64)
	private static final Skin HEAD = new Skin(0, 0, 8, 8, 8);
	private static final Skin HAIR_BACK = new Skin(24, 8, 8, 8, 0, true);
	private static final Skin HAIR_BACK_HAT = new Skin(56, 8, 8, 8, 0, true);
	private static final Skin HAIR_RIGHT = new Skin(0, 8, 8, 8, 0, true);
	private static final Skin HAIR_LEFT = new Skin(16, 8, 8, 8, 0, true);
	private static final Skin BODY = new Skin(16, 16, 8, 12, 4);
	private static final Skin JACKET = new Skin(16, 32, 8, 12, 4);
	private static final Skin R_LEG = new Skin(0, 16, 4, 12, 4);
	private static final Skin R_PANTS = new Skin(0, 32, 4, 12, 4);
	private static final Skin L_LEG = new Skin(16, 48, 4, 12, 4);
	private static final Skin L_PANTS = new Skin(0, 48, 4, 12, 4);

	private static Skin rArm(boolean slim) {
		return new Skin(40, 16, slim ? 3 : 4, 12, 4);
	}

	private static Skin rSleeve(boolean slim) {
		return new Skin(40, 32, slim ? 3 : 4, 12, 4);
	}

	private static Skin lArm(boolean slim) {
		return new Skin(32, 48, slim ? 3 : 4, 12, 4);
	}

	private static Skin lSleeve(boolean slim) {
		return new Skin(48, 48, slim ? 3 : 4, 12, 4);
	}

	private static final float OVER = 0.25f;

	public static boolean firstPerson(AvatarRenderState state) {
		return state instanceof IAvatarAnimationState a && a.playerAnimLib$isFirstPersonPass();
	}

	/** PAL 뼈의 굽힘 값 (팔꿈치·무릎). 애니메이션이 없으면 0 */
	private static float bend(AvatarRenderState state, String bone) {
		if (state instanceof IAvatarAnimationState a) {
			var manager = a.playerAnimLib$getAnimManager();
			if (manager != null && manager.isActive()) {
				return manager.get3DTransform(bone).bend;
			}
		}
		return 0f;
	}

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot,
			float xRot) {
		BodyShape shape = BodyShape.get();
		if (!shape.enabled || state.isInvisible || firstPerson(state)) {
			return;
		}
		PlayerModel model = getParentModel();
		RenderType type = RenderTypes.entityTranslucent(state.skin.body().texturePath());
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0f);
		boolean slim = state.skin.model() == PlayerModelType.SLIM;
		Draw draw = new Draw(collector, type, light, overlay);

		float sh = shape.shoulder;
		float wa = shape.waist;
		float hip = shape.hip;
		float c = Math.max(0f, Math.min(1.5f, shape.chest));
		float T = TORSO;
		float tilt = PELVIS_TILT * shape.sway;
		float arch = CHEST_ARCH * shape.sway;

		// ── 가슴 (어깨선은 처지게: 위 단면을 살짝 좁게) ──
		List<Piece> chest = new ArrayList<>();
		chest.add(new Piece(Seg.of(0f, 4.4f, 2.35f * sh, 1.4f, 2.4f * sh, 1.45f, 0f, 4.4f / T), BODY));
		if (c > 0.01f) {
			float top = -1.4f - 0.3f * c;
			float bot = -1.45f - 1.2f * c;
			float back = -0.7f;
			chest.add(new Piece(new Seg(0.9f, 3.7f, 0f, (top + back) / 2f, 2.0f, (back - top) / 2f, 0f,
					(bot + back) / 2f, 2.1f, (back - bot) / 2f, 0.9f / T, 3.7f / T), BODY));
		}
		// 목 (턱 줄 색을 늘려 씀)
		List<Piece> neck = List.of(new Piece(new Seg(-1.4f, 0.6f, 0f, 0.15f, 0.95f, 0.9f, 0f, 0.15f, 1.05f, 1.0f,
				7f / 8f, 1f), HEAD));
		List<Piece> waist = List.of(new Piece(Seg.of(3.9f, 6.0f, 2.05f * wa, 1.25f, 1.9f * wa, 1.2f, 3.9f / T,
				6.0f / T), BODY));
		// 골반: 아래로 넓어지고 엉덩이는 뒤로 둥글게
		List<Piece> pelvis = List.of(new Piece(new Seg(5.6f, T + 0.6f, 0f, 0.05f, 1.95f * wa, 1.3f, 0f, 0.25f,
				2.75f * hip, 1.75f, 5.6f / T, 1f), BODY));

		ps.pushPose();
		model.body.translateAndRotate(ps);
		pivotX(ps, ARCH_PIVOT, -arch);
		draw.pieces(ps, chest, state.showJacket, JACKET);
		draw.pieces(ps, neck, false, null);
		ps.popPose();

		ps.pushPose();
		partial(ps, model.body, 0.65f);
		pivotX(ps, ARCH_PIVOT, -arch * 0.35f);
		draw.pieces(ps, waist, state.showJacket, JACKET);
		ps.popPose();

		ps.pushPose();
		partial(ps, model.body, 0.3f);
		pivotX(ps, TILT_PIVOT, tilt);
		draw.pieces(ps, pelvis, state.showJacket, JACKET);
		ps.popPose();

		// ── 머리카락 ──
		if (shape.hair > 0.01f) {
			hair(ps, draw, model.head, shape.hair);
		}

		// ── 팔·다리 ──
		arm(ps, draw, model.rightArm, bend(state, "right_arm"), true, slim, state.showRightSleeve);
		arm(ps, draw, model.leftArm, bend(state, "left_arm"), false, slim, state.showLeftSleeve);
		leg(ps, draw, model.rightLeg, bend(state, "right_leg"), true, state.showRightPants);
		leg(ps, draw, model.leftLeg, bend(state, "left_leg"), false, state.showLeftPants);
	}

	/** 뒷머리·옆머리. 머리 부위를 따라감. len: 길이 배율 */
	private static void hair(PoseStack ps, Draw draw, ModelPart head, float len) {
		float bottom = 1.0f + 7.0f * len; // 머리 밑(0)에서 아래로 얼마나 내려오나
		List<Piece> back = new ArrayList<>();
		// 뒷머리: 뒤통수에서 등으로, 아래로 갈수록 넓고 뒤로
		back.add(new Piece(new Seg(-7.6f, bottom, 0f, 4.25f, 4.15f, 0.55f, 0f, 4.9f, 4.35f, 0.6f, 0f, 1f), HAIR_BACK));
		// 옆머리: 얼굴 옆을 감싸며 어깨 앞으로
		float side = 0.5f + 2.5f * len;
		back.add(new Piece(new Seg(-6.5f, side, -4.25f, -0.4f, 0.45f, 3.3f, -4.6f, -0.9f, 0.5f, 1.9f, 0.1f, 1f),
				HAIR_RIGHT));
		back.add(new Piece(new Seg(-6.5f, side, 4.25f, -0.4f, 0.45f, 3.3f, 4.6f, -0.9f, 0.5f, 1.9f, 0.1f, 1f),
				HAIR_LEFT));
		List<Piece> hat = List.of(
				new Piece(new Seg(-7.9f, bottom + 0.3f, 0f, 4.55f, 4.45f, 0.55f, 0f, 5.2f, 4.65f, 0.6f, 0f, 1f),
						HAIR_BACK_HAT));
		ps.pushPose();
		head.translateAndRotate(ps);
		draw.pieces(ps, back, false, null);
		draw.pieces(ps, hat, false, null);
		ps.popPose();
	}

	/** 몸통 회전 중 비틀기(Y)만 k배로 줄여 적용 (허리·골반) */
	private static void partial(PoseStack ps, ModelPart part, float k) {
		ps.translate(part.x / 16f, part.y / 16f, part.z / 16f);
		ps.mulPose(new Quaternionf().rotationZYX(part.zRot, part.yRot * k, part.xRot));
		if (part.xScale != 1f || part.yScale != 1f || part.zScale != 1f) {
			ps.scale(part.xScale, part.yScale, part.zScale);
		}
	}

	/** y 위치를 중심으로 X축 회전 (+면 아래쪽이 뒤로) */
	private static void pivotX(PoseStack ps, float y, float angle) {
		if (angle == 0f) {
			return;
		}
		ps.translate(0f, y / 16f, 0f);
		ps.mulPose(Axis.XP.rotation(angle));
		ps.translate(0f, -y / 16f, 0f);
	}

	private static void arm(PoseStack ps, Draw draw, ModelPart part, float bend, boolean right, boolean slim,
			boolean sleeve) {
		float side = right ? -1f : 1f;
		float cx = side * armOffset(slim);
		Skin skin = right ? rArm(slim) : lArm(slim);
		Skin over = right ? rSleeve(slim) : lSleeve(slim);
		List<Piece> upper = List.of(
				new Piece(Seg.of(-1.8f, 4.6f, 1.15f, 1.15f, 0.98f, 1.0f, 0f, 6.6f / 12f).shiftX(cx), skin));
		List<Piece> lower = List.of(
				new Piece(Seg.of(3.5f, 8.8f, 0.98f, 1.0f, 0.78f, 0.82f, 5.5f / 12f, 10.8f / 12f).shiftX(cx), skin),
				new Piece(Seg.of(8.6f, 10.1f, 0.85f, 0.9f, 0.82f, 0.85f, 10.6f / 12f, 1f).shiftX(cx), skin));
		ps.pushPose();
		part.translateAndRotate(ps);
		draw.pieces(ps, upper, sleeve, over);
		pivotX(ps, 4f, bend);
		draw.pieces(ps, lower, sleeve, over);
		ps.popPose();
	}

	private static void leg(PoseStack ps, Draw draw, ModelPart part, float bend, boolean right, boolean pants) {
		Skin skin = right ? R_LEG : L_LEG;
		Skin over = right ? R_PANTS : L_PANTS;
		float L = LEG;
		float knee = L / 2f;
		float out = right ? -0.15f : 0.15f; // 허벅지 바깥쪽을 살짝 볼록하게
		List<Piece> thigh = List.of(new Piece(new Seg(-1.0f, knee + 0.6f, out, 0.1f, 1.55f, 1.6f, 0f, 0f, 1.12f, 1.15f,
				0f, (knee + 0.6f) / L), skin));
		List<Piece> shin = List.of(
				// 정강이: 종아리가 살짝 뒤로, 발목으로 가늘게
				new Piece(new Seg(knee - 0.5f, L - 1.6f, 0f, 0.15f, 1.12f, 1.2f, 0f, 0f, 0.8f, 0.85f,
						(knee - 0.5f) / L, (L - 1.6f) / L), skin),
				// 발(신발): 크게, 발끝 앞으로
				new Piece(new Seg(L - 1.9f, L, 0f, -0.45f, 1.05f, 1.45f, 0f, -0.6f, 1.15f, 1.75f, (L - 1.9f) / L, 1f),
						skin));
		ps.pushPose();
		part.translateAndRotate(ps);
		draw.pieces(ps, thigh, pants, over);
		pivotX(ps, knee, bend); // Bendable Cuboids 와 같은 규칙: 아래 조각이 bend 만큼 회전
		draw.pieces(ps, shin, pants, over);
		ps.popPose();
	}

	private record Draw(SubmitNodeCollector collector, RenderType type, int light, int overlay) {
		void pieces(PoseStack ps, List<Piece> pieces, boolean withOverlay, Skin overSkin) {
			List<Piece> all = new ArrayList<>(pieces);
			if (withOverlay && overSkin != null) {
				for (Piece p : pieces) {
					all.add(new Piece(p.seg().inflate(OVER), overSkin));
				}
			}
			collector.submitCustomGeometry(ps, type, (pose, vc) -> {
				for (Piece p : all) {
					emit(pose, vc, p.seg(), p.skin(), light, overlay);
				}
			});
		}
	}

	/** 바닐라 ModelPart.Cube 와 같은 정점 순서·UV 규칙으로 단면이 다른 상자를 그린다 */
	private static void emit(PoseStack.Pose pose, VertexConsumer vc, Seg s, Skin k, int light, int overlay) {
		float[] v1 = {s.cx0() - s.hx0(), s.y0(), s.cz0() - s.hz0()};
		float[] v2 = {s.cx0() + s.hx0(), s.y0(), s.cz0() - s.hz0()};
		float[] v3 = {s.cx1() + s.hx1(), s.y1(), s.cz1() - s.hz1()};
		float[] v4 = {s.cx1() - s.hx1(), s.y1(), s.cz1() - s.hz1()};
		float[] v5 = {s.cx0() - s.hx0(), s.y0(), s.cz0() + s.hz0()};
		float[] v6 = {s.cx0() + s.hx0(), s.y0(), s.cz0() + s.hz0()};
		float[] v7 = {s.cx1() + s.hx1(), s.y1(), s.cz1() + s.hz1()};
		float[] v8 = {s.cx1() - s.hx1(), s.y1(), s.cz1() + s.hz1()};
		if (k.flat()) {
			// 머리카락: 모든 면이 같은 한 칸 (세로 구간만 나눔)
			float u0 = k.u(), u1 = k.u() + k.w();
			float a = k.v() + k.h() * s.f0(), b = k.v() + k.h() * s.f1();
			quad(pose, vc, v6, v5, v1, v2, u0, k.v(), u1, k.v() + 0.5f, 0, -1, 0, light, overlay);
			quad(pose, vc, v3, v4, v8, v7, u0, b - 0.5f, u1, b, 0, 1, 0, light, overlay);
			quad(pose, vc, v1, v5, v8, v4, u0, a, u0 + 1f, b, -1, 0, 0, light, overlay);
			quad(pose, vc, v2, v1, v4, v3, u0, a, u1, b, 0, 0, -1, light, overlay);
			quad(pose, vc, v6, v2, v3, v7, u1 - 1f, a, u1, b, 1, 0, 0, light, overlay);
			quad(pose, vc, v5, v6, v7, v8, u0, a, u1, b, 0, 0, 1, light, overlay);
			return;
		}
		float u = k.u(), v = k.v(), w = k.w(), h = k.h(), d = k.d();
		float l = u, m = u + d, n = u + d + w, o = u + d + w + w, p = u + d + w + d, q = u + d + w + d + w;
		float r = v, sTop = v + d;
		float sv0 = sTop + h * s.f0(), sv1 = sTop + h * s.f1();
		if (s.f0() <= 0.001f) {
			quad(pose, vc, v6, v5, v1, v2, m, r, n, sTop, 0, -1, 0, light, overlay);
		}
		if (s.f1() >= 0.999f) {
			quad(pose, vc, v3, v4, v8, v7, n, sTop, o, r, 0, 1, 0, light, overlay);
		}
		quad(pose, vc, v1, v5, v8, v4, l, sv0, m, sv1, -1, 0, 0, light, overlay);
		quad(pose, vc, v2, v1, v4, v3, m, sv0, n, sv1, 0, 0, -1, light, overlay);
		quad(pose, vc, v6, v2, v3, v7, n, sv0, p, sv1, 1, 0, 0, light, overlay);
		quad(pose, vc, v5, v6, v7, v8, p, sv0, q, sv1, 0, 0, 1, light, overlay);
	}

	/** 바닐라 Polygon 규칙: [0]=(u2,v1) [1]=(u1,v1) [2]=(u1,v2) [3]=(u2,v2) */
	private static void quad(PoseStack.Pose pose, VertexConsumer vc, float[] a, float[] b, float[] c, float[] d,
			float u1, float v1, float u2, float v2, float nx, float ny, float nz, int light, int overlay) {
		vert(pose, vc, a, u2, v1, nx, ny, nz, light, overlay);
		vert(pose, vc, b, u1, v1, nx, ny, nz, light, overlay);
		vert(pose, vc, c, u1, v2, nx, ny, nz, light, overlay);
		vert(pose, vc, d, u2, v2, nx, ny, nz, light, overlay);
	}

	private static void vert(PoseStack.Pose pose, VertexConsumer vc, float[] p, float u, float v, float nx, float ny,
			float nz, int light, int overlay) {
		vc.addVertex(pose, p[0] / 16f, p[1] / 16f, p[2] / 16f).setColor(-1).setUv(u / 64f, v / 64f)
				.setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
	}
}
