package com.jun060379.abilitysurvival.client.mixin;

import com.jun060379.abilitysurvival.client.BasicAttackAnimations;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 팔 휘두르기(평타)가 일어날 때 평타 모션을 재생한다.
 * 클라이언트에서는 내 캐릭터든 다른 플레이어든 휘두를 때 이 메서드가 불리므로, 네트워크 없이 모두에게 보인다.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySwingMixin {
	@Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"), require = 0)
	private void abilitysurvival$onSwing(InteractionHand hand, boolean fromServer, CallbackInfo ci) {
		if ((Object) this instanceof AbstractClientPlayer player && hand == InteractionHand.MAIN_HAND) {
			BasicAttackAnimations.onSwing(player);
		}
	}
}
