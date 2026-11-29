package com.jun060379.abilitysurvival.client.mixin;

import com.jun060379.abilitysurvival.client.ComboController;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 공격 입력을 콤보 박자에 맞춤: 모션 중에 누른 공격은 버리지 않고 저장해 뒀다가(선입력) 이어지는 순간에 실행한다. */
@Mixin(Minecraft.class)
public abstract class MinecraftAttackMixin {
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void abilitysurvival$gateAttack(CallbackInfoReturnable<Boolean> cir) {
		if (!ComboController.allowAttack()) {
			cir.setReturnValue(false);
		}
	}
}
