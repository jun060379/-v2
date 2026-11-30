package com.jun060379.abilitysurvival.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1인칭 손: 개선 모델이 3인칭에서 숨긴 팔을 1인칭 손 그릴 때는 다시 보이게 한다 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererHandMixin {
	@Inject(method = "renderHand", at = @At("HEAD"))
	private void abilitysurvival$showArm(PoseStack poseStack, SubmitNodeCollector collector, int light,
			Identifier texture, ModelPart arm, boolean sleeve, CallbackInfo ci) {
		arm.visible = true;
	}
}
