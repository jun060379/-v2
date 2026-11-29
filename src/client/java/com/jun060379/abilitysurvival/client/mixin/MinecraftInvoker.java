package com.jun060379.abilitysurvival.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 선입력해 둔 공격을 정해진 순간에 직접 실행하기 위한 통로. */
@Mixin(Minecraft.class)
public interface MinecraftInvoker {
	@Invoker("startAttack")
	boolean abilitysurvival$startAttack();
}
