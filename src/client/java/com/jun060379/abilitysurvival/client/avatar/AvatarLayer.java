package com.jun060379.abilitysurvival.client.avatar;

import com.jun060379.abilitysurvival.client.appearance.PrettyBodyLayer;
import com.jun060379.abilitysurvival.client.avatar.AvatarModel.Driver;
import com.jun060379.abilitysurvival.client.avatar.AvatarModel.Quad;
import com.mojang.blaze3d.vertex.PoseStack;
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
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.List;

/**
 * 아바타 모델을 그린다. 바닐라 부위는 PlayerModelShapeMixin 이 숨기고, 관절 위치를 모델 피벗으로 옮겨 둔다.
 * 각 표준 뼈는 바닐라 부위(PAL 이 움직인 값)의 위치·회전을 그대로 따라간다:
 *   머리·팔·다리: T(부위 위치) · R(부위 회전) · T(−기본 피벗)
 *   가슴/허리/골반: 바닐라 몸통처럼 목 지점 기준, 비틀기(Y)만 100% / 65% / 30%
 *   아래팔·정강이: 위 뼈 행렬 · 기본 피벗 기준 X 굽힘 (PAL bend)
 */
public class AvatarLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public AvatarLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	private static float bend(AvatarRenderState state, String bone) {
		if (state instanceof IAvatarAnimationState a) {
			var manager = a.playerAnimLib$getAnimManager();
			if (manager != null && manager.isActive()) {
				return manager.get3DTransform(bone).bend;
			}
		}
		return 0f;
	}

	private static Matrix4f part(ModelPart p, Vector3f restPivot) {
		return new Matrix4f().translate(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot, p.xRot)
				.scale(p.xScale, p.yScale, p.zScale).translate(-restPivot.x, -restPivot.y, -restPivot.z);
	}

	private static Matrix4f body(ModelPart p, float yaw) {
		return new Matrix4f().translate(p.x, p.y, p.z).rotateZYX(p.zRot, p.yRot * yaw, p.xRot);
	}

	private static Matrix4f bendAt(Matrix4f parent, Vector3f pivot, float bend) {
		Matrix4f m = new Matrix4f(parent);
		if (pivot != null && bend != 0f) {
			m.translate(pivot).rotateX(bend).translate(-pivot.x, -pivot.y, -pivot.z);
		}
		return m;
	}

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot,
			float xRot) {
		AvatarModel av = AvatarRegistry.active();
		if (av == null || state.isInvisible || PrettyBodyLayer.firstPerson(state)) {
			return;
		}
		PlayerModel model = getParentModel();
		EnumMap<Driver, Vector3f> pv = av.pivots;
		Vector3f zero = new Vector3f();
		EnumMap<Driver, Matrix4f> mats = new EnumMap<>(Driver.class);
		mats.put(Driver.ROOT, new Matrix4f());
		mats.put(Driver.HEAD, part(model.head, pv.getOrDefault(Driver.HEAD, zero)));
		mats.put(Driver.CHEST, body(model.body, 1f));
		mats.put(Driver.WAIST, body(model.body, 0.65f));
		mats.put(Driver.PELVIS, body(model.body, 0.3f));
		Matrix4f ra = part(model.rightArm, pv.getOrDefault(Driver.R_ARM, zero));
		Matrix4f la = part(model.leftArm, pv.getOrDefault(Driver.L_ARM, zero));
		Matrix4f rl = part(model.rightLeg, pv.getOrDefault(Driver.R_LEG, zero));
		Matrix4f ll = part(model.leftLeg, pv.getOrDefault(Driver.L_LEG, zero));
		mats.put(Driver.R_ARM, ra);
		mats.put(Driver.L_ARM, la);
		mats.put(Driver.R_LEG, rl);
		mats.put(Driver.L_LEG, ll);
		mats.put(Driver.R_FORE, bendAt(ra, pv.get(Driver.R_FORE), bend(state, "right_arm")));
		mats.put(Driver.L_FORE, bendAt(la, pv.get(Driver.L_FORE), bend(state, "left_arm")));
		mats.put(Driver.R_LOWER, bendAt(rl, pv.get(Driver.R_LOWER), bend(state, "right_leg")));
		mats.put(Driver.L_LOWER, bendAt(ll, pv.get(Driver.L_LOWER), bend(state, "left_leg")));

		RenderType type = RenderTypes.entityCutout(av.useSkin ? state.skin.body().texturePath() : av.texture);
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0f);
		for (Driver d : Driver.values()) {
			List<Quad> quads = av.groups.get(d);
			if (quads == null || quads.isEmpty()) {
				continue;
			}
			Matrix4f a = mats.get(d);
			ps.pushPose();
			ps.scale(1f / 16f, 1f / 16f, 1f / 16f);
			ps.last().pose().mul(a);
			ps.last().normal().mul(new Matrix3f(a).normal());
			collector.submitCustomGeometry(ps, type, (pose, vc) -> {
				for (Quad q : quads) {
					float[] p = q.pos();
					float[] uv = q.uv();
					for (int k = 0; k < 4; k++) {
						vc.addVertex(pose, p[k * 3], p[k * 3 + 1], p[k * 3 + 2]).setColor(-1).setUv(uv[k * 2], uv[k * 2 + 1])
								.setOverlay(overlay).setLight(light).setNormal(pose, q.nx(), q.ny(), q.nz());
					}
				}
			});
			ps.popPose();
		}
	}
}
