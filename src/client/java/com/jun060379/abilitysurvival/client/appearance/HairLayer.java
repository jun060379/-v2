package com.jun060379.abilitysurvival.client.appearance;

import com.jun060379.abilitysurvival.AbilitySurvival;
import com.mojang.blaze3d.vertex.PoseStack;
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

/**
 * 외형 파츠 테스트: 머리에 포니테일을 붙인다.
 * 머리(head) 위치·회전을 그대로 따라가므로 모션이 재생되면 같이 움직인다.
 */
public class HairLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Identifier TEXTURE = AbilitySurvival.id("textures/entity/appearance/hair_test.png");

	private static final class HairModel extends Model<AvatarRenderState> {
		HairModel(ModelPart root) {
			super(root, RenderTypes::entityCutout);
		}
	}

	private final HairModel model;

	public HairLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
		this.model = new HairModel(createLayer().bakeRoot());
	}

	/** 좌표 단위는 픽셀(1/16블록). 머리 상자는 x -4~4, y -8~0, z -4~4 (z+가 뒤통수). */
	private static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// 머리끈 (뒤통수 위쪽)
		PartDefinition tie = root.addOrReplaceChild("tie",
				CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -1.5f, 0f, 3, 3, 2),
				PartPose.offset(0f, -6.5f, 4f));
		// 늘어진 꼬리: 끈에서 아래 뒤로
		tie.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 8).addBox(-1.5f, 0f, -1f, 3, 9, 2),
				PartPose.offsetAndRotation(0f, 0.5f, 1.5f, 0.35f, 0f, 0f));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
			float yRot, float xRot) {
		if (state.isInvisible) {
			return;
		}
		poseStack.pushPose();
		getParentModel().head.translateAndRotate(poseStack);
		collector.submitModel(model, state, poseStack, RenderTypes.entityCutout(TEXTURE), light,
				LivingEntityRenderer.getOverlayCoords(state, 0f), state.outlineColor, null);
		poseStack.popPose();
	}
}
