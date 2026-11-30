package com.jun060379.abilitysurvival.item;

import com.jun060379.abilitysurvival.AbilitySurvival;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

/** 모드 아이템. 지금은 중국식 직검(jian) 하나. /give @s abilitysurvival:jian */
public final class ModItems {
	public static final ResourceKey<Item> JIAN_KEY = ResourceKey.create(Registries.ITEM, AbilitySurvival.id("jian"));
	public static final Item JIAN = Registry.register(BuiltInRegistries.ITEM, JIAN_KEY,
			new Item(new Item.Properties().setId(JIAN_KEY).sword(ToolMaterial.IRON, 3f, -2.2f)));

	private ModItems() {
	}

	public static void init() {
	}
}
