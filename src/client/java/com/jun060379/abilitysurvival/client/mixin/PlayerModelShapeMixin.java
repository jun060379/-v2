package com.jun060379.abilitysurvival.client.mixin;

import com.jun060379.abilitysurvival.client.appearance.BodyShape;
import com.jun060379.abilitysurvival.client.appearance.PrettyBodyLayer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.PlayerModelType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 개선 모델: PAL 이 뼈를 다 놓은 뒤(우선순위 3000 > PAL 2001) 바닐라 몸통·팔·다리를 숨기고,
 * 관절 위치를 새 비율로 옮긴다 (어깨 좁게·처지게, 엉덩이 관절 위로 = 다리 길게, 목만큼 머리 올림).
 * 관절 자체를 옮기므로 손에 든 아이템도 새 손 위치를 따라간다. 실제 몸은 PrettyBodyLayer 가 그린다.
 */
@Mixin(value = PlayerModel.class, priority = 3000)
public abstract class PlayerModelShapeMixin {
	/** 부위의 기본 위치를 p 로 옮김 (PAL 이 준 움직임 차이는 유지) */
	private static void abilitysurvival$moveTo(net.minecraft.client.model.geom.ModelPart part, org.joml.Vector3f p) {
		if (p == null) {
			return;
		}
		var init = part.getInitialPose();
		part.x += p.x - init.x();
		part.y += p.y - init.y();
		part.z += p.z - init.z();
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
	private void abilitysurvival$applyShape(AvatarRenderState state, CallbackInfo ci) {
		if (PrettyBodyLayer.firstPerson(state)) {
			return;
		}
		PlayerModel self = (PlayerModel) (Object) this;
		var avatar = com.jun060379.abilitysurvival.client.avatar.AvatarRegistry.active();
		if (avatar != null) {
			// 아바타: 바닐라 몸 전부 숨기고, 머리·팔·다리 관절을 모델 피벗으로 (손에 든 아이템도 따라감)
			self.head.visible = false;
			self.body.visible = false;
			self.rightArm.visible = false;
			self.leftArm.visible = false;
			self.rightLeg.visible = false;
			self.leftLeg.visible = false;
			abilitysurvival$moveTo(self.head, avatar.pivots.get(com.jun060379.abilitysurvival.client.avatar.AvatarModel.Driver.HEAD));
			abilitysurvival$moveTo(self.rightArm, avatar.pivots.get(com.jun060379.abilitysurvival.client.avatar.AvatarModel.Driver.R_ARM));
			abilitysurvival$moveTo(self.leftArm, avatar.pivots.get(com.jun060379.abilitysurvival.client.avatar.AvatarModel.Driver.L_ARM));
			abilitysurvival$moveTo(self.rightLeg, avatar.pivots.get(com.jun060379.abilitysurvival.client.avatar.AvatarModel.Driver.R_LEG));
			abilitysurvival$moveTo(self.leftLeg, avatar.pivots.get(com.jun060379.abilitysurvival.client.avatar.AvatarModel.Driver.L_LEG));
			return;
		}
		BodyShape shape = BodyShape.get();
		if (!shape.enabled) {
			return;
		}
		self.body.visible = false;
		self.rightArm.visible = false;
		self.leftArm.visible = false;
		self.rightLeg.visible = false;
		self.leftLeg.visible = false;

		boolean slim = state.skin != null && state.skin.model() == PlayerModelType.SLIM;
		float off = PrettyBodyLayer.armOffset(slim);
		// 바닐라 팔 중심 = 5 + off → ARM_CENTER 로 (안쪽으로)
		float armIn = (5f + off) - PrettyBodyLayer.ARM_CENTER * BodyShape.get().shoulder;
		// S자 자세: 가슴이 뒤로 젖혀진 만큼 어깨·머리도 뒤로
		float arch = (float) Math.sin(PrettyBodyLayer.CHEST_ARCH * shape.sway);
		float archHead = PrettyBodyLayer.ARCH_PIVOT * arch;
		float archArm = (PrettyBodyLayer.ARCH_PIVOT - 2f) * arch;
		self.rightArm.x += armIn;
		self.leftArm.x -= armIn;
		self.rightArm.y += PrettyBodyLayer.SHOULDER_DROP;
		self.leftArm.y += PrettyBodyLayer.SHOULDER_DROP;
		self.rightArm.z += archArm;
		self.leftArm.z += archArm;

		float legIn = 1.9f - PrettyBodyLayer.LEG_CENTER;
		float legUp = 12f - PrettyBodyLayer.TORSO;
		self.rightLeg.x += legIn;
		self.leftLeg.x -= legIn;
		self.rightLeg.y -= legUp;
		self.leftLeg.y -= legUp;

		self.head.y -= PrettyBodyLayer.NECK;
		self.head.z += archHead;
		self.head.xScale *= shape.head;
		self.head.yScale *= shape.head;
		self.head.zScale *= shape.head;
	}
}
