package com.jun060379.abilitysurvival.client.mixin;

import com.jun060379.abilitysurvival.client.gear.SwordState;
import com.jun060379.abilitysurvival.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 검이 검집에 꽂혀 있는 동안에는 손에 든 검을 그리지 않는다 (대신 ScabbardLayer가 허리에 그림). */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true, require = 0)
	private void abilitysurvival$hideSheathed(ArmedEntityRenderState state,
			net.minecraft.client.renderer.item.ItemStackRenderState itemState, ItemStack stack,
			net.minecraft.world.entity.HumanoidArm arm, com.mojang.blaze3d.vertex.PoseStack poseStack,
			net.minecraft.client.renderer.SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (!stack.is(ModItems.JIAN) || !(state instanceof AvatarRenderState avatar)) {
			return;
		}
		var level = Minecraft.getInstance().level;
		if (level != null && level.getEntity(avatar.id) instanceof Player p && SwordState.inScabbard(p)) {
			ci.cancel();
		}
	}
}
