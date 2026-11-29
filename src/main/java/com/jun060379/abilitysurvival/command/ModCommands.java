package com.jun060379.abilitysurvival.command;

import com.jun060379.abilitysurvival.data.ModData;
import com.jun060379.abilitysurvival.skill.SkillEngine;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * /as character            캐릭터 목록
 * /as character <이름>      캐릭터 선택 (예: test_swordsman 또는 abilitysurvival:test_swordsman)
 */
public final class ModCommands {
	private ModCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("as")
						.then(Commands.literal("character")
								.executes(ctx -> {
									StringBuilder sb = new StringBuilder("[AS] 캐릭터: ");
									ModData.characters.values().forEach(c -> sb.append(c.id().getPath()).append("(").append(c.name()).append(") "));
									ctx.getSource().sendSystemMessage(Component.literal(sb.toString()));
									return 1;
								})
								.then(Commands.argument("id", StringArgumentType.greedyString())
										.executes(ctx -> {
											String raw = StringArgumentType.getString(ctx, "id").trim();
											Identifier id = raw.contains(":") ? Identifier.parse(raw)
													: Identifier.fromNamespaceAndPath("abilitysurvival", raw);
											var character = ModData.characters.get(id);
											if (character == null) {
												ctx.getSource().sendSystemMessage(Component.literal("[AS] 없는 캐릭터: " + id));
												return 0;
											}
											SkillEngine.setCharacter(ctx.getSource().getPlayerOrException(), id);
											ctx.getSource().sendSystemMessage(Component.literal("[AS] 캐릭터 선택: " + character.name()));
											return 1;
										})))));
	}
}
