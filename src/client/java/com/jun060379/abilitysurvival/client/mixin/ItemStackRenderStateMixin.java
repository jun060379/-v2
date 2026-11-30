package com.jun060379.abilitysurvival.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 손에 든 검을 칼날 축으로 굴린다 (날 방향). 쥐는 자세(display) 적용 직전이라,
 * 칼날 축 = 쥐는 자세 회전(XYZ 0, -90, 55) × 모델 안 칼날 방향(대각선 (1,1,0)/√2).
 */
@Mixin(ItemStackRenderState.class)
public abstract class ItemStackRenderStateMixin {
	@org.spongepowered.asm.mixin.Unique
	private static final Vector3f ABILITYSURVIVAL$BLADE_AXIS = new Quaternionf()
			.rotationXYZ(0f, (float) Math.toRadians(-90), (float) Math.toRadians(55))
			.transform(new Vector3f(0.70710677f, 0.70710677f, 0f));

	@Inject(method = "submit", at = @At("HEAD"), require = 0)
	private void abilitysurvival$roll(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay,
			int outline, CallbackInfo ci) {
		float deg = com.jun060379.abilitysurvival.client.gear.HeldRoll.ROLL.get();
		if (deg != 0f) {
			poseStack.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(deg), ABILITYSURVIVAL$BLADE_AXIS));
		}
	}
}
