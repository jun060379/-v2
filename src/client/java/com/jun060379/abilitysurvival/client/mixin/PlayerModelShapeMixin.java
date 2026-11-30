package com.jun060379.abilitysurvival.client.mixin;

import com.jun060379.abilitysurvival.client.appearance.BodyShape;
import com.jun060379.abilitysurvival.client.appearance.PrettyBodyLayer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 개선 모델: PAL 이 뼈를 다 놓은 뒤(우선순위 3000 > PAL 2001) 바닐라 몸통·팔·다리를 숨기고,
 * 머리를 줄여 목 높이만큼 올린다. 실제 몸은 PrettyBodyLayer 가 그린다.
 * 부위 위치·회전은 그대로 두므로 손에 든 아이템·검집 등은 원래 자리 그대로.
 */
@Mixin(value = PlayerModel.class, priority = 3000)
public abstract class PlayerModelShapeMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
	private void abilitysurvival$applyShape(AvatarRenderState state, CallbackInfo ci) {
		BodyShape shape = BodyShape.get();
		if (!shape.enabled || PrettyBodyLayer.firstPerson(state)) {
			return;
		}
		PlayerModel self = (PlayerModel) (Object) this;
		self.body.visible = false;
		self.rightArm.visible = false;
		self.leftArm.visible = false;
		self.rightLeg.visible = false;
		self.leftLeg.visible = false;
		self.head.y -= 1.0f;
		self.head.xScale *= shape.head;
		self.head.yScale *= shape.head;
		self.head.zScale *= shape.head;
	}
}
