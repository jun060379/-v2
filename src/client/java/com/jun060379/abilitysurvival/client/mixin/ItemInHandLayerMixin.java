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

/**
 * 검이 검집에 꽂혀 있는 동안에는 손에 든 검을 그리지 않는다 (대신 ScabbardLayer가 허리에 그림).
 * 오른손 검의 칼날 굴림(초식의 roll)은 여기서 알아 두었다가 ItemStackRenderStateMixin 이 그리기 직전에 적용한다.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true, require = 0)
	private void abilitysurvival$hideSheathed(ArmedEntityRenderState state,
			net.minecraft.client.renderer.item.ItemStackRenderState itemState, ItemStack stack,
			net.minecraft.world.entity.HumanoidArm arm, com.mojang.blaze3d.vertex.PoseStack poseStack,
			net.minecraft.client.renderer.SubmitNodeCollector collector, int light, CallbackInfo ci) {
		com.jun060379.abilitysurvival.client.gear.HeldRoll.ROLL.set(0f);
		if (!stack.is(ModItems.JIAN) || !(state instanceof AvatarRenderState avatar)) {
			return;
		}
		var mc = Minecraft.getInstance();
		var level = mc.level;
		if (level != null && level.getEntity(avatar.id) instanceof Player p) {
			if (SwordState.inScabbard(p)) {
				ci.cancel();
				return;
			}
			if (arm == net.minecraft.world.entity.HumanoidArm.RIGHT) {
				com.jun060379.abilitysurvival.client.gear.HeldRoll.ROLL.set(SwordState.rollOf(p, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)));
			}
		}
	}

	@Inject(method = "submitArmWithItem", at = @At("RETURN"), require = 0)
	private void abilitysurvival$clearRoll(ArmedEntityRenderState state,
			net.minecraft.client.renderer.item.ItemStackRenderState itemState, ItemStack stack,
			net.minecraft.world.entity.HumanoidArm arm, com.mojang.blaze3d.vertex.PoseStack poseStack,
			net.minecraft.client.renderer.SubmitNodeCollector collector, int light, CallbackInfo ci) {
		com.jun060379.abilitysurvival.client.gear.HeldRoll.ROLL.set(0f);
	}
}
