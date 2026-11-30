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
 * 개선 모델: 바닐라 몸통·팔·다리를 숨기고(PlayerModelShapeMixin) 대신 이걸 그린다.
 * 뼈는 바닐라 부위(PAL이 움직인 값)를 그대로 따라가고, 사이 관절은 여기서 나눠 계산한다.
 *  - 몸통: 가슴(상체 회전 100%) / 허리(비틀기 65%) / 골반(비틀기 30%)
 *  - 팔: 어깨·위팔 / 팔꿈치 굽힘 / 아래팔 / 손 (아래로 갈수록 가늘게)
 *  - 다리: 허벅지 / 무릎 굽힘 / 정강이 / 발 (발끝이 앞으로)
 *  - 목: 머리를 1픽셀 올리고 그 틈을 채운다
 * 스킨은 바닐라 큐브와 같은 UV 규칙으로 부위별 세로 구간을 잘라 붙인다.
 * 좌표 단위는 픽셀(1/16블록), y 아래가 +, z 앞이 -, x 캐릭터 왼쪽이 +.
 */
public class PrettyBodyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public PrettyBodyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	/** 스킨 위 상자 하나 (바닐라 큐브 UV 배치). u,v 원점, 가로 w, 세로 h, 깊이 d */
	record Skin(float u, float v, float w, float h, float d) {
	}

	/**
	 * 위(y0)·아래(y1) 단면이 다른 상자. c=중심, h=반폭. f0~f1: 스킨 세로 구간 비율.
	 */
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

		// ── 몸통 ─────────────────────────────
		float sh = shape.shoulder;
		float wa = shape.waist;
		float hip = shape.hip;
		float c = Math.max(0f, Math.min(1.5f, shape.chest));
		List<Piece> chest = new ArrayList<>();
		chest.add(new Piece(Seg.of(0f, 5.6f, 4.0f * sh, 2.0f, 3.55f, 1.95f, 0f, 5.6f / 12f), BODY));
		if (c > 0.01f) {
			// 가슴: 위는 살짝, 아래로 갈수록 앞으로 나옴
			float top = -2.0f - 0.45f * c;
			float bot = -2.0f - 1.5f * c;
			float back = -1.0f;
			chest.add(new Piece(new Seg(1.3f, 4.7f, 0f, (top + back) / 2f, 3.05f, (back - top) / 2f, 0f,
					(bot + back) / 2f, 3.15f, (back - bot) / 2f, 1.3f / 12f, 4.7f / 12f), BODY));
		}
		// 목 (머리 아래 턱 줄 색을 늘려 씀)
		List<Piece> neck = List.of(new Piece(new Seg(-1.4f, 0.6f, 0f, 0.2f, 1.25f, 1.2f, 0f, 0.2f, 1.35f, 1.3f,
				7f / 8f, 1f), HEAD));
		List<Piece> waist = List.of(new Piece(Seg.of(5.3f, 8.4f, 3.3f * wa, 1.75f, 3.15f * wa, 1.7f, 5.3f / 12f,
				8.4f / 12f), BODY));
		List<Piece> pelvis = List.of(new Piece(Seg.of(8.0f, 12.2f, 3.3f * wa, 1.8f, 3.95f * hip, 2.05f, 8.0f / 12f,
				1f), BODY));

		ps.pushPose();
		model.body.translateAndRotate(ps);
		draw.pieces(ps, chest, state.showJacket, JACKET);
		draw.pieces(ps, neck, false, null);
		ps.popPose();

		ps.pushPose();
		partial(ps, model.body, 0.65f);
		draw.pieces(ps, waist, state.showJacket, JACKET);
		ps.popPose();

		ps.pushPose();
		partial(ps, model.body, 0.3f);
		draw.pieces(ps, pelvis, state.showJacket, JACKET);
		ps.popPose();

		// ── 팔 ──────────────────────────────
		arm(ps, draw, model.rightArm, bend(state, "right_arm"), true, slim, sh, state.showRightSleeve);
		arm(ps, draw, model.leftArm, bend(state, "left_arm"), false, slim, sh, state.showLeftSleeve);

		// ── 다리 ─────────────────────────────
		leg(ps, draw, model.rightLeg, bend(state, "right_leg"), true, hip, state.showRightPants);
		leg(ps, draw, model.leftLeg, bend(state, "left_leg"), false, hip, state.showLeftPants);
	}

	/** 몸통 회전 중 비틀기(Y)만 k배로 줄여 적용 (허리·골반) */
	private static void partial(PoseStack ps, ModelPart part, float k) {
		ps.translate(part.x / 16f, part.y / 16f, part.z / 16f);
		ps.mulPose(new Quaternionf().rotationZYX(part.zRot, part.yRot * k, part.xRot));
		if (part.xScale != 1f || part.yScale != 1f || part.zScale != 1f) {
			ps.scale(part.xScale, part.yScale, part.zScale);
		}
	}

	private static void arm(PoseStack ps, Draw draw, ModelPart part, float bend, boolean right, boolean slim,
			float shoulder, boolean sleeve) {
		float side = right ? -1f : 1f;
		float cx = side * (slim ? 0.5f : 1f) + side * (shoulder - 1f) * 1.5f;
		float t = slim ? 0.85f : 1f; // 얇은 팔
		Skin skin = right ? rArm(slim) : lArm(slim);
		Skin over = right ? rSleeve(slim) : lSleeve(slim);
		List<Piece> upper = List.of(
				// 어깨(삼각근)~위팔: 위가 둥글고 넓게
				new Piece(Seg.of(-2.0f, 4.6f, 1.85f * t, 1.8f, 1.42f * t, 1.45f, 0f, 6.6f / 12f).shiftX(cx), skin));
		List<Piece> lower = List.of(
				new Piece(Seg.of(3.4f, 8.7f, 1.42f * t, 1.45f, 1.12f * t, 1.18f, 5.4f / 12f, 10.7f / 12f).shiftX(cx),
						skin),
				// 손
				new Piece(Seg.of(8.5f, 10.1f, 1.2f * t, 1.3f, 1.15f * t, 1.22f, 10.5f / 12f, 1f).shiftX(cx), skin));
		ps.pushPose();
		part.translateAndRotate(ps);
		draw.pieces(ps, upper, sleeve, over);
		bendAt(ps, 4f, bend);
		draw.pieces(ps, lower, sleeve, over);
		ps.popPose();
	}

	private static void leg(PoseStack ps, Draw draw, ModelPart part, float bend, boolean right, float hip,
			boolean pants) {
		float side = right ? -1f : 1f;
		float dx = side * (hip - 1f) * 1.2f;
		Skin skin = right ? R_LEG : L_LEG;
		Skin over = right ? R_PANTS : L_PANTS;
		List<Piece> thigh = List.of(new Piece(Seg.of(-0.8f, 6.6f, 2.1f, 2.05f, 1.6f, 1.6f, 0f, 6.6f / 12f).shiftX(dx),
				skin));
		List<Piece> shin = List.of(
				// 정강이: 종아리가 살짝 뒤로
				new Piece(new Seg(5.5f, 10.9f, dx, 0.15f, 1.6f, 1.65f, dx, 0f, 1.2f, 1.22f, 5.5f / 12f, 10.9f / 12f),
						skin),
				// 발: 발끝이 앞으로 나옴
				new Piece(new Seg(10.7f, 12f, dx, -0.5f, 1.3f, 1.8f, dx, -0.5f, 1.35f, 1.85f, 10.7f / 12f, 1f), skin));
		ps.pushPose();
		part.translateAndRotate(ps);
		draw.pieces(ps, thigh, pants, over);
		bendAt(ps, 6f, bend);
		draw.pieces(ps, shin, pants, over);
		ps.popPose();
	}

	/** y 위치에서 아래쪽을 X축으로 굽힘 (Bendable Cuboids 와 같은 규칙: 아래 조각이 bend 만큼 회전) */
	private static void bendAt(PoseStack ps, float y, float bend) {
		if (bend == 0f) {
			return;
		}
		ps.translate(0f, y / 16f, 0f);
		ps.mulPose(Axis.XP.rotation(bend));
		ps.translate(0f, -y / 16f, 0f);
	}

	private record Draw(SubmitNodeCollector collector, RenderType type, int light, int overlay) {
		void pieces(PoseStack ps, List<Piece> pieces, boolean withOverlay, Skin overSkin) {
			List<Piece> all = new ArrayList<>(pieces);
			if (withOverlay && overSkin != null) {
				for (Piece p : pieces) {
					if (p.skin() != HEAD) {
						all.add(new Piece(p.seg().inflate(OVER), overSkin));
					}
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
		// 위(y0) 네 점, 아래(y1) 네 점
		float[] v1 = {s.cx0() - s.hx0(), s.y0(), s.cz0() - s.hz0()};
		float[] v2 = {s.cx0() + s.hx0(), s.y0(), s.cz0() - s.hz0()};
		float[] v3 = {s.cx1() + s.hx1(), s.y1(), s.cz1() - s.hz1()};
		float[] v4 = {s.cx1() - s.hx1(), s.y1(), s.cz1() - s.hz1()};
		float[] v5 = {s.cx0() - s.hx0(), s.y0(), s.cz0() + s.hz0()};
		float[] v6 = {s.cx0() + s.hx0(), s.y0(), s.cz0() + s.hz0()};
		float[] v7 = {s.cx1() + s.hx1(), s.y1(), s.cz1() + s.hz1()};
		float[] v8 = {s.cx1() - s.hx1(), s.y1(), s.cz1() + s.hz1()};
		float u = k.u(), v = k.v(), w = k.w(), h = k.h(), d = k.d();
		float l = u, m = u + d, n = u + d + w, o = u + d + w + w, p = u + d + w + d, q = u + d + w + d + w;
		float r = v, sTop = v + d;
		float sv0 = sTop + h * s.f0(), sv1 = sTop + h * s.f1();
		boolean topCap = s.f0() <= 0.001f;
		boolean bottomCap = s.f1() >= 0.999f;
		if (topCap) {
			quad(pose, vc, v6, v5, v1, v2, m, r, n, sTop, 0, -1, 0, light, overlay);
		}
		if (bottomCap) {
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
