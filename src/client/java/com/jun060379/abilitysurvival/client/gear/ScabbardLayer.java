package com.jun060379.abilitysurvival.client.gear;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/**
 * 왼쪽 허리에 찬 검집. 몸통(body)을 따라 움직인다. 검이 꽂혀 있으면 손잡이·술도 보인다.
 * 좌표: 몸통 기준 픽셀, 몸통 상자는 x -4~4(+x가 캐릭터 왼쪽), y 0~12(아래로 +), z -2~2(+z가 등쪽).
 */
public class ScabbardLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Identifier TEXTURE = AbilitySurvival.id("textures/entity/gear/jian_scabbard.png");

	private static final class GearModel extends Model<AvatarRenderState> {
		GearModel(ModelPart root) {
			super(root, RenderTypes::entityCutout);
		}
	}

	private final GearModel scabbard;
	private final GearModel hilt;

	public ScabbardLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
		this.scabbard = new GearModel(createScabbard().bakeRoot());
		this.hilt = new GearModel(createHilt().bakeRoot());
	}

	/** 허리에 거는 기준: 왼쪽 엉덩이 앞쪽, 검집은 뒤로 비스듬히 내려감 */
	private static PartPose hang() {
		// 개선 모델이면 골반이 좁고 높음 (PrettyBodyLayer: 몸통 9, 골반 반폭 2.75)
		if (com.jun060379.abilitysurvival.client.avatar.AvatarRegistry.active() != null
				|| !com.jun060379.abilitysurvival.client.appearance.BodyShape.get().avatar.isEmpty()) {
			// 아바타(소체 기준): 골반 반폭 2.8, 높이 8.5~9.8
			return PartPose.offsetAndRotation(3.1f, 8.9f, -0.9f, 1.05f, 0f, -0.12f);
		}
		if (com.jun060379.abilitysurvival.client.appearance.BodyShape.get().enabled) {
			return PartPose.offsetAndRotation(3.4f, 8.2f, -0.9f, 1.05f, 0f, -0.12f);
		}
		return PartPose.offsetAndRotation(4.7f, 10.0f, -1.2f, 1.05f, 0f, -0.12f);
	}

	private static LayerDefinition createScabbard() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot().addOrReplaceChild("hang", CubeListBuilder.create(), hang());
		// 검집 몸통 (검은 옻칠) — 위쪽(입구)이 y 0, 아래로 15
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-0.8f, 0f, -0.55f, 1.6f, 15f, 1.1f),
				PartPose.ZERO);
		// 청동 장식: 입구, 가운데 고리, 끝
		root.addOrReplaceChild("mouth", CubeListBuilder.create().texOffs(32, 0).addBox(-1.0f, -0.2f, -0.7f, 2.0f, 1.4f, 1.4f),
				PartPose.ZERO);
		root.addOrReplaceChild("ring", CubeListBuilder.create().texOffs(32, 0).addBox(-0.95f, 5f, -0.65f, 1.9f, 0.8f, 1.3f),
				PartPose.ZERO);
		root.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(32, 0).addBox(-0.95f, 14.2f, -0.65f, 1.9f, 1.4f, 1.3f),
				PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static LayerDefinition createHilt() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot().addOrReplaceChild("hang", CubeListBuilder.create(), hang());
		// 검집 입구 위로 튀어나온 손잡이 (y 음수 방향 = 검집 반대쪽 = 앞쪽 위)
		root.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(32, 0).addBox(-2.2f, -1.2f, -0.7f, 4.4f, 1.0f, 1.4f),
				PartPose.ZERO);
		root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(32, 16).addBox(-0.6f, -5.4f, -0.6f, 1.2f, 4.2f, 1.2f),
				PartPose.ZERO);
		PartDefinition pommel = root.addOrReplaceChild("pommel",
				CubeListBuilder.create().texOffs(32, 0).addBox(-0.85f, -6.5f, -0.85f, 1.7f, 1.1f, 1.7f), PartPose.ZERO);
		// 술: 손잡이 끝에서 아래로 늘어짐 (검집 기울기를 되돌려 거의 수직으로)
		pommel.addOrReplaceChild("tassel", CubeListBuilder.create().texOffs(0, 20).addBox(-0.4f, 0f, -0.4f, 0.8f, 4.5f, 0.8f),
				PartPose.offsetAndRotation(0f, -6.5f, 0f, -1.9f, 0f, 0f));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
			float yRot, float xRot) {
		if (state.isInvisible) {
			return;
		}
		var level = Minecraft.getInstance().level;
		if (level == null || !(level.getEntity(state.id) instanceof Player p) || !SwordState.holdsSword(p)) {
			return;
		}
		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0f);
		collector.submitModel(scabbard, state, poseStack, RenderTypes.entityCutout(TEXTURE), light, overlay,
				state.outlineColor, null);
		if (SwordState.inScabbard(p)) {
			collector.submitModel(hilt, state, poseStack, RenderTypes.entityCutout(TEXTURE), light, overlay,
					state.outlineColor, null);
		}
		poseStack.popPose();
	}
}
